package com.enterpriseit.purchasing.dao;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(name = "purchase_decision_notifications")
public class DecisionNotification {
    @Id
    private UUID id;
    private UUID companyId;
    private UUID employeeId;
    private String message;
    private OffsetDateTime nextAttemptAt;

    protected DecisionNotification() {}

    public DecisionNotification(UUID id, UUID companyId, UUID employeeId, String message, OffsetDateTime nextAttemptAt) {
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

    public void retryAt(OffsetDateTime nextAttemptAt) {
        this.nextAttemptAt = nextAttemptAt;
    }
}
