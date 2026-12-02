package com.waterpump.api.service;

import com.waterpump.api.common.exception.ApiException;
import com.waterpump.api.domain.entity.*;
import com.waterpump.api.domain.enums.Enums.InventoryMovementType;
import com.waterpump.api.dto.inventory.InventoryDtos.*;
import com.waterpump.api.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.*;
import java.util.UUID;

@Service
public class InventoryService {
  private final InventoryMovementRepository repo;
  private final ProductRepository productRepo;
  private final StockReservationRepository reservationRepo;
  private final CurrentUserService current;
  private final AuditService audit; private final RealtimeService realtime;
  private final OrderRepository orderRepo;

  public InventoryService(InventoryMovementRepository repo, ProductRepository productRepo, StockReservationRepository reservationRepo, CurrentUserService current, AuditService audit, RealtimeService realtime, OrderRepository orderRepo) {
    this.repo = repo; this.productRepo = productRepo; this.reservationRepo = reservationRepo; this.current = current; this.audit = audit; this.realtime = realtime; this.orderRepo = orderRepo;
  }

  private Company company() { return current.requireCompany(); }

  @Transactional
  public MovementResponse create(MovementRequest r) {
    Product p = productRepo.findByIdForUpdate(r.productId()).orElseThrow(() -> ApiException.notFound("Product not found"));
    if(p.getCompany()!=null && !p.getCompany().getId().equals(company().getId())) throw ApiException.forbidden("Product not in company");
    int qty = r.quantity() == null ? 0 : r.quantity();
    if (qty <= 0) throw ApiException.badRequest("Quantity must be > 0");
    int delta = switch (r.type()) {
      case IN -> qty;
      case OUT -> -qty;
      case ADJUSTMENT -> qty; // adjustment carries signed? use reason/quantity; treat as +qty and allow negative via ADJUSTMENT_NEG? simpler: ADJUSTMENT means set/add; we support negative by separate field not present. Use OUT for negative.
      case TRANSFER -> -qty;
    };
    if (r.type() == InventoryMovementType.ADJUSTMENT && r.reason() != null && r.reason().toLowerCase().contains("neg")) {
      delta = -qty;
    }
    int newStock = (p.getStockQuantity() == null ? 0 : p.getStockQuantity()) + delta;
    if (newStock < 0) throw ApiException.conflict("Insufficient stock for product " + p.getName());
    int reserved = p.getReservedQuantity() == null ? 0 : p.getReservedQuantity();
    if (newStock < reserved) throw ApiException.conflict("Stock cannot be below reserved quantity");

    p.setStockQuantity(newStock);
    productRepo.save(p);

    InventoryMovement m = InventoryMovement.builder()
        .company(company()).product(p).createdBy(current.requireUser())
        .type(r.type()).quantity(qty).occurredAt(r.occurredAt() == null ? Instant.now() : r.occurredAt())
        .reason(r.reason()).referenceType(r.referenceType()).referenceId(r.referenceId())
        .balanceAfter(newStock).build();
    m = repo.save(m);
    audit.log(company(), "INVENTORY_MOVE", "InventoryMovement", m.getId(), null, Map.of("productId", p.getId().toString(), "type", m.getType().name(), "qty", qty, "balanceAfter", newStock), null);
    var resp=to(m); realtime.publish("inventory","INVENTORY_MOVE",resp); return resp;
  }

  public List<MovementResponse> list() {
    return repo.findByCompanyIdOrderByOccurredAtDesc(company().getId()).stream().map(this::to).toList();
  }

  public List<StockResponse> stock() {
    return productRepo.findByCompanyIdAndActiveTrue(company().getId()).stream()
        .map(p -> new StockResponse(p.getId(), p.getSku(), p.getName(), nz(p.getStockQuantity()), nz(p.getReservedQuantity()), nz(p.getStockQuantity()) - nz(p.getReservedQuantity()), nz(p.getMinStockQuantity())))
        .toList();
  }

  @Transactional
  public ReservationResponse reserve(ReservationRequest r) {
    Product p = productRepo.findByIdForUpdate(r.productId()).orElseThrow(() -> ApiException.notFound("Product not found"));
    int qty = r.quantity() == null ? 0 : r.quantity();
    if (qty <= 0) throw ApiException.badRequest("Quantity must be > 0");
    int available = nz(p.getStockQuantity()) - nz(p.getReservedQuantity());
    if (qty > available) throw ApiException.conflict("Insufficient available stock");
    p.setReservedQuantity(nz(p.getReservedQuantity()) + qty);
    productRepo.save(p);
    Order ord = r.orderId()==null?null:orderRepo.findById(r.orderId()).orElse(null);
    StockReservation res = StockReservation.builder().company(company()).product(p).order(ord).quantity(qty).status("ACTIVE").reason(r.reason()).build();
    res = reservationRepo.save(res);
    audit.log(company(), "STOCK_RESERVE", "StockReservation", res.getId(), null, Map.of("productId", p.getId().toString(), "qty", qty), null);
    return toRes(res, p);
  }

  @Transactional
  public ReservationResponse release(UUID reservationId) {
    StockReservation res = reservationRepo.findById(reservationId).orElseThrow(() -> ApiException.notFound("Reservation not found"));
    if(res.getCompany()!=null && !res.getCompany().getId().equals(company().getId())) throw ApiException.forbidden("Reservation not in company");
    if (!"ACTIVE".equals(res.getStatus())) throw ApiException.badRequest("Reservation not active");
    Product p = productRepo.findByIdForUpdate(res.getProduct().getId()).orElseThrow(() -> ApiException.notFound("Product not found"));
    p.setReservedQuantity(Math.max(0, nz(p.getReservedQuantity()) - nz(res.getQuantity())));
    productRepo.save(p);
    res.setStatus("RELEASED");
    res = reservationRepo.save(res);
    audit.log(company(), "STOCK_RELEASE", "StockReservation", res.getId(), null, Map.of("productId", p.getId().toString(), "qty", res.getQuantity()), null);
    return toRes(res, p);
  }

  public List<ReservationResponse> reservations() {
    return reservationRepo.findByCompanyIdAndStatusOrderByCreatedAtDesc(company().getId(), "ACTIVE").stream()
        .map(r -> toRes(r, r.getProduct())).toList();
  }

  private int nz(Integer v) { return v == null ? 0 : v; }

  private MovementResponse to(InventoryMovement m) {
    return new MovementResponse(m.getId(), m.getProduct().getId(), m.getProduct().getName(), m.getType(), m.getQuantity(), m.getOccurredAt(), m.getReason(), m.getBalanceAfter());
  }
  private ReservationResponse toRes(StockReservation r, Product p) {
    return new ReservationResponse(r.getId(), p.getId(), p.getName(), r.getQuantity(), r.getStatus(), r.getReason());
  }
}
