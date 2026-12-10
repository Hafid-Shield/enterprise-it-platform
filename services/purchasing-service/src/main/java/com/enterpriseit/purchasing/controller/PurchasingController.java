package com.enterpriseit.purchasing.controller;

import com.enterpriseit.purchasing.dto.PurchaseRequestDtos.*;
import com.enterpriseit.purchasing.service.PurchaseRequestService;
import com.enterpriseit.purchasing.service.WorkflowException;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/purchase-requests")
class PurchasingController {
    private final PurchaseRequestService service;

    PurchasingController(PurchaseRequestService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    View create(@Valid @RequestBody NewRequest input) {
        return service.create(input);
    }

    @GetMapping
    List<View> list(@RequestParam UUID companyId) {
        return service.list(companyId);
    }

    @GetMapping("/mine")
    List<View> mine(@RequestParam UUID companyId, @RequestParam UUID employeeId) {
        return service.mine(companyId, employeeId);
    }

    @PutMapping("/{id}/decision")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void decide(@PathVariable UUID id, @RequestParam UUID companyId, @Valid @RequestBody Decision input) {
        service.decide(id, companyId, input);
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
