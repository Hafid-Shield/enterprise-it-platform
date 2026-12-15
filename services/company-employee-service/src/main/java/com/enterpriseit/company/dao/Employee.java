package com.enterpriseit.company.dao;

import jakarta.persistence.*;
import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(name = "employees")
public class Employee {
    @Id
    private UUID id;
    private UUID companyId;
    private UUID departmentId;
    private String fullName;
    private String jobTitle;

    private boolean supportTechnician;
    private boolean active = true;
    private boolean keycloakSynced;
    private OffsetDateTime keycloakRetryAt = OffsetDateTime.now();

    public void edit(String fullName, String jobTitle) {
        this.fullName = fullName;
        this.jobTitle = jobTitle;
    }

    public void moveTo(UUID departmentId) {
        this.departmentId = departmentId;
    }

    public void deactivate() {
        this.active = false;
    }

    protected Employee() {}

    public Employee(UUID id, UUID companyId, UUID departmentId, String fullName, String jobTitle, boolean supportTechnician) {
        this.id = id;
        this.companyId = companyId;
        this.departmentId = departmentId;
        this.fullName = fullName;
        this.jobTitle = jobTitle;
        this.supportTechnician = supportTechnician;
    }

    public UUID getId() { return id; }
    public UUID getCompanyId() { return companyId; }
    public UUID getDepartmentId() { return departmentId; }
    public String getFullName() { return fullName; }
    public boolean isSupportTechnician() { return supportTechnician; }
    public String getJobTitle() { return jobTitle; }
    public boolean isActive() { return active; }
}
