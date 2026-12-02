package com.waterpump.api.controller;
import com.waterpump.api.dto.payment.PaymentDtos.*; import com.waterpump.api.service.PaymentService; import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*; import java.util.*; import java.util.UUID;
@RestController @RequestMapping("/api/payments")
public class PaymentController {
  private final PaymentService svc; public PaymentController(PaymentService svc){this.svc=svc;}
  @PreAuthorize("hasAnyAuthority('*','payment.write','payment.read')")
  @PostMapping public PaymentResponse create(@Valid @RequestBody PaymentRequest r){ return svc.create(r); }
  @PreAuthorize("hasAnyAuthority('*','payment.read','payment.write')")
  @GetMapping public List<PaymentResponse> list(){ return svc.list(); }
  @PreAuthorize("hasAnyAuthority('*','payment.read','payment.write')")
  @GetMapping("/{id}") public PaymentResponse get(@PathVariable UUID id){ return svc.get(id); }
}
