package com.waterpump.api.domain.entity;
import com.waterpump.api.domain.enums.Enums.WhatsAppDirection;
import jakarta.persistence.*; import lombok.*; import java.time.Instant;
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
@Entity @Table(name="whatsapp_messages")
public class WhatsAppMessage extends BaseEntity {
  @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="company_id", nullable=false) private Company company;
  @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="customer_id") private Customer customer;
  @Column(nullable=false) private String phone;
  @Enumerated(EnumType.STRING) @Column(nullable=false) private WhatsAppDirection direction;
  @Column(nullable=false, columnDefinition="text") private String body;
  @Column(nullable=false) private Instant sentAt;
  private String status;
  private String externalId;
  private String providerMessageId;
  @Column(columnDefinition="text") private String rawPayload;
  @Column(columnDefinition="text") private String errorMessage;
  private String templateName;
  @Column(columnDefinition="text") private String callbackPayload;
  private java.time.Instant lastCallbackAt;
}
