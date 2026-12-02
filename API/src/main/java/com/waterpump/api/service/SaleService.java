package com.waterpump.api.service;
import com.waterpump.api.common.exception.ApiException; import com.waterpump.api.domain.entity.*; import com.waterpump.api.dto.sale.SaleDtos.*; import com.waterpump.api.repository.*;
import org.springframework.stereotype.Service; import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal; import java.time.Instant; import java.util.*; import java.util.UUID;
@Service
public class SaleService {
  private final SaleRepository repo; private final CustomerRepository customerRepo; private final ProductRepository productRepo; private final OrderRepository orderRepo; private final CurrentUserService current; private final AuditService audit; private final StockService stockService;
  public SaleService(SaleRepository repo, CustomerRepository customerRepo, ProductRepository productRepo, OrderRepository orderRepo, CurrentUserService current, AuditService audit, StockService stockService){this.repo=repo; this.customerRepo=customerRepo; this.productRepo=productRepo; this.orderRepo=orderRepo; this.current=current; this.audit=audit; this.stockService=stockService;}
  private Company company(){ return current.requireCompany(); }
  @Transactional
  public SaleResponse create(SaleRequest r){
    Customer c=r.customerId()==null?null:customerRepo.findById(r.customerId()).orElse(null);
    Order o=r.orderId()==null?null:orderRepo.findById(r.orderId()).orElse(null);
    Sale s=Sale.builder().company(company()).customer(c).order(o).source(r.source()).soldAt(r.soldAt()!=null?r.soldAt():Instant.now()).notes(r.notes()).totalAmount(BigDecimal.ZERO).build();
    BigDecimal total=BigDecimal.ZERO; List<SaleItem> items=new ArrayList<>();
    for(ItemRequest ir: r.items()){
      Product p=productRepo.findById(ir.productId()).orElseThrow(()->ApiException.notFound("Product not found"));
      BigDecimal up=ir.unitPrice()!=null?ir.unitPrice():p.getUnitPrice();
      BigDecimal lt=up.multiply(BigDecimal.valueOf(ir.quantity())); total=total.add(lt);
      items.add(SaleItem.builder().sale(s).product(p).quantity(ir.quantity()).unitPrice(up).lineTotal(lt).build());
    }
    s.setItems(items); s.setTotalAmount(total); s=repo.save(s);
    if(o!=null) { stockService.consumeForOrder(o, "SALE"); }
    else { for(ItemRequest ir: r.items()) stockService.consumeProduct(company(), ir.productId(), ir.quantity(), "SALE", s.getId().toString(), "Direct sale"); }
    audit.log(company(),"SALE_CREATE","Sale",s.getId(),null,to(s),null); return to(s);
  }
  @Transactional(readOnly=true)
  public List<SaleResponse> list(){ return repo.findByCompanyIdOrderBySoldAtDesc(company().getId()).stream().map(this::to).toList(); }
  @Transactional(readOnly=true)
  public SaleResponse get(UUID id){ return to(repo.findById(id).orElseThrow(()->ApiException.notFound("Sale not found"))); }
  private SaleResponse to(Sale s){ return new SaleResponse(s.getId(), s.getCustomer()==null?null:s.getCustomer().getId(), s.getCustomer()==null?null:s.getCustomer().getName(), s.getOrder()==null?null:s.getOrder().getId(), s.getSource(), s.getTotalAmount(), s.getSoldAt(), s.getNotes(), s.getItems().stream().map(i->new ItemResponse(i.getProduct().getId(), i.getProduct().getName(), i.getQuantity(), i.getUnitPrice(), i.getLineTotal())).toList()); }
}
