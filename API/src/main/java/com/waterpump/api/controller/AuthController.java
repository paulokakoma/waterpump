package com.waterpump.api.controller;
import com.waterpump.api.dto.auth.AuthDtos.*; import com.waterpump.api.service.AuthService; import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;
@RestController @RequestMapping("/api/auth")
public class AuthController {
  private final AuthService svc; public AuthController(AuthService svc){this.svc=svc;}
  @PostMapping("/login") public AuthResponse login(@Valid @RequestBody LoginRequest req){ return svc.login(req); }
}
