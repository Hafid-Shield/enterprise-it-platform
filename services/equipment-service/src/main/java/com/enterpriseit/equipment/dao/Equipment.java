package com.enterpriseit.equipment.dao;

import jakarta.persistence.*;
import java.util.UUID;

@Entity
@Table(name = "equipment")
public class Equipment {
    @Id
    private UUID id;
    private UUID companyId;
    private String assetTag;
    private String name;
    private UUID employeeId;

    protected Equipment() {}

    public Equipment(UUID id, UUID companyId, String assetTag, String name) {
        this.id = id;
        this.companyId = companyId;
        this.assetTag = assetTag;
        this.name = name;
    }

    public void assignTo(UUID employeeId) { this.employeeId = employeeId; }
    public UUID getId() { return id; }
    public UUID getCompanyId() { return companyId; }
    public String getAssetTag() { return assetTag; }
    public String getName() { return name; }
    public UUID getEmployeeId() { return employeeId; }
}
