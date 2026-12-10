package com.enterpriseit.software;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/software-requests")
class SoftwareAccessController {
    private final JdbcClient db;
    private final RestClient company;

    SoftwareAccessController(JdbcClient db, RestClient.Builder builder,
                             @Value("${company-service.url}") String companyUrl) {
        this.db = db;
        this.company = builder.baseUrl(companyUrl).build();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    SoftwareRequest create(@Valid @RequestBody NewRequest input) {
        verifyEmployee(input.companyId(), input.employeeId());
        UUID id = UUID.randomUUID();
        OffsetDateTime createdAt = OffsetDateTime.now(ZoneOffset.UTC);
        String name = input.softwareName().strip();
        String reason = input.reason().strip();
        db.sql("""
                INSERT INTO software_requests
                    (id, company_id, employee_id, software_name, reason, status, requested_at)
                VALUES (?, ?, ?, ?, ?, 'PENDING', ?)
                """).params(id, input.companyId(), input.employeeId(), name, reason, createdAt).update();
        return new SoftwareRequest(id, input.employeeId(), name, reason, "PENDING", createdAt, null, null);
    }

    @GetMapping
    List<SoftwareRequest> list(@RequestParam UUID companyId) {
        return db.sql("""
                SELECT id, employee_id AS employeeId, software_name AS softwareName, reason,
                       status, requested_at AS requestedAt, decided_by AS decidedBy, decided_at AS decidedAt
                FROM software_requests WHERE company_id = ? ORDER BY requested_at DESC, id
                """).param(companyId).query(SoftwareRequest.class).list();
    }

    @PutMapping("/{id}/decision")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void decide(@PathVariable UUID id, @RequestParam UUID companyId,
                @Valid @RequestBody Decision input) {
        verifyEmployee(companyId, input.reviewerId());
        int changed = db.sql("""
                UPDATE software_requests SET status = ?, decided_by = ?, decided_at = CURRENT_TIMESTAMP
                WHERE id = ? AND company_id = ? AND status = 'PENDING' AND employee_id <> ?
                """).params(input.outcome().name(), input.reviewerId(), id, companyId, input.reviewerId()).update();
        if (changed == 0) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Request cannot be decided");
        }
    }

    enum Outcome { APPROVED, REJECTED }
    record Decision(@NotNull UUID reviewerId, @NotNull Outcome outcome) {}

    private void verifyEmployee(UUID companyId, UUID employeeId) {
        try {
            company.get().uri("/api/companies/{companyId}/employees/{employeeId}", companyId, employeeId)
                    .retrieve().toBodilessEntity();
        } catch (HttpClientErrorException.NotFound exception) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Employee not found in this company");
        } catch (RestClientException exception) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Company service unavailable");
        }
    }

    record NewRequest(@NotNull UUID companyId, @NotNull UUID employeeId,
                      @NotBlank @Size(max = 150) String softwareName,
                      @NotBlank @Size(max = 500) String reason) {}
    record SoftwareRequest(UUID id, UUID employeeId, String softwareName, String reason,
                           String status, OffsetDateTime requestedAt, UUID decidedBy, OffsetDateTime decidedAt) {}
}
