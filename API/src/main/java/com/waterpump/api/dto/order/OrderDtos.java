package com.waterpump.api.dto.order;
import com.waterpump.api.domain.enums.Enums.*; import jakarta.validation.constraints.*; import java.math.BigDecimal; import java.time.Instant; import java.util.*; import java.util.UUID;
public class OrderDtos {
  public record ItemRequest(@NotNull UUID productId, @NotNull @Min(1) Integer quantity, BigDecimal unitPrice) {}
  public record OrderRequest(@NotNull UUID customerId, UUID addressId, @NotNull OrderSource source, Instant scheduledAt, String notes, @NotEmpty List<ItemRequest> items) {}
  public record ItemResponse(UUID productId, String productName, Integer quantity, BigDecimal unitPrice, BigDecimal lineTotal) {}
  public record OrderResponse(UUID id, UUID customerId, String customerName, OrderStatus status, OrderSource source, BigDecimal totalAmount, Instant scheduledAt, String notes, List<ItemResponse> items) {}
  public record StatusRequest(@NotNull OrderStatus status) {}
}
