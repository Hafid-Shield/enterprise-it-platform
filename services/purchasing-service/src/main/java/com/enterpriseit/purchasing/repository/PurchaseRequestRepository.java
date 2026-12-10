package com.enterpriseit.purchasing.repository;

import com.enterpriseit.purchasing.dao.PurchaseRequest;
import java.util.List;
import java.util.Optional;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PurchaseRequestRepository extends JpaRepository<PurchaseRequest, UUID> {
    List<PurchaseRequest> findAllByCompanyIdOrderByRequestedAtDescIdAsc(UUID companyId);


    List<PurchaseRequest> findAllByCompanyIdAndEmployeeIdOrderByRequestedAtDescIdAsc(UUID companyId, UUID employeeId);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<PurchaseRequest> findByCompanyIdAndId(UUID companyId, UUID id);
}
