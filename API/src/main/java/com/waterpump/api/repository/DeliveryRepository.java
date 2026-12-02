package com.waterpump.api.repository;
import com.waterpump.api.domain.entity.Delivery;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.UUID;

import java.util.List;
public interface DeliveryRepository extends JpaRepository<Delivery, UUID> { List<Delivery> findByCompanyIdOrderByCreatedAtDesc(UUID companyId); }
