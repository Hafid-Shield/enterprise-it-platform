package com.enterpriseit.software.dao;

import jakarta.persistence.*;
import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(name = "software_requests")
public class SoftwareRequest {
    @Id
    private UUID id;
    private UUID companyId;
    private UUID employeeId;
    private String softwareName;
    private String reason;
    private String status;
    private OffsetDateTime requestedAt;
    private UUID decidedBy;
    private OffsetDateTime decidedAt;
    private String accessStatus;
    private UUID accessChangedBy;
    private OffsetDateTime accessChangedAt;

    protected SoftwareRequest() {}

    public SoftwareRequest(UUID id, UUID companyId, UUID employeeId, String softwareName, String reason, String status, OffsetDateTime requestedAt) {
        this.id = id;
        this.companyId = companyId;
        this.employeeId = employeeId;
        this.softwareName = softwareName;
        this.reason = reason;
        this.status = status;
        this.requestedAt = requestedAt;
    }

    public void recordDecision(String result, UUID reviewerId, OffsetDateTime time) {
        status = result;
        decidedBy = reviewerId;
        decidedAt = time;
    }

    public void recordAccess(String result, UUID actorId, OffsetDateTime time) {
        accessStatus = result;
        accessChangedBy = actorId;
        accessChangedAt = time;
    }

    public String getAccessStatus() { return accessStatus; }
    public UUID getAccessChangedBy() { return accessChangedBy; }
    public OffsetDateTime getAccessChangedAt() { return accessChangedAt; }
    public UUID getId() { return id; }
    public UUID getCompanyId() { return companyId; }
    public UUID getEmployeeId() { return employeeId; }
    public String getSoftwareName() { return softwareName; }
    public String getReason() { return reason; }
    public String getStatus() { return status; }
    public OffsetDateTime getRequestedAt() { return requestedAt; }
    public UUID getDecidedBy() { return decidedBy; }
    public OffsetDateTime getDecidedAt() { return decidedAt; }
}
