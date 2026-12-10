package com.enterpriseit.audit.repository;

import com.enterpriseit.audit.dao.AuditEvent;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AuditEventRepository extends JpaRepository<AuditEvent, UUID> {
    List<AuditEvent> findAllByCompanyIdOrderByCreatedAtDescIdAsc(UUID companyId);

}
