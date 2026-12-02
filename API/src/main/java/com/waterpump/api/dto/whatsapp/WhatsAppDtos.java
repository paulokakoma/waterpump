package com.waterpump.api.dto.whatsapp;
import com.waterpump.api.domain.enums.Enums.WhatsAppDirection; import jakarta.validation.constraints.*; import java.time.Instant; import java.util.UUID;
public class WhatsAppDtos {
  public record WhatsAppMessageRequest(UUID customerId, @NotBlank String phone, @NotNull WhatsAppDirection direction, @NotBlank String body, Instant sentAt, String status, String externalId, String templateName) {}
  public record WhatsAppMessageResponse(UUID id, UUID customerId, String phone, WhatsAppDirection direction, String body, Instant sentAt, String status, String externalId, String templateName, String errorMessage) {}
  public record WebhookPayload(String object, Object entry) {}
}
