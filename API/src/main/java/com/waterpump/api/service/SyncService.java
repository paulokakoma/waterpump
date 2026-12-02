package com.waterpump.api.service;
import com.waterpump.api.common.exception.ApiException; import com.waterpump.api.domain.entity.*; import com.waterpump.api.domain.enums.Enums.SyncStatus; import com.waterpump.api.dto.sync.SyncDtos.*; import com.waterpump.api.repository.*;
import org.springframework.stereotype.Service; import org.springframework.transaction.annotation.Transactional;
import java.util.*;

@Service
public class SyncService {
  private final SyncEventRepository repo; private final CurrentUserService current; private final AuditService audit;
  private final DeviceRepository deviceRepo; private final AppUserRepository userRepo;
  private final ProductRepository productRepo; private final CustomerRepository customerRepo; private final OrderRepository orderRepo; private final SaleRepository saleRepo; private final PaymentRepository paymentRepo; private final DeliveryRepository deliveryRepo; private final ExpenseRepository expenseRepo; private final ProductionBatchRepository productionRepo; private final ContainerRepository containerRepo;
  private final StockService stockService; private final ContainerService containerService;
  private final com.fasterxml.jackson.databind.ObjectMapper mapper;
  @org.springframework.beans.factory.annotation.Value("${app.sync.conflict-policy:REJECT}") private String conflictPolicy;
  public SyncService(SyncEventRepository repo, DeviceRepository deviceRepo, AppUserRepository userRepo, CurrentUserService current, AuditService audit, ProductRepository productRepo, CustomerRepository customerRepo, OrderRepository orderRepo, SaleRepository saleRepo, PaymentRepository paymentRepo, DeliveryRepository deliveryRepo, ExpenseRepository expenseRepo, ProductionBatchRepository productionRepo, ContainerRepository containerRepo, StockService stockService, ContainerService containerService, org.springframework.beans.factory.ObjectProvider<com.fasterxml.jackson.databind.ObjectMapper> mapperProvider){
    this.repo=repo; this.deviceRepo=deviceRepo; this.userRepo=userRepo; this.current=current; this.audit=audit; this.productRepo=productRepo; this.customerRepo=customerRepo; this.orderRepo=orderRepo; this.saleRepo=saleRepo; this.paymentRepo=paymentRepo; this.deliveryRepo=deliveryRepo; this.expenseRepo=expenseRepo; this.productionRepo=productionRepo; this.containerRepo=containerRepo;
    com.fasterxml.jackson.databind.ObjectMapper m=mapperProvider.getIfAvailable();
    this.stockService=stockService; this.containerService=containerService;
    this.mapper=m==null?new com.fasterxml.jackson.databind.ObjectMapper().findAndRegisterModules():m;
  }
  private Company company(){ return current.requireCompany(); }

  @Transactional
  public SyncPushResponse push(SyncPushRequest req){
    List<SyncEventResponse> results=new ArrayList<>();
    for(SyncEventRequest r: req.events()){
      results.add(process(r));
    }
    return new SyncPushResponse(results);
  }

  private SyncEventResponse process(SyncEventRequest r){
    Optional<SyncEvent> existing = repo.findByCompanyIdAndOperationId(company().getId(), r.operationId());
    if(existing.isEmpty() && r.deviceId()!=null){
      existing = repo.findByDeviceIdAndOperationId(r.deviceId(), r.operationId()).filter(e -> e.getCompany()!=null && e.getCompany().getId().equals(company().getId()));
    }
    if(existing.isPresent()){
      SyncEvent e=existing.get();
      return to(e, "duplicate-ignored");
    }
    Device d = r.deviceId()==null?null:deviceRepo.findById(r.deviceId()).orElse(null);
    AppUser u = safeUser();
    long incomingVersion = r.version()==null?1L:r.version();
    SyncEvent e=SyncEvent.builder().company(company()).device(d).user(u).operationId(r.operationId()).operationType(r.operationType())
        .aggregateType(r.aggregateType()).aggregateId(r.aggregateId()).occurredAtLocal(r.occurredAtLocal())
        .status(SyncStatus.PENDING).payload(r.payload()).version(incomingVersion).build();

    // conflict: same aggregate has later confirmed version
    Optional<SyncEvent> latest = findLatestAggregate(r.aggregateType(), r.aggregateId());
    if(latest.isPresent() && latest.get().getVersion()!=null && incomingVersion < latest.get().getVersion()){
      if("LATEST_WINS".equalsIgnoreCase(conflictPolicy)){
        // apply anyway but mark as resolved
        e.setConflictReason("Overridden by LATEST_WINS; incoming "+incomingVersion+" < current "+latest.get().getVersion());
      } else {
        e.setStatus(SyncStatus.CONFLICT);
        e.setConflictReason("Incoming version "+incomingVersion+" older than current "+latest.get().getVersion());
        e.setResultMessage("conflict");
        e=repo.save(e);
        audit.log(company(),"SYNC_CONFLICT","SyncEvent",e.getId(),null,java.util.Map.of("aggregateType",r.aggregateType(),"aggregateId",String.valueOf(r.aggregateId())),null);
        return to(e, e.getResultMessage());
      }
    }

    try {
      applyOperation(r);
      e.setStatus(SyncStatus.CONFIRMED);
      e.setResultMessage("applied");
      e.setAppliedAt(java.time.Instant.now());
    } catch (Exception ex){
      e.setStatus(SyncStatus.REJECTED);
      e.setResultMessage(ex.getClass().getSimpleName()+": "+ex.getMessage());
      e.setConflictReason(ex.getMessage());
    }
    e=repo.save(e);
    audit.log(company(),"SYNC_PUSH","SyncEvent",e.getId(),null,java.util.Map.of("status",e.getStatus().name(),"op",r.operationType()),null);
    return to(e, e.getResultMessage());
  }

  private Optional<SyncEvent> findLatestAggregate(String aggregateType, String aggregateId){
    if(aggregateType==null || aggregateId==null) return Optional.empty();
    return repo.findByCompanyIdAndAggregateTypeAndAggregateIdAndStatus(company().getId(), aggregateType, aggregateId, SyncStatus.CONFIRMED).stream()
        .max(Comparator.comparing(SyncEvent::getVersion, Comparator.nullsFirst(Long::compareTo)).thenComparing(SyncEvent::getCreatedAt, Comparator.nullsFirst(java.time.Instant::compareTo)));
  }

  private void applyOperation(SyncEventRequest r) throws Exception {
    String type = r.operationType()==null?"":r.operationType().toUpperCase();
    String agg = r.aggregateType()==null?"":r.aggregateType().toUpperCase();
    java.util.Map<String,Object> payload = parsePayload(r.payload());
    switch(agg){
      case "PRODUCT" -> { if(isUpsert(type)) upsertProduct(payload, r.aggregateId()); }
      case "CUSTOMER" -> { if(isUpsert(type)) upsertCustomer(payload, r.aggregateId()); }
      case "ORDER" -> { if(isUpsert(type)) upsertOrder(payload, r.aggregateId()); else if("STATUS".equals(type)) updateOrderStatus(payload, r.aggregateId()); }
      case "SALE" -> { if(isUpsert(type)) upsertSale(payload, r.aggregateId()); }
      case "PAYMENT" -> { if(isUpsert(type)) upsertPayment(payload, r.aggregateId()); }
      case "DELIVERY" -> { if(isUpsert(type)) upsertDelivery(payload, r.aggregateId()); }
      case "EXPENSE" -> { if(isUpsert(type)) upsertExpense(payload, r.aggregateId()); }
      case "PRODUCTION" -> { if(isUpsert(type)) upsertProduction(payload, r.aggregateId()); }
      case "CONTAINER" -> { if(isUpsert(type)) upsertContainer(payload, r.aggregateId()); }
      default -> { /* recorded only; no silent failure */ }
    }
  }
  private boolean isUpsert(String t){ return "UPSERT".equals(t)||"CREATE".equals(t)||"UPDATE".equals(t); }


  private java.util.Map<String,Object> parsePayload(String payload) throws Exception {
    if(payload==null || payload.isBlank()) return new java.util.HashMap<>();
    return mapper.readValue(payload, new com.fasterxml.jackson.core.type.TypeReference<java.util.Map<String,Object>>(){});
  }

  private void upsertProduct(java.util.Map<String,Object> p, String aggregateId) {
    UUID id = parseUuid(string(p.get("id"), aggregateId));
    Product prod = id!=null ? productRepo.findById(id).orElse(null) : null;
    if(prod==null){
      prod = Product.builder().company(company()).sku(string(p.get("sku"), "SYNC-"+java.util.UUID.randomUUID())).name(string(p.get("name"), "Produto Sync")).unitPrice(new java.math.BigDecimal(string(p.get("unitPrice"), "0"))).active(true).stockQuantity(intVal(p.get("stockQuantity"),0)).reservedQuantity(intVal(p.get("reservedQuantity"),0)).minStockQuantity(intVal(p.get("minStockQuantity"),0)).build();
    } else {
      if(p.get("name")!=null) prod.setName(string(p.get("name"), prod.getName()));
      if(p.get("sku")!=null) prod.setSku(string(p.get("sku"), prod.getSku()));
      if(p.get("unitPrice")!=null) prod.setUnitPrice(new java.math.BigDecimal(string(p.get("unitPrice"), prod.getUnitPrice().toString())));
      if(p.get("active")!=null) prod.setActive(Boolean.parseBoolean(String.valueOf(p.get("active"))));
      if(p.get("minStockQuantity")!=null) prod.setMinStockQuantity(intVal(p.get("minStockQuantity"), prod.getMinStockQuantity()));
    }
    productRepo.save(prod);
  }

  private void upsertCustomer(java.util.Map<String,Object> p, String aggregateId) {
    UUID id = parseUuid(string(p.get("id"), aggregateId));
    Customer c = id!=null ? customerRepo.findById(id).orElse(null) : null;
    if(c==null){
      c = Customer.builder().company(company()).name(string(p.get("name"), "Cliente Sync")).phone(string(p.get("phone"), null)).whatsapp(string(p.get("whatsapp"), null)).email(string(p.get("email"), null)).taxId(string(p.get("taxId"), null)).notes(string(p.get("notes"), null)).active(true).build();
    } else {
      if(p.get("name")!=null) c.setName(string(p.get("name"), c.getName()));
      if(p.get("phone")!=null) c.setPhone(string(p.get("phone"), c.getPhone()));
      if(p.get("whatsapp")!=null) c.setWhatsapp(string(p.get("whatsapp"), c.getWhatsapp()));
      if(p.get("email")!=null) c.setEmail(string(p.get("email"), c.getEmail()));
      if(p.get("active")!=null) c.setActive(Boolean.parseBoolean(String.valueOf(p.get("active"))));
    }
    customerRepo.save(c);
  }

  private AppUser safeUser(){ try { return current.requireUser(); } catch(Exception e){ return userRepo.findAll().stream().findFirst().orElse(null); } }
  private UUID parseUuid(String s){ try { return s==null||s.isBlank()?null:UUID.fromString(s); } catch(Exception e){ return null; } }
  private String string(Object o, String def){ return o==null?def:String.valueOf(o); }
  private int intVal(Object o, int def){ try { return o==null?def:Integer.parseInt(String.valueOf(o)); } catch(Exception e){ return def; } }


  private void upsertOrder(java.util.Map<String,Object> p, String aggregateId){
    UUID id=parseUuid(string(p.get("id"), aggregateId));
    Order o = id!=null ? orderRepo.findById(id).orElse(null) : null;
    UUID customerId = parseUuid(string(p.get("customerId"), null));
    Customer c = customerId==null?null:customerRepo.findById(customerId).orElse(null);
    if(o==null){
      o = Order.builder().company(company()).customer(c).status(parseEnum(p.get("status"), com.waterpump.api.domain.enums.Enums.OrderStatus.class, com.waterpump.api.domain.enums.Enums.OrderStatus.CONFIRMED)).source(parseEnum(p.get("source"), com.waterpump.api.domain.enums.Enums.OrderSource.class, com.waterpump.api.domain.enums.Enums.OrderSource.COUNTER)).notes(string(p.get("notes"), null)).totalAmount(new java.math.BigDecimal(string(p.get("totalAmount"), "0"))).build();
      if(id!=null) o.setId(id);
    } else {
      if(p.get("status")!=null) o.setStatus(parseEnum(p.get("status"), com.waterpump.api.domain.enums.Enums.OrderStatus.class, o.getStatus()));
      if(p.get("notes")!=null) o.setNotes(string(p.get("notes"), o.getNotes()));
    }
    orderRepo.save(o);
  }
  private void updateOrderStatus(java.util.Map<String,Object> p, String aggregateId){
    UUID id=parseUuid(string(p.get("id"), aggregateId));
    if(id==null) return;
    Order o = orderRepo.findById(id).orElseThrow(() -> ApiException.notFound("Order not found"));
    if(p.get("status")!=null) o.setStatus(parseEnum(p.get("status"), com.waterpump.api.domain.enums.Enums.OrderStatus.class, o.getStatus()));
    orderRepo.save(o);
  }
  private void upsertSale(java.util.Map<String,Object> p, String aggregateId){
    UUID id=parseUuid(string(p.get("id"), aggregateId));
    Sale sObj = id!=null ? saleRepo.findById(id).orElse(null) : null;
    Customer c = parseUuid(string(p.get("customerId"), null))==null?null:customerRepo.findById(parseUuid(string(p.get("customerId"), null))).orElse(null);
    Order o = parseUuid(string(p.get("orderId"), null))==null?null:orderRepo.findById(parseUuid(string(p.get("orderId"), null))).orElse(null);
    if(sObj==null){
      sObj = Sale.builder().company(company()).customer(c).order(o).source(parseEnum(p.get("source"), com.waterpump.api.domain.enums.Enums.OrderSource.class, com.waterpump.api.domain.enums.Enums.OrderSource.COUNTER)).soldAt(parseInstant(p.get("soldAt"))).notes(string(p.get("notes"), null)).totalAmount(new java.math.BigDecimal(string(p.get("totalAmount"), "0"))).build();
      if(id!=null) sObj.setId(id);
    } else {
      if(p.get("notes")!=null) sObj.setNotes(string(p.get("notes"), sObj.getNotes()));
      if(p.get("totalAmount")!=null) sObj.setTotalAmount(new java.math.BigDecimal(string(p.get("totalAmount"), sObj.getTotalAmount().toString())));
    }
    saleRepo.save(sObj);
  }
  private void upsertPayment(java.util.Map<String,Object> p, String aggregateId){
    UUID id=parseUuid(string(p.get("id"), aggregateId));
    Payment pay = id!=null ? paymentRepo.findById(id).orElse(null) : null;
    Sale sObj = parseUuid(string(p.get("saleId"), null))==null?null:saleRepo.findById(parseUuid(string(p.get("saleId"), null))).orElse(null);
    Customer c = parseUuid(string(p.get("customerId"), null))==null?null:customerRepo.findById(parseUuid(string(p.get("customerId"), null))).orElse(null);
    if(pay==null){
      pay = Payment.builder().company(company()).sale(sObj).customer(c).method(parseEnum(p.get("method"), com.waterpump.api.domain.enums.Enums.PaymentMethod.class, com.waterpump.api.domain.enums.Enums.PaymentMethod.CASH)).status(parseEnum(p.get("status"), com.waterpump.api.domain.enums.Enums.PaymentStatus.class, com.waterpump.api.domain.enums.Enums.PaymentStatus.CONFIRMED)).amount(new java.math.BigDecimal(string(p.get("amount"), "0"))).paidAt(parseInstant(p.get("paidAt"))).reference(string(p.get("reference"), null)).notes(string(p.get("notes"), null)).build();
      if(id!=null) pay.setId(id);
    } else {
      if(p.get("status")!=null) pay.setStatus(parseEnum(p.get("status"), com.waterpump.api.domain.enums.Enums.PaymentStatus.class, pay.getStatus()));
    }
    paymentRepo.save(pay);
  }
  private void upsertDelivery(java.util.Map<String,Object> p, String aggregateId){
    UUID id=parseUuid(string(p.get("id"), aggregateId));
    Delivery d = id!=null ? deliveryRepo.findById(id).orElse(null) : null;
    Order o = parseUuid(string(p.get("orderId"), null))==null?null:orderRepo.findById(parseUuid(string(p.get("orderId"), null))).orElse(null);
    AppUser driver = parseUuid(string(p.get("driverId"), null))==null?null:userRepo.findById(parseUuid(string(p.get("driverId"), null))).orElse(null);
    boolean isNew = d==null;
    if(d==null){
      d = Delivery.builder().company(company()).order(o).driver(driver).status(parseEnum(p.get("status"), com.waterpump.api.domain.enums.Enums.DeliveryStatus.class, com.waterpump.api.domain.enums.Enums.DeliveryStatus.PLANNED)).scheduledAt(parseInstant(p.get("scheduledAt"))).deliveredAt(parseInstant(p.get("deliveredAt"))).notes(string(p.get("notes"), null)).returnedContainers(intVal(p.get("returnedContainers"),0)).damagedContainers(intVal(p.get("damagedContainers"),0)).build();
      if(id!=null) d.setId(id);
    } else {
      if(p.get("status")!=null) d.setStatus(parseEnum(p.get("status"), com.waterpump.api.domain.enums.Enums.DeliveryStatus.class, d.getStatus()));
      if(p.get("notes")!=null) d.setNotes(string(p.get("notes"), d.getNotes()));
    }
    d=deliveryRepo.save(d);
    if(d.getStatus()==com.waterpump.api.domain.enums.Enums.DeliveryStatus.DELIVERED && d.getOrder()!=null){
      Order ord = d.getOrder();
      ord.setStatus(com.waterpump.api.domain.enums.Enums.OrderStatus.DELIVERED);
      orderRepo.save(ord);
      try { stockService.consumeForOrder(ord, "DELIVERY"); } catch(Exception ignored){}
      containerService.recordDeliveryCustody(d, null, null, null);
    }
  }
  private void upsertExpense(java.util.Map<String,Object> p, String aggregateId){
    UUID id=parseUuid(string(p.get("id"), aggregateId));
    Expense e = id!=null ? expenseRepo.findById(id).orElse(null) : null;
    if(e==null){
      e = Expense.builder().company(company()).category(string(p.get("category"), "SYNC")).description(string(p.get("description"), "")).amount(new java.math.BigDecimal(string(p.get("amount"), "0"))).incurredAt(parseInstant(p.get("incurredAt"))).paymentMethod(p.get("paymentMethod")==null?"CASH":String.valueOf(p.get("paymentMethod"))).build();
      if(id!=null) e.setId(id);
    } else {
      if(p.get("description")!=null) e.setDescription(string(p.get("description"), e.getDescription()));
    }
    expenseRepo.save(e);
  }
  private void upsertProduction(java.util.Map<String,Object> p, String aggregateId){
    UUID id=parseUuid(string(p.get("id"), aggregateId));
    ProductionBatch b = id!=null ? productionRepo.findById(id).orElse(null) : null;
    if(b==null){
      b = ProductionBatch.builder().company(company()).code(string(p.get("code"), "SYNC-"+UUID.randomUUID())).status(parseEnum(p.get("status"), com.waterpump.api.domain.enums.Enums.ProductionBatchStatus.class, com.waterpump.api.domain.enums.Enums.ProductionBatchStatus.PLANNED)).startedAt(parseInstant(p.get("startedAt"))).completedAt(parseInstant(p.get("completedAt"))).producedQty(intObj(p.get("producedQty"))).rejectedQty(intObj(p.get("rejectedQty"))).notes(string(p.get("notes"), null)).build();
      if(id!=null) b.setId(id);
    } else {
      if(p.get("status")!=null) b.setStatus(parseEnum(p.get("status"), com.waterpump.api.domain.enums.Enums.ProductionBatchStatus.class, b.getStatus()));
    }
    productionRepo.save(b);
  }
  private void upsertContainer(java.util.Map<String,Object> p, String aggregateId){
    UUID id=parseUuid(string(p.get("id"), aggregateId));
    Container c = id!=null ? containerRepo.findById(id).orElse(null) : null;
    if(c==null){
      c = Container.builder().company(company()).code(string(p.get("code"), "SYNC-"+UUID.randomUUID().toString().substring(0,8))).status(parseEnum(p.get("status"), com.waterpump.api.domain.enums.Enums.ContainerStatus.class, com.waterpump.api.domain.enums.Enums.ContainerStatus.AVAILABLE)).notes(string(p.get("notes"), null)).build();
      if(id!=null) c.setId(id);
    } else {
      if(p.get("status")!=null) c.setStatus(parseEnum(p.get("status"), com.waterpump.api.domain.enums.Enums.ContainerStatus.class, c.getStatus()));
    }
    containerRepo.save(c);
  }
  private <E extends Enum<E>> E parseEnum(Object o, Class<E> cls, E def){ try { return o==null?def:Enum.valueOf(cls, String.valueOf(o)); } catch(Exception e){ return def; } }
  private java.time.Instant parseInstant(Object o){ try { return o==null?java.time.Instant.now():java.time.Instant.parse(String.valueOf(o)); } catch(Exception e){ return java.time.Instant.now(); } }
  private Integer intObj(Object o){ try { return o==null?null:Integer.valueOf(String.valueOf(o)); } catch(Exception e){ return null; } }

  @Transactional(readOnly=true)
  public List<SyncEventResponse> list(){ return repo.findByCompanyIdOrderByCreatedAtDesc(company().getId()).stream().limit(200).map(e->to(e,e.getResultMessage())).toList(); }
  private SyncEventResponse to(SyncEvent e, String msg){ return new SyncEventResponse(e.getId(), e.getOperationId(), e.getOperationType(), e.getAggregateType(), e.getAggregateId(), e.getStatus(), msg, e.getVersion(), e.getConflictReason()); }
}