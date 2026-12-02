package com.waterpump.api.dto.inventory;
import com.waterpump.api.domain.enums.Enums.InventoryMovementType; import jakarta.validation.constraints.*; import java.time.Instant; import java.util.UUID;
public class InventoryDtos {
  public record MovementRequest(@NotNull UUID productId, @NotNull InventoryMovementType type, @NotNull @Min(1) Integer quantity, Instant occurredAt, String reason, String referenceType, String referenceId) {}
  public record MovementResponse(UUID id, UUID productId, String productName, InventoryMovementType type, Integer quantity, Instant occurredAt, String reason, Integer balanceAfter) {}
  public record StockResponse(UUID productId, String sku, String name, Integer stockQuantity, Integer reservedQuantity, Integer availableQuantity, Integer minStockQuantity) {}
  public record ReservationRequest(@NotNull UUID productId, @NotNull @Min(1) Integer quantity, UUID orderId, String reason) {}
  public record ReservationResponse(UUID id, UUID productId, String productName, Integer quantity, String status, String reason) {}
}
