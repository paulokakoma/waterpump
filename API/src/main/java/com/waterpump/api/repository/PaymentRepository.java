package com.waterpump.api.repository;
import com.waterpump.api.domain.entity.Payment;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.UUID;

import java.util.List;
public interface PaymentRepository extends JpaRepository<Payment, UUID> { List<Payment> findByCompanyIdOrderByPaidAtDesc(UUID companyId); }
