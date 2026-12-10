package com.enterpriseit.purchasing.dto;

import jakarta.validation.constraints.*;
import java.time.OffsetDateTime;
import java.util.UUID;

public final class PurchaseRequestDtos {
    private PurchaseRequestDtos() {}

    public record NewRequest(@NotNull UUID companyId, @NotNull UUID employeeId,
                             @NotBlank @Size(max = 150) String itemName, @Min(1) int quantity,
                             @NotBlank @Size(max = 500) String reason) {}
    public enum Outcome { APPROVED, REJECTED }
    public record Decision(@NotNull UUID reviewerId, @NotNull Outcome outcome) {}

    public record View(UUID id, UUID employeeId, String itemName, int quantity, String reason, String status, OffsetDateTime requestedAt, UUID decidedBy, OffsetDateTime decidedAt) {}
}
