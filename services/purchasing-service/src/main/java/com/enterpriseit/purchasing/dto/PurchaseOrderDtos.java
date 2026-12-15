package com.enterpriseit.purchasing.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Pattern;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

public final class PurchaseOrderDtos {
    private PurchaseOrderDtos() {}

    public record CreateOrder(@NotNull UUID companyId, @NotNull UUID requestId,
                              @NotBlank @Size(max = 150) String supplierName,
                              @NotNull @DecimalMin("0.01") @Digits(integer = 12, fraction = 2) BigDecimal agreedTotal,
                              @NotBlank @Pattern(regexp = "[A-Z]{3}") String currency) {}
    public record Pricing(@NotNull @DecimalMin("0.01") @Digits(integer = 12, fraction = 2) BigDecimal agreedTotal,
                          @NotBlank @Pattern(regexp = "[A-Z]{3}") String currency) {}
    public record OrderView(UUID id, UUID requestId, String supplierName, String itemName,
                            int quantity, BigDecimal agreedTotal, String currency, OffsetDateTime createdAt) {}
}
