package com.waterpump.api.domain.entity;
import com.waterpump.api.domain.enums.Enums.SyncStatus;
import jakarta.persistence.*; import lombok.*; import java.time.Instant; import java.util.UUID;
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
@Entity @Table(name="sync_events", indexes={@Index(name="idx_sync_device_op", columnList="device_id,operation_id", unique=true)})
public class SyncEvent extends BaseEntity {
  @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="company_id", nullable=false) private Company company;
  @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="device_id") private Device device;
  @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="user_id") private AppUser user;
  @Column(nullable=false) private String operationId;
  @Column(nullable=false) private String operationType;
  @Column(nullable=false) private String aggregateType;
  private String aggregateId;
  @Column(nullable=false) private Instant occurredAtLocal;
  @Enumerated(EnumType.STRING) @Column(nullable=false) private SyncStatus status;
  @Column(columnDefinition="text") private String payload;
  @Column(columnDefinition="text") private String resultMessage;
  @Builder.Default @Column(nullable=false) private Long version = 1L;
  private String conflictReason;
  private java.time.Instant appliedAt;
}
