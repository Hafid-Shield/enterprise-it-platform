package com.enterpriseit.supplier.repository;

import com.enterpriseit.supplier.dao.Supplier;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SupplierRepository extends JpaRepository<Supplier, UUID> {
    List<Supplier> findAllByCompanyIdOrderByCreatedAtDescIdAsc(UUID companyId);
    Optional<Supplier> findByCompanyIdAndId(UUID companyId, UUID id);
}
