package com.waterpump.api.domain.entity;
import com.waterpump.api.domain.enums.Enums.ContainerStatus;
import jakarta.persistence.*; import lombok.*; import java.time.Instant;
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
@Entity @Table(name="container_movements")
public class ContainerMovement extends BaseEntity {
  @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="company_id", nullable=false) private Company company;
  @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="container_id", nullable=false) private Container container;
  @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="customer_id") private Customer customer;
  @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="order_id") private Order order;
  @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="delivery_id") private Delivery delivery;
  @Enumerated(EnumType.STRING) @Column(nullable=false) private ContainerStatus status;
  @Column(nullable=false) private Instant occurredAt;
  private String notes;
}
