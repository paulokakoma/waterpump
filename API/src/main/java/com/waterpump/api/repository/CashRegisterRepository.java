package com.waterpump.api.repository;
import com.waterpump.api.domain.entity.CashRegister;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.UUID;

import java.util.Optional;
public interface CashRegisterRepository extends JpaRepository<CashRegister, UUID> { Optional<CashRegister> findByCode(String code); }
