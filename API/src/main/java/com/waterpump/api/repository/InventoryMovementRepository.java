package com.waterpump.api.repository;
import com.waterpump.api.domain.entity.InventoryMovement;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.UUID;

import java.util.List;
public interface InventoryMovementRepository extends JpaRepository<InventoryMovement, UUID> { List<InventoryMovement> findByCompanyIdOrderByOccurredAtDesc(UUID companyId);
  List<InventoryMovement> findByProductIdOrderByOccurredAtDesc(UUID productId);
}
