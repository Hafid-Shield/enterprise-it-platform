package com.enterpriseit.supplier.repository;

import com.enterpriseit.supplier.dao.Delivery;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

public interface DeliveryRepository extends JpaRepository<Delivery, UUID> {
    @Modifying
    @Query(value = """
            INSERT INTO supplier_delivery_orders (company_id, order_id)
            VALUES (:companyId, :orderId) ON CONFLICT DO NOTHING
            """, nativeQuery = true)
    void ensureOrderLock(UUID companyId, UUID orderId);

    @Query(value = """
            SELECT order_id FROM supplier_delivery_orders
            WHERE company_id = :companyId AND order_id = :orderId FOR UPDATE
            """, nativeQuery = true)
    UUID lockOrder(UUID companyId, UUID orderId);

    boolean existsByCompanyIdAndOrderIdAndStatus(UUID companyId, UUID orderId, String status);
    boolean existsByCompanyIdAndOrderIdAndReceiptReference(UUID companyId, UUID orderId, String receiptReference);

    @Query("""
            select coalesce(sum(d.receivedQuantity), 0) from Delivery d
            where d.companyId = :companyId and d.orderId = :orderId
            """)
    long receivedSoFar(UUID companyId, UUID orderId);

    List<Delivery> findAllByCompanyIdOrderByCreatedAtDescIdAsc(UUID companyId);

}
