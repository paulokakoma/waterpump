package com.waterpump.api.repository;
import com.waterpump.api.domain.entity.CustomerAddress;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.UUID;

public interface CustomerAddressRepository extends JpaRepository<CustomerAddress, UUID> {}
