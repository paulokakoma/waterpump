package com.waterpump.api.repository;
import com.waterpump.api.domain.entity.Product;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import jakarta.persistence.LockModeType;
import java.util.Optional;
import java.util.UUID;

import java.util.List;
public interface ProductRepository extends JpaRepository<Product, UUID> { List<Product> findByCompanyIdAndActiveTrue(UUID companyId);
  @Lock(LockModeType.PESSIMISTIC_WRITE)
  @org.springframework.data.jpa.repository.Query("select p from Product p where p.id = :id")
  Optional<Product> findByIdForUpdate(@org.springframework.data.repository.query.Param("id") UUID id);
}
