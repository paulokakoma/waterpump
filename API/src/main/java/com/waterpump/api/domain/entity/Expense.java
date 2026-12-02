package com.waterpump.api.domain.entity;
import jakarta.persistence.*; import lombok.*; import java.math.BigDecimal; import java.time.Instant;
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
@Entity @Table(name="expenses")
public class Expense extends BaseEntity {
  @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="company_id", nullable=false) private Company company;
  @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="created_by") private AppUser createdBy;
  @Column(nullable=false) private String category;
  @Column(nullable=false) private String description;
  @Column(nullable=false, precision=14, scale=2) private BigDecimal amount;
  @Column(nullable=false) private Instant incurredAt;
  private String paymentMethod;
}
