package com.enterpriseit.support.repository;

import com.enterpriseit.support.dao.RepairNotification;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

public interface RepairNotificationRepository extends JpaRepository<RepairNotification, UUID> {
    List<RepairNotification> findTop20ByNextAttemptAtLessThanEqualOrderByNextAttemptAtAscIdAsc(OffsetDateTime now);

    @Transactional
    @Modifying
    @Query("update RepairNotification n set n.nextAttemptAt = :nextAttempt where n.id = :id")
    int reschedule(@Param("id") UUID id, @Param("nextAttempt") OffsetDateTime nextAttempt);
}
