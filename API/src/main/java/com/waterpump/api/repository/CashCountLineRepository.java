package com.waterpump.api.repository;
import com.waterpump.api.domain.entity.CashCountLine;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.UUID;

import java.util.List; import com.waterpump.api.domain.enums.Enums.CashCountType;
public interface CashCountLineRepository extends JpaRepository<CashCountLine, UUID> { List<CashCountLine> findBySessionIdAndCountType(UUID sessionId, CashCountType type); }
