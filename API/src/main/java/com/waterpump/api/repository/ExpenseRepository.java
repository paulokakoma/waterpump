package com.waterpump.api.repository;
import com.waterpump.api.domain.entity.Expense;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.UUID;

import java.util.List;
public interface ExpenseRepository extends JpaRepository<Expense, UUID> { List<Expense> findByCompanyIdOrderByIncurredAtDesc(UUID companyId); }
