package com.enterpriseit.purchasing.repository;

import com.enterpriseit.purchasing.dao.DecisionNotification;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

public interface DecisionNotificationRepository extends JpaRepository<DecisionNotification, UUID> {
    List<DecisionNotification> findTop20ByNextAttemptAtLessThanEqualOrderByNextAttemptAtAscIdAsc(OffsetDateTime now);

    @Transactional
    @Modifying
    @Query("update DecisionNotification n set n.nextAttemptAt = :nextAttempt where n.id = :id")
    int reschedule(@Param("id") UUID id, @Param("nextAttempt") OffsetDateTime nextAttempt);
}
