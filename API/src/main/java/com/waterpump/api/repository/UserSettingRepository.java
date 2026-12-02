package com.waterpump.api.repository;

import com.waterpump.api.domain.entity.UserSetting;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.*;

public interface UserSettingRepository extends JpaRepository<UserSetting, UUID> {
  Optional<UserSetting> findByUserId(UUID userId);
  List<UserSetting> findByCompanyIdOrderByUpdatedAtDesc(UUID companyId);
}
