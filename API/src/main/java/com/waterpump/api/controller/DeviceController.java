package com.waterpump.api.controller;

import com.waterpump.api.dto.device.DeviceDtos.*;
import com.waterpump.api.service.DeviceService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import java.util.*;
import java.util.UUID;

@RestController @RequestMapping("/api/devices")
public class DeviceController {
  private final DeviceService svc; public DeviceController(DeviceService svc){this.svc=svc;}
  @PreAuthorize("hasAnyAuthority('*','device.write','device.read')")
  @PostMapping public DeviceResponse create(@Valid @RequestBody DeviceRequest r){ return svc.create(r); }
  @PreAuthorize("hasAnyAuthority('*','device.read','device.write')")
  @GetMapping public List<DeviceResponse> list(){ return svc.list(); }
  @PreAuthorize("hasAnyAuthority('*','device.read','device.write')")
  @GetMapping("/{id}") public DeviceResponse get(@PathVariable UUID id){ return svc.get(id); }
  @PreAuthorize("hasAnyAuthority('*','device.write','device.read')")
  @PutMapping("/{id}") public DeviceResponse update(@PathVariable UUID id, @Valid @RequestBody DeviceRequest r){ return svc.update(id,r); }
}
