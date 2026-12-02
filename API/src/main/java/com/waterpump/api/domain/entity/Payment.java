package com.waterpump.api.domain.entity;
import com.waterpump.api.domain.enums.Enums.*; import jakarta.persistence.*; import lombok.*; import java.math.BigDecimal; import java.time.Instant;
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
@Entity @Table(name="payments")
public class Payment extends BaseEntity {
  @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="company_id", nullable=false) private Company company;
  @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="sale_id") private Sale sale;
  @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="customer_id") private Customer customer;
  @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="received_by") private AppUser receivedBy;
  @Enumerated(EnumType.STRING) @Column(nullable=false) private PaymentMethod method;
  @Enumerated(EnumType.STRING) @Column(nullable=false) private PaymentStatus status;
  @Column(nullable=false, precision=14, scale=2) private BigDecimal amount;
  @Column(nullable=false) private Instant paidAt;
  private String reference;
  private String notes;
}
