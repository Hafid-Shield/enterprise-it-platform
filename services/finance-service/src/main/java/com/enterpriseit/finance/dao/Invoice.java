package com.enterpriseit.finance.dao;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(name = "invoices")
public class Invoice {
    @Id
    private UUID id;
    private UUID companyId;
    private UUID orderId;
    private String invoiceNumber;
    private BigDecimal amount;
    private String currency;
    private String status;
    private OffsetDateTime createdAt;
    private OffsetDateTime paidAt;

    protected Invoice() {}

    public Invoice(UUID id, UUID companyId, UUID orderId, String invoiceNumber, BigDecimal amount, String currency, String status, OffsetDateTime createdAt, OffsetDateTime paidAt) {
        this.id = id;
        this.companyId = companyId;
        this.orderId = orderId;
        this.invoiceNumber = invoiceNumber;
        this.amount = amount;
        this.currency = currency;
        this.status = status;
        this.createdAt = createdAt;
        this.paidAt = paidAt;
    }

    public void transition(String nextStatus, OffsetDateTime time) {
        status = nextStatus;
        if ("PAID".equals(nextStatus)) {
            paidAt = time;
        }
    }

    public UUID getId() { return id; }
    public UUID getCompanyId() { return companyId; }
    public UUID getOrderId() { return orderId; }
    public String getInvoiceNumber() { return invoiceNumber; }
    public BigDecimal getAmount() { return amount; }
    public String getCurrency() { return currency; }
    public String getStatus() { return status; }
    public OffsetDateTime getCreatedAt() { return createdAt; }
    public OffsetDateTime getPaidAt() { return paidAt; }
}
