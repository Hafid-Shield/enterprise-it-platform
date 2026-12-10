package com.enterpriseit.company.dao;

import jakarta.persistence.*;
import java.util.UUID;

@Entity
@Table(name = "departments")
public class Department {
    @EmbeddedId
    private DepartmentId id;
    private String name;

    protected Department() {}

    public Department(DepartmentId id, String name) {
        this.id = id;
        this.name = name;
    }

    public DepartmentId getId() { return id; }
    public String getName() { return name; }
}
