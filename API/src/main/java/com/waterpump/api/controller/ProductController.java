package com.waterpump.api.controller;
import com.waterpump.api.dto.product.ProductDtos.*; import com.waterpump.api.service.ProductService; import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*; import java.util.*; import java.util.UUID;
@RestController @RequestMapping("/api/products")
public class ProductController {
  private final ProductService svc; public ProductController(ProductService svc){this.svc=svc;}
  @PreAuthorize("hasAnyAuthority('*','product.write','product.read')")
  @PostMapping public ProductResponse create(@Valid @RequestBody ProductRequest r){ return svc.create(r); }
  @PreAuthorize("hasAnyAuthority('*','product.read','product.write')")
  @GetMapping public List<ProductResponse> list(){ return svc.list(); }
  @PreAuthorize("hasAnyAuthority('*','product.read','product.write')")
  @GetMapping("/{id}") public ProductResponse get(@PathVariable UUID id){ return svc.get(id); }
  @PreAuthorize("hasAnyAuthority('*','product.write','product.read')")
  @PutMapping("/{id}") public ProductResponse update(@PathVariable UUID id, @Valid @RequestBody ProductRequest r){ return svc.update(id,r); }
  @PreAuthorize("hasAnyAuthority('*','product.write','product.read')")
  @DeleteMapping("/{id}") public void delete(@PathVariable UUID id){ svc.delete(id); }
}
