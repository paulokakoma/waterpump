package com.waterpump.api.security;
import io.jsonwebtoken.*; import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value; import org.springframework.stereotype.Service;
import java.nio.charset.StandardCharsets; import java.security.Key; import java.util.Date; import java.util.Map;
@Service
public class JwtService {
  private final Key key; private final long expirationMs;
  public JwtService(@Value("${app.jwt.secret}") String secret, @Value("${app.jwt.expiration-ms}") long expirationMs){
    this.key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8)); this.expirationMs=expirationMs;
  }
  public String generate(String username, Map<String,Object> claims){
    Date now=new Date(); Date exp=new Date(now.getTime()+expirationMs);
    return Jwts.builder().subject(username).claims(claims).issuedAt(now).expiration(exp).signWith(key).compact();
  }
  public String extractUsername(String token){ return parse(token).getPayload().getSubject(); }
  public boolean isValid(String token){ try{ parse(token); return true; } catch(Exception e){ return false; } }
  private Jws<Claims> parse(String token){ return Jwts.parser().verifyWith((javax.crypto.SecretKey)key).build().parseSignedClaims(token); }
}
