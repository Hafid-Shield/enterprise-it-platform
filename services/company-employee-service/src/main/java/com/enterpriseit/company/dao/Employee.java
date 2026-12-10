package com.enterpriseit.company.dao;

import jakarta.persistence.*;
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

    protected Employee() {}

    public Employee(UUID id, UUID companyId, UUID departmentId, String fullName, String jobTitle) {
        this.id = id;
        this.companyId = companyId;
        this.departmentId = departmentId;
        this.fullName = fullName;
        this.jobTitle = jobTitle;
    }

    public UUID getId() { return id; }
    public UUID getCompanyId() { return companyId; }
    public UUID getDepartmentId() { return departmentId; }
    public String getFullName() { return fullName; }
    public String getJobTitle() { return jobTitle; }
}
