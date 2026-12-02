package com.waterpump.api.repository;
import com.waterpump.api.domain.entity.Notification;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.*;
public interface NotificationRepository extends JpaRepository<Notification, UUID> {
  List<Notification> findByCompanyIdOrderByCreatedAtDesc(UUID companyId);
  List<Notification> findByUserIdOrderByCreatedAtDesc(UUID userId);
  List<Notification> findByCompanyIdAndStatusOrderByCreatedAtDesc(UUID companyId, String status);
}
