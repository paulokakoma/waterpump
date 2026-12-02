package com.waterpump.api.repository;
import com.waterpump.api.domain.entity.WhatsAppMessage;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.UUID;

import java.util.List;
public interface WhatsAppMessageRepository extends JpaRepository<WhatsAppMessage, UUID> { List<WhatsAppMessage> findByCompanyIdOrderBySentAtDesc(UUID companyId); }
