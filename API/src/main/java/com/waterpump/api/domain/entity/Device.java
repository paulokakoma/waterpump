package com.waterpump.api.domain.entity;

import com.waterpump.api.domain.enums.Enums.DeviceType;
import jakarta.persistence.*;
import lombok.*;
import java.time.Instant;

@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
@Entity @Table(name = "devices", uniqueConstraints = @UniqueConstraint(columnNames = {"company_id", "code"}))
public class Device extends BaseEntity {
    @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "company_id", nullable = false)
    private Company company;
    @Column(nullable = false) private String code;
    @Column(nullable = false) private String name;
    @Enumerated(EnumType.STRING) @Column(nullable = false) private DeviceType deviceType;
    private String fingerprint;
    @Builder.Default @Column(nullable = false) private boolean active = true;
    private Instant lastSeenAt;
}
