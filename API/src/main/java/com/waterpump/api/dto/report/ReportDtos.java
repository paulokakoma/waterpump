package com.waterpump.api.dto.report;
import java.math.BigDecimal; import java.util.Map;
public class ReportDtos {
  public record DashboardResponse(long customers, long orders, long sales, long deliveries, BigDecimal salesTotal, BigDecimal paymentsTotal, BigDecimal expensesTotal, BigDecimal cashExpectedOpenSessions) {}
}
