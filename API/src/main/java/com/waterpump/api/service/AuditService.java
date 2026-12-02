package com.waterpump.api.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.waterpump.api.domain.entity.*;
import com.waterpump.api.repository.AuditLogRepository;
import com.waterpump.api.repository.AppUserRepository;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

@Service
public class AuditService {
    private final AuditLogRepository repo;
    private final AppUserRepository users;
    private final ObjectMapper mapper;

    public AuditService(AuditLogRepository repo, AppUserRepository users, ObjectProvider<ObjectMapper> mapperProvider) {
        this.repo = repo; this.users = users;
        ObjectMapper m = mapperProvider.getIfAvailable();
        this.mapper = m == null ? new ObjectMapper().findAndRegisterModules() : m;
    }

    public void log(Company company, String action, String entityType, UUID entityId, Object before, Object after, Map<String, Object> metadata) {
        AppUser user = currentUser();
        AuditLog log = AuditLog.builder()
                .company(company)
                .user(user)
                .action(action)
                .entityType(entityType)
                .entityId(entityId)
                .occurredAt(Instant.now())
                .beforeData(toJson(before))
                .afterData(toJson(after))
                .metadata(toJson(metadata))
                .build();
        repo.save(log);
    }

    public AppUser currentUser() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || auth.getName() == null) return null;
        return users.findByUsername(auth.getName()).orElse(null);
    }

    private String toJson(Object o) {
        if (o == null) return null;
        try { return mapper.writeValueAsString(o); } catch (Exception e) { return String.valueOf(o); }
    }
}
