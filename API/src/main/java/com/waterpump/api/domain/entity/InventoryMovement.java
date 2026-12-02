package com.waterpump.api.domain.entity;
import com.waterpump.api.domain.enums.Enums.InventoryMovementType;
import jakarta.persistence.*; import lombok.*; import java.time.Instant;
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
@Entity @Table(name="inventory_movements")
public class InventoryMovement extends BaseEntity {
  @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="company_id", nullable=false) private Company company;
  @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="product_id", nullable=false) private Product product;
  @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="created_by") private AppUser createdBy;
  @Enumerated(EnumType.STRING) @Column(nullable=false) private InventoryMovementType type;
  @Column(nullable=false) private Integer quantity;
  @Column(nullable=false) private Instant occurredAt;
  private String reason;
  private String referenceType;
  private String referenceId;
  private Integer balanceAfter;
}
