package com.enterpriseit.notification.controller;

import com.enterpriseit.notification.dto.NotificationDtos.*;
import com.enterpriseit.notification.service.NotificationService;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/notifications")
class NotificationController {
    private final NotificationService service;

    NotificationController(NotificationService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    View create(@Valid @RequestBody Create input) {
        return service.create(input);
    }

    @GetMapping
    List<View> list(@RequestParam UUID companyId, @RequestParam UUID employeeId) {
        return service.list(companyId, employeeId);
    }

    @PutMapping("/{id}/read")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void markRead(@PathVariable UUID id, @RequestParam UUID companyId, @RequestParam UUID employeeId) {
        service.markRead(companyId, id, employeeId);
    }
}
