package com.waterpump.api.service;
import com.waterpump.api.dto.report.ReportDtos.DashboardResponse; import com.waterpump.api.repository.*; import com.waterpump.api.domain.enums.Enums.CashSessionStatus;
import org.springframework.cache.annotation.Cacheable; import org.springframework.stereotype.Service;
import java.math.BigDecimal;
@Service
public class ReportService {
  private final CustomerRepository customers; private final OrderRepository orders; private final SaleRepository sales; private final DeliveryRepository deliveries; private final PaymentRepository payments; private final ExpenseRepository expenses; private final CashSessionRepository sessions;
  public ReportService(CustomerRepository customers, OrderRepository orders, SaleRepository sales, DeliveryRepository deliveries, PaymentRepository payments, ExpenseRepository expenses, CashSessionRepository sessions){this.customers=customers; this.orders=orders; this.sales=sales; this.deliveries=deliveries; this.payments=payments; this.expenses=expenses; this.sessions=sessions;}
  @Cacheable("dashboard")
  public DashboardResponse dashboard(){
    BigDecimal salesTotal = sales.findAll().stream().map(s->s.getTotalAmount()==null?BigDecimal.ZERO:s.getTotalAmount()).reduce(BigDecimal.ZERO, BigDecimal::add);
    BigDecimal paymentsTotal = payments.findAll().stream().map(p->p.getAmount()==null?BigDecimal.ZERO:p.getAmount()).reduce(BigDecimal.ZERO, BigDecimal::add);
    BigDecimal expensesTotal = expenses.findAll().stream().map(e->e.getAmount()==null?BigDecimal.ZERO:e.getAmount()).reduce(BigDecimal.ZERO, BigDecimal::add);
    BigDecimal cashExpected = sessions.findAll().stream().filter(s->s.getStatus()==CashSessionStatus.OPEN).map(s->s.getExpectedAmount()==null?s.getOpeningAmount():s.getExpectedAmount()).reduce(BigDecimal.ZERO, BigDecimal::add);
    return new DashboardResponse(customers.count(), orders.count(), sales.count(), deliveries.count(), salesTotal, paymentsTotal, expensesTotal, cashExpected);
  }
}
