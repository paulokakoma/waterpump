package com.waterpump.api.repository;
import com.waterpump.api.domain.entity.Container;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.*; import java.util.UUID;
public interface ContainerRepository extends JpaRepository<Container, UUID> {
  List<Container> findByCompanyIdOrderByCreatedAtDesc(UUID companyId);
  Optional<Container> findByCompanyIdAndCode(UUID companyId, String code);
}
