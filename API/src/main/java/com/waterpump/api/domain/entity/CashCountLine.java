package com.waterpump.api.domain.entity;
import com.waterpump.api.domain.enums.Enums.CashCountType;
import jakarta.persistence.*; import lombok.*; import java.math.BigDecimal;
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
@Entity @Table(name="cash_count_lines")
public class CashCountLine extends BaseEntity {
  @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="session_id", nullable=false) private CashSession session;
  @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="denomination_id", nullable=false) private CashDenomination denomination;
  @Enumerated(EnumType.STRING) @Column(nullable=false) private CashCountType countType;
  @Column(nullable=false) private Integer quantity;
  @Column(nullable=false, precision=14, scale=2) private BigDecimal lineTotal;
}
