package com.waterpump.api.controller;

import com.waterpump.api.dto.settings.SettingsDtos.BackupRecordResponse;
import com.waterpump.api.service.BackupService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.*;

@RestController @RequestMapping("/api/backups")
public class BackupController {
  private final BackupService svc;
  public BackupController(BackupService svc){ this.svc = svc; }

  @PreAuthorize("isAuthenticated()")
  @PostMapping public BackupRecordResponse create(@RequestParam(required=false) UUID deviceId) { return svc.createBackup("MANUAL", deviceId); }

  @PreAuthorize("isAuthenticated()")
  @GetMapping public List<BackupRecordResponse> list() { return svc.list(); }

  @PreAuthorize("isAuthenticated()")
  @GetMapping("/{id}") public BackupRecordResponse get(@PathVariable UUID id) { return svc.get(id); }
}
