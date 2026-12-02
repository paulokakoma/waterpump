package com.waterpump.api.dto.device;

import com.waterpump.api.domain.enums.Enums.DeviceType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.Instant;
import java.util.UUID;

public class DeviceDtos {
  public record DeviceRequest(@NotBlank String code, @NotBlank String name, @NotNull DeviceType deviceType, String fingerprint, Boolean active) {}
  public record DeviceResponse(UUID id, String code, String name, DeviceType deviceType, String fingerprint, boolean active, Instant lastSeenAt) {}
}
