package com.waterpump.api.domain.entity;
import jakarta.persistence.*; import lombok.*; import java.math.BigDecimal;
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
@Entity @Table(name="sale_items")
public class SaleItem extends BaseEntity {
  @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="sale_id", nullable=false) private Sale sale;
  @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="product_id", nullable=false) private Product product;
  @Column(nullable=false) private Integer quantity;
  @Column(nullable=false, precision=14, scale=2) private BigDecimal unitPrice;
  @Column(nullable=false, precision=14, scale=2) private BigDecimal lineTotal;
}
