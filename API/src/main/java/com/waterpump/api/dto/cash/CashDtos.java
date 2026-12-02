package com.waterpump.api.dto.cash;
import com.waterpump.api.domain.enums.Enums.*; import jakarta.validation.constraints.*; import java.math.BigDecimal; import java.time.Instant; import java.util.*; import java.util.UUID;
public class CashDtos {
  public record CashRegisterRequest(@NotBlank String code, @NotBlank String name, String location, Boolean active, String registerType, UUID deviceId, UUID responsibleUserId) {}
  public record CashRegisterResponse(UUID id, String code, String name, String location, boolean active, String registerType, UUID deviceId, UUID responsibleUserId) {}
  public record OpenSessionRequest(@NotNull UUID cashRegisterId, @NotNull @DecimalMin("0.00") BigDecimal openingAmount, List<CountLineRequest> openingCounts, UUID deviceId) {}
  public record CountLineRequest(@NotNull UUID denominationId, @NotNull @Min(0) Integer quantity) {}
  public record CountLineResponse(UUID denominationId, String label, BigDecimal value, Integer quantity, BigDecimal lineTotal) {}
  public record MovementRequest(@NotNull CashMovementType type, @NotNull @DecimalMin("0.01") BigDecimal amount, String reason, String referenceType, UUID referenceId, Instant occurredAt) {}
  public record MovementResponse(UUID id, CashMovementType type, BigDecimal amount, Instant occurredAt, String reason, String referenceType, UUID referenceId) {}
  public record CloseSessionRequest(List<CountLineRequest> closingCounts, String closingNotes) {}
  public record SessionResponse(UUID id, UUID cashRegisterId, String cashRegisterName, UUID operatorId, CashSessionStatus status, Instant openedAt, Instant closedAt, BigDecimal openingAmount, BigDecimal expectedAmount, BigDecimal countedAmount, BigDecimal differenceAmount, String closingNotes, List<MovementResponse> movements, List<CountLineResponse> closingCounts, String reconciliationStatus, UUID approvedBy, Instant approvedAt) {}
  public record DenominationResponse(UUID id, BigDecimal value, String label, boolean active) {}
  public record TransferRequest(UUID fromSessionId, UUID toSessionId, @NotNull @DecimalMin("0.01") BigDecimal amount, String reason, String transferType, String reference) {}
  public record TransferResponse(UUID id, UUID fromSessionId, UUID toSessionId, BigDecimal amount, String status, String reason, Instant occurredAt, Instant approvedAt, String transferType, String reference) {}
  public record ApproveRequest(String notes) {}
}
