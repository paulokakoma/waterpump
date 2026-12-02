package com.waterpump.api.domain.entity;
import com.waterpump.api.domain.enums.Enums.DeliveryStatus;
import jakarta.persistence.*; import lombok.*; import java.time.Instant;
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
@Entity @Table(name="deliveries")
public class Delivery extends BaseEntity {
  @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="company_id", nullable=false) private Company company;
  @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="order_id") private Order order;
  @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="driver_id") private AppUser driver;
  @Enumerated(EnumType.STRING) @Column(nullable=false) private DeliveryStatus status;
  private Instant scheduledAt;
  private Instant deliveredAt;
  private String notes;
  @Builder.Default @Column(nullable=false) private Integer returnedContainers = 0;
  @Builder.Default @Column(nullable=false) private Integer damagedContainers = 0;
}
