package com.enterpriseit.notification.dao;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(name = "notifications")
public class Notification {
    @Id
    private UUID id;
    private UUID companyId;
    private UUID employeeId;
    private UUID eventId;
    private String message;
    private String status;
    private OffsetDateTime createdAt;
    private OffsetDateTime readAt;

    protected Notification() {}

    public Notification(UUID id, UUID companyId, UUID employeeId, UUID eventId, String message, String status, OffsetDateTime createdAt, OffsetDateTime readAt) {
        this.id = id;
        this.companyId = companyId;
        this.employeeId = employeeId;
        this.eventId = eventId;
        this.message = message;
        this.status = status;
        this.createdAt = createdAt;
        this.readAt = readAt;
    }

    public void transition(String nextStatus, OffsetDateTime time) {
        status = nextStatus;
        readAt = time;
    }

    public UUID getId() { return id; }
    public UUID getCompanyId() { return companyId; }
    public UUID getEmployeeId() { return employeeId; }
    public UUID getEventId() { return eventId; }
    public String getMessage() { return message; }
    public String getStatus() { return status; }
    public OffsetDateTime getCreatedAt() { return createdAt; }
    public OffsetDateTime getReadAt() { return readAt; }
}
