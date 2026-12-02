package com.waterpump.api.controller;
import com.waterpump.api.dto.production.ProductionDtos.*; import com.waterpump.api.service.ProductionService; import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*; import java.util.*; import java.util.UUID;
@RestController @RequestMapping("/api/production/batches")
public class ProductionController {
  private final ProductionService svc; public ProductionController(ProductionService svc){this.svc=svc;}
  @PreAuthorize("hasAnyAuthority('*','production.write','production.read')")
  @PostMapping public BatchResponse create(@Valid @RequestBody BatchRequest r){ return svc.create(r); }
  @PreAuthorize("hasAnyAuthority('*','production.read','production.write')")
  @GetMapping public List<BatchResponse> list(){ return svc.list(); }
  @PreAuthorize("hasAnyAuthority('*','production.read','production.write')")
  @GetMapping("/{id}") public BatchResponse get(@PathVariable UUID id){ return svc.get(id); }
  @PreAuthorize("hasAnyAuthority('*','production.write','production.read')")
  @PutMapping("/{id}") public BatchResponse update(@PathVariable UUID id, @Valid @RequestBody BatchRequest r){ return svc.update(id,r); }
}
