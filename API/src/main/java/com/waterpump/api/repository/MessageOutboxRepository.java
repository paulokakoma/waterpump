package com.waterpump.api.repository;
import com.waterpump.api.domain.entity.MessageOutbox;
import org.springframework.data.jpa.repository.JpaRepository;
import java.time.Instant; import java.util.*;
public interface MessageOutboxRepository extends JpaRepository<MessageOutbox, UUID> {
  List<MessageOutbox> findByStatusAndNextAttemptAtBeforeOrderByCreatedAtAsc(String status, Instant now);
  List<MessageOutbox> findByCompanyIdOrderByCreatedAtDesc(UUID companyId);
}
