package com.enterpriseit.company.repository;

import com.enterpriseit.company.dao.Employee;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EmployeeRepository extends JpaRepository<Employee, UUID> {
    List<Employee> findAllByCompanyIdOrderByFullNameAscIdAsc(UUID companyId);
    List<Employee> findAllByCompanyIdAndSupportTechnicianTrueOrderByFullNameAscIdAsc(UUID companyId);
    boolean existsByCompanyIdAndIdAndSupportTechnicianTrue(UUID companyId, UUID id);
    Optional<Employee> findByCompanyIdAndId(UUID companyId, UUID id);
    boolean existsByCompanyIdAndId(UUID companyId, UUID id);
}
