package com.waterpump.api.controller;
import com.waterpump.api.dto.order.OrderDtos.*; import com.waterpump.api.service.OrderService; import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*; import java.util.*; import java.util.UUID;
@RestController @RequestMapping("/api/orders")
public class OrderController {
  private final OrderService svc; public OrderController(OrderService svc){this.svc=svc;}
  @PreAuthorize("hasAnyAuthority('*','order.write','order.read')")
  @PostMapping public OrderResponse create(@Valid @RequestBody OrderRequest r){ return svc.create(r); }
  @PreAuthorize("hasAnyAuthority('*','order.read','order.write')")
  @GetMapping public List<OrderResponse> list(){ return svc.list(); }
  @PreAuthorize("hasAnyAuthority('*','order.read','order.write')")
  @GetMapping("/{id}") public OrderResponse get(@PathVariable UUID id){ return svc.get(id); }
    @PreAuthorize("hasAnyAuthority('*','order.status','order.write','order.read')")
  @PatchMapping("/{id}/status") public OrderResponse status(@PathVariable UUID id, @Valid @RequestBody StatusRequest r){ return svc.updateStatus(id,r); }
}
