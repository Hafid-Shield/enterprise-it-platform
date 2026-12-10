package com.enterpriseit.supplier.controller;

import com.enterpriseit.supplier.dto.SupplierDtos.*;
import com.enterpriseit.supplier.service.SupplierService;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/suppliers")
class SupplierController {
    private final SupplierService service;

    SupplierController(SupplierService service) {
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

    @GetMapping("/{id}/orders")
    List<OrderView> orders(@PathVariable UUID id, @RequestParam UUID companyId) {
        return service.orders(companyId, id);
    }
}
