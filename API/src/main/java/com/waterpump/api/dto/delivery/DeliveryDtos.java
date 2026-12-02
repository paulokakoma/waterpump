package com.waterpump.api.dto.delivery;
import com.waterpump.api.domain.enums.Enums.DeliveryStatus; import jakarta.validation.constraints.*; import java.math.BigDecimal; import java.time.Instant; import java.util.*; import java.util.UUID;
public class DeliveryDtos {
  public record ItemResponse(UUID productId, String productName, Integer quantity, BigDecimal unitPrice, BigDecimal lineTotal) {}
  public record DeliveryRequest(UUID orderId, UUID driverId, @NotNull DeliveryStatus status, Instant scheduledAt, Instant deliveredAt, String notes, Integer returnedContainers, Integer damagedContainers, java.util.List<UUID> outContainerIds, java.util.List<UUID> returnedContainerIds, java.util.List<UUID> damagedContainerIds) {}
  public record DeliveryResponse(UUID id, UUID orderId, UUID customerId, String customerName, String customerPhone, String address, Double latitude, Double longitude, UUID driverId, String driverName, DeliveryStatus status, Instant scheduledAt, Instant deliveredAt, String notes, Integer returnedContainers, Integer damagedContainers, BigDecimal totalAmount, List<ItemResponse> items) {}
}
