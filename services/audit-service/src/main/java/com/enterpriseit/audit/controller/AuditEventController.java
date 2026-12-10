package com.enterpriseit.audit.controller;

import com.enterpriseit.audit.dto.AuditEventDtos.*;
import com.enterpriseit.audit.service.AuditEventService;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/audit-events")
class AuditEventController {
    private final AuditEventService service;

    AuditEventController(AuditEventService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    View create(@Valid @RequestBody Create input) {
        return service.create(input);
    }

    @GetMapping
    List<View> list(@RequestParam UUID companyId) {
        return service.list(companyId);
    }

}
