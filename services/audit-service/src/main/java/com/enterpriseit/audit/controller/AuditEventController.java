package com.enterpriseit.audit.controller;

import com.enterpriseit.audit.dto.AuditEventDtos.*;
import com.enterpriseit.audit.service.AuditEventService;
import jakarta.validation.Valid;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.server.ResponseStatusException;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/audit-events")
class AuditEventController {
    private final AuditEventService service;

    private final byte[] ingestKey;

    AuditEventController(AuditEventService service, @Value("${enterprise.audit.ingest-key}") String ingestKey) {
        this.service = service;
        this.ingestKey = ingestKey.getBytes(StandardCharsets.UTF_8);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void create(@RequestHeader(name = "X-Audit-Ingest-Key", defaultValue = "") String key,
                @Valid @RequestBody Create input) {
        if (ingestKey.length == 0 || !MessageDigest.isEqual(ingestKey, key.getBytes(StandardCharsets.UTF_8))) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
        service.create(input);
    }

    @GetMapping
    List<View> list(@RequestParam UUID companyId) {
        return service.list(companyId);
    }

}
