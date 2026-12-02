package com.waterpump.api.domain.entity;
import jakarta.persistence.*; import lombok.*;
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
@Entity @Table(name="stock_reservations")
public class StockReservation extends BaseEntity {
  @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="company_id", nullable=false) private Company company;
  @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="product_id", nullable=false) private Product product;
  @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="order_id") private Order order;
  @Column(nullable=false) private Integer quantity;
  @Column(nullable=false) private String status; // ACTIVE, RELEASED, CONSUMED
  private String reason;
}
