package com.enterpriseit.equipment.dto;

import jakarta.validation.constraints.*;
import java.time.OffsetDateTime;
import java.util.UUID;

public final class EquipmentDtos {
    private EquipmentDtos() {}

    public record NewItem(@NotNull UUID companyId, @NotBlank @Size(max = 80) String assetTag,
                          @NotBlank @Size(max = 150) String name) {}
    public record Assignment(@NotNull UUID employeeId) {}
    public record Item(UUID id, String assetTag, String name, UUID employeeId) {}
    public record Event(UUID employeeId, String action, OffsetDateTime occurredAt) {}
}
