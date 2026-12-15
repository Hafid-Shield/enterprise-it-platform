package com.enterpriseit.software.dto;

import jakarta.validation.constraints.*;
import java.time.OffsetDateTime;
import java.util.UUID;

public final class SoftwareRequestDtos {
    private SoftwareRequestDtos() {}

    public record NewRequest(@NotNull UUID companyId, @NotNull UUID employeeId,
                             @NotBlank @Size(max = 150) String softwareName,
                             @NotBlank @Size(max = 500) String reason) {}
    public record Decision(@NotNull UUID reviewerId, @NotNull Outcome outcome) {}
    public enum Outcome { APPROVED, REJECTED }
    public record AccessChange(@NotNull UUID actorId, @NotNull AccessStatus status) {}
    public enum AccessStatus { GRANTED, REVOKED }

    public record View(UUID id, UUID employeeId, String softwareName, String reason, String status, OffsetDateTime requestedAt, UUID decidedBy, OffsetDateTime decidedAt,
                       String accessStatus, UUID accessChangedBy, OffsetDateTime accessChangedAt) {}
}
