package com.enterpriseit.supplier.dto;

import jakarta.validation.constraints.*;
import java.time.OffsetDateTime;
import java.util.UUID;

public final class DeliveryDtos {
    private DeliveryDtos() {}

    public record Create(@NotNull UUID companyId, @NotNull UUID supplierId, @NotNull UUID orderId, @NotNull DeliveryStatus status, @NotNull OffsetDateTime expectedAt) {}
    public record View(UUID id, UUID supplierId, UUID orderId, String status, OffsetDateTime expectedAt, OffsetDateTime createdAt) {}
    public enum DeliveryStatus { CONFIRMED, SHIPPED, DELIVERED }
}
