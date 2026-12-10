package com.enterpriseit.purchasing.repository;

import com.enterpriseit.purchasing.dao.DecisionNotification;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DecisionNotificationRepository extends JpaRepository<DecisionNotification, UUID> {
    List<DecisionNotification> findTop20ByNextAttemptAtLessThanEqualOrderByNextAttemptAtAscIdAsc(OffsetDateTime now);
}
