package com.waterpump.api.repository;
import com.waterpump.api.domain.entity.ContainerMovement;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.*; import java.util.UUID;
public interface ContainerMovementRepository extends JpaRepository<ContainerMovement, UUID> {
  List<ContainerMovement> findByCompanyIdOrderByOccurredAtDesc(UUID companyId);
  List<ContainerMovement> findByContainerIdOrderByOccurredAtDesc(UUID containerId);
}
