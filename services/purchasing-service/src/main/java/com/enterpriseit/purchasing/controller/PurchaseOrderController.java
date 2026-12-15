package com.enterpriseit.purchasing.controller;

import com.enterpriseit.purchasing.dto.PurchaseOrderDtos.CreateOrder;
import com.enterpriseit.purchasing.dto.PurchaseOrderDtos.OrderView;
import com.enterpriseit.purchasing.dto.PurchaseOrderDtos.Pricing;
import com.enterpriseit.purchasing.service.OrderException;
import com.enterpriseit.purchasing.service.PurchaseOrderService;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/purchase-orders")
class PurchaseOrderController {
    private final PurchaseOrderService service;

    PurchaseOrderController(PurchaseOrderService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    OrderView create(@Valid @RequestBody CreateOrder input) {
        return service.create(input);
    }

    @PutMapping("/{id}/pricing")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void recordPricing(@PathVariable UUID id, @RequestParam UUID companyId, @Valid @RequestBody Pricing input) {
        service.recordPricing(companyId, id, input);
    }

    @GetMapping
    List<OrderView> list(@RequestParam UUID companyId) {
        return service.list(companyId);
    }

    @ExceptionHandler(OrderException.class)
    ProblemDetail handleOrderError(OrderException exception) {
        return ProblemDetail.forStatusAndDetail(
                exception.isConflict() ? HttpStatus.CONFLICT : HttpStatus.NOT_FOUND, exception.getMessage());
    }
}
