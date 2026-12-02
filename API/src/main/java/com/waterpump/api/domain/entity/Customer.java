package com.waterpump.api.domain.entity;

import jakarta.persistence.*;
import lombok.*;

@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
@Entity @Table(name = "customers")
public class Customer extends BaseEntity {
    @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "company_id", nullable = false) private Company company;
    @Column(nullable = false) private String name;
    private String phone;
    private String whatsapp;
    private String email;
    private String taxId;
    @Builder.Default @Column(nullable = false) private boolean active = true;
    @Column(columnDefinition = "text") private String notes;
}
