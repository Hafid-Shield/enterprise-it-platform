package com.enterpriseit.company.repository;

import com.enterpriseit.company.dao.Employee;
import jakarta.persistence.LockModeType;
import java.util.List;
import org.springframework.data.jpa.repository.Lock;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EmployeeRepository extends JpaRepository<Employee, UUID> {
    List<Employee> findAllByCompanyIdOrderByFullNameAscIdAsc(UUID companyId);
    List<Employee> findAllByCompanyIdAndSupportTechnicianTrueAndActiveTrueOrderByFullNameAscIdAsc(UUID companyId);
    boolean existsByCompanyIdAndIdAndSupportTechnicianTrueAndActiveTrue(UUID companyId, UUID id);
    Optional<Employee> findByCompanyIdAndId(UUID companyId, UUID id);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Employee> findForUpdateByCompanyIdAndId(UUID companyId, UUID id);

    boolean existsByCompanyIdAndId(UUID companyId, UUID id);
}
