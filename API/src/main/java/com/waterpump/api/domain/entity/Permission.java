package com.waterpump.api.domain.entity;

import jakarta.persistence.*;
import lombok.*;

@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
@Entity @Table(name = "permissions")
public class Permission extends BaseEntity {
    @Column(nullable = false, unique = true) private String code;
    @Column(nullable = false) private String module;
    private String description;
}
