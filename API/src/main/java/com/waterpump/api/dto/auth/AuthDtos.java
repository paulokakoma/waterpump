package com.waterpump.api.dto.auth;
import jakarta.validation.constraints.*;
public class AuthDtos {
  public record LoginRequest(@NotBlank String username, @NotBlank String password) {}
  public record AuthResponse(String token, String tokenType, String username, String fullName) {}
}
