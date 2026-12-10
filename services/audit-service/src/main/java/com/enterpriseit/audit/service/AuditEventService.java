package com.enterpriseit.audit.service;

import com.enterpriseit.audit.dao.AuditEvent;
import com.enterpriseit.audit.dto.AuditEventDtos.*;
import com.enterpriseit.audit.repository.AuditEventRepository;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class AuditEventService {
    private final AuditEventRepository records;
    private final DirectoryClient directory;

    public AuditEventService(AuditEventRepository records, DirectoryClient directory) {
        this.records = records;
        this.directory = directory;
    }

    @Transactional
    public View create(Create input) {
        directory.requireEmployee(input.companyId(), input.actorId());
        return view(records.save(new AuditEvent(UUID.randomUUID(), input.companyId(), input.actorId(), input.action(), input.resourceType(), input.resourceId(), now())));
    }

    public List<View> list(UUID companyId) {
        return records.findAllByCompanyIdOrderByCreatedAtDescIdAsc(companyId).stream().map(AuditEventService::view).toList();
    }

    private static View view(AuditEvent item) {
        return new View(item.getId(), item.getActorId(), item.getAction(), item.getResourceType(), item.getResourceId(), item.getCreatedAt());
    }

    private static OffsetDateTime now() {
        return OffsetDateTime.now(ZoneOffset.UTC);
    }
}
