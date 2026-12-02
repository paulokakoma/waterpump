package com.waterpump.api.repository;
import com.waterpump.api.domain.entity.SyncEvent;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.UUID;

import java.util.*; import java.util.Optional;
import com.waterpump.api.domain.enums.Enums.SyncStatus;
public interface SyncEventRepository extends JpaRepository<SyncEvent, UUID> {
  Optional<SyncEvent> findByDeviceIdAndOperationId(UUID deviceId, String operationId);
  Optional<SyncEvent> findByOperationId(String operationId);
  List<SyncEvent> findByCompanyIdAndAggregateTypeAndAggregateIdAndStatus(UUID companyId, String aggregateType, String aggregateId, SyncStatus status);
  List<SyncEvent> findByCompanyIdOrderByCreatedAtDesc(UUID companyId);
  Optional<SyncEvent> findByCompanyIdAndOperationId(UUID companyId, String operationId);
}
