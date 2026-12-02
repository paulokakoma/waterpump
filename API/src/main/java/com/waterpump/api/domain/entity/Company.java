package com.waterpump.api.domain.entity;

import jakarta.persistence.*;
import lombok.*;

@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
@Entity @Table(name = "companies")
public class Company extends BaseEntity {
    @Column(nullable = false) private String name;
    private String tradeName;
    private String taxId;
    private String address;
    private String phone;
    private String email;
    @Column(columnDefinition = "text") private String settingsJson;
}
