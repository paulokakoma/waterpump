package com.waterpump.api.service;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;
import java.time.Instant; import java.util.Map;
@Service
public class RealtimeService {
  private final SimpMessagingTemplate ws;
  public RealtimeService(SimpMessagingTemplate ws){this.ws=ws;}
  public void publish(String topic, String type, Object payload){
    try { ws.convertAndSend("/topic/"+topic, (Object) Map.of("type", type, "at", Instant.now().toString(), "payload", payload)); }
    catch(Exception ignored) { /* realtime best-effort */ }
  }
}
