package com.waterpump.api.dto.container;
import com.waterpump.api.domain.enums.Enums.ContainerStatus; import jakarta.validation.constraints.*; import java.time.Instant; import java.util.*; import java.util.UUID;
public class ContainerDtos {
  public record ContainerRequest(@NotBlank String code, ContainerStatus status, UUID currentCustomerId, String notes) {}
  public record ContainerResponse(UUID id, String code, ContainerStatus status, UUID currentCustomerId, String currentCustomerName, String notes) {}
  public record ContainerMoveRequest(@NotNull UUID containerId, @NotNull ContainerStatus status, UUID customerId, UUID orderId, UUID deliveryId, Instant occurredAt, String notes) {}
  public record ContainerMovementResponse(UUID id, UUID containerId, String containerCode, ContainerStatus status, UUID customerId, UUID orderId, UUID deliveryId, Instant occurredAt, String notes) {}
  public record BulkMoveRequest(@NotNull List<UUID> containerIds, @NotNull ContainerStatus status, UUID customerId, UUID orderId, UUID deliveryId, Instant occurredAt, String notes) {}
}
