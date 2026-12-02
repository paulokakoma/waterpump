package com.waterpump.api.dto.customer;
import jakarta.validation.constraints.*; import java.util.UUID;
public class CustomerDtos {
  public record CustomerRequest(@NotBlank String name, String phone, String whatsapp, String email, String taxId, String notes, Boolean active) {}
  public record CustomerResponse(UUID id, String name, String phone, String whatsapp, String email, String taxId, String notes, boolean active) {}
  public record AddressRequest(UUID blockId, UUID buildingId, String apartment, String street, String reference, Double latitude, Double longitude, Boolean primaryAddress) {}
  public record AddressResponse(UUID id, UUID blockId, UUID buildingId, String apartment, String street, String reference, Double latitude, Double longitude, boolean primaryAddress) {}
  public record BlockRequest(@NotBlank String name, String description) {}
  public record BlockResponse(UUID id, String name, String description) {}
}
