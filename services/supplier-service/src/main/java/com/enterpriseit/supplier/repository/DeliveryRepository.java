package com.enterpriseit.supplier.repository;

import com.enterpriseit.supplier.dao.Delivery;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DeliveryRepository extends JpaRepository<Delivery, UUID> {
    List<Delivery> findAllByCompanyIdOrderByCreatedAtDescIdAsc(UUID companyId);

}
