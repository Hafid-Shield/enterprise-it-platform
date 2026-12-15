package com.enterpriseit.audit.repository;

import com.enterpriseit.audit.dao.AuditEvent;
import java.time.OffsetDateTime;
import java.util.List;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AuditEventRepository extends JpaRepository<AuditEvent, UUID> {
    @Modifying
    @Query(value = """
            INSERT INTO audit_events (id, company_id, actor_id, action, resource_type, resource_id, created_at)
            VALUES (:id, :companyId, :actorId, :action, :resourceType, :resourceId, :createdAt)
            ON CONFLICT (id) DO NOTHING
            """, nativeQuery = true)
    void insert(UUID id, UUID companyId, UUID actorId, String action, String resourceType,
                UUID resourceId, OffsetDateTime createdAt);

    List<AuditEvent> findAllByCompanyIdOrderByCreatedAtDescIdAsc(UUID companyId);

}
