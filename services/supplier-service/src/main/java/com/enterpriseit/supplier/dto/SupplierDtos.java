package com.enterpriseit.supplier.dto;

import jakarta.validation.constraints.*;
import java.time.OffsetDateTime;
import java.util.UUID;

public final class SupplierDtos {
    private SupplierDtos() {}

    public record Create(@NotNull UUID companyId, @NotBlank @Size(max = 150) String name, @NotBlank @Email @Size(max = 254) String contactEmail) {}
    public record View(UUID id, String name, String contactEmail, OffsetDateTime createdAt) {}

    public record OrderView(UUID id, String itemName, int quantity) {}
}
