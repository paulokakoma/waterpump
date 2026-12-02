package com.waterpump.api.dto.expense;
import jakarta.validation.constraints.*; import java.math.BigDecimal; import java.time.Instant; import java.util.UUID;
public class ExpenseDtos {
  public record ExpenseRequest(@NotBlank String category, @NotBlank String description, @NotNull @DecimalMin("0.01") BigDecimal amount, Instant incurredAt, String paymentMethod) {}
  public record ExpenseResponse(UUID id, String category, String description, BigDecimal amount, Instant incurredAt, String paymentMethod) {}
}
