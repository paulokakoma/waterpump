package com.waterpump.api.service;
import com.waterpump.api.common.exception.ApiException; import com.waterpump.api.domain.entity.*; import com.waterpump.api.domain.enums.Enums.OrderStatus;
import com.waterpump.api.dto.order.OrderDtos.*; import com.waterpump.api.repository.*;
import org.springframework.stereotype.Service; import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal; import java.util.*; import java.util.UUID;
@Service
public class OrderService {
  private final OrderRepository repo; private final CustomerRepository customerRepo; private final ProductRepository productRepo; private final CustomerAddressRepository addressRepo; private final CurrentUserService current; private final AuditService audit; private final RealtimeService realtime; private final StockService stockService; private final NotificationService notificationService; private final MessageOutboxService outbox;
  public OrderService(OrderRepository repo, CustomerRepository customerRepo, ProductRepository productRepo, CustomerAddressRepository addressRepo, CurrentUserService current, AuditService audit, RealtimeService realtime, StockService stockService, @org.springframework.beans.factory.annotation.Autowired(required=false) NotificationService notificationService, @org.springframework.beans.factory.annotation.Autowired(required=false) MessageOutboxService outbox){this.repo=repo; this.customerRepo=customerRepo; this.productRepo=productRepo; this.addressRepo=addressRepo; this.current=current; this.audit=audit; this.realtime=realtime; this.stockService=stockService; this.notificationService=notificationService; this.outbox=outbox;}
  private Company company(){ return current.requireCompany(); }
  @Transactional
  public OrderResponse create(OrderRequest r){
    Customer c=customerRepo.findById(r.customerId()).orElseThrow(()->ApiException.notFound("Customer not found"));
    CustomerAddress addr=r.addressId()==null?null:addressRepo.findById(r.addressId()).orElse(null);
    Order o=Order.builder().company(company()).customer(c).address(addr).status(OrderStatus.CONFIRMED).source(r.source()).scheduledAt(r.scheduledAt()).notes(r.notes()).totalAmount(BigDecimal.ZERO).build();
    BigDecimal total=BigDecimal.ZERO; List<OrderItem> items=new ArrayList<>();
    for(ItemRequest ir: r.items()){
      Product p=productRepo.findById(ir.productId()).orElseThrow(()->ApiException.notFound("Product not found"));
      BigDecimal up = ir.unitPrice()!=null?ir.unitPrice():p.getUnitPrice();
      BigDecimal lt = up.multiply(BigDecimal.valueOf(ir.quantity()));
      total = total.add(lt);
      items.add(OrderItem.builder().order(o).product(p).quantity(ir.quantity()).unitPrice(up).lineTotal(lt).build());
    }
    o.setItems(items); o.setTotalAmount(total); o=repo.save(o);
    stockService.reserveForOrder(o);
    var resp=to(o); audit.log(company(),"ORDER_CREATE","Order",o.getId(),null,resp,null); realtime.publish("orders","ORDER_CREATED",resp);
    try { if(notificationService!=null) notificationService.create(company(), null, c, "ORDER_CREATED", "IN_APP", "Novo pedido", "Pedido "+o.getId()+" criado para "+c.getName(), "Order", o.getId().toString(), java.util.Map.of("status", o.getStatus().name()));
          if(outbox!=null && c.getPhone()!=null && !c.getPhone().isBlank()) outbox.enqueue(company(), c.getPhone(), "Seu pedido foi recebido. Total: "+o.getTotalAmount(), null, "Order", o.getId().toString());
    } catch(Exception ignored){}
    return resp;
  }
  @Transactional(readOnly=true)
  public List<OrderResponse> list(){ return repo.findByCompanyIdOrderByCreatedAtDesc(company().getId()).stream().map(this::to).toList(); }
  @Transactional(readOnly=true)
  public OrderResponse get(UUID id){ return to(repo.findById(id).orElseThrow(()->ApiException.notFound("Order not found"))); }
  @Transactional public OrderResponse updateStatus(UUID id, StatusRequest r){ Order o=repo.findById(id).orElseThrow(()->ApiException.notFound("Order not found")); var before=o.getStatus(); o.setStatus(r.status()); o=repo.save(o);
    if(r.status()==OrderStatus.CANCELLED) stockService.releaseForOrder(o, "ORDER_CANCELLED");
    if(r.status()==OrderStatus.DELIVERED) stockService.consumeForOrder(o, "ORDER");
    var resp=to(o); audit.log(company(),"ORDER_STATUS","Order",o.getId(),java.util.Map.of("status",before),java.util.Map.of("status",o.getStatus()),null); realtime.publish("orders","ORDER_STATUS",resp);
    try { if(notificationService!=null) notificationService.create(company(), null, o.getCustomer(), "ORDER_STATUS", "IN_APP", "Estado do pedido atualizado", "Pedido "+o.getId()+" -> "+o.getStatus(), "Order", o.getId().toString(), java.util.Map.of("before", String.valueOf(before), "after", o.getStatus().name()));
          if(outbox!=null && o.getCustomer()!=null && o.getCustomer().getPhone()!=null) outbox.enqueue(company(), o.getCustomer().getPhone(), "Atualização do pedido: "+o.getStatus(), null, "Order", o.getId().toString());
    } catch(Exception ignored){}
    return resp; }
  private OrderResponse to(Order o){ return new OrderResponse(o.getId(), o.getCustomer().getId(), o.getCustomer().getName(), o.getStatus(), o.getSource(), o.getTotalAmount(), o.getScheduledAt(), o.getNotes(), o.getItems().stream().map(i->new ItemResponse(i.getProduct().getId(), i.getProduct().getName(), i.getQuantity(), i.getUnitPrice(), i.getLineTotal())).toList()); }
}
