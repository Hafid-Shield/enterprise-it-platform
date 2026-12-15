package com.enterpriseit.software.repository;

import com.enterpriseit.software.dao.SoftwareRequest;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;

public interface SoftwareRequestRepository extends JpaRepository<SoftwareRequest, UUID> {
    List<SoftwareRequest> findAllByCompanyIdAndEmployeeIdOrderByRequestedAtDescIdAsc(UUID companyId, UUID employeeId);
    List<SoftwareRequest> findAllByCompanyIdOrderByRequestedAtDescIdAsc(UUID companyId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<SoftwareRequest> findByCompanyIdAndId(UUID companyId, UUID id);
}
