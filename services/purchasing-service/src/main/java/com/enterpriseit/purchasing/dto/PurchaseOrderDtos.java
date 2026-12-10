package com.enterpriseit.purchasing.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.OffsetDateTime;
import java.util.UUID;

public final class PurchaseOrderDtos {
    private PurchaseOrderDtos() {}

    public record CreateOrder(@NotNull UUID companyId, @NotNull UUID requestId,
                              @NotBlank @Size(max = 150) String supplierName) {}
    public record OrderView(UUID id, UUID requestId, String supplierName, String itemName,
                            int quantity, OffsetDateTime createdAt) {}
}
