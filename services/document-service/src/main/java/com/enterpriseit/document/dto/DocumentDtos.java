package com.enterpriseit.document.dto;

import jakarta.validation.constraints.*;
import java.time.OffsetDateTime;
import java.util.UUID;

public final class DocumentDtos {
    private DocumentDtos() {}

    public record Create(@NotNull UUID companyId, @NotBlank @Size(max = 180) String filename, @NotBlank @Size(max = 1398104) String contentBase64) {}
    public record View(UUID id, String filename, OffsetDateTime createdAt) {}
    public record Download(String filename, byte[] content) {}
}
