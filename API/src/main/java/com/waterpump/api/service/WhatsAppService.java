package com.waterpump.api.service;
import com.waterpump.api.common.exception.ApiException; import com.waterpump.api.domain.entity.*; import com.waterpump.api.dto.whatsapp.WhatsAppDtos.*; import com.waterpump.api.repository.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import javax.crypto.Mac; import javax.crypto.spec.SecretKeySpec; import java.nio.charset.StandardCharsets;
import java.time.Instant; import java.util.*; import java.util.UUID;
@Service
public class WhatsAppService {
  private final WhatsAppMessageRepository repo; private final CurrentUserService current; private final AuditService audit; private final CustomerRepository customerRepo; private final CompanyRepository companyRepo; private final RealtimeService realtime;
  private final RestClient http;
  @Value("${app.whatsapp.token:}") private String token;
  @Value("${app.whatsapp.phone-number-id:}") private String phoneNumberId;
  @Value("${app.whatsapp.api-version:v20.0}") private String apiVersion;
  @Value("${app.whatsapp.verify-token:}") private String verifyToken;
  @Value("${app.whatsapp.app-secret:}") private String appSecret;
  @Value("${app.whatsapp.enabled:true}") private boolean enabled;

  public WhatsAppService(WhatsAppMessageRepository repo, CustomerRepository customerRepo, CompanyRepository companyRepo, CurrentUserService current, AuditService audit, RealtimeService realtime, org.springframework.beans.factory.ObjectProvider<RestClient.Builder> builderProvider){
    this.repo=repo; this.customerRepo=customerRepo; this.companyRepo=companyRepo; this.current=current; this.audit=audit; this.realtime=realtime;
    RestClient.Builder b = builderProvider.getIfAvailable();
    this.http = (b==null?RestClient.builder():b).build();
  }

  private Company company(){ return current.requireCompany(); }

  public WhatsAppMessageResponse create(WhatsAppMessageRequest r){
    Company co = company();
    Customer c=r.customerId()==null?null:customerRepo.findById(r.customerId()).orElse(null);
    String status = r.status()==null?"RECORDED":r.status();
    String externalId = r.externalId();
    String error = null; String raw = null;
    if(r.direction()==com.waterpump.api.domain.enums.Enums.WhatsAppDirection.OUTBOUND){
      if(!enabled) status="DISABLED";
      else {
        try { var sent = sendMeta(co, c, r.phone(), r.body(), r.templateName()); status=sent.status(); externalId=sent.externalId(); raw=sent.raw(); error=sent.error(); }
        catch(Exception ex){ status="FAILED"; error=ex.getClass().getSimpleName()+": "+ex.getMessage(); }
      }
    }
    WhatsAppMessage m=WhatsAppMessage.builder().company(co).customer(c).phone(r.phone()).direction(r.direction()).body(r.body()).sentAt(r.sentAt()==null?Instant.now():r.sentAt()).status(status).externalId(externalId).providerMessageId(externalId).rawPayload(raw).errorMessage(error).templateName(r.templateName()).build();
    m=repo.save(m); audit.log(co,"WHATSAPP_MESSAGE","WhatsAppMessage",m.getId(),null,to(m),null); realtime.publish("whatsapp","WHATSAPP_MESSAGE",to(m)); return to(m);
  }

  record SendResult(String status, String externalId, String raw, String error) {}
  public SendResult sendOutbox(Company company, String phone, String body, String templateName, String refType, String refId){
    Customer c = null; try { if(refType!=null && refType.equalsIgnoreCase("CUSTOMER") && refId!=null) c = customerRepo.findById(UUID.fromString(refId)).orElse(null); } catch(Exception ignored){}
    if(!enabled) { saveOutbound(company,c,phone,body,templateName,"DISABLED",null,null,"WhatsApp disabled"); return new SendResult("DISABLED",null,null,"disabled"); }
    SendResult r = sendMeta(company, c, phone, body, templateName);
    saveOutbound(company,c,phone,body,templateName,r.status(),r.externalId(),r.raw(),r.error());
    if(!"SENT".equalsIgnoreCase(r.status()) && r.error()!=null) throw new RuntimeException(r.error());
    return r;
  }
  private void saveOutbound(Company company, Customer c, String phone, String body, String templateName, String status, String externalId, String raw, String error){
    WhatsAppMessage m=WhatsAppMessage.builder().company(company).customer(c).phone(phone).direction(com.waterpump.api.domain.enums.Enums.WhatsAppDirection.OUTBOUND).body(body==null?"":body).sentAt(Instant.now()).status(status).externalId(externalId).providerMessageId(externalId).rawPayload(raw).errorMessage(error).templateName(templateName).build();
    m=repo.save(m); audit.log(company,"WHATSAPP_OUTBOX_SEND","WhatsAppMessage",m.getId(),null,to(m),null); realtime.publish("whatsapp","WHATSAPP_MESSAGE",to(m));
  }
  private SendResult sendMeta(Company company, Customer c, String phone, String body, String templateName){
    if(token==null || token.isBlank() || phoneNumberId==null || phoneNumberId.isBlank()) return new SendResult("RECORDED", null, null, "Missing WhatsApp credentials");
    Exception last=null;
    for(int attempt=1; attempt<=2; attempt++){
      try {
        Map<String,Object> req;
        if(templateName!=null && !templateName.isBlank()){
          req = Map.of("messaging_product","whatsapp","to",phone,"type","template","template",Map.of("name",templateName,"language",Map.of("code","pt_BR")));
        } else {
          req = Map.of("messaging_product","whatsapp","to",phone,"type","text","text",Map.of("body",body==null?"":body));
        }
        Map resp = http.post().uri("https://graph.facebook.com/"+apiVersion+"/"+phoneNumberId+"/messages")
            .contentType(MediaType.APPLICATION_JSON).header("Authorization","Bearer "+token).body(req).retrieve().body(Map.class);
        String raw = String.valueOf(resp); String externalId=null;
        if(resp!=null && resp.get("messages") instanceof List<?> msgs && !msgs.isEmpty() && msgs.get(0) instanceof Map<?,?> m0){ externalId = String.valueOf(m0.get("id")); }
        return new SendResult("SENT", externalId, raw, null);
      } catch(Exception ex){ last=ex; }
    }
    return new SendResult("FAILED", null, null, last==null?"send failed":last.getClass().getSimpleName()+": "+last.getMessage());
  }

  public List<WhatsAppMessageResponse> list(){ return repo.findByCompanyIdOrderBySentAtDesc(company().getId()).stream().map(this::to).toList(); }

  @org.springframework.beans.factory.annotation.Autowired(required=false)
  private NotificationService notificationService;

  public Map<String,Object> webhook(Map<String,Object> payload){
    handleStatusCallbacks(payload);
    String phone = extractPhone(payload);
    String body = extractBody(payload);
    String external = extractExternalId(payload);
    Company co = resolveWebhookCompany();
    if(external!=null && repo.findByCompanyIdOrderBySentAtDesc(co.getId()).stream().anyMatch(x -> external.equals(x.getExternalId()) && "WEBHOOK_RECEIVED".equals(x.getStatus()))){
      return Map.of("received", true, "duplicate", true);
    }
    WhatsAppMessage m=WhatsAppMessage.builder().company(co).phone(phone==null?"webhook":phone).direction(com.waterpump.api.domain.enums.Enums.WhatsAppDirection.INBOUND).body(body==null?String.valueOf(payload):body).sentAt(Instant.now()).status("WEBHOOK_RECEIVED").externalId(external).providerMessageId(external).rawPayload(String.valueOf(payload)).build();
    m=repo.save(m); audit.log(co,"WHATSAPP_WEBHOOK","WhatsAppMessage",m.getId(),null,payload,null); realtime.publish("whatsapp","WHATSAPP_WEBHOOK",to(m));
    try { if(notificationService!=null) notificationService.create(co, null, null, "WHATSAPP_INBOUND", "IN_APP", "Nova mensagem WhatsApp", "De "+m.getPhone()+": "+m.getBody(), "WhatsAppMessage", m.getId().toString(), Map.of("phone", m.getPhone())); } catch(Exception ignored){}
    return Map.of("received", true, "id", m.getId().toString());
  }

  private Company resolveWebhookCompany(){
    try { return company(); } catch(Exception ignored) {}
    return companyRepo.findAll().stream().findFirst().orElseThrow(() -> ApiException.badRequest("No company configured for webhook"));
  }

  private void handleStatusCallbacks(Map<String,Object> payload){
    try {
      var entry=((List<Map>)((Map)((List)payload.get("entry")).get(0)).get("changes")).get(0);
      var value=(Map)entry.get("value");
      var statuses=(List<Map>)value.get("statuses");
      if(statuses==null) return;
      for(Map st: statuses){
        String id = String.valueOf(st.get("id"));
        String normalizedStatus = st.get("status")==null?null:String.valueOf(st.get("status")).toUpperCase();
        repo.findAll().stream().filter(m -> id.equals(m.getExternalId()) || id.equals(m.getProviderMessageId())).findFirst().ifPresent(m -> {
          if(normalizedStatus!=null && normalizedStatus.equalsIgnoreCase(String.valueOf(m.getStatus())) && m.getLastCallbackAt()!=null) return; // callback already applied
          m.setStatus(normalizedStatus==null?m.getStatus():normalizedStatus);
          m.setCallbackPayload(String.valueOf(payload));
          m.setLastCallbackAt(Instant.now());
          repo.save(m);
          audit.log(m.getCompany(),"WHATSAPP_CALLBACK","WhatsAppMessage",m.getId(),null,Map.of("status",m.getStatus()),null);
        });
      }
    } catch(Exception ignored){}
  }


  public boolean verifySignature(String signatureHeader, String rawBody){
    if(appSecret==null || appSecret.isBlank()) return true;
    if(signatureHeader==null || !signatureHeader.startsWith("sha256=")) return false;
    try {
      javax.crypto.Mac mac = javax.crypto.Mac.getInstance("HmacSHA256");
      mac.init(new javax.crypto.spec.SecretKeySpec(appSecret.getBytes(java.nio.charset.StandardCharsets.UTF_8), "HmacSHA256"));
      byte[] digest = mac.doFinal((rawBody==null?"":rawBody).getBytes(java.nio.charset.StandardCharsets.UTF_8));
      StringBuilder sb = new StringBuilder();
      for(byte b: digest) sb.append(String.format("%02x", b));
      return ("sha256="+sb.toString()).equalsIgnoreCase(signatureHeader);
    } catch(Exception e){ return false; }
  }
  public String verify(String mode, String tokenParam, String challenge){
    if(verifyToken!=null && !verifyToken.isBlank()){
      if("subscribe".equals(mode) && verifyToken.equals(tokenParam)) return challenge==null?"ok":challenge;
      throw ApiException.forbidden("Invalid webhook verification token");
    }
    return challenge==null?"ok":challenge;
  }

  private String extractPhone(Map<String,Object> p){ try { var entry=((List<Map>)((Map)((List)p.get("entry")).get(0)).get("changes")).get(0); var value=(Map)entry.get("value"); var msgs=(List<Map>)value.get("messages"); if(msgs!=null && !msgs.isEmpty()) return String.valueOf(msgs.get(0).get("from")); } catch(Exception ignored){} return null; }
  private String extractBody(Map<String,Object> p){ try { var entry=((List<Map>)((Map)((List)p.get("entry")).get(0)).get("changes")).get(0); var value=(Map)entry.get("value"); var msgs=(List<Map>)value.get("messages"); if(msgs!=null && !msgs.isEmpty()){ Map m=msgs.get(0); if(m.get("text") instanceof Map t) return String.valueOf(t.get("body")); return String.valueOf(m.get("type")); } } catch(Exception ignored){} return null; }
  private String extractExternalId(Map<String,Object> p){ try { var entry=((List<Map>)((Map)((List)p.get("entry")).get(0)).get("changes")).get(0); var value=(Map)entry.get("value"); var msgs=(List<Map>)value.get("messages"); if(msgs!=null && !msgs.isEmpty()) return String.valueOf(msgs.get(0).get("id")); } catch(Exception ignored){} return null; }

  private WhatsAppMessageResponse to(WhatsAppMessage m){ return new WhatsAppMessageResponse(m.getId(), m.getCustomer()==null?null:m.getCustomer().getId(), m.getPhone(), m.getDirection(), m.getBody(), m.getSentAt(), m.getStatus(), m.getExternalId(), m.getTemplateName(), m.getErrorMessage()); }
}
