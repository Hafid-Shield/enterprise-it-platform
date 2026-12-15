package com.enterpriseit.support.controller;

import com.enterpriseit.support.dto.SupportTicketDtos.*;
import com.enterpriseit.support.service.SupportTicketService;
import com.enterpriseit.support.service.WorkflowException;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/support-tickets")
class SupportController {
    private final SupportTicketService service;

    SupportController(SupportTicketService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    Created create(@Valid @RequestBody Report input) {
        return service.create(input);
    }

    @GetMapping
    List<View> list(@RequestParam UUID companyId) {
        return service.list(companyId);
    }

    @GetMapping("/mine")
    List<View> mine(@RequestParam UUID companyId, @RequestParam UUID employeeId) {
        return service.reportedBy(companyId, employeeId);
    }

    @GetMapping("/assigned")
    List<View> assigned(@RequestParam UUID companyId, @RequestParam UUID employeeId) {
        return service.assigned(companyId, employeeId);
    }

    @PutMapping("/{id}/assignment")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void assign(@PathVariable UUID id, @RequestParam UUID companyId, @Valid @RequestBody Assignment input) {
        service.assign(id, companyId, input);
    }

    @PutMapping("/{id}/repair")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void recordRepair(@PathVariable UUID id, @RequestParam UUID companyId, @Valid @RequestBody Repair input) {
        service.recordRepair(id, companyId, input);
    }

    @ExceptionHandler(WorkflowException.class)
    ProblemDetail handleWorkflowError(WorkflowException exception) {
        HttpStatus status = switch (exception.kind()) {
            case EMPLOYEE_NOT_FOUND -> HttpStatus.NOT_FOUND;
            case COMPANY_UNAVAILABLE -> HttpStatus.SERVICE_UNAVAILABLE;
            case CONFLICT -> HttpStatus.CONFLICT;
        };
        return ProblemDetail.forStatusAndDetail(status, exception.getMessage());
    }
}
