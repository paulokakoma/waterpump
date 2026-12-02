package com.waterpump.api.repository;

import com.waterpump.api.domain.entity.BackupRecord;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.*;

public interface BackupRecordRepository extends JpaRepository<BackupRecord, UUID> {
  List<BackupRecord> findByCompanyIdOrderByCreatedAtDesc(UUID companyId);
  List<BackupRecord> findByUserIdOrderByCreatedAtDesc(UUID userId);
}
