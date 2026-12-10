package com.enterpriseit.finance.dto;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

public final class InvoiceDtos {
    private InvoiceDtos() {}

    public record Create(@NotNull UUID companyId, @NotNull UUID orderId, @NotBlank @Size(max = 100) String invoiceNumber, @NotNull @DecimalMin("0.01") @Digits(integer = 12, fraction = 2) BigDecimal amount, @NotBlank @Pattern(regexp = "[A-Z]{3}") String currency) {}
    public record View(UUID id, UUID orderId, String invoiceNumber, BigDecimal amount, String currency, String status, OffsetDateTime createdAt, OffsetDateTime paidAt) {}

}
