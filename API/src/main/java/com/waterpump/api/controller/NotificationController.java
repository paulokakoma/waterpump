package com.waterpump.api.controller;
import com.waterpump.api.dto.notification.NotificationDtos.*; import com.waterpump.api.service.*; import jakarta.validation.Valid; import org.springframework.security.access.prepost.PreAuthorize; import org.springframework.web.bind.annotation.*;
import java.util.*; import java.util.UUID;
@RestController @RequestMapping("/api/notifications")
public class NotificationController {
  private final NotificationService svc; private final MessageOutboxService outbox; private final CurrentUserService current;
  public NotificationController(NotificationService svc, MessageOutboxService outbox, CurrentUserService current){ this.svc=svc; this.outbox=outbox; this.current=current; }
  @PreAuthorize("isAuthenticated()")
  @GetMapping public List<NotificationResponse> list(){ return svc.listMine(); }
  @PreAuthorize("isAuthenticated()")
  @PostMapping("/{id}/read") public NotificationResponse read(@PathVariable UUID id){ return svc.markRead(id); }
  @PreAuthorize("hasAnyAuthority('*','whatsapp.write','whatsapp.read')")
  @PostMapping("/send") public OutboxResponse send(@Valid @RequestBody SendMessageRequest r){
    var company = current.requireCompany();
    String phone = r.phone();
    if((phone==null || phone.isBlank()) && r.customerId()!=null) throw new com.waterpump.api.common.exception.ApiException(org.springframework.http.HttpStatus.BAD_REQUEST, "phone or customer phone required");
    var m = outbox.enqueue(company, phone, r.body(), r.templateName(), r.referenceType(), r.referenceId());
    return new OutboxResponse(m.getId(), m.getChannel(), m.getRecipient(), m.getStatus(), m.getAttempts(), m.getNextAttemptAt(), m.getLastError(), m.getReferenceType(), m.getReferenceId(), m.getCreatedAt());
  }
  @PreAuthorize("isAuthenticated()")
  @GetMapping("/outbox") public List<OutboxResponse> outbox(){ return outbox.list(current.requireCompany()); }
}
