package com.waterpump.api.controller;
import com.waterpump.api.service.SystemStatusService;
import org.springframework.web.bind.annotation.*; import java.util.Map;
@RestController @RequestMapping("/api/system")
public class SystemController {
  private final SystemStatusService svc;
  public SystemController(SystemStatusService svc){ this.svc=svc; }
  @GetMapping("/status") public Map<String,Object> status(){ return svc.status(); }
}
