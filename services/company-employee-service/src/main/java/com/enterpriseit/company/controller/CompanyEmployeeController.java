package com.enterpriseit.company.controller;

import com.enterpriseit.company.dto.CompanyEmployeeDtos.*;
import com.enterpriseit.company.service.CompanyEmployeeService;
import com.enterpriseit.company.service.RecordNotFoundException;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
class CompanyEmployeeController {
    private final CompanyEmployeeService service;

    CompanyEmployeeController(CompanyEmployeeService service) {
        this.service = service;
    }

    @PostMapping("/companies")
    @ResponseStatus(HttpStatus.CREATED)
    Created createCompany(@Valid @RequestBody Name request) {
        return service.createCompany(request);
    }

    @PostMapping("/companies/{companyId}/departments")
    @ResponseStatus(HttpStatus.CREATED)
    Created createDepartment(@PathVariable UUID companyId, @Valid @RequestBody Name request) {
        return service.createDepartment(companyId, request);
    }

    @GetMapping("/companies/{companyId}/departments")
    List<DepartmentView> listDepartments(@PathVariable UUID companyId) {
        return service.listDepartments(companyId);
    }

    @PostMapping("/employees")
    @ResponseStatus(HttpStatus.CREATED)
    Created createEmployee(@Valid @RequestBody NewEmployee request) {
        return service.createEmployee(request);
    }

    @PutMapping("/employees/{employeeId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void editEmployee(@RequestParam UUID companyId, @PathVariable UUID employeeId,
                      @Valid @RequestBody EditEmployee input) {
        service.editEmployee(companyId, employeeId, input);
    }

    @PutMapping("/employees/{employeeId}/department")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void moveEmployee(@RequestParam UUID companyId, @PathVariable UUID employeeId,
                      @Valid @RequestBody MoveEmployee input) {
        service.moveEmployee(companyId, employeeId, input);
    }

    @PutMapping("/employees/{employeeId}/deactivation")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void deactivateEmployee(@RequestParam UUID companyId, @PathVariable UUID employeeId) {
        service.deactivateEmployee(companyId, employeeId);
    }

    @GetMapping("/employees")
    List<EmployeeView> listEmployees(@RequestParam UUID companyId) {
        return service.listEmployees(companyId);
    }

    @GetMapping("/companies/{companyId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void verifyCompany(@PathVariable UUID companyId) {
        service.verifyCompany(companyId);
    }

    @GetMapping("/companies/{companyId}/technicians")
    List<TechnicianView> listTechnicians(@PathVariable UUID companyId) {
        return service.listTechnicians(companyId);
    }

    @GetMapping("/companies/{companyId}/technicians/{employeeId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void verifyTechnician(@PathVariable UUID companyId, @PathVariable UUID employeeId) {
        service.verifyTechnician(companyId, employeeId);
    }

    @GetMapping("/companies/{companyId}/support-reporters/{employeeId}")
    ReporterContact supportReporter(@PathVariable UUID companyId, @PathVariable UUID employeeId) {
        return service.supportReporter(companyId, employeeId);
    }

    @GetMapping("/companies/{companyId}/employees/{employeeId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void verifyEmployee(@PathVariable UUID companyId, @PathVariable UUID employeeId) {
        service.verifyEmployee(companyId, employeeId);
    }

    @GetMapping("/companies/{companyId}/employees/{employeeId}/activity")
    boolean isEmployeeActive(@PathVariable UUID companyId, @PathVariable UUID employeeId) {
        return service.isEmployeeActive(companyId, employeeId);
    }

    @ExceptionHandler(RecordNotFoundException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    void handleMissingRecord(RecordNotFoundException exception) {}
}
