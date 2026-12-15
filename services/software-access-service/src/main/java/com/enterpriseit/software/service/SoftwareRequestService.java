package com.enterpriseit.software.service;

import com.enterpriseit.software.dao.SoftwareRequest;
import com.enterpriseit.software.dto.SoftwareRequestDtos.*;
import com.enterpriseit.software.repository.SoftwareRequestRepository;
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
public class SoftwareRequestService {
    private final SoftwareRequestRepository records;
    private final RestClient company;

    public SoftwareRequestService(SoftwareRequestRepository records, RestClient.Builder builder,
                         @Value("${company-service.url}") String companyUrl) {
        this.records = records;
        this.company = builder.baseUrl(companyUrl).build();
    }

    @Transactional
    public View create(NewRequest input) {
        verifyEmployee(input.companyId(), input.employeeId());
        return view(records.save(new SoftwareRequest(UUID.randomUUID(), input.companyId(), input.employeeId(),
                input.softwareName().strip(), input.reason().strip(), "PENDING", now())));
    }

    public List<View> list(UUID companyId) {
        return records.findAllByCompanyIdOrderByRequestedAtDescIdAsc(companyId).stream()
                .map(SoftwareRequestService::view).toList();
    }

    public List<View> requestedBy(UUID companyId, UUID employeeId) {
        return records.findAllByCompanyIdAndEmployeeIdOrderByRequestedAtDescIdAsc(companyId, employeeId)
                .stream().map(SoftwareRequestService::view).toList();
    }

    @Transactional
    public void decide(UUID id, UUID companyId, Decision input) {
        verifyEmployee(companyId, input.reviewerId());
        SoftwareRequest request = locked(companyId, id);
        if (!"PENDING".equals(request.getStatus()) || request.getEmployeeId().equals(input.reviewerId())) {
            throw conflict();
        }
        request.recordDecision(input.outcome().name(), input.reviewerId(), now());
    }

    @Transactional
    public void recordAccess(UUID id, UUID companyId, AccessChange input) {
        verifyEmployee(companyId, input.actorId());
        SoftwareRequest request = locked(companyId, id);
        if (!"APPROVED".equals(request.getStatus())) {
            throw new WorkflowException(WorkflowException.Kind.CONFLICT, "Approve the request before recording access");
        }
        String current = request.getAccessStatus();
        String next = input.status().name();
        if (next.equals(current)) {
            return;
        }
        if (input.status() == AccessStatus.REVOKED && !"GRANTED".equals(current)) {
            throw new WorkflowException(WorkflowException.Kind.CONFLICT, "Access has not been granted");
        }
        request.recordAccess(next, input.actorId(), now());
    }

    private SoftwareRequest locked(UUID companyId, UUID id) {
        return records.findByCompanyIdAndId(companyId, id).orElseThrow(SoftwareRequestService::conflict);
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

    private static View view(SoftwareRequest item) {
        return new View(item.getId(), item.getEmployeeId(), item.getSoftwareName(), item.getReason(), item.getStatus(), item.getRequestedAt(), item.getDecidedBy(), item.getDecidedAt(),
                item.getAccessStatus(), item.getAccessChangedBy(), item.getAccessChangedAt());
    }
}
