package com.waterpump.api.domain.entity;
import jakarta.persistence.*; import lombok.*; import java.math.BigDecimal;
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
@Entity @Table(name="cash_denominations")
public class CashDenomination extends BaseEntity {
  @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="company_id", nullable=false) private Company company;
  @Column(name = "denomination_value", nullable=false, precision=14, scale=2) private BigDecimal value;
  @Column(nullable=false) private String label;
  @Builder.Default @Column(nullable=false) private boolean active = true;
  @Builder.Default @Column(nullable=false) private Integer sortOrder = 0;
}
