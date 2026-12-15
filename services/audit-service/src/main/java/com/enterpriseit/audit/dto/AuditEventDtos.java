package com.enterpriseit.audit.dto;

import jakarta.validation.constraints.*;
import java.time.OffsetDateTime;
import java.util.UUID;

public final class AuditEventDtos {
    private AuditEventDtos() {}

    public record Create(@NotNull UUID id, @NotNull OffsetDateTime createdAt, @NotNull UUID companyId, @NotNull UUID actorId, @NotBlank @Pattern(regexp = "[A-Z][A-Z0-9_]{0,79}") String action, @NotBlank @Pattern(regexp = "[a-z][a-z0-9_-]{0,79}") String resourceType, UUID resourceId) {}
    public record View(UUID id, UUID actorId, String action, String resourceType, UUID resourceId, OffsetDateTime createdAt) {}

}
