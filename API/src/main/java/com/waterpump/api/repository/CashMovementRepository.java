package com.waterpump.api.repository;
import com.waterpump.api.domain.entity.CashMovement;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.UUID;

import java.util.List;
public interface CashMovementRepository extends JpaRepository<CashMovement, UUID> { List<CashMovement> findBySessionIdOrderByOccurredAtAsc(UUID sessionId); }
