package com.waterpump.api.domain.entity;
import com.waterpump.api.domain.enums.Enums.CashSessionStatus;
import jakarta.persistence.*; import lombok.*; import java.math.BigDecimal; import java.time.Instant;
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
@Entity @Table(name="cash_sessions")
public class CashSession extends BaseEntity {
  @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="cash_register_id", nullable=false) private CashRegister cashRegister;
  @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="operator_id", nullable=false) private AppUser operator;
  @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="opened_by") private AppUser openedBy;
  @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="closed_by") private AppUser closedBy;
  @Enumerated(EnumType.STRING) @Column(nullable=false) private CashSessionStatus status;
  @Column(nullable=false) private Instant openedAt;
  private Instant closedAt;
  @Column(nullable=false, precision=14, scale=2) private BigDecimal openingAmount;
  @Column(precision=14, scale=2) private BigDecimal expectedAmount;
  @Column(precision=14, scale=2) private BigDecimal countedAmount;
  @Column(precision=14, scale=2) private BigDecimal differenceAmount;
  private String closingNotes;
  @Builder.Default @Column(nullable=false) private String reconciliationStatus = "PENDING";
  @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="approved_by") private AppUser approvedBy;
  private java.time.Instant approvedAt;
  private String approvalNotes;
  @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="device_id") private Device device;
}
