package com.enterpriseit.audit.dao;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(name = "audit_events")
public class AuditEvent {
    @Id
    private UUID id;
    private UUID companyId;
    private UUID actorId;
    private String action;
    private String resourceType;
    private UUID resourceId;
    private OffsetDateTime createdAt;

    protected AuditEvent() {}

    public AuditEvent(UUID id, UUID companyId, UUID actorId, String action, String resourceType, UUID resourceId, OffsetDateTime createdAt) {
        this.id = id;
        this.companyId = companyId;
        this.actorId = actorId;
        this.action = action;
        this.resourceType = resourceType;
        this.resourceId = resourceId;
        this.createdAt = createdAt;
    }

    public UUID getId() { return id; }
    public UUID getCompanyId() { return companyId; }
    public UUID getActorId() { return actorId; }
    public String getAction() { return action; }
    public String getResourceType() { return resourceType; }
    public UUID getResourceId() { return resourceId; }
    public OffsetDateTime getCreatedAt() { return createdAt; }
}
