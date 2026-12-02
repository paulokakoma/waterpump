package com.waterpump.api.repository;
import com.waterpump.api.domain.entity.CashDenomination;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.UUID;

public interface CashDenominationRepository extends JpaRepository<CashDenomination, UUID> {}
