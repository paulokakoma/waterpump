package com.waterpump.api.domain.entity;

import jakarta.persistence.*;
import lombok.*;

@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
@Entity @Table(name = "customer_addresses")
public class CustomerAddress extends BaseEntity {
    @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "customer_id", nullable = false) private Customer customer;
    @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "block_id") private Block block;
    @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "building_id") private ResidentialBuilding building;
    private String apartment;
    private String street;
    private String reference;
    private Double latitude;
    private Double longitude;
    @Builder.Default @Column(nullable = false) private boolean primaryAddress = false;
}
