package com.waterpump.api.domain.entity;

import jakarta.persistence.*;
import lombok.*;

@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
@Entity @Table(name = "residential_buildings")
public class ResidentialBuilding extends BaseEntity {
    @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "company_id", nullable = false) private Company company;
    @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "block_id") private Block block;
    @Column(nullable = false) private String name;
    private String type; // SIMPLEX, DUPLEX, BUILDING
    private String description;
}
