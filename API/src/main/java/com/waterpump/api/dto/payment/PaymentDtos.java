package com.waterpump.api.dto.payment;
import com.waterpump.api.domain.enums.Enums.*; import jakarta.validation.constraints.*; import java.math.BigDecimal; import java.time.Instant; import java.util.UUID;
public class PaymentDtos {
  public record PaymentRequest(UUID saleId, UUID customerId, @NotNull PaymentMethod method, @NotNull PaymentStatus status, @NotNull @DecimalMin("0.01") BigDecimal amount, Instant paidAt, String reference, String notes) {}
  public record PaymentResponse(UUID id, UUID saleId, UUID customerId, PaymentMethod method, PaymentStatus status, BigDecimal amount, Instant paidAt, String reference, String notes) {}
}
