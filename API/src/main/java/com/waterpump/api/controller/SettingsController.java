package com.waterpump.api.controller;

import com.waterpump.api.dto.settings.SettingsDtos.*;
import com.waterpump.api.service.UserSettingsService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController @RequestMapping("/api/settings")
public class SettingsController {
  private final UserSettingsService svc;
  public SettingsController(UserSettingsService svc) { this.svc = svc; }

  @PreAuthorize("isAuthenticated()")
  @GetMapping("/me") public UserSettingsResponse me() { return svc.getMine(); }

  @PreAuthorize("isAuthenticated()")
  @PutMapping("/me") public UserSettingsResponse update(@Valid @RequestBody UserSettingsRequest r) { return svc.updateMine(r); }

  @PreAuthorize("isAuthenticated()")
  @PostMapping("/network-detected") public NetworkEventResponse networkDetected(@RequestBody(required=false) NetworkEventRequest r) { return svc.networkDetected(r); }

  @PreAuthorize("isAuthenticated()")
  @GetMapping("/backups") public List<BackupRecordResponse> backups() { return svc.backups(); }
}
