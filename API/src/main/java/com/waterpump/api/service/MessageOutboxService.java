package com.waterpump.api.service;
import com.waterpump.api.domain.entity.*; import com.waterpump.api.dto.notification.NotificationDtos.OutboxResponse; import com.waterpump.api.repository.MessageOutboxRepository;
import com.fasterxml.jackson.databind.ObjectMapper; import org.springframework.scheduling.annotation.Scheduled; import org.springframework.stereotype.Service; import org.springframework.transaction.annotation.Transactional;
import java.time.Instant; import java.util.*; import java.util.UUID;
@Service
public class MessageOutboxService {
  private final MessageOutboxRepository repo; private final WhatsAppService whatsapp; private final ObjectMapper mapper;
  public MessageOutboxService(MessageOutboxRepository repo, WhatsAppService whatsapp, org.springframework.beans.factory.ObjectProvider<ObjectMapper> mp){
    this.repo=repo; this.whatsapp=whatsapp; ObjectMapper m=mp.getIfAvailable(); this.mapper=m==null?new ObjectMapper().findAndRegisterModules():m;
  }
  @Transactional
  public MessageOutbox enqueue(Company company, String recipient, String body, String templateName, String refType, String refId){
    Map<String,Object> payload = new LinkedHashMap<>();
    payload.put("body", body); payload.put("templateName", templateName); payload.put("referenceType", refType); payload.put("referenceId", refId);
    MessageOutbox m = MessageOutbox.builder().company(company).channel("WHATSAPP").recipient(recipient).templateName(templateName)
        .payloadJson(write(payload)).status("PENDING").attempts(0).nextAttemptAt(Instant.now()).referenceType(refType).referenceId(refId).build();
    return repo.save(m);
  }
  @Scheduled(fixedDelayString = "${app.messaging.outbox-delay-ms:15000}")
  @Transactional
  public void processDue(){
    List<MessageOutbox> due = repo.findByStatusAndNextAttemptAtBeforeOrderByCreatedAtAsc("PENDING", Instant.now());
    for(MessageOutbox m : due.stream().limit(20).toList()){
      try {
        Map<String,Object> p = read(m.getPayloadJson());
        String body = p.get("body")==null?null:String.valueOf(p.get("body"));
        String tpl = p.get("templateName")==null?m.getTemplateName():String.valueOf(p.get("templateName"));
        whatsapp.sendOutbox(m.getCompany(), m.getRecipient(), body, tpl, m.getReferenceType(), m.getReferenceId());
        m.setStatus("SENT"); m.setAttempts(m.getAttempts()+1); m.setLastError(null);
      } catch(Exception ex){
        int attempts = m.getAttempts()+1; m.setAttempts(attempts); m.setLastError(ex.getClass().getSimpleName()+": "+ex.getMessage());
        if(attempts >= 5){ m.setStatus("DEAD"); }
        else { m.setStatus("PENDING"); m.setNextAttemptAt(Instant.now().plusSeconds(Math.min(300, 30L * attempts))); }
      }
      repo.save(m);
    }
  }
  @Transactional(readOnly=true)
  public List<OutboxResponse> list(Company company){ return repo.findByCompanyIdOrderByCreatedAtDesc(company.getId()).stream().limit(100).map(this::to).toList(); }
  private String write(Map<String,Object> m){ try { return mapper.writeValueAsString(m); } catch(Exception e){ return "{}"; } }
  private Map<String,Object> read(String s){ try { return mapper.readValue(s, new com.fasterxml.jackson.core.type.TypeReference<Map<String,Object>>(){}); } catch(Exception e){ return Map.of(); } }
  private OutboxResponse to(MessageOutbox m){ return new OutboxResponse(m.getId(), m.getChannel(), m.getRecipient(), m.getStatus(), m.getAttempts(), m.getNextAttemptAt(), m.getLastError(), m.getReferenceType(), m.getReferenceId(), m.getCreatedAt()); }
}
