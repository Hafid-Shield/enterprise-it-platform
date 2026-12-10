package com.enterpriseit.company.repository;

import com.enterpriseit.company.dao.Department;
import com.enterpriseit.company.dao.DepartmentId;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DepartmentRepository extends JpaRepository<Department, DepartmentId> {

}
