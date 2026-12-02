package com.waterpump.api.domain.entity;

import jakarta.persistence.*;
import lombok.*;
import java.time.Instant;
import java.util.HashSet;
import java.util.Set;

@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
@Entity @Table(name = "app_users", uniqueConstraints = @UniqueConstraint(columnNames = {"company_id", "username"}))
public class AppUser extends BaseEntity {
    @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "company_id", nullable = false)
    private Company company;
    @Column(nullable = false) private String username;
    @Column(nullable = false) private String fullName;
    private String email;
    private String phone;
    @Column(nullable = false) private String passwordHash;
    @Builder.Default @Column(nullable = false) private boolean active = true;
    private Instant lastLoginAt;
    @ManyToMany(fetch = FetchType.EAGER)
    @JoinTable(name = "user_roles",
            joinColumns = @JoinColumn(name = "user_id"),
            inverseJoinColumns = @JoinColumn(name = "role_id"))
    @Builder.Default private Set<Role> roles = new HashSet<>();
}
