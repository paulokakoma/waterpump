package com.waterpump.api.domain.entity;
import jakarta.persistence.*; import lombok.*; import java.time.Instant;
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
@Entity @Table(name="message_outbox")
public class MessageOutbox extends BaseEntity {
  @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="company_id", nullable=false) private Company company;
  @Column(nullable=false) private String channel; // WHATSAPP
  @Column(nullable=false) private String recipient;
  private String templateName;
  @Column(name="payload_json", nullable=false, columnDefinition="text") private String payloadJson;
  @Column(nullable=false) private String status; // PENDING,SENT,FAILED,DEAD
  @Builder.Default @Column(nullable=false) private int attempts = 0;
  private Instant nextAttemptAt;
  @Column(columnDefinition="text") private String lastError;
  private String referenceType;
  private String referenceId;
}
