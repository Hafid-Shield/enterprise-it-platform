package com.enterpriseit.support;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.OffsetDateTime;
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
@RequestMapping("/api/support-tickets")
class SupportController {
    private final JdbcClient db;
    private final RestClient company;

    SupportController(JdbcClient db, RestClient.Builder builder,
                             @Value("${company-service.url}") String companyUrl) {
        this.db = db;
        this.company = builder.baseUrl(companyUrl).build();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    Created report(@Valid @RequestBody Report input) {
        verifyEmployee(input.companyId(), input.reporterId());
        UUID id = UUID.randomUUID();
        db.sql("""
                INSERT INTO support_tickets (id, company_id, reporter_id, title, description, status)
                VALUES (?, ?, ?, ?, ?, 'OPEN')
                """).params(id, input.companyId(), input.reporterId(), input.title().strip(),
                        input.description().strip()).update();
        return new Created(id);
    }

    @GetMapping
    List<Ticket> list(@RequestParam UUID companyId) {
        return db.sql("""
                SELECT id, reporter_id AS reporterId, title, description, status,
                       created_at AS createdAt, technician_id AS technicianId, assigned_at AS assignedAt,
                       repair_note AS repairNote, resolved_at AS resolvedAt
                FROM support_tickets WHERE company_id = ? ORDER BY created_at DESC, id
                """).param(companyId).query(Ticket.class).list();
    }

    record Report(@NotNull UUID companyId, @NotNull UUID reporterId,
                  @NotBlank @Size(max = 150) String title,
                  @NotBlank @Size(max = 2000) String description) {}
    record Created(UUID id) {}
    record Ticket(UUID id, UUID reporterId, String title, String description, String status,
                  OffsetDateTime createdAt, UUID technicianId, OffsetDateTime assignedAt,
                  String repairNote, OffsetDateTime resolvedAt) {}

    @PutMapping("/{id}/assignment")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void assign(@PathVariable UUID id, @RequestParam UUID companyId, @Valid @RequestBody Assignment input) {
        verifyEmployee(companyId, input.technicianId());
        int changed = db.sql("""
                UPDATE support_tickets
                SET status = 'ASSIGNED', technician_id = ?, assigned_at = CURRENT_TIMESTAMP
                WHERE id = ? AND company_id = ? AND status = 'OPEN'
                """).params(input.technicianId(), id, companyId).update();
        requireTransition(changed);
    }

    record Assignment(@NotNull UUID technicianId) {}

    @PutMapping("/{id}/repair")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void recordRepair(@PathVariable UUID id, @RequestParam UUID companyId, @Valid @RequestBody Repair input) {
        int changed = db.sql("""
                UPDATE support_tickets
                SET status = 'RESOLVED', repair_note = ?, resolved_at = CURRENT_TIMESTAMP
                WHERE id = ? AND company_id = ? AND status = 'ASSIGNED' AND technician_id = ?
                """).params(input.note().strip(), id, companyId, input.technicianId()).update();
        requireTransition(changed);
    }

    record Repair(@NotNull UUID technicianId, @NotBlank @Size(max = 2000) String note) {}

    private void requireTransition(int changed) {
        if (changed == 0) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Ticket cannot make this transition");
        }
    }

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
}
