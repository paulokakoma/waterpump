package com.waterpump.api.dto.delivery;
import com.waterpump.api.domain.enums.Enums.DeliveryStatus; import jakarta.validation.constraints.*; import java.time.Instant; import java.util.UUID;
public class DeliveryDtos {
  public record DeliveryRequest(UUID orderId, UUID driverId, @NotNull DeliveryStatus status, Instant scheduledAt, Instant deliveredAt, String notes, Integer returnedContainers, Integer damagedContainers, java.util.List<UUID> outContainerIds, java.util.List<UUID> returnedContainerIds, java.util.List<UUID> damagedContainerIds) {}
  public record DeliveryResponse(UUID id, UUID orderId, UUID driverId, String driverName, DeliveryStatus status, Instant scheduledAt, Instant deliveredAt, String notes, Integer returnedContainers, Integer damagedContainers) {}
}
