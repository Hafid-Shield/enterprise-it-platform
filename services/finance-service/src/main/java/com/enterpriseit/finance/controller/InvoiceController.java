package com.enterpriseit.finance.controller;

import com.enterpriseit.finance.dto.InvoiceDtos.*;
import com.enterpriseit.finance.service.InvoiceService;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/invoices")
class InvoiceController {
    private final InvoiceService service;

    InvoiceController(InvoiceService service) {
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

    @PutMapping("/{id}/approval")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void approve(@PathVariable UUID id, @RequestParam UUID companyId) {
        service.approve(companyId, id);
    }

    @PutMapping("/{id}/payment")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void pay(@PathVariable UUID id, @RequestParam UUID companyId) {
        service.pay(companyId, id);
    }
}
