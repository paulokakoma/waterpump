package com.waterpump.api.domain.entity;

import jakarta.persistence.*;
import lombok.*;
import java.time.Instant;

@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
@Entity @Table(name="user_settings", uniqueConstraints=@UniqueConstraint(columnNames={"company_id","user_id"}))
public class UserSetting extends BaseEntity {
  @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="company_id", nullable=false) private Company company;
  @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="user_id", nullable=false) private AppUser user;
  @Column(name="role_scope", nullable=false) private String roleScope; // DELIVERY, MANAGEMENT, GENERAL
  @Column(name="preferences_json", nullable=false, columnDefinition="text") private String preferencesJson;
  @Builder.Default @Column(name="sync_on_network", nullable=false) private boolean syncOnNetwork = true;
  @Builder.Default @Column(name="backup_on_network", nullable=false) private boolean backupOnNetwork = true;
  private Instant lastNetworkAt;
  private Instant lastBackupAt;
}
