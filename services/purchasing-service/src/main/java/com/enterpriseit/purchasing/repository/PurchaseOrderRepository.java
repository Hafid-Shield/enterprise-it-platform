package com.enterpriseit.purchasing.repository;

import com.enterpriseit.purchasing.dao.PurchaseOrder;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PurchaseOrderRepository extends JpaRepository<PurchaseOrder, UUID> {
    boolean existsByRequestId(UUID requestId);
    List<PurchaseOrder> findAllByCompanyIdOrderByCreatedAtDescIdAsc(UUID companyId);
}
