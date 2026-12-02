package com.waterpump.api.service;
import com.waterpump.api.common.exception.ApiException; import com.waterpump.api.domain.entity.*; import com.waterpump.api.domain.enums.Enums.ContainerStatus; import com.waterpump.api.dto.container.ContainerDtos.*; import com.waterpump.api.repository.*;
import org.springframework.stereotype.Service; import org.springframework.transaction.annotation.Transactional;
import java.time.Instant; import java.util.*; import java.util.UUID;
@Service
public class ContainerService {
  private final ContainerRepository repo; private final ContainerMovementRepository movementRepo; private final CustomerRepository customerRepo; private final OrderRepository orderRepo; private final DeliveryRepository deliveryRepo; private final CurrentUserService current; private final AuditService audit;
  public ContainerService(ContainerRepository repo, ContainerMovementRepository movementRepo, CustomerRepository customerRepo, OrderRepository orderRepo, DeliveryRepository deliveryRepo, CurrentUserService current, AuditService audit){
    this.repo=repo; this.movementRepo=movementRepo; this.customerRepo=customerRepo; this.orderRepo=orderRepo; this.deliveryRepo=deliveryRepo; this.current=current; this.audit=audit;
  }
  private Company company(){ return current.requireCompany(); }
  @Transactional
  public ContainerResponse create(ContainerRequest r){
    repo.findByCompanyIdAndCode(company().getId(), r.code()).ifPresent(c -> { throw ApiException.conflict("Container code already exists"); });
    Customer cust = r.currentCustomerId()==null?null:customerRepo.findById(r.currentCustomerId()).orElse(null);
    Container c = Container.builder().company(company()).code(r.code()).status(r.status()==null?ContainerStatus.AVAILABLE:r.status()).currentCustomer(cust).notes(r.notes()).build();
    c=repo.save(c);
    movementRepo.save(ContainerMovement.builder().company(company()).container(c).customer(cust).status(c.getStatus()).occurredAt(Instant.now()).notes("Created").build());
    audit.log(company(),"CONTAINER_CREATE","Container",c.getId(),null,to(c),null);
    return to(c);
  }
  @Transactional(readOnly=true)
  public List<ContainerResponse> list(){ return repo.findByCompanyIdOrderByCreatedAtDesc(company().getId()).stream().map(this::to).toList(); }
  @Transactional
  public ContainerMovementResponse move(ContainerMoveRequest r){
    Container c = repo.findById(r.containerId()).orElseThrow(() -> ApiException.notFound("Container not found"));
    if(!c.getCompany().getId().equals(company().getId())) throw ApiException.forbidden("Container not in company");
    if(r.status()==null) throw ApiException.badRequest("Status required");
    if(c.getStatus()==ContainerStatus.LOST && r.status()!=ContainerStatus.LOST) throw ApiException.conflict("Lost container cannot change status");
    if(c.getStatus()==ContainerStatus.DAMAGED && r.status()==ContainerStatus.OUT) throw ApiException.conflict("Damaged container cannot be dispatched OUT");
    Customer cust = r.customerId()==null?null:customerRepo.findById(r.customerId()).orElse(null);
    Order o = r.orderId()==null?null:orderRepo.findById(r.orderId()).orElse(null);
    Delivery d = r.deliveryId()==null?null:deliveryRepo.findById(r.deliveryId()).orElse(null);
    if(r.status()==ContainerStatus.OUT && cust==null) throw ApiException.badRequest("Customer required when container is OUT");
    if(r.status()==ContainerStatus.AVAILABLE) c.setCurrentCustomer(null);
    if(r.status()==ContainerStatus.OUT) c.setCurrentCustomer(cust);
    if(r.status()==ContainerStatus.DAMAGED) c.setDamagedAt(Instant.now());
    if(r.status()==ContainerStatus.LOST) c.setLostAt(Instant.now());
    c.setStatus(r.status());
    c.setLastMovementAt(r.occurredAt()==null?Instant.now():r.occurredAt());
    c.setNotes(r.notes());
    repo.save(c);
    ContainerMovement m = ContainerMovement.builder().company(company()).container(c).customer(cust).order(o).delivery(d).status(r.status()).occurredAt(r.occurredAt()==null?Instant.now():r.occurredAt()).notes(r.notes()).build();
    m=movementRepo.save(m);
    audit.log(company(),"CONTAINER_MOVE","ContainerMovement",m.getId(),null,Map.of("containerId",c.getId().toString(),"status",r.status().name()),null);
    return toMove(m);
  }
  @Transactional(readOnly=true)
  public List<ContainerMovementResponse> movements(UUID containerId){
    List<ContainerMovement> list = containerId==null ? movementRepo.findByCompanyIdOrderByOccurredAtDesc(company().getId()) : movementRepo.findByContainerIdOrderByOccurredAtDesc(containerId);
    return list.stream().map(this::toMove).toList();
  }

  @Transactional
  public java.util.List<ContainerMovementResponse> bulkMove(BulkMoveRequest r){
    if(r.containerIds()==null || r.containerIds().isEmpty()) throw ApiException.badRequest("containerIds required");
    java.util.List<ContainerMovementResponse> out = new java.util.ArrayList<>();
    for(UUID id: r.containerIds()){
      out.add(move(new ContainerMoveRequest(id, r.status(), r.customerId(), r.orderId(), r.deliveryId(), r.occurredAt(), r.notes())));
    }
    return out;
  }

  @Transactional
  public void recordDeliveryCustody(Delivery d, java.util.List<UUID> outIds, java.util.List<UUID> returnedIds, java.util.List<UUID> damagedIds){
    if(d==null || d.getCompany()==null) return;
    Customer cust = d.getOrder()==null?null:d.getOrder().getCustomer();
    Instant at = d.getDeliveredAt()==null?Instant.now():d.getDeliveredAt();
    if(outIds!=null) for(UUID id: outIds){ if(id!=null) move(new ContainerMoveRequest(id, ContainerStatus.OUT, cust==null?null:cust.getId(), d.getOrder()==null?null:d.getOrder().getId(), d.getId(), at, "Out on delivery")); }
    if(returnedIds!=null) for(UUID id: returnedIds){ if(id!=null) move(new ContainerMoveRequest(id, ContainerStatus.AVAILABLE, cust==null?null:cust.getId(), d.getOrder()==null?null:d.getOrder().getId(), d.getId(), at, "Returned on delivery")); }
    if(damagedIds!=null) for(UUID id: damagedIds){ if(id!=null) move(new ContainerMoveRequest(id, ContainerStatus.DAMAGED, cust==null?null:cust.getId(), d.getOrder()==null?null:d.getOrder().getId(), d.getId(), at, "Damaged on delivery")); }

    // fallback for count-only legacy reporting: create trace records only when explicit ids are absent
    if((returnedIds==null||returnedIds.isEmpty()) && (d.getReturnedContainers()!=null && d.getReturnedContainers()>0)){
      for(int i=0;i<d.getReturnedContainers();i++){
        Container c = Container.builder().company(d.getCompany()).code("RET-"+d.getId()+"-"+i+"-"+UUID.randomUUID().toString().substring(0,6)).status(ContainerStatus.AVAILABLE).currentCustomer(cust).notes("Auto return from delivery").build();
        c=repo.save(c);
        movementRepo.save(ContainerMovement.builder().company(d.getCompany()).container(c).customer(cust).order(d.getOrder()).delivery(d).status(ContainerStatus.AVAILABLE).occurredAt(at).notes("Returned on delivery").build());
      }
    }
    if((damagedIds==null||damagedIds.isEmpty()) && (d.getDamagedContainers()!=null && d.getDamagedContainers()>0)){
      for(int i=0;i<d.getDamagedContainers();i++){
        Container c = Container.builder().company(d.getCompany()).code("DMG-"+d.getId()+"-"+i+"-"+UUID.randomUUID().toString().substring(0,6)).status(ContainerStatus.DAMAGED).currentCustomer(cust).notes("Auto damaged from delivery").build();
        c=repo.save(c);
        movementRepo.save(ContainerMovement.builder().company(d.getCompany()).container(c).customer(cust).order(d.getOrder()).delivery(d).status(ContainerStatus.DAMAGED).occurredAt(at).notes("Damaged on delivery").build());
      }
    }
  }
  private ContainerResponse to(Container c){ return new ContainerResponse(c.getId(), c.getCode(), c.getStatus(), c.getCurrentCustomer()==null?null:c.getCurrentCustomer().getId(), c.getCurrentCustomer()==null?null:c.getCurrentCustomer().getName(), c.getNotes()); }
  private ContainerMovementResponse toMove(ContainerMovement m){ return new ContainerMovementResponse(m.getId(), m.getContainer().getId(), m.getContainer().getCode(), m.getStatus(), m.getCustomer()==null?null:m.getCustomer().getId(), m.getOrder()==null?null:m.getOrder().getId(), m.getDelivery()==null?null:m.getDelivery().getId(), m.getOccurredAt(), m.getNotes()); }
}
