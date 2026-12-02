package com.waterpump.api.repository;
import com.waterpump.api.domain.entity.ProductionBatch;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.*; import java.util.UUID;

public interface ProductionBatchRepository extends JpaRepository<ProductionBatch, UUID> { List<ProductionBatch> findByCompanyIdOrderByCreatedAtDesc(UUID companyId); }
