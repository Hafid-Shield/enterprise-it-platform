package com.enterpriseit.support.service;

import com.enterpriseit.support.dao.RepairNotification;
import com.enterpriseit.support.dao.SupportTicket;
import com.enterpriseit.support.dto.SupportTicketDtos.*;
import com.enterpriseit.support.repository.RepairNotificationRepository;
import com.enterpriseit.support.repository.SupportTicketRepository;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.net.http.HttpClient;
import java.time.Duration;
import java.util.HashMap;
import java.util.List;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

@Service
@Transactional(readOnly = true)
public class SupportTicketService {
    private final SupportTicketRepository records;
    private final RepairNotificationRepository pendingNotifications;
    private final RestClient company;

    public SupportTicketService(SupportTicketRepository records, RepairNotificationRepository pendingNotifications,
                                RestClient.Builder builder,
                         @Value("${company-service.url}") String companyUrl) {
        this.records = records;
        this.pendingNotifications = pendingNotifications;
        var client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(3)).build();
        var requestFactory = new JdkClientHttpRequestFactory(client);
        requestFactory.setReadTimeout(Duration.ofSeconds(5));
        this.company = builder.baseUrl(companyUrl).requestFactory(requestFactory).build();
    }

    @Transactional
    public Created create(Report input) {
        verifyEmployee(input.companyId(), input.reporterId());
        UUID id = UUID.randomUUID();
        records.save(new SupportTicket(id, input.companyId(), input.reporterId(), input.title().strip(),
                input.description().strip(), "OPEN", now()));
        return new Created(id);
    }

    public List<View> list(UUID companyId) {
        return records.findAllByCompanyIdOrderByCreatedAtDescIdAsc(companyId).stream()
                .map(SupportTicketService::view).toList();
    }

    @Transactional
    public void assign(UUID id, UUID companyId, Assignment input) {
        try {
            company.get().uri("/api/companies/{companyId}/technicians/{technicianId}", companyId, input.technicianId())
                    .retrieve().toBodilessEntity();
        } catch (HttpClientErrorException.NotFound exception) {
            throw new WorkflowException(WorkflowException.Kind.CONFLICT, "Select an eligible technician from this company");
        } catch (RestClientException exception) {
            throw new WorkflowException(WorkflowException.Kind.COMPANY_UNAVAILABLE, "Company service unavailable");
        }
        SupportTicket ticket = locked(companyId, id);
        if (!"OPEN".equals(ticket.getStatus()) && !"ASSIGNED".equals(ticket.getStatus())) {
            throw conflict();
        }
        if (!input.technicianId().equals(ticket.getTechnicianId())) {
            ticket.assign(input.technicianId(), now());
        }
    }

    @Transactional
    public void recordRepair(UUID id, UUID companyId, Repair input) {
        SupportTicket ticket = locked(companyId, id);
        if (!"ASSIGNED".equals(ticket.getStatus()) || !input.technicianId().equals(ticket.getTechnicianId())) {
            throw conflict();
        }
        OffsetDateTime resolvedAt = now();
        ticket.resolve(input.note().strip(), resolvedAt);
        String message = "Your support ticket “" + ticket.getTitle() + "” was resolved.";
        pendingNotifications.save(new RepairNotification(
                ticket.getId(), ticket.getCompanyId(), ticket.getReporterId(), message, resolvedAt));
    }

    public List<View> reportedBy(UUID companyId, UUID reporterId) {
        return records.findAllByCompanyIdAndReporterIdOrderByCreatedAtDescIdAsc(companyId, reporterId)
                .stream().map(SupportTicketService::view).toList();
    }

    public List<View> assigned(UUID companyId, UUID technicianId) {
        var contacts = new HashMap<UUID, ReporterContact>();
        return records.findAllByCompanyIdAndTechnicianIdOrderByCreatedAtDescIdAsc(companyId, technicianId)
                .stream()
                .map(ticket -> view(ticket, contacts.computeIfAbsent(ticket.getReporterId(),
                        reporterId -> reporterContact(companyId, reporterId))))
                .toList();
    }

    private ReporterContact reporterContact(UUID companyId, UUID reporterId) {
        try {
            ReporterContact contact = company.get()
                    .uri("/api/companies/{companyId}/support-reporters/{employeeId}", companyId, reporterId)
                    .retrieve().body(ReporterContact.class);
            if (contact != null) {
                return contact;
            }
        } catch (RestClientException unavailable) {
            // Keep the ticket visible using its existing reporter ID.
        }
        return new ReporterContact(null, null);
    }

    private record ReporterContact(String fullName, String departmentName) {}

    private SupportTicket locked(UUID companyId, UUID id) {
        return records.findByCompanyIdAndId(companyId, id).orElseThrow(SupportTicketService::conflict);
    }

    private void verifyEmployee(UUID companyId, UUID employeeId) {
        try {
            company.get().uri("/api/companies/{companyId}/employees/{employeeId}", companyId, employeeId)
                    .retrieve().toBodilessEntity();
        } catch (HttpClientErrorException.NotFound exception) {
            throw new WorkflowException(WorkflowException.Kind.EMPLOYEE_NOT_FOUND, "Employee not found in this company");
        } catch (RestClientException exception) {
            throw new WorkflowException(WorkflowException.Kind.COMPANY_UNAVAILABLE, "Company service unavailable");
        }
    }

    private static WorkflowException conflict() {
        return new WorkflowException(WorkflowException.Kind.CONFLICT, "Invalid workflow transition");
    }

    private static OffsetDateTime now() {
        return OffsetDateTime.now(ZoneOffset.UTC);
    }

    private static View view(SupportTicket item) {
        return view(item, new ReporterContact(null, null));
    }

    private static View view(SupportTicket item, ReporterContact contact) {
        return new View(item.getId(), item.getReporterId(), item.getTitle(), item.getDescription(),
                item.getStatus(), item.getCreatedAt(), item.getTechnicianId(), item.getAssignedAt(),
                item.getRepairNote(), item.getResolvedAt(), contact.fullName(), contact.departmentName());
    }
}
