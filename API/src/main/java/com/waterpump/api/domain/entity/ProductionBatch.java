package com.waterpump.api.domain.entity;
import com.waterpump.api.domain.enums.Enums.ProductionBatchStatus;
import jakarta.persistence.*; import lombok.*; import java.time.Instant;
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
@Entity @Table(name="production_batches")
public class ProductionBatch extends BaseEntity {
  @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="company_id", nullable=false) private Company company;
  @Column(nullable=false) private String code;
  @Enumerated(EnumType.STRING) @Column(nullable=false) private ProductionBatchStatus status;
  @Column(nullable=false) private Instant startedAt;
  private Instant completedAt;
  private Integer producedQty;
  private Integer rejectedQty;
  private String notes;
}
