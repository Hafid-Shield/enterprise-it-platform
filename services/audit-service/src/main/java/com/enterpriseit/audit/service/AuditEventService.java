package com.enterpriseit.audit.service;

import com.enterpriseit.audit.dao.AuditEvent;
import com.enterpriseit.audit.dto.AuditEventDtos.*;
import com.enterpriseit.audit.repository.AuditEventRepository;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class AuditEventService {
    private final AuditEventRepository records;
    public AuditEventService(AuditEventRepository records) {
        this.records = records;
    }

    @Transactional
    public void create(Create input) {
        records.insert(input.id(), input.companyId(), input.actorId(), input.action(),
                input.resourceType(), input.resourceId(), input.createdAt());
    }

    public List<View> list(UUID companyId) {
        return records.findAllByCompanyIdOrderByCreatedAtDescIdAsc(companyId).stream().map(AuditEventService::view).toList();
    }

    private static View view(AuditEvent item) {
        return new View(item.getId(), item.getActorId(), item.getAction(), item.getResourceType(), item.getResourceId(), item.getCreatedAt());
    }

}
