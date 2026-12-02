package com.waterpump.api.service;

import com.waterpump.api.common.exception.ApiException;
import com.waterpump.api.domain.entity.*;
import com.waterpump.api.domain.enums.Enums.InventoryMovementType;
import com.waterpump.api.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.*;

@Service
public class StockService {
  private final ProductRepository productRepo;
  private final InventoryMovementRepository movementRepo;
  private final StockReservationRepository reservationRepo;
  private final CurrentUserService current;
  private final AuditService audit;
  private final OrderRepository orderRepo;

  public StockService(ProductRepository productRepo, InventoryMovementRepository movementRepo, StockReservationRepository reservationRepo, CurrentUserService current, AuditService audit, OrderRepository orderRepo) {
    this.productRepo = productRepo; this.movementRepo = movementRepo; this.reservationRepo = reservationRepo; this.current = current; this.audit = audit; this.orderRepo = orderRepo;
  }

  @Transactional
  public void reserveForOrder(Order order) {
    if (order == null || order.getItems() == null) return;
    for (OrderItem item : order.getItems()) {
      Product p = productRepo.findByIdForUpdate(item.getProduct().getId()).orElseThrow(() -> ApiException.notFound("Product not found"));
      int qty = nz(item.getQuantity());
      if (qty <= 0) throw ApiException.badRequest("Invalid quantity");
      int available = nz(p.getStockQuantity()) - nz(p.getReservedQuantity());
      if (qty > available) throw ApiException.conflict("Insufficient available stock for " + p.getName());
      p.setReservedQuantity(nz(p.getReservedQuantity()) + qty);
      productRepo.save(p);
      StockReservation res = StockReservation.builder().company(order.getCompany()).product(p).order(order).quantity(qty).status("ACTIVE").reason("ORDER_RESERVE").build();
      reservationRepo.save(res);
      audit.log(order.getCompany(), "STOCK_RESERVE_ORDER", "StockReservation", res.getId(), null, Map.of("orderId", order.getId().toString(), "productId", p.getId().toString(), "qty", qty), null);
    }
  }

  @Transactional
  public void consumeForOrder(Order order, String referenceType) {
    if (order == null) return;
    Order ord = orderRepo.findWithItemsById(order.getId()).orElse(order);
    List<StockReservation> reservations = reservationRepo.findByOrderIdAndStatus(ord.getId(), "ACTIVE");
    if (reservations.isEmpty()) {
      // fallback: consume directly from stock (for legacy/direct orders)
      if (ord.getItems() != null) for (OrderItem item : ord.getItems()) {
        consumeProduct(ord.getCompany(), item.getProduct().getId(), nz(item.getQuantity()), referenceType, ord.getId().toString(), "Direct consume");
      }
      return;
    }
    for (StockReservation res : reservations) {
      Product p = productRepo.findByIdForUpdate(res.getProduct().getId()).orElseThrow(() -> ApiException.notFound("Product not found"));
      int qty = nz(res.getQuantity());
      int reserved = nz(p.getReservedQuantity());
      int stock = nz(p.getStockQuantity());
      if (qty > reserved) throw ApiException.conflict("Reservation exceeds reserved stock");
      if (qty > stock) throw ApiException.conflict("Insufficient stock to consume");
      p.setReservedQuantity(reserved - qty);
      p.setStockQuantity(stock - qty);
      productRepo.save(p);
      res.setStatus("CONSUMED");
      reservationRepo.save(res);
      InventoryMovement m = InventoryMovement.builder().company(ord.getCompany()).product(p).createdBy(current.safeUser())
          .type(InventoryMovementType.OUT).quantity(qty).occurredAt(Instant.now()).reason("Order consumed")
          .referenceType(referenceType).referenceId(ord.getId().toString()).balanceAfter(p.getStockQuantity()).build();
      movementRepo.save(m);
      audit.log(ord.getCompany(), "STOCK_CONSUME_ORDER", "StockReservation", res.getId(), null, Map.of("orderId", ord.getId().toString(), "productId", p.getId().toString(), "qty", qty), null);
    }
  }

  @Transactional
  public void releaseForOrder(Order order, String reason) {
    if (order == null) return;
    List<StockReservation> reservations = reservationRepo.findByOrderIdAndStatus(order.getId(), "ACTIVE");
    for (StockReservation res : reservations) {
      Product p = productRepo.findByIdForUpdate(res.getProduct().getId()).orElseThrow(() -> ApiException.notFound("Product not found"));
      p.setReservedQuantity(Math.max(0, nz(p.getReservedQuantity()) - nz(res.getQuantity())));
      productRepo.save(p);
      res.setStatus("RELEASED");
      res.setReason(reason);
      reservationRepo.save(res);
      audit.log(order.getCompany(), "STOCK_RELEASE_ORDER", "StockReservation", res.getId(), null, Map.of("orderId", order.getId().toString(), "qty", res.getQuantity()), null);
    }
  }

  @Transactional
  public void consumeProduct(Company company, java.util.UUID productId, int qty, String refType, String refId, String reason) {
    Product p = productRepo.findByIdForUpdate(productId).orElseThrow(() -> ApiException.notFound("Product not found"));
    if (qty <= 0) throw ApiException.badRequest("Quantity must be > 0");
    int stock = nz(p.getStockQuantity());
    int reserved = nz(p.getReservedQuantity());
    if (qty > stock) throw ApiException.conflict("Insufficient stock for " + p.getName());
    if (stock - qty < reserved) throw ApiException.conflict("Stock would fall below reserved quantity");
    p.setStockQuantity(stock - qty);
    productRepo.save(p);
    InventoryMovement m = InventoryMovement.builder().company(company).product(p).createdBy(current.safeUser())
        .type(InventoryMovementType.OUT).quantity(qty).occurredAt(Instant.now()).reason(reason)
        .referenceType(refType).referenceId(refId).balanceAfter(p.getStockQuantity()).build();
    movementRepo.save(m);
  }

  private int nz(Integer v) { return v == null ? 0 : v; }
}
