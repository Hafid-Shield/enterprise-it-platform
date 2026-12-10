package com.enterpriseit.support.service;

import com.enterpriseit.support.dao.SupportTicket;
import com.enterpriseit.support.dto.SupportTicketDtos.*;
import com.enterpriseit.support.repository.SupportTicketRepository;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

@Service
@Transactional(readOnly = true)
public class SupportTicketService {
    private final SupportTicketRepository records;
    private final RestClient company;

    public SupportTicketService(SupportTicketRepository records, RestClient.Builder builder,
                         @Value("${company-service.url}") String companyUrl) {
        this.records = records;
        this.company = builder.baseUrl(companyUrl).build();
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
        if (!"OPEN".equals(ticket.getStatus())) {
            throw conflict();
        }
        ticket.assign(input.technicianId(), now());
    }

    @Transactional
    public void recordRepair(UUID id, UUID companyId, Repair input) {
        SupportTicket ticket = locked(companyId, id);
        if (!"ASSIGNED".equals(ticket.getStatus()) || !input.technicianId().equals(ticket.getTechnicianId())) {
            throw conflict();
        }
        ticket.resolve(input.note().strip(), now());
    }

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
        return new View(item.getId(), item.getReporterId(), item.getTitle(), item.getDescription(), item.getStatus(), item.getCreatedAt(), item.getTechnicianId(), item.getAssignedAt(), item.getRepairNote(), item.getResolvedAt());
    }
}
