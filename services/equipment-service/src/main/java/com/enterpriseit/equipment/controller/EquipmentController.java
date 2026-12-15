package com.enterpriseit.equipment.controller;

import com.enterpriseit.equipment.dto.EquipmentDtos.*;
import com.enterpriseit.equipment.service.EquipmentException;
import com.enterpriseit.equipment.service.EquipmentService;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/equipment")
class EquipmentController {
    private final EquipmentService service;

    EquipmentController(EquipmentService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    Item create(@Valid @RequestBody NewItem input) {
        return service.create(input);
    }

    @GetMapping
    List<Item> list(@RequestParam UUID companyId) {
        return service.list(companyId);
    }

    @GetMapping("/mine")
    List<Item> mine(@RequestParam UUID companyId, @RequestParam UUID employeeId) {
        return service.assignedTo(companyId, employeeId);
    }

    @PutMapping("/{id}/assignment")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void assign(@PathVariable UUID id, @RequestParam UUID companyId, @Valid @RequestBody Assignment input) {
        service.assign(companyId, id, input);
    }

    @DeleteMapping("/{id}/assignment")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void returnEquipment(@PathVariable UUID id, @RequestParam UUID companyId) {
        service.returnEquipment(companyId, id);
    }

    @GetMapping("/{id}/history")
    List<Event> history(@PathVariable UUID id, @RequestParam UUID companyId) {
        return service.history(companyId, id);
    }

    @ExceptionHandler(EquipmentException.class)
    ProblemDetail handleError(EquipmentException exception) {
        HttpStatus status = switch (exception.kind()) {
            case NOT_FOUND -> HttpStatus.NOT_FOUND;
            case CONFLICT -> HttpStatus.CONFLICT;
            case COMPANY_UNAVAILABLE -> HttpStatus.SERVICE_UNAVAILABLE;
        };
        return ProblemDetail.forStatusAndDetail(status, exception.getMessage());
    }
}
