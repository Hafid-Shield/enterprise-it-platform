package com.enterpriseit.finance.repository;

import com.enterpriseit.finance.dao.Invoice;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface InvoiceRepository extends JpaRepository<Invoice, UUID> {
    List<Invoice> findAllByCompanyIdOrderByCreatedAtDescIdAsc(UUID companyId);
    Optional<Invoice> findByCompanyIdAndId(UUID companyId, UUID id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Invoice> findForUpdateByCompanyIdAndId(UUID companyId, UUID id);
}
