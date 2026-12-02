package com.waterpump.api.domain.entity;

import jakarta.persistence.*;
import lombok.*;
import java.math.BigDecimal;

@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
@Entity @Table(name = "products")
public class Product extends BaseEntity {
    @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "company_id", nullable = false) private Company company;
    @Column(nullable = false) private String sku;
    @Column(nullable = false) private String name;
    private String description;
    @Column(nullable = false, precision = 14, scale = 2) private BigDecimal unitPrice;
    @Builder.Default @Column(nullable = false) private boolean active = true;
    @Builder.Default @Column(nullable = false) private boolean returnableContainer = true;
    @Builder.Default @Column(nullable=false) private Integer stockQuantity = 0;
    @Builder.Default @Column(nullable=false) private Integer reservedQuantity = 0;
    @Builder.Default @Column(nullable=false) private Integer minStockQuantity = 0;
}
