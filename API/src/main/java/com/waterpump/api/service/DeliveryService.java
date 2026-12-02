package com.waterpump.api.service;
import com.waterpump.api.common.exception.ApiException; import com.waterpump.api.domain.entity.*; import com.waterpump.api.dto.delivery.DeliveryDtos; import com.waterpump.api.dto.delivery.DeliveryDtos.*; import com.waterpump.api.repository.*;
import org.springframework.stereotype.Service; import java.util.*; import java.util.UUID;
@Service
public class DeliveryService {
  private final DeliveryRepository repo; private final OrderRepository orderRepo; private final AppUserRepository userRepo; private final CurrentUserService current; private final AuditService audit; private final ContainerService containerService; private final StockService stockService;
  public DeliveryService(DeliveryRepository repo, OrderRepository orderRepo, AppUserRepository userRepo, CurrentUserService current, AuditService audit, ContainerService containerService, StockService stockService){this.repo=repo; this.orderRepo=orderRepo; this.userRepo=userRepo; this.current=current; this.audit=audit; this.containerService=containerService; this.stockService=stockService;}
  private Company company(){ return current.requireCompany(); }
  public DeliveryResponse create(DeliveryRequest r){ Order o=r.orderId()==null?null:orderRepo.findById(r.orderId()).orElse(null); AppUser d=r.driverId()==null?null:userRepo.findById(r.driverId()).orElse(null);
    Delivery de=Delivery.builder().company(company()).order(o).driver(d).status(r.status()).scheduledAt(r.scheduledAt()).deliveredAt(r.deliveredAt()).notes(r.notes()).returnedContainers(r.returnedContainers()==null?0:r.returnedContainers()).damagedContainers(r.damagedContainers()==null?0:r.damagedContainers()).build();
    de=repo.save(de); applyDeliverySideEffects(de, r); audit.log(company(),"DELIVERY_CREATE","Delivery",de.getId(),null,to(de),null); return to(de); }
  public List<DeliveryResponse> list(){ return repo.findByCompanyIdOrderByCreatedAtDesc(company().getId()).stream().map(this::to).toList(); }
  public DeliveryResponse get(UUID id){ return to(repo.findById(id).orElseThrow(()->ApiException.notFound("Delivery not found"))); }
  public DeliveryResponse update(UUID id, DeliveryRequest r){ Delivery d=repo.findById(id).orElseThrow(()->ApiException.notFound("Delivery not found")); d.setOrder(r.orderId()==null?null:orderRepo.findById(r.orderId()).orElse(null)); d.setDriver(r.driverId()==null?null:userRepo.findById(r.driverId()).orElse(null)); d.setStatus(r.status()); d.setScheduledAt(r.scheduledAt()); d.setDeliveredAt(r.deliveredAt()); d.setNotes(r.notes()); d.setReturnedContainers(r.returnedContainers()==null?d.getReturnedContainers():r.returnedContainers()); d.setDamagedContainers(r.damagedContainers()==null?d.getDamagedContainers():r.damagedContainers()); d=repo.save(d); applyDeliverySideEffects(d, r); audit.log(company(),"DELIVERY_UPDATE","Delivery",d.getId(),null,to(d),null); return to(d); }
  private void applyDeliverySideEffects(Delivery d, DeliveryRequest r){

    if(d.getOrder()==null) return;
    if(d.getStatus()==com.waterpump.api.domain.enums.Enums.DeliveryStatus.DELIVERED){
      d.getOrder().setStatus(com.waterpump.api.domain.enums.Enums.OrderStatus.DELIVERED);
      orderRepo.save(d.getOrder());
      stockService.consumeForOrder(d.getOrder(), "DELIVERY");
      containerService.recordDeliveryCustody(d, r==null?null:r.outContainerIds(), r==null?null:r.returnedContainerIds(), r==null?null:r.damagedContainerIds());
    }
  }
  private DeliveryResponse to(Delivery d){
    var o = d.getOrder();
    var c = o==null?null:o.getCustomer();
    var a = o==null?null:o.getAddress();
    String addr = a==null?null: String.join(", ", java.util.stream.Stream.of(a.getStreet(), a.getApartment(), a.getReference()).filter(x->x!=null && !x.isBlank()).toList());
    java.util.List<DeliveryDtos.ItemResponse> items = o==null?java.util.List.of(): o.getItems().stream().map(i -> new DeliveryDtos.ItemResponse(i.getProduct().getId(), i.getProduct().getName(), i.getQuantity(), i.getUnitPrice(), i.getLineTotal())).toList();
    return new DeliveryResponse(d.getId(), o==null?null:o.getId(), c==null?null:c.getId(), c==null?null:c.getName(), c==null?null:(c.getPhone()!=null?c.getPhone():c.getWhatsapp()), addr, a==null?null:a.getLatitude(), a==null?null:a.getLongitude(), d.getDriver()==null?null:d.getDriver().getId(), d.getDriver()==null?null:d.getDriver().getFullName(), d.getStatus(), d.getScheduledAt(), d.getDeliveredAt(), d.getNotes(), d.getReturnedContainers(), d.getDamagedContainers(), o==null?null:o.getTotalAmount(), items);
  }
}
