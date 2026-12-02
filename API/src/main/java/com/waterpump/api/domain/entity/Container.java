package com.waterpump.api.domain.entity;
import com.waterpump.api.domain.enums.Enums.ContainerStatus;
import jakarta.persistence.*; import lombok.*;
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
@Entity @Table(name="containers")
public class Container extends BaseEntity {
  @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="company_id", nullable=false) private Company company;
  @Column(nullable=false, unique=true) private String code;
  @Enumerated(EnumType.STRING) @Column(nullable=false) private ContainerStatus status;
  @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="current_customer_id") private Customer currentCustomer;
  private String notes;
  private java.time.Instant lastMovementAt;
  private java.time.Instant damagedAt;
  private java.time.Instant lostAt;
}
