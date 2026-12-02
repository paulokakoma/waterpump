package com.waterpump.api.controller;
import com.waterpump.api.dto.inventory.InventoryDtos.*; import com.waterpump.api.service.InventoryService; import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*; import java.util.*; import java.util.UUID;
@RestController @RequestMapping("/api/inventory")
public class InventoryController {
  private final InventoryService svc; public InventoryController(InventoryService svc){this.svc=svc;}
  @PreAuthorize("hasAnyAuthority('*','inventory.write','inventory.read')")
  @PostMapping("/movements") public MovementResponse create(@Valid @RequestBody MovementRequest r){ return svc.create(r); }
  @PreAuthorize("hasAnyAuthority('*','inventory.read','inventory.write')")
  @GetMapping("/movements") public List<MovementResponse> list(){ return svc.list(); }
  @PreAuthorize("hasAnyAuthority('*','inventory.read','inventory.write')")
  @GetMapping("/stock") public List<StockResponse> stock(){ return svc.stock(); }
  @PreAuthorize("hasAnyAuthority('*','inventory.write','inventory.read')")
  @PostMapping("/reservations") public ReservationResponse reserve(@Valid @RequestBody ReservationRequest r){ return svc.reserve(r); }
  @PreAuthorize("hasAnyAuthority('*','inventory.write','inventory.read')")
  @PostMapping("/reservations/{id}/release") public ReservationResponse release(@PathVariable UUID id){ return svc.release(id); }
  @PreAuthorize("hasAnyAuthority('*','inventory.read','inventory.write')")
  @GetMapping("/reservations") public List<ReservationResponse> reservations(){ return svc.reservations(); }
}
