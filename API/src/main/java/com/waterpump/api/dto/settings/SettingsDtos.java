package com.waterpump.api.dto.settings;

import jakarta.validation.constraints.NotNull;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;

public class SettingsDtos {
  public record UserSettingsResponse(UUID userId, String username, String roleScope, Map<String,Object> preferences, boolean syncOnNetwork, boolean backupOnNetwork, Instant lastNetworkAt, Instant lastBackupAt) {}
  public record UserSettingsRequest(String roleScope, @NotNull Map<String,Object> preferences, Boolean syncOnNetwork, Boolean backupOnNetwork) {}
  public record NetworkEventRequest(String eventType, UUID deviceId, String networkType, String ssid, java.util.List<com.waterpump.api.dto.sync.SyncDtos.SyncEventRequest> pendingSyncEvents) {}
  public record NetworkSyncResult(int received, int confirmed, int conflicts, int rejected, java.util.List<com.waterpump.api.dto.sync.SyncDtos.SyncEventResponse> results) {}
  public record NetworkEventResponse(boolean syncTriggered, boolean backupTriggered, String syncStatus, UUID backupId, String backupStatus, String message, Instant at, NetworkSyncResult syncResult, java.util.List<com.waterpump.api.dto.sync.SyncDtos.SyncEventResponse> pendingServerEvents) {}
  public record BackupRecordResponse(UUID id, UUID userId, String triggerType, String status, String checksum, Long sizeBytes, String message, Instant createdAt) {}
}
