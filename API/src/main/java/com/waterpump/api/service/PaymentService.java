package com.waterpump.api.service;
import com.waterpump.api.common.exception.ApiException; import com.waterpump.api.domain.entity.*; import com.waterpump.api.dto.payment.PaymentDtos.*; import com.waterpump.api.repository.*;
import org.springframework.stereotype.Service; import java.time.Instant; import java.util.*; import java.util.UUID;
@Service
public class PaymentService {
  private final PaymentRepository repo; private final SaleRepository saleRepo; private final CustomerRepository customerRepo; private final CurrentUserService current; private final AuditService audit;
  public PaymentService(PaymentRepository repo, SaleRepository saleRepo, CustomerRepository customerRepo, CurrentUserService current, AuditService audit){this.repo=repo; this.saleRepo=saleRepo; this.customerRepo=customerRepo; this.current=current; this.audit=audit;}
  private Company company(){ return current.requireCompany(); }
  public PaymentResponse create(PaymentRequest r){ Sale s=r.saleId()==null?null:saleRepo.findById(r.saleId()).orElse(null); Customer c=r.customerId()==null?null:customerRepo.findById(r.customerId()).orElse(null);
    Payment p=Payment.builder().company(company()).sale(s).customer(c).method(r.method()).status(r.status()).amount(r.amount()).paidAt(r.paidAt()!=null?r.paidAt():Instant.now()).reference(r.reference()).notes(r.notes()).build();
    p=repo.save(p); audit.log(company(),"PAYMENT_CREATE","Payment",p.getId(),null,to(p),null); return to(p); }
  public List<PaymentResponse> list(){ return repo.findByCompanyIdOrderByPaidAtDesc(company().getId()).stream().map(this::to).toList(); }
  public PaymentResponse get(UUID id){ return to(repo.findById(id).orElseThrow(()->ApiException.notFound("Payment not found"))); }
  private PaymentResponse to(Payment p){ return new PaymentResponse(p.getId(), p.getSale()==null?null:p.getSale().getId(), p.getCustomer()==null?null:p.getCustomer().getId(), p.getMethod(), p.getStatus(), p.getAmount(), p.getPaidAt(), p.getReference(), p.getNotes()); }
}
