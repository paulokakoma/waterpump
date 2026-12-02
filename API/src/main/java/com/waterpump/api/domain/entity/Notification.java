package com.waterpump.api.domain.entity;
import jakarta.persistence.*; import lombok.*; import java.time.Instant;
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
@Entity @Table(name="notifications")
public class Notification extends BaseEntity {
  @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="company_id", nullable=false) private Company company;
  @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="user_id") private AppUser user;
  @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="customer_id") private Customer customer;
  @Column(nullable=false) private String type;
  @Column(nullable=false) private String channel;
  @Column(nullable=false) private String title;
  @Column(columnDefinition="text") private String body;
  @Column(nullable=false) private String status; // UNREAD, READ, SENT, FAILED
  private String referenceType;
  private String referenceId;
  @Column(name="metadata_json", columnDefinition="text") private String metadataJson;
  private Instant readAt;
}
