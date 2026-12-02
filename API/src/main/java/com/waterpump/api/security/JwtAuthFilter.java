package com.waterpump.api.security;
import jakarta.servlet.*; import jakarta.servlet.http.*; import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder; import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component; import org.springframework.web.filter.OncePerRequestFilter; import java.io.IOException;
@Component
public class JwtAuthFilter extends OncePerRequestFilter {
  private final JwtService jwt; private final AppUserDetailsService uds;
  public JwtAuthFilter(JwtService jwt, AppUserDetailsService uds){this.jwt=jwt; this.uds=uds;}
  @Override protected void doFilterInternal(HttpServletRequest req, HttpServletResponse res, FilterChain chain) throws ServletException, IOException {
    String h=req.getHeader("Authorization");
    if(h!=null && h.startsWith("Bearer ")){
      String token=h.substring(7);
      if(jwt.isValid(token) && SecurityContextHolder.getContext().getAuthentication()==null){
        String username=jwt.extractUsername(token);
        var details=uds.loadUserByUsername(username);
        var auth=new UsernamePasswordAuthenticationToken(details,null,details.getAuthorities());
        auth.setDetails(new WebAuthenticationDetailsSource().buildDetails(req));
        SecurityContextHolder.getContext().setAuthentication(auth);
      }
    }
    chain.doFilter(req,res);
  }
}
