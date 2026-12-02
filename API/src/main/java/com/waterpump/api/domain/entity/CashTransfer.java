package com.waterpump.api.domain.entity;
import jakarta.persistence.*; import lombok.*; import java.math.BigDecimal; import java.time.Instant;
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
@Entity @Table(name="cash_transfers")
public class CashTransfer extends BaseEntity {
  @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="company_id", nullable=false) private Company company;
  @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="from_session_id") private CashSession fromSession;
  @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="to_session_id") private CashSession toSession;
  @Column(nullable=false, precision=14, scale=2) private BigDecimal amount;
  @Column(nullable=false) private String status; // PENDING, APPROVED, REJECTED
  private String reason;
  @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="created_by") private AppUser createdBy;
  @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="approved_by") private AppUser approvedBy;
  @Column(nullable=false) private Instant occurredAt;
  private Instant approvedAt;
  @Builder.Default @Column(nullable=false) private String transferType = "TRANSFER";
  private String reference;
}
