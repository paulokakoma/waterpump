package com.waterpump.api.repository;
import com.waterpump.api.domain.entity.Role;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.UUID;

import java.util.Optional;
public interface RoleRepository extends JpaRepository<Role, UUID> { Optional<Role> findByCode(String code); }
