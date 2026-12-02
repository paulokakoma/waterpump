package com.waterpump.api.dto.notification;
import java.time.Instant; import java.util.*; import java.util.UUID;
public class NotificationDtos {
  public record NotificationResponse(UUID id, String type, String channel, String title, String body, String status, String referenceType, String referenceId, Instant createdAt, Instant readAt) {}
  public record SendMessageRequest(UUID customerId, String phone, String body, String templateName, String referenceType, String referenceId) {}
  public record OutboxResponse(UUID id, String channel, String recipient, String status, int attempts, Instant nextAttemptAt, String lastError, String referenceType, String referenceId, Instant createdAt) {}
}
