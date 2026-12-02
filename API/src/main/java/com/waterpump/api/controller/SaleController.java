package com.waterpump.api.controller;
import com.waterpump.api.dto.sale.SaleDtos.*; import com.waterpump.api.service.SaleService; import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*; import java.util.*; import java.util.UUID;
@RestController @RequestMapping("/api/sales")
public class SaleController {
  private final SaleService svc; public SaleController(SaleService svc){this.svc=svc;}
  @PreAuthorize("hasAnyAuthority('*','sale.write','sale.read')")
  @PostMapping public SaleResponse create(@Valid @RequestBody SaleRequest r){ return svc.create(r); }
  @PreAuthorize("hasAnyAuthority('*','sale.read','sale.write')")
  @GetMapping public List<SaleResponse> list(){ return svc.list(); }
  @PreAuthorize("hasAnyAuthority('*','sale.read','sale.write')")
  @GetMapping("/{id}") public SaleResponse get(@PathVariable UUID id){ return svc.get(id); }
}
