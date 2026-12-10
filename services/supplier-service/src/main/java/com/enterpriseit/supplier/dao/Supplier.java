package com.enterpriseit.supplier.dao;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(name = "suppliers")
public class Supplier {
    @Id
    private UUID id;
    private UUID companyId;
    private String name;
    private String contactEmail;
    private OffsetDateTime createdAt;

    protected Supplier() {}

    public Supplier(UUID id, UUID companyId, String name, String contactEmail, OffsetDateTime createdAt) {
        this.id = id;
        this.companyId = companyId;
        this.name = name;
        this.contactEmail = contactEmail;
        this.createdAt = createdAt;
    }

    public UUID getId() { return id; }
    public UUID getCompanyId() { return companyId; }
    public String getName() { return name; }
    public String getContactEmail() { return contactEmail; }
    public OffsetDateTime getCreatedAt() { return createdAt; }
}
