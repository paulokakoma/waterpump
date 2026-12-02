package com.waterpump.api.repository;
import com.waterpump.api.domain.entity.CashTransfer;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.*; import java.util.UUID;
public interface CashTransferRepository extends JpaRepository<CashTransfer, UUID> {
  List<CashTransfer> findByCompanyIdOrderByOccurredAtDesc(UUID companyId);
}
