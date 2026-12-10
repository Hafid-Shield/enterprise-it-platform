package com.enterpriseit.purchasing.dao;

import jakarta.persistence.*;
import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(name = "purchase_requests")
public class PurchaseRequest {
    @Id
    private UUID id;
    private UUID companyId;
    private UUID employeeId;
    private String itemName;
    private int quantity;
    private String reason;
    private String status;
    private OffsetDateTime requestedAt;
    private UUID decidedBy;
    private OffsetDateTime decidedAt;

    protected PurchaseRequest() {}

    public PurchaseRequest(UUID id, UUID companyId, UUID employeeId, String itemName, int quantity, String reason, String status, OffsetDateTime requestedAt) {
        this.id = id;
        this.companyId = companyId;
        this.employeeId = employeeId;
        this.itemName = itemName;
        this.quantity = quantity;
        this.reason = reason;
        this.status = status;
        this.requestedAt = requestedAt;
    }

    public void recordDecision(String result, UUID reviewerId, OffsetDateTime time) {
        status = result;
        decidedBy = reviewerId;
        decidedAt = time;
    }

    public UUID getId() { return id; }
    public UUID getCompanyId() { return companyId; }
    public UUID getEmployeeId() { return employeeId; }
    public int getQuantity() { return quantity; }
    public String getItemName() { return itemName; }
    public String getReason() { return reason; }
    public String getStatus() { return status; }
    public OffsetDateTime getRequestedAt() { return requestedAt; }
    public UUID getDecidedBy() { return decidedBy; }
    public OffsetDateTime getDecidedAt() { return decidedAt; }
}
