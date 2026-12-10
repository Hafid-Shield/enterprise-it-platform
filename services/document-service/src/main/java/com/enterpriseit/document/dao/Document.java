package com.enterpriseit.document.dao;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(name = "documents")
public class Document {
    @Id
    private UUID id;
    private UUID companyId;
    private String filename;
    private byte[] content;
    private OffsetDateTime createdAt;

    protected Document() {}

    public Document(UUID id, UUID companyId, String filename, byte[] content, OffsetDateTime createdAt) {
        this.id = id;
        this.companyId = companyId;
        this.filename = filename;
        this.content = content;
        this.createdAt = createdAt;
    }

    public UUID getId() { return id; }
    public UUID getCompanyId() { return companyId; }
    public String getFilename() { return filename; }
    public byte[] getContent() { return content; }
    public OffsetDateTime getCreatedAt() { return createdAt; }
}
