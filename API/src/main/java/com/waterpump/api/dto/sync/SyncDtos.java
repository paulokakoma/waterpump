package com.waterpump.api.dto.sync;
import com.waterpump.api.domain.enums.Enums.SyncStatus; import jakarta.validation.constraints.*; import java.time.Instant; import java.util.*; import java.util.UUID;
public class SyncDtos {
  public record SyncEventRequest(@NotNull UUID deviceId, @NotNull String operationId, @NotBlank String operationType, @NotBlank String aggregateType, String aggregateId, @NotNull Instant occurredAtLocal, String payload, Long version) {}
  public record SyncEventResponse(UUID id, String operationId, String operationType, String aggregateType, String aggregateId, SyncStatus status, String resultMessage, Long version, String conflictReason) {}
  public record SyncPushRequest(@NotEmpty List<SyncEventRequest> events) {}
  public record SyncPushResponse(List<SyncEventResponse> results) {}
}
