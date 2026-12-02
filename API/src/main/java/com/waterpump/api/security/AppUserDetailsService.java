package com.waterpump.api.security;
import com.waterpump.api.repository.AppUserRepository;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.*; import org.springframework.stereotype.Service;
@Service
public class AppUserDetailsService implements UserDetailsService {
  private final AppUserRepository repo;
  public AppUserDetailsService(AppUserRepository repo){this.repo=repo;}
  @Override public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
    var u = repo.findByUsername(username).orElseThrow(() -> new UsernameNotFoundException("User not found"));
    var authorities = u.getRoles().stream().flatMap(r -> r.getPermissions().stream())
      .map(p -> new SimpleGrantedAuthority(p.getCode())).toList();
    return User.withUsername(u.getUsername()).password(u.getPasswordHash()).authorities(authorities)
      .disabled(!u.isActive()).build();
  }
}
