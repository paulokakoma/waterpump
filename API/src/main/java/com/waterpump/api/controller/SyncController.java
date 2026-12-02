package com.waterpump.api.controller;
import com.waterpump.api.dto.sync.SyncDtos.*; import com.waterpump.api.service.SyncService; import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*; import java.util.*;
@RestController @RequestMapping("/api/sync")
public class SyncController {
  private final SyncService svc; public SyncController(SyncService svc){this.svc=svc;}
  @PreAuthorize("hasAnyAuthority('*','sync.write','sync.read')")
  @PostMapping("/push") public SyncPushResponse push(@Valid @RequestBody SyncPushRequest req){ return svc.push(req); }
  @PreAuthorize("hasAnyAuthority('*','sync.read','sync.write')")
  @GetMapping("/events") public List<SyncEventResponse> events(){ return svc.list(); }
}
