package com.waterpump.api.repository;
import com.waterpump.api.domain.entity.Device;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.*; import java.util.UUID;

public interface DeviceRepository extends JpaRepository<Device, UUID> {
  Optional<Device> findByCompanyIdAndCode(UUID companyId, String code);
  List<Device> findByCompanyIdOrderByCreatedAtDesc(UUID companyId);
}
