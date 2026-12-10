package com.enterpriseit.equipment;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/equipment")
class EquipmentController {
    private final JdbcClient db;
    private final RestClient company;

    EquipmentController(JdbcClient db, RestClient.Builder builder,
                        @Value("${company-service.url}") String companyUrl) {
        this.db = db;
        this.company = builder.baseUrl(companyUrl).build();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    Item create(@Valid @RequestBody NewItem input) {
        verifyCompanyRecord("/api/companies/{id}", input.companyId());
        Item item = new Item(UUID.randomUUID(), input.assetTag().strip(), input.name().strip(), null);
        try {
            db.sql("INSERT INTO equipment (id, company_id, asset_tag, name) VALUES (?, ?, ?, ?)")
                    .params(item.id(), input.companyId(), item.assetTag(), item.name()).update();
        } catch (DuplicateKeyException exception) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Asset tag already exists");
        }
        return item;
    }

    @GetMapping
    List<Item> list(@RequestParam UUID companyId) {
        return db.sql("""
                SELECT id, asset_tag AS assetTag, name, employee_id AS employeeId
                FROM equipment WHERE company_id = ? ORDER BY asset_tag
                """).param(companyId).query(Item.class).list();
    }

    @PutMapping("/{id}/assignment")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void assign(@PathVariable UUID id, @RequestParam UUID companyId,
                @Valid @RequestBody Assignment assignment) {
        verifyCompanyRecord("/api/companies/{companyId}/employees/{employeeId}",
                companyId, assignment.employeeId());
        update("""
                WITH assigned AS (
                    UPDATE equipment SET employee_id = ?
                    WHERE company_id = ? AND id = ? AND employee_id IS NULL
                    RETURNING id, employee_id
                )
                INSERT INTO equipment_events (equipment_id, employee_id, action)
                SELECT id, employee_id, 'ASSIGNED' FROM assigned
                """, assignment.employeeId(), companyId, id);
    }

    @DeleteMapping("/{id}/assignment")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void returnEquipment(@PathVariable UUID id, @RequestParam UUID companyId) {
        update("""
                WITH previous AS MATERIALIZED (
                    SELECT id, employee_id FROM equipment
                    WHERE company_id = ? AND id = ? AND employee_id IS NOT NULL
                    FOR UPDATE
                ), returned AS (
                    UPDATE equipment SET employee_id = NULL
                    FROM previous WHERE equipment.id = previous.id
                    RETURNING equipment.id, previous.employee_id
                )
                INSERT INTO equipment_events (equipment_id, employee_id, action)
                SELECT id, employee_id, 'RETURNED' FROM returned
                """, companyId, id);
    }

    @GetMapping("/{id}/history")
    List<EquipmentEvent> history(@PathVariable UUID id, @RequestParam UUID companyId) {
        if (db.sql("SELECT id FROM equipment WHERE company_id = ? AND id = ?")
                .params(companyId, id).query(UUID.class).optional().isEmpty()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Equipment not found");
        }
        return db.sql("""
                SELECT event.employee_id AS employeeId, event.action, event.occurred_at AS occurredAt
                FROM equipment_events event JOIN equipment item ON item.id = event.equipment_id
                WHERE item.company_id = ? AND item.id = ?
                ORDER BY event.sequence_id DESC
                """).params(companyId, id).query(EquipmentEvent.class).list();
    }

    record EquipmentEvent(UUID employeeId, String action, java.time.OffsetDateTime occurredAt) {}

    private void update(String sql, Object... parameters) {
        if (db.sql(sql).params(parameters).update() == 0) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Equipment unavailable for this operation");
        }
    }

    private void verifyCompanyRecord(String path, Object... ids) {
        try {
            company.get().uri(path, ids).retrieve().toBodilessEntity();
        } catch (HttpClientErrorException.NotFound exception) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Company or employee not found");
        } catch (RestClientException exception) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Company service unavailable");
        }
    }

    record NewItem(@NotNull UUID companyId, @NotBlank @Size(max = 80) String assetTag,
                   @NotBlank @Size(max = 150) String name) {}
    record Assignment(@NotNull UUID employeeId) {}
    record Item(UUID id, String assetTag, String name, UUID employeeId) {}
}
