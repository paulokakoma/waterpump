package com.waterpump.api.repository;

import com.waterpump.api.domain.entity.CashLedgerEntry;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.*;

public interface CashLedgerEntryRepository extends JpaRepository<CashLedgerEntry, UUID> {
  List<CashLedgerEntry> findByCompanyIdOrderByOccurredAtDesc(UUID companyId);
  List<CashLedgerEntry> findByRegisterIdOrderByOccurredAtDesc(UUID registerId);
  List<CashLedgerEntry> findBySessionIdOrderByOccurredAtDesc(UUID sessionId);
}
