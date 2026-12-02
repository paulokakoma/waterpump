package com.waterpump.api.domain.entity;

import jakarta.persistence.*;
import lombok.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
@Entity @Table(name="cash_ledger_entries")
public class CashLedgerEntry extends BaseEntity {
  @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="company_id", nullable=false) private Company company;
  @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="session_id") private CashSession session;
  @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="register_id") private CashRegister register;
  @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="movement_id") private CashMovement movement;
  @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="transfer_id") private CashTransfer transfer;
  @Column(nullable=false) private String entryType;
  @Column(nullable=false, precision=14, scale=2) private BigDecimal amount;
  @Column(precision=14, scale=2) private BigDecimal balanceAfter;
  @Column(nullable=false) private Instant occurredAt;
  @Column(length=500) private String description;
  private String referenceType;
  private String referenceId;
  @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="actor_user_id") private AppUser actorUser;
}
