package com.enterpriseit.notification.repository;

import com.enterpriseit.notification.dao.Notification;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface NotificationRepository extends JpaRepository<Notification, UUID> {
    List<Notification> findAllByCompanyIdAndEmployeeIdOrderByCreatedAtDescIdAsc(UUID companyId, UUID employeeId);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Notification> findByCompanyIdAndIdAndEmployeeId(UUID companyId, UUID id, UUID employeeId);
}
