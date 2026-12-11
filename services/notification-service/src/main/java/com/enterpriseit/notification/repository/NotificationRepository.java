package com.enterpriseit.notification.repository;

import com.enterpriseit.notification.dao.Notification;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface NotificationRepository extends JpaRepository<Notification, UUID> {
    @Modifying
    @Query(value = """
            INSERT INTO notifications (id, company_id, employee_id, event_id, message, status, created_at)
            VALUES (:id, :companyId, :employeeId, :eventId, :message, 'UNREAD', CURRENT_TIMESTAMP)
            ON CONFLICT (company_id, employee_id, event_id) DO NOTHING
            """, nativeQuery = true)
    int insertIfAbsent(@Param("id") UUID id, @Param("companyId") UUID companyId,
                       @Param("employeeId") UUID employeeId, @Param("eventId") UUID eventId,
                       @Param("message") String message);


    List<Notification> findAllByCompanyIdAndEmployeeIdOrderByCreatedAtDescIdAsc(UUID companyId, UUID employeeId);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Notification> findByCompanyIdAndIdAndEmployeeId(UUID companyId, UUID id, UUID employeeId);
}
