package com.waterpump.api.service;

import com.waterpump.api.common.exception.ApiException;
import com.waterpump.api.dto.auth.AuthDtos.*;
import com.waterpump.api.repository.AppUserRepository;
import com.waterpump.api.security.JwtService;
import org.springframework.security.authentication.*;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class AuthService {
  private final AuthenticationManager am; private final JwtService jwt; private final AppUserRepository users; private final AuditService audit;
  public AuthService(AuthenticationManager am, JwtService jwt, AppUserRepository users, AuditService audit){this.am=am; this.jwt=jwt; this.users=users; this.audit=audit;}
  public AuthResponse login(LoginRequest req){
    Authentication auth = am.authenticate(new UsernamePasswordAuthenticationToken(req.username(), req.password()));
    var u = users.findByUsername(req.username()).orElseThrow(() -> ApiException.notFound("User not found"));
    u.setLastLoginAt(Instant.now()); users.save(u);
    var perms = u.getRoles().stream().flatMap(r -> r.getPermissions().stream()).map(p->p.getCode()).collect(Collectors.toSet());
    String token = jwt.generate(u.getUsername(), Map.of("uid", u.getId().toString(), "perms", perms));
    audit.log(u.getCompany(), "AUTH_LOGIN", "AppUser", u.getId(), null, Map.of("username", u.getUsername()), Map.of("success", true));
    return new AuthResponse(token, "Bearer", u.getUsername(), u.getFullName());
  }
}
