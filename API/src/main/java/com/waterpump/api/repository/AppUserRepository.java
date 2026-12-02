package com.waterpump.api.repository;
import com.waterpump.api.domain.entity.AppUser;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.UUID;

import java.util.Optional;
public interface AppUserRepository extends JpaRepository<AppUser, UUID> { Optional<AppUser> findByUsername(String username); boolean existsByUsername(String username); }
