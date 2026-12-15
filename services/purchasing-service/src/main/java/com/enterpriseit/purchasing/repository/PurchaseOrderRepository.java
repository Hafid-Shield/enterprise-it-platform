package com.enterpriseit.purchasing.repository;

import com.enterpriseit.purchasing.dao.PurchaseOrder;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;

public interface PurchaseOrderRepository extends JpaRepository<PurchaseOrder, UUID> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<PurchaseOrder> findByCompanyIdAndId(UUID companyId, UUID id);

    boolean existsByRequestId(UUID requestId);
    List<PurchaseOrder> findAllByCompanyIdOrderByCreatedAtDescIdAsc(UUID companyId);
}
