package com.waterpump.api.domain.entity;
import com.waterpump.api.domain.enums.Enums.OrderSource;
import jakarta.persistence.*; import lombok.*; import java.math.BigDecimal; import java.time.Instant; import java.util.*;
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
@Entity @Table(name="sales")
public class Sale extends BaseEntity {
  @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="company_id", nullable=false) private Company company;
  @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="customer_id") private Customer customer;
  @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="order_id") private Order order;
  @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="created_by") private AppUser createdBy;
  @Enumerated(EnumType.STRING) @Column(nullable=false) private OrderSource source;
  @Column(nullable=false, precision=14, scale=2) private BigDecimal totalAmount;
  @Column(nullable=false) private Instant soldAt;
  private String notes;
  @OneToMany(mappedBy="sale", cascade=CascadeType.ALL, orphanRemoval=true) @Builder.Default private List<SaleItem> items = new ArrayList<>();
}
