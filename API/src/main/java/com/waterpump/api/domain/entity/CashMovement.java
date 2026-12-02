package com.waterpump.api.domain.entity;
import com.waterpump.api.domain.enums.Enums.CashMovementType;
import jakarta.persistence.*; import lombok.*; import java.math.BigDecimal; import java.time.Instant; import java.util.UUID;
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
@Entity @Table(name="cash_movements")
public class CashMovement extends BaseEntity {
  @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="session_id", nullable=false) private CashSession session;
  @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="created_by") private AppUser createdBy;
  @Enumerated(EnumType.STRING) @Column(nullable=false) private CashMovementType type;
  @Column(nullable=false, precision=14, scale=2) private BigDecimal amount;
  @Column(nullable=false) private Instant occurredAt;
  private String reason;
  private String referenceType;
  private UUID referenceId;
}
