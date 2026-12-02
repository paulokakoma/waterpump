package com.waterpump.api.controller;
import com.waterpump.api.dto.expense.ExpenseDtos.*; import com.waterpump.api.service.ExpenseService; import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*; import java.util.*; import java.util.UUID;
@RestController @RequestMapping("/api/expenses")
public class ExpenseController {
  private final ExpenseService svc; public ExpenseController(ExpenseService svc){this.svc=svc;}
  @PreAuthorize("hasAnyAuthority('*','expense.write','expense.read')")
  @PostMapping public ExpenseResponse create(@Valid @RequestBody ExpenseRequest r){ return svc.create(r); }
  @PreAuthorize("hasAnyAuthority('*','expense.read','expense.write')")
  @GetMapping public List<ExpenseResponse> list(){ return svc.list(); }
  @PreAuthorize("hasAnyAuthority('*','expense.read','expense.write')")
  @GetMapping("/{id}") public ExpenseResponse get(@PathVariable UUID id){ return svc.get(id); }
}
