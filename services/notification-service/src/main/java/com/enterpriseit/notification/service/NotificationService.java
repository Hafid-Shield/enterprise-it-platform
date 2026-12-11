package com.enterpriseit.notification.service;

import com.enterpriseit.notification.dao.Notification;
import com.enterpriseit.notification.dto.NotificationDtos.*;
import com.enterpriseit.notification.repository.NotificationRepository;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class NotificationService {
    private final NotificationRepository records;
    private final DirectoryClient directory;

    public NotificationService(NotificationRepository records, DirectoryClient directory) {
        this.records = records;
        this.directory = directory;
    }

    @Transactional
    public View create(Create input) {
        directory.requireEmployee(input.companyId(), input.employeeId());
        try {
            return view(records.saveAndFlush(new Notification(UUID.randomUUID(), input.companyId(), input.employeeId(), input.eventId(), input.message().strip(), "UNREAD", now(), null)));
        } catch (DataIntegrityViolationException exception) {
            throw new ServiceFailure(ServiceFailure.Kind.CONFLICT, "A matching record already exists");
        }
    }

    @Transactional
    public void receive(Create event) {
        directory.requireEmployee(event.companyId(), event.employeeId());
        records.insertIfAbsent(UUID.randomUUID(), event.companyId(), event.employeeId(), event.eventId(), event.message().strip());
    }

    public List<View> list(UUID companyId, UUID employeeId) {
        return records.findAllByCompanyIdAndEmployeeIdOrderByCreatedAtDescIdAsc(companyId, employeeId).stream().map(NotificationService::view).toList();
    }

    @Transactional
    public void markRead(UUID companyId, UUID id, UUID employeeId) {
        Notification item = records.findByCompanyIdAndIdAndEmployeeId(companyId, id, employeeId)
                .orElseThrow(() -> new ServiceFailure(ServiceFailure.Kind.NOT_FOUND, "Notification not found"));
        if (!"UNREAD".equals(item.getStatus())) {
            throw new ServiceFailure(ServiceFailure.Kind.CONFLICT, "Invalid notification status");
        }
        item.transition("READ", now());
    }

    private static View view(Notification item) {
        return new View(item.getId(), item.getEmployeeId(), item.getEventId(), item.getMessage(), item.getStatus(), item.getCreatedAt(), item.getReadAt());
    }

    private static OffsetDateTime now() {
        return OffsetDateTime.now(ZoneOffset.UTC);
    }
}
