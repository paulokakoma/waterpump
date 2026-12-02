package com.waterpump.api.controller;
import com.waterpump.api.dto.whatsapp.WhatsAppDtos.*; import com.waterpump.api.service.WhatsAppService; import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*; import java.util.*;
@RestController @RequestMapping("/api/whatsapp")
public class WhatsAppController {
  private final WhatsAppService svc; public WhatsAppController(WhatsAppService svc){this.svc=svc;}
  @PreAuthorize("hasAnyAuthority('*','whatsapp.write','whatsapp.read')")
  @PostMapping("/messages") public WhatsAppMessageResponse create(@Valid @RequestBody WhatsAppMessageRequest r){ return svc.create(r); }
  @PreAuthorize("hasAnyAuthority('*','whatsapp.read','whatsapp.write')")
  @GetMapping("/messages") public List<WhatsAppMessageResponse> list(){ return svc.list(); }
  @PostMapping("/webhook") public Map<String,Object> webhook(@RequestHeader(name="X-Hub-Signature-256", required=false) String sig, @RequestBody String rawBody) throws Exception {
    if(!svc.verifySignature(sig, rawBody)) throw new com.waterpump.api.common.exception.ApiException(org.springframework.http.HttpStatus.UNAUTHORIZED, "Invalid webhook signature");
    Map<String,Object> payload = new com.fasterxml.jackson.databind.ObjectMapper().readValue(rawBody, new com.fasterxml.jackson.core.type.TypeReference<Map<String,Object>>(){});
    return svc.webhook(payload);
  }
  @GetMapping("/webhook") public String verify(@RequestParam(name="hub.mode", required=false) String mode, @RequestParam(name="hub.verify_token", required=false) String token, @RequestParam(name="hub.challenge", required=false) String challenge){ return svc.verify(mode, token, challenge); }
}
