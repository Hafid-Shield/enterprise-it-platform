package com.enterpriseit.purchasing.repository;

import com.enterpriseit.purchasing.dao.PurchaseRequest;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PurchaseRequestRepository extends JpaRepository<PurchaseRequest, UUID> {
    List<PurchaseRequest> findAllByCompanyIdOrderByRequestedAtDescIdAsc(UUID companyId);

}
