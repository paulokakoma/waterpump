package com.waterpump.api.repository;
import com.waterpump.api.domain.entity.CashSession;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.UUID;

import java.util.Optional; import java.util.List; import com.waterpump.api.domain.enums.Enums.CashSessionStatus;
public interface CashSessionRepository extends JpaRepository<CashSession, UUID> { Optional<CashSession> findFirstByCashRegisterIdAndStatus(UUID cashRegisterId, CashSessionStatus status); List<CashSession> findByOperatorIdOrderByOpenedAtDesc(UUID operatorId); List<CashSession> findByCashRegisterIdOrderByOpenedAtDesc(UUID cashRegisterId); }
