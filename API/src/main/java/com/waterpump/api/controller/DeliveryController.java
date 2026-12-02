package com.waterpump.api.controller;
import com.waterpump.api.dto.delivery.DeliveryDtos.*; import com.waterpump.api.service.DeliveryService; import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*; import java.util.*; import java.util.UUID;
@RestController @RequestMapping("/api/deliveries")
public class DeliveryController {
  private final DeliveryService svc; public DeliveryController(DeliveryService svc){this.svc=svc;}
  @PreAuthorize("hasAnyAuthority('*','delivery.write','delivery.read')")
  @PostMapping public DeliveryResponse create(@Valid @RequestBody DeliveryRequest r){ return svc.create(r); }
  @PreAuthorize("hasAnyAuthority('*','delivery.read','delivery.write')")
  @GetMapping public List<DeliveryResponse> list(){ return svc.list(); }
  @PreAuthorize("hasAnyAuthority('*','delivery.read','delivery.write')")
  @GetMapping("/{id}") public DeliveryResponse get(@PathVariable UUID id){ return svc.get(id); }
  @PreAuthorize("hasAnyAuthority('*','delivery.write','delivery.read')")
  @PutMapping("/{id}") public DeliveryResponse update(@PathVariable UUID id, @Valid @RequestBody DeliveryRequest r){ return svc.update(id,r); }
}
