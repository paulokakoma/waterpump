package com.waterpump.api.controller;
import com.waterpump.api.dto.customer.CustomerDtos.*; import com.waterpump.api.service.CustomerService; import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*; import java.util.*; import java.util.UUID;
@RestController @RequestMapping("/api/customers")
public class CustomerController {
  private final CustomerService svc; public CustomerController(CustomerService svc){this.svc=svc;}
  @PreAuthorize("hasAnyAuthority('*','customer.write','customer.read')")
  @PostMapping public CustomerResponse create(@Valid @RequestBody CustomerRequest r){ return svc.create(r); }
  @PreAuthorize("hasAnyAuthority('*','customer.read','customer.write')")
  @GetMapping public List<CustomerResponse> list(){ return svc.list(); }
  @PreAuthorize("hasAnyAuthority('*','customer.read','customer.write')")
  @GetMapping("/{id}") public CustomerResponse get(@PathVariable UUID id){ return svc.get(id); }
  @PreAuthorize("hasAnyAuthority('*','customer.write','customer.read')")
  @PutMapping("/{id}") public CustomerResponse update(@PathVariable UUID id, @Valid @RequestBody CustomerRequest r){ return svc.update(id,r); }
  @PreAuthorize("hasAnyAuthority('*','customer.write','customer.read')")
  @DeleteMapping("/{id}") public void delete(@PathVariable UUID id){ svc.delete(id); }
  @PreAuthorize("hasAnyAuthority('*','customer.write','customer.read')")
  @PostMapping("/{id}/addresses") public AddressResponse addAddress(@PathVariable UUID id, @Valid @RequestBody AddressRequest r){ return svc.addAddress(id,r); }
  @PreAuthorize("hasAnyAuthority('*','customer.read','customer.write')")
  @GetMapping("/{id}/addresses") public List<AddressResponse> listAddresses(@PathVariable UUID id){ return svc.listAddresses(id); }
  @PreAuthorize("hasAnyAuthority('*','customer.write','customer.read')")
  @PostMapping("/blocks") public BlockResponse createBlock(@Valid @RequestBody BlockRequest r){ return svc.createBlock(r); }
  @PreAuthorize("hasAnyAuthority('*','customer.read','customer.write')")
  @GetMapping("/blocks") public List<BlockResponse> listBlocks(){ return svc.listBlocks(); }
}
