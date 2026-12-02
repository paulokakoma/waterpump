package com.waterpump.api.service;
import com.waterpump.api.common.exception.ApiException; import com.waterpump.api.domain.entity.*; import com.waterpump.api.dto.expense.ExpenseDtos.*; import com.waterpump.api.repository.*;
import org.springframework.stereotype.Service; import java.time.Instant; import java.util.*; import java.util.UUID;
@Service
public class ExpenseService {
  private final ExpenseRepository repo; private final CurrentUserService current; private final AuditService audit;
  public ExpenseService(ExpenseRepository repo, CurrentUserService current, AuditService audit){this.repo=repo; this.current=current; this.audit=audit;}
  private Company company(){ return current.requireCompany(); }
  public ExpenseResponse create(ExpenseRequest r){ Expense e=Expense.builder().company(company()).category(r.category()).description(r.description()).amount(r.amount()).incurredAt(r.incurredAt()==null?Instant.now():r.incurredAt()).paymentMethod(r.paymentMethod()).build(); e=repo.save(e); audit.log(company(),"EXPENSE_CREATE","Expense",e.getId(),null,to(e),null); return to(e); }
  public List<ExpenseResponse> list(){ return repo.findByCompanyIdOrderByIncurredAtDesc(company().getId()).stream().map(this::to).toList(); }
  public ExpenseResponse get(UUID id){ Expense e=repo.findById(id).orElseThrow(()->ApiException.notFound("Expense not found")); if(!e.getCompany().getId().equals(company().getId())) throw ApiException.forbidden("Not in company"); return to(e); }
  private ExpenseResponse to(Expense e){ return new ExpenseResponse(e.getId(), e.getCategory(), e.getDescription(), e.getAmount(), e.getIncurredAt(), e.getPaymentMethod()); }
}
