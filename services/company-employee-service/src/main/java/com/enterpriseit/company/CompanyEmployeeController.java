package com.enterpriseit.company;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api")
class CompanyEmployeeController {
    private final JdbcClient db;

    CompanyEmployeeController(JdbcClient db) {
        this.db = db;
    }

    @PostMapping("/companies")
    @ResponseStatus(HttpStatus.CREATED)
    Created createCompany(@Valid @RequestBody Name request) {
        UUID id = UUID.randomUUID();
        db.sql("INSERT INTO companies (id, name) VALUES (?, ?)")
                .params(id, request.name().strip()).update();
        return new Created(id);
    }

    @PostMapping("/companies/{companyId}/departments")
    @ResponseStatus(HttpStatus.CREATED)
    Created createDepartment(@PathVariable UUID companyId, @Valid @RequestBody Name request) {
        UUID id = UUID.randomUUID();
        int inserted = db.sql("""
                INSERT INTO departments (company_id, id, name)
                SELECT id, ?, ? FROM companies WHERE id = ?
                """).params(id, request.name().strip(), companyId).update();
        requireRow(inserted, "Company not found");
        return new Created(id);
    }

    @PostMapping("/employees")
    @ResponseStatus(HttpStatus.CREATED)
    Created createEmployee(@Valid @RequestBody NewEmployee request) {
        UUID id = UUID.randomUUID();
        int inserted = db.sql("""
                INSERT INTO employees (id, company_id, department_id, full_name, job_title)
                SELECT ?, company_id, id, ?, ? FROM departments
                WHERE company_id = ? AND id = ?
                """).params(id, request.fullName().strip(), request.jobTitle().strip(),
                        request.companyId(), request.departmentId()).update();
        requireRow(inserted, "Department not found in this company");
        return new Created(id);
    }

    @GetMapping("/employees")
    List<Employee> listEmployees(@RequestParam UUID companyId) {
        return db.sql("""
                SELECT id, department_id, full_name, job_title FROM employees
                WHERE company_id = ? ORDER BY full_name, id
                """).param(companyId).query((row, index) -> new Employee(
                        row.getObject("id", UUID.class),
                        row.getObject("department_id", UUID.class),
                        row.getString("full_name"),
                        row.getString("job_title"))).list();
    }

    @GetMapping("/companies/{companyId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void verifyCompany(@PathVariable UUID companyId) {
        if (db.sql("SELECT id FROM companies WHERE id = ?").param(companyId).query(UUID.class).optional().isEmpty()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Company not found");
        }
    }

    @GetMapping("/companies/{companyId}/employees/{employeeId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void verifyEmployee(@PathVariable UUID companyId, @PathVariable UUID employeeId) {
        if (db.sql("SELECT id FROM employees WHERE company_id = ? AND id = ?")
                .params(companyId, employeeId).query(UUID.class).optional().isEmpty()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Employee not found in this company");
        }
    }

    private static void requireRow(int inserted, String message) {
        if (inserted == 0) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, message);
        }
    }

    record Name(@NotBlank @Size(max = 150) String name) {}
    record Created(UUID id) {}
    record NewEmployee(@NotNull UUID companyId, @NotNull UUID departmentId,
                       @NotBlank @Size(max = 150) String fullName,
                       @NotBlank @Size(max = 150) String jobTitle) {}
    record Employee(UUID id, UUID departmentId, String fullName, String jobTitle) {}
}
