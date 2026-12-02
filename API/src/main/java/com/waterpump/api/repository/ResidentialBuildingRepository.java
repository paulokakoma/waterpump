package com.waterpump.api.repository;
import com.waterpump.api.domain.entity.ResidentialBuilding;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.UUID;

public interface ResidentialBuildingRepository extends JpaRepository<ResidentialBuilding, UUID> {}
