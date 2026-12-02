package com.waterpump.api.domain.entity;
import com.waterpump.api.domain.enums.Enums.*;
import jakarta.persistence.*;
import lombok.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.*;

@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
@Entity @Table(name = "orders")
public class Order extends BaseEntity {
  @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="company_id", nullable=false) private Company company;
  @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="customer_id", nullable=false) private Customer customer;
  @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="address_id") private CustomerAddress address;
  @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="created_by") private AppUser createdBy;
  @Enumerated(EnumType.STRING) @Column(nullable=false) private OrderStatus status;
  @Enumerated(EnumType.STRING) @Column(nullable=false) private OrderSource source;
  @Column(nullable=false, precision=14, scale=2) private BigDecimal totalAmount;
  private Instant scheduledAt;
  private String notes;
  @OneToMany(mappedBy="order", cascade=CascadeType.ALL, orphanRemoval=true) @Builder.Default private List<OrderItem> items = new ArrayList<>();
}
