package com.waterpump.api.domain.entity;

import jakarta.persistence.*;
import lombok.*;

@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
@Entity @Table(name="backup_records")
public class BackupRecord extends BaseEntity {
  @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="company_id", nullable=false) private Company company;
  @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="user_id") private AppUser user;
  @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="device_id") private Device device;
  @Column(name="trigger_type", nullable=false) private String triggerType;
  @Column(nullable=false) private String status;
  @Column(name="snapshot_json", columnDefinition="text") private String snapshotJson;
  private String checksum;
  private Long sizeBytes;
  @Column(length=500) private String message;
}
