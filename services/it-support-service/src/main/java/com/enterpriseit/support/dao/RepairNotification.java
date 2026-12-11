package com.enterpriseit.support.dao;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(name = "support_repair_notifications")
public class RepairNotification {
    @Id
    private UUID id;
    private UUID companyId;
    private UUID employeeId;
    private String message;
    private OffsetDateTime nextAttemptAt;

    protected RepairNotification() {}

    public RepairNotification(UUID id, UUID companyId, UUID employeeId, String message, OffsetDateTime nextAttemptAt) {
        this.id = id;
        this.companyId = companyId;
        this.employeeId = employeeId;
        this.message = message;
        this.nextAttemptAt = nextAttemptAt;
    }

    public UUID getId() { return id; }
    public UUID getCompanyId() { return companyId; }
    public UUID getEmployeeId() { return employeeId; }
    public String getMessage() { return message; }

}
