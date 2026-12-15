package com.enterpriseit.supplier.dao;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(name = "supplier_deliveries")
public class Delivery {
    @Id
    private UUID id;
    private UUID companyId;
    private UUID supplierId;
    private UUID orderId;
    private String status;
    private OffsetDateTime expectedAt;
    private OffsetDateTime createdAt;
    private Integer receivedQuantity;
    private String receiptReference;

    protected Delivery() {}

    public Delivery(UUID id, UUID companyId, UUID supplierId, UUID orderId, String status, OffsetDateTime expectedAt, OffsetDateTime createdAt,
                    Integer receivedQuantity, String receiptReference) {
        this.id = id;
        this.companyId = companyId;
        this.supplierId = supplierId;
        this.orderId = orderId;
        this.status = status;
        this.expectedAt = expectedAt;
        this.createdAt = createdAt;
        this.receivedQuantity = receivedQuantity;
        this.receiptReference = receiptReference;
    }

    public Integer getReceivedQuantity() { return receivedQuantity; }
    public String getReceiptReference() { return receiptReference; }
    public UUID getId() { return id; }
    public UUID getCompanyId() { return companyId; }
    public UUID getSupplierId() { return supplierId; }
    public UUID getOrderId() { return orderId; }
    public String getStatus() { return status; }
    public OffsetDateTime getExpectedAt() { return expectedAt; }
    public OffsetDateTime getCreatedAt() { return createdAt; }
}
