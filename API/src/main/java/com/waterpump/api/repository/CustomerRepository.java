package com.waterpump.api.repository;
import com.waterpump.api.domain.entity.Customer;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.UUID;

import java.util.List;
public interface CustomerRepository extends JpaRepository<Customer, UUID> { List<Customer> findByCompanyId(UUID companyId); }
