package com.waterpump.api.dto.product;
import jakarta.validation.constraints.*; import java.math.BigDecimal; import java.util.UUID;
public class ProductDtos {
  public record ProductRequest(@NotBlank String sku, @NotBlank String name, String description, @NotNull @DecimalMin("0.01") BigDecimal unitPrice, Boolean active, Boolean returnableContainer, Integer minStockQuantity) {}
  public record ProductResponse(UUID id, String sku, String name, String description, BigDecimal unitPrice, boolean active, boolean returnableContainer, Integer stockQuantity, Integer reservedQuantity, Integer minStockQuantity) {}
}
