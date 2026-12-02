package com.waterpump.api.domain.entity;

import jakarta.persistence.*;
import lombok.*;
import java.time.Instant;
import java.util.UUID;

@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
@Entity @Table(name = "audit_logs")
public class AuditLog {
    @Id @GeneratedValue(strategy = GenerationType.UUID) private UUID id;
    @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "company_id", nullable = false) private Company company;
    @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "user_id") private AppUser user;
    @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "device_id") private Device device;
    @Column(nullable = false) private String action;
    @Column(nullable = false) private String entityType;
    private UUID entityId;
    @Column(nullable = false) private Instant occurredAt;
    @Column(columnDefinition = "text") private String beforeData;
    @Column(columnDefinition = "text") private String afterData;
    @Column(columnDefinition = "text") private String metadata;
}
