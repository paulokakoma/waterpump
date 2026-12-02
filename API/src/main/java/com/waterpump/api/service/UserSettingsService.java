package com.waterpump.api.service;

import com.waterpump.api.common.exception.ApiException;
import com.waterpump.api.domain.entity.*;
import com.waterpump.api.dto.settings.SettingsDtos.*;
import com.waterpump.api.repository.UserSettingRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.*;

@Service
public class UserSettingsService {
  private final UserSettingRepository repo;
  private final CurrentUserService current;
  private final AuditService audit;
  private final BackupService backupService;
  private final SyncService syncService;
  private final SystemStatusService systemStatus;
  private final ObjectMapper mapper;

  public UserSettingsService(UserSettingRepository repo, CurrentUserService current, AuditService audit, BackupService backupService, SyncService syncService, SystemStatusService systemStatus, org.springframework.beans.factory.ObjectProvider<ObjectMapper> mapperProvider) {
    this.repo = repo; this.current = current; this.audit = audit; this.backupService = backupService; this.syncService = syncService; this.systemStatus = systemStatus; ObjectMapper m=mapperProvider.getIfAvailable(); this.mapper = m==null?new ObjectMapper().findAndRegisterModules():m;
  }

  private Company company() { return current.requireCompany(); }

  @Transactional(readOnly = true)
  public UserSettingsResponse getMine() {
    AppUser u = current.requireUser();
    UserSetting s = repo.findByUserId(u.getId()).orElseGet(() -> defaultSetting(u));
    return to(s, u);
  }

  @Transactional
  public UserSettingsResponse updateMine(UserSettingsRequest r) {
    AppUser u = current.requireUser();
    UserSetting s = repo.findByUserId(u.getId()).orElseGet(() -> defaultSetting(u));
    if (s.getId() == null) { s.setCompany(company()); s.setUser(u); }
    String scope = r.roleScope() != null && !r.roleScope().isBlank() ? r.roleScope().toUpperCase() : detectScope(u);
    s.setRoleScope(scope);
    Map<String,Object> merged = mergeDefaults(scope, r.preferences());
    s.setPreferencesJson(writePrefs(merged));
    Boolean sync = r.syncOnNetwork() != null ? r.syncOnNetwork() : (merged.get("syncOnNetwork") instanceof Boolean b ? b : null);
    Boolean bkp = r.backupOnNetwork() != null ? r.backupOnNetwork() : (merged.get("backupOnNetwork") instanceof Boolean b2 ? b2 : null);
    if (sync != null) s.setSyncOnNetwork(sync);
    if (bkp != null) s.setBackupOnNetwork(bkp);
    s = repo.save(s);
    audit.log(company(), "USER_SETTINGS_UPDATE", "UserSetting", s.getId(), null, Map.of("userId", u.getId().toString(), "roleScope", s.getRoleScope()), null);
    return to(s, u);
  }

  @Transactional
  public NetworkEventResponse networkDetected(NetworkEventRequest r) {
    AppUser u = current.requireUser();
    UserSetting s = repo.findByUserId(u.getId()).orElseGet(() -> repo.save(defaultSetting(u)));
    if (s.getCompany() == null) s.setCompany(company());
    if (s.getUser() == null) s.setUser(u);
    s.setLastNetworkAt(Instant.now());

    boolean syncTriggered = s.isSyncOnNetwork();
    boolean backupTriggered = s.isBackupOnNetwork();
    String syncStatus = syncTriggered ? "NO_PENDING_EVENTS" : "DISABLED";
    UUID backupId = null;
    String backupStatus = backupTriggered ? "SUCCESS" : "DISABLED";
    NetworkSyncResult syncResult = null;
    java.util.List<com.waterpump.api.dto.sync.SyncDtos.SyncEventResponse> pendingServerEvents = List.of();

    // End-to-end: when network detected and sync enabled, server processes pending offline events sent by client and returns pending server events for pull.
    if (syncTriggered) {
      var pending = r == null ? null : r.pendingSyncEvents();
      if (pending != null && !pending.isEmpty()) {
        var push = syncService.push(new com.waterpump.api.dto.sync.SyncDtos.SyncPushRequest(pending));
        int confirmed = (int) push.results().stream().filter(x -> x.status() != null && x.status().name().equals("CONFIRMED")).count();
        int conflicts = (int) push.results().stream().filter(x -> x.status() != null && x.status().name().equals("CONFLICT")).count();
        int rejected = (int) push.results().stream().filter(x -> x.status() != null && x.status().name().equals("REJECTED")).count();
        syncResult = new NetworkSyncResult(push.results().size(), confirmed, conflicts, rejected, push.results());
        syncStatus = rejected > 0 ? "COMPLETED_WITH_ERRORS" : (conflicts > 0 ? "COMPLETED_WITH_CONFLICTS" : "SYNCED");
      }
      try { pendingServerEvents = syncService.list(); } catch (Exception ignored) {}
    }

    if (backupTriggered) {
      BackupRecordResponse b = backupService.createBackup("NETWORK_DETECTED", r == null ? null : r.deviceId());
      backupId = b.id();
      backupStatus = b.status();
      s.setLastBackupAt(Instant.now());
    }
    repo.save(s);
    Map<String,Object> sys = systemStatus.status();
    audit.log(company(), "NETWORK_DETECTED", "UserSetting", s.getId(), null, Map.of(
        "syncTriggered", syncTriggered, "backupTriggered", backupTriggered, "networkType", r == null ? null : r.networkType(),
        "syncStatus", syncStatus, "syncReceived", syncResult == null ? 0 : syncResult.received(), "mode", String.valueOf(sys.get("mode"))), null);
    String msg = "Network detected. Mode=" + sys.get("mode") + ". " + (syncTriggered ? "Sync processed on server. " : "Sync disabled. ") + (backupTriggered ? "Backup executed." : "Backup disabled.");
    return new NetworkEventResponse(syncTriggered, backupTriggered, syncStatus, backupId, backupStatus, msg, Instant.now(), syncResult, pendingServerEvents);
  }

  @Transactional(readOnly = true)
  public List<BackupRecordResponse> backups() { return backupService.list(); }

  private UserSetting defaultSetting(AppUser u) {
    String scope = detectScope(u);
    Map<String, Object> prefs = defaultPrefs(scope);
    return UserSetting.builder().company(u.getCompany()).user(u).roleScope(scope).preferencesJson(writePrefs(prefs)).syncOnNetwork(true).backupOnNetwork(true).build();
  }

  private String detectScope(AppUser u) {
    try {
      boolean delivery = u.getRoles() != null && u.getRoles().stream().anyMatch(r -> {
        String c = r.getCode() == null ? "" : r.getCode().toUpperCase();
        return c.contains("DELIVER") || c.contains("DRIVER") || c.contains("ENTREG");
      });
      if (delivery) return "DELIVERY";
      boolean mgmt = u.getRoles() != null && u.getRoles().stream().anyMatch(r -> {
        String c = r.getCode() == null ? "" : r.getCode().toUpperCase();
        return c.contains("ADMIN") || c.contains("MANAGER") || c.contains("GEST");
      });
      return mgmt ? "MANAGEMENT" : "GENERAL";
    } catch (Exception e) { return "GENERAL"; }
  }

  private Map<String, Object> defaultPrefs(String scope) {
    Map<String, Object> base = new LinkedHashMap<>();
    base.put("language", "pt-AO");
    base.put("theme", "system");
    base.put("notifications", true);
    base.put("syncOnNetwork", true);
    base.put("backupOnNetwork", true);
    base.put("networkAutoSync", true);
    base.put("networkAutoBackup", true);
    if ("DELIVERY".equalsIgnoreCase(scope)) {
      base.put("showRouteMap", true);
      base.put("confirmDeliveryWithSignature", false);
      base.put("autoStartNextDelivery", false);
      base.put("offlineMode", true);
      base.put("deliveryProofPhotoRequired", false);
      base.put("deliveryNoteRequired", false);
      base.put("showCustomerBalance", true);
      base.put("compactDeliveryList", false);
      base.put("routeOptimization", true);
    } else if ("MANAGEMENT".equalsIgnoreCase(scope)) {
      base.put("dashboardAutoRefreshSec", 60);
      base.put("showFinancialAlerts", true);
      base.put("requireApprovalForLargeDiff", true);
      base.put("defaultReportRangeDays", 7);
      base.put("showStockAlerts", true);
      base.put("showDeliveryAlerts", true);
      base.put("reportCurrency", "AOA");
      base.put("approvalThresholdAmount", 50000);
      base.put("realtimeDashboard", true);
    }
    return base;
  }

  private Map<String, Object> mergeDefaults(String scope, Map<String, Object> incoming) {
    Map<String, Object> merged = defaultPrefs(scope);
    if (incoming != null) merged.putAll(incoming);
    // normalize known booleans/ints
    merged.put("syncOnNetwork", asBool(merged.get("syncOnNetwork"), true));
    merged.put("backupOnNetwork", asBool(merged.get("backupOnNetwork"), true));
    merged.put("networkAutoSync", asBool(merged.get("networkAutoSync"), asBool(merged.get("syncOnNetwork"), true)));
    merged.put("networkAutoBackup", asBool(merged.get("networkAutoBackup"), asBool(merged.get("backupOnNetwork"), true)));
    if ("MANAGEMENT".equalsIgnoreCase(scope)) {
      merged.put("dashboardAutoRefreshSec", asInt(merged.get("dashboardAutoRefreshSec"), 60));
      merged.put("defaultReportRangeDays", asInt(merged.get("defaultReportRangeDays"), 7));
      merged.put("approvalThresholdAmount", asInt(merged.get("approvalThresholdAmount"), 50000));
    }
    return merged;
  }

  private boolean asBool(Object v, boolean d){ if(v instanceof Boolean b) return b; if(v==null) return d; return Boolean.parseBoolean(String.valueOf(v)); }
  private int asInt(Object v, int d){ try { if(v instanceof Number n) return n.intValue(); if(v==null) return d; return Integer.parseInt(String.valueOf(v)); } catch(Exception e){ return d; } }

  private String writePrefs(Map<String, Object> prefs) {
    try { return mapper.writeValueAsString(prefs == null ? Map.of() : prefs); }
    catch (Exception e) { throw ApiException.badRequest("Invalid preferences JSON"); }
  }

  private Map<String, Object> readPrefs(String json) {
    try { return json == null || json.isBlank() ? new LinkedHashMap<>() : mapper.readValue(json, new com.fasterxml.jackson.core.type.TypeReference<Map<String,Object>>(){}); }
    catch (Exception e) { return new LinkedHashMap<>(); }
  }

  private UserSettingsResponse to(UserSetting s, AppUser u) {
    return new UserSettingsResponse(u.getId(), u.getUsername(), s.getRoleScope(), readPrefs(s.getPreferencesJson()), s.isSyncOnNetwork(), s.isBackupOnNetwork(), s.getLastNetworkAt(), s.getLastBackupAt());
  }
}
