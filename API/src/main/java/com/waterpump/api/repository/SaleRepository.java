package com.waterpump.api.repository;
import com.waterpump.api.domain.entity.Sale;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.UUID;

import java.util.List;
public interface SaleRepository extends JpaRepository<Sale, UUID> { List<Sale> findByCompanyIdOrderBySoldAtDesc(UUID companyId); }
