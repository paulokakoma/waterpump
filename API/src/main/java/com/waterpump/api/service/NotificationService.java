package com.waterpump.api.service;
import com.waterpump.api.domain.entity.*; import com.waterpump.api.dto.notification.NotificationDtos.*; import com.waterpump.api.repository.NotificationRepository;
import com.fasterxml.jackson.databind.ObjectMapper; import org.springframework.stereotype.Service; import org.springframework.transaction.annotation.Transactional;
import java.time.Instant; import java.util.*; import java.util.UUID;
@Service
public class NotificationService {
  private final NotificationRepository repo; private final CurrentUserService current; private final RealtimeService realtime; private final ObjectMapper mapper;
  public NotificationService(NotificationRepository repo, CurrentUserService current, RealtimeService realtime, org.springframework.beans.factory.ObjectProvider<ObjectMapper> mp){
    this.repo=repo; this.current=current; this.realtime=realtime; ObjectMapper m=mp.getIfAvailable(); this.mapper=m==null?new ObjectMapper().findAndRegisterModules():m;
  }
  @Transactional
  public NotificationResponse create(Company company, AppUser user, Customer customer, String type, String channel, String title, String body, String refType, String refId, Map<String,Object> meta){
    Notification n = Notification.builder().company(company).user(user).customer(customer).type(type).channel(channel).title(title).body(body)
        .status("IN_APP".equals(channel)?"UNREAD":"SENT").referenceType(refType).referenceId(refId).metadataJson(write(meta)).build();
    n = repo.save(n); NotificationResponse r = to(n); realtime.publish("notifications", "NOTIFICATION", r); return r;
  }
  @Transactional(readOnly=true)
  public List<NotificationResponse> listMine(){
    AppUser u = current.safeUser();
    Company c = current.requireCompany();
    List<Notification> byCompany = repo.findByCompanyIdOrderByCreatedAtDesc(c.getId());
    if(u==null) return byCompany.stream().map(this::to).toList();
    // include user-targeted and company-wide (user null) notifications
    return byCompany.stream().filter(n -> n.getUser()==null || n.getUser().getId().equals(u.getId())).map(this::to).toList();
  }
  @Transactional
  public NotificationResponse markRead(UUID id){
    Notification n = repo.findById(id).orElseThrow(); n.setStatus("READ"); n.setReadAt(Instant.now()); return to(repo.save(n));
  }
  private String write(Map<String,Object> m){ try { return m==null?null:mapper.writeValueAsString(m); } catch(Exception e){ return null; } }
  private NotificationResponse to(Notification n){ return new NotificationResponse(n.getId(), n.getType(), n.getChannel(), n.getTitle(), n.getBody(), n.getStatus(), n.getReferenceType(), n.getReferenceId(), n.getCreatedAt(), n.getReadAt()); }
}
