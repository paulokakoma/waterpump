package com.waterpump.api.service;
import com.waterpump.api.common.exception.ApiException; import com.waterpump.api.domain.entity.*; import com.waterpump.api.dto.product.ProductDtos.*; import com.waterpump.api.repository.*;
import org.springframework.cache.annotation.*; import org.springframework.stereotype.Service; import java.util.*; import java.util.UUID;
@Service
public class ProductService {
  private final ProductRepository repo; private final CurrentUserService current; private final AuditService audit;
  public ProductService(ProductRepository repo, CurrentUserService current, AuditService audit){this.repo=repo; this.current=current; this.audit=audit;}
  private Company company(){ return current.requireCompany(); }
  @CacheEvict(value="products", allEntries=true)
  public ProductResponse create(ProductRequest r){ Product p=Product.builder().company(company()).sku(r.sku()).name(r.name()).description(r.description()).unitPrice(r.unitPrice()).active(r.active()==null||r.active()).returnableContainer(r.returnableContainer()==null||r.returnableContainer()).minStockQuantity(r.minStockQuantity()==null?0:r.minStockQuantity()).stockQuantity(0).reservedQuantity(0).build(); p=repo.save(p); audit.log(company(),"PRODUCT_CREATE","Product",p.getId(),null,p,null); return to(p); }
  @Cacheable("products") public List<ProductResponse> list(){ return repo.findByCompanyIdAndActiveTrue(company().getId()).stream().map(this::to).toList(); }
  public ProductResponse get(UUID id){ return to(repo.findById(id).orElseThrow(() -> ApiException.notFound("Product not found"))); }
  @CacheEvict(value="products", allEntries=true)
  public ProductResponse update(UUID id, ProductRequest r){ Product p=repo.findById(id).orElseThrow(() -> ApiException.notFound("Product not found")); var before=to(p); p.setSku(r.sku()); p.setName(r.name()); p.setDescription(r.description()); p.setUnitPrice(r.unitPrice()); if(r.active()!=null)p.setActive(r.active()); if(r.returnableContainer()!=null)p.setReturnableContainer(r.returnableContainer()); if(r.minStockQuantity()!=null)p.setMinStockQuantity(r.minStockQuantity()); p=repo.save(p); audit.log(company(),"PRODUCT_UPDATE","Product",p.getId(),before,to(p),null); return to(p); }
  @CacheEvict(value="products", allEntries=true) public void delete(UUID id){ Product p=repo.findById(id).orElseThrow(() -> ApiException.notFound("Product not found")); repo.deleteById(id); audit.log(company(),"PRODUCT_DELETE","Product",id,to(p),null,null); }
  private ProductResponse to(Product p){ return new ProductResponse(p.getId(), p.getSku(), p.getName(), p.getDescription(), p.getUnitPrice(), p.isActive(), p.isReturnableContainer(), p.getStockQuantity(), p.getReservedQuantity(), p.getMinStockQuantity()); }
}
