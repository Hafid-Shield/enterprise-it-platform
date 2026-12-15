package com.enterpriseit.finance.controller;

import com.enterpriseit.finance.dto.InvoiceDtos.*;
import com.enterpriseit.finance.service.InvoiceService;
import jakarta.validation.Valid;
import java.io.IOException;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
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

    @GetMapping(value = "/{id}/pdf", produces = MediaType.APPLICATION_PDF_VALUE)
    ResponseEntity<byte[]> download(@PathVariable UUID id, @RequestParam UUID companyId) throws IOException {
        View invoice = service.find(companyId, id);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"invoice-" + id + ".pdf\"")
                .header(HttpHeaders.CACHE_CONTROL, "no-store")
                .body(InvoicePdf.render(invoice));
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
