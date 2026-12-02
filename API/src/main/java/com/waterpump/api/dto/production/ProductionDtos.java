package com.waterpump.api.dto.production;
import com.waterpump.api.domain.enums.Enums.ProductionBatchStatus; import jakarta.validation.constraints.*; import java.time.Instant; import java.util.UUID;
public class ProductionDtos {
  public record BatchRequest(@NotBlank String code, ProductionBatchStatus status, Instant startedAt, Instant completedAt, Integer producedQty, Integer rejectedQty, String notes) {}
  public record BatchResponse(UUID id, String code, ProductionBatchStatus status, Instant startedAt, Instant completedAt, Integer producedQty, Integer rejectedQty, String notes) {}
}
