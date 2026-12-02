package com.waterpump.api.dto.sale;
import com.waterpump.api.domain.enums.Enums.OrderSource; import jakarta.validation.constraints.*; import java.math.BigDecimal; import java.time.Instant; import java.util.*; import java.util.UUID;
public class SaleDtos {
  public record ItemRequest(@NotNull UUID productId, @NotNull @Min(1) Integer quantity, BigDecimal unitPrice) {}
  public record SaleRequest(UUID customerId, UUID orderId, @NotNull OrderSource source, Instant soldAt, String notes, @NotEmpty List<ItemRequest> items) {}
  public record ItemResponse(UUID productId, String productName, Integer quantity, BigDecimal unitPrice, BigDecimal lineTotal) {}
  public record SaleResponse(UUID id, UUID customerId, String customerName, UUID orderId, OrderSource source, BigDecimal totalAmount, Instant soldAt, String notes, List<ItemResponse> items) {}
}
