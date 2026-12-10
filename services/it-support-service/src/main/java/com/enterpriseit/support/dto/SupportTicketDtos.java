package com.enterpriseit.support.dto;

import jakarta.validation.constraints.*;
import java.time.OffsetDateTime;
import java.util.UUID;

public final class SupportTicketDtos {
    private SupportTicketDtos() {}

    public record Report(@NotNull UUID companyId, @NotNull UUID reporterId,
                         @NotBlank @Size(max = 150) String title,
                         @NotBlank @Size(max = 2000) String description) {}
    public record Created(UUID id) {}
    public record Assignment(@NotNull UUID technicianId) {}
    public record Repair(@NotNull UUID technicianId, @NotBlank @Size(max = 2000) String note) {}
    public record View(UUID id, UUID reporterId, String title, String description, String status, OffsetDateTime createdAt, UUID technicianId, OffsetDateTime assignedAt, String repairNote, OffsetDateTime resolvedAt, String reporterName, String departmentName) {}
}
