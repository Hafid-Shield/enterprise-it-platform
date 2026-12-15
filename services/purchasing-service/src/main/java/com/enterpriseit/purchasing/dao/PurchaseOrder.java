package com.enterpriseit.purchasing.dao;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(name = "purchase_orders")
public class PurchaseOrder {
    @Id
    private UUID id;
    private UUID companyId;
    private UUID requestId;
    private String supplierName;
    private String itemName;
    private int quantity;
    private BigDecimal agreedTotal;
    private String currency;
    private OffsetDateTime createdAt;

    protected PurchaseOrder() {}

    public PurchaseOrder(UUID id, UUID companyId, UUID requestId, String supplierName,
                         String itemName, int quantity, BigDecimal agreedTotal, String currency, OffsetDateTime createdAt) {
        this.id = id;
        this.companyId = companyId;
        this.requestId = requestId;
        this.supplierName = supplierName;
        this.itemName = itemName;
        this.quantity = quantity;
        this.agreedTotal = agreedTotal;
        this.currency = currency;
        this.createdAt = createdAt;
    }

    public void recordPricing(BigDecimal total, String currency) {
        this.agreedTotal = total;
        this.currency = currency;
    }

    public UUID getId() { return id; }
    public UUID getRequestId() { return requestId; }
    public String getSupplierName() { return supplierName; }
    public String getItemName() { return itemName; }
    public int getQuantity() { return quantity; }
    public BigDecimal getAgreedTotal() { return agreedTotal; }
    public String getCurrency() { return currency; }
    public OffsetDateTime getCreatedAt() { return createdAt; }
}
