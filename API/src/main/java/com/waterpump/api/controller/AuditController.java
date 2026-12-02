package com.waterpump.api.controller;

import com.waterpump.api.domain.entity.AuditLog;
import com.waterpump.api.repository.AuditLogRepository;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.*;

@RestController
@RequestMapping("/api/audit")
public class AuditController {
    private final AuditLogRepository repo;
    public AuditController(AuditLogRepository repo){this.repo=repo;}

    @PreAuthorize("hasAnyAuthority('*','audit.read')")
    @GetMapping("/logs")
    @Transactional(readOnly=true)
    public List<Map<String,Object>> logs(){
        return repo.findAll().stream().sorted(Comparator.comparing(AuditLog::getOccurredAt).reversed()).limit(200).map(l -> {
            Map<String,Object> m = new LinkedHashMap<>();
            m.put("id", l.getId());
            m.put("action", l.getAction());
            m.put("entityType", l.getEntityType());
            m.put("entityId", l.getEntityId());
            m.put("occurredAt", l.getOccurredAt());
            m.put("user", l.getUser()==null?null:l.getUser().getUsername());
            m.put("metadata", l.getMetadata());
            return m;
        }).toList();
    }
}
