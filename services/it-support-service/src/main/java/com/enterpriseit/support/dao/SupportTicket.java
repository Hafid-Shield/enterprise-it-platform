package com.enterpriseit.support.dao;

import jakarta.persistence.*;
import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(name = "support_tickets")
public class SupportTicket {
    @Id
    private UUID id;
    private UUID companyId;
    private UUID reporterId;
    private String title;
    private String description;
    private String status;
    private OffsetDateTime createdAt;
    private UUID technicianId;
    private OffsetDateTime assignedAt;
    private String repairNote;
    private OffsetDateTime resolvedAt;

    protected SupportTicket() {}

    public SupportTicket(UUID id, UUID companyId, UUID reporterId, String title, String description, String status, OffsetDateTime createdAt) {
        this.id = id;
        this.companyId = companyId;
        this.reporterId = reporterId;
        this.title = title;
        this.description = description;
        this.status = status;
        this.createdAt = createdAt;
    }

    public void assign(UUID technician, OffsetDateTime time) {
        status = "ASSIGNED";
        technicianId = technician;
        assignedAt = time;
    }

    public void resolve(String note, OffsetDateTime time) {
        status = "RESOLVED";
        repairNote = note;
        resolvedAt = time;
    }

    public UUID getId() { return id; }
    public UUID getCompanyId() { return companyId; }
    public UUID getReporterId() { return reporterId; }
    public String getTitle() { return title; }
    public String getDescription() { return description; }
    public String getStatus() { return status; }
    public OffsetDateTime getCreatedAt() { return createdAt; }
    public UUID getTechnicianId() { return technicianId; }
    public OffsetDateTime getAssignedAt() { return assignedAt; }
    public String getRepairNote() { return repairNote; }
    public OffsetDateTime getResolvedAt() { return resolvedAt; }
}
