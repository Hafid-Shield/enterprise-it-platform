package com.enterpriseit.purchasing.service;

import com.enterpriseit.purchasing.dao.DecisionNotification;
import com.enterpriseit.purchasing.dao.PurchaseRequest;
import com.enterpriseit.purchasing.dto.PurchaseRequestDtos.*;
import com.enterpriseit.purchasing.repository.DecisionNotificationRepository;
import com.enterpriseit.purchasing.repository.PurchaseRequestRepository;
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
public class PurchaseRequestService {
    private final PurchaseRequestRepository records;
    private final DecisionNotificationRepository pending;
    private final RestClient company;

    public PurchaseRequestService(PurchaseRequestRepository records, DecisionNotificationRepository pending, RestClient.Builder builder,
                         @Value("${company-service.url}") String companyUrl) {
        this.records = records;
        this.pending = pending;
        this.company = builder.baseUrl(companyUrl).build();
    }


    @Transactional
    public View create(NewRequest input) {
        verifyEmployee(input.companyId(), input.employeeId());
        return view(records.save(new PurchaseRequest(UUID.randomUUID(), input.companyId(), input.employeeId(),
                input.itemName().strip(), input.quantity(), input.reason().strip(), "PENDING", now())));
    }

    public List<View> list(UUID companyId) {
        return records.findAllByCompanyIdOrderByRequestedAtDescIdAsc(companyId).stream()
                .map(PurchaseRequestService::view).toList();
    }


    @Transactional
    public void decide(UUID id, UUID companyId, Decision input) {
        verifyEmployee(companyId, input.reviewerId());
        PurchaseRequest request = records.findByCompanyIdAndId(companyId, id)
                .orElseThrow(() -> new WorkflowException(WorkflowException.Kind.CONFLICT, "Request cannot be decided"));
        if (!"PENDING".equals(request.getStatus()) || request.getEmployeeId().equals(input.reviewerId())) {
            throw new WorkflowException(WorkflowException.Kind.CONFLICT, "Request cannot be decided");
        }
        OffsetDateTime decidedAt = now();
        request.recordDecision(input.outcome().name(), input.reviewerId(), decidedAt);
        String decision = input.outcome() == Outcome.APPROVED ? "approved" : "rejected";
        String message = "Your purchase request for " + request.getItemName() + " was " + decision + ".";
        pending.save(new DecisionNotification(request.getId(), companyId, request.getEmployeeId(), message, decidedAt));
    }

    public List<View> mine(UUID companyId, UUID employeeId) {
        return records.findAllByCompanyIdAndEmployeeIdOrderByRequestedAtDescIdAsc(companyId, employeeId)
                .stream().map(PurchaseRequestService::view).toList();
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

    private static OffsetDateTime now() {
        return OffsetDateTime.now(ZoneOffset.UTC);
    }

    private static View view(PurchaseRequest item) {
        return new View(item.getId(), item.getEmployeeId(), item.getItemName(), item.getQuantity(), item.getReason(), item.getStatus(), item.getRequestedAt(), item.getDecidedBy(), item.getDecidedAt());
    }
}
