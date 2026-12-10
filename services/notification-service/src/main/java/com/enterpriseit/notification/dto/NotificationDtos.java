package com.enterpriseit.notification.dto;

import jakarta.validation.constraints.*;
import java.time.OffsetDateTime;
import java.util.UUID;

public final class NotificationDtos {
    private NotificationDtos() {}

    public record Create(@NotNull UUID companyId, @NotNull UUID employeeId, @NotNull UUID eventId, @NotBlank @Size(max = 500) String message) {}
    public record View(UUID id, UUID employeeId, UUID eventId, String message, String status, OffsetDateTime createdAt, OffsetDateTime readAt) {}

}
