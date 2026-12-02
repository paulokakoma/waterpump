package com.waterpump.api.domain.entity;

import jakarta.persistence.*;
import lombok.*;

@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
@Entity @Table(name = "blocks", uniqueConstraints = @UniqueConstraint(columnNames = {"company_id", "name"}))
public class Block extends BaseEntity {
    @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "company_id", nullable = false) private Company company;
    @Column(nullable = false) private String name;
    private String description;
}
