package com.enterpriseit.finance.service;

import com.enterpriseit.finance.dao.Invoice;
import com.enterpriseit.finance.dto.InvoiceDtos.*;
import com.enterpriseit.finance.repository.InvoiceRepository;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class InvoiceService {
    private final InvoiceRepository records;
    private final DirectoryClient directory;

    public InvoiceService(InvoiceRepository records, DirectoryClient directory) {
        this.records = records;
        this.directory = directory;
    }

    @Transactional
    public View create(Create input) {
        directory.requireOrder(input.companyId(), input.orderId());
        try {
            return view(records.saveAndFlush(new Invoice(UUID.randomUUID(), input.companyId(), input.orderId(), input.invoiceNumber().strip(),
                input.amount(), input.currency(), "PENDING", now(), null)));
        } catch (DataIntegrityViolationException exception) {
            throw new ServiceFailure(ServiceFailure.Kind.CONFLICT, "A matching record already exists");
        }
    }

    public List<View> list(UUID companyId) {
        return records.findAllByCompanyIdOrderByCreatedAtDescIdAsc(companyId).stream().map(InvoiceService::view).toList();
    }

    @Transactional
    public void approve(UUID companyId, UUID id) {
        Invoice item = records.findByCompanyIdAndId(companyId, id)
                .orElseThrow(() -> new ServiceFailure(ServiceFailure.Kind.NOT_FOUND, "Invoice not found"));
        if (!"PENDING".equals(item.getStatus())) {
            throw new ServiceFailure(ServiceFailure.Kind.CONFLICT, "Invalid invoice status");
        }
        item.transition("APPROVED", now());
    }

    @Transactional
    public void pay(UUID companyId, UUID id) {
        Invoice item = records.findByCompanyIdAndId(companyId, id)
                .orElseThrow(() -> new ServiceFailure(ServiceFailure.Kind.NOT_FOUND, "Invoice not found"));
        if (!"APPROVED".equals(item.getStatus())) {
            throw new ServiceFailure(ServiceFailure.Kind.CONFLICT, "Invalid invoice status");
        }
        item.transition("PAID", now());
    }

    private static View view(Invoice item) {
        return new View(item.getId(), item.getOrderId(), item.getInvoiceNumber(), item.getAmount(), item.getCurrency(), item.getStatus(), item.getCreatedAt(), item.getPaidAt());
    }

    private static OffsetDateTime now() {
        return OffsetDateTime.now(ZoneOffset.UTC);
    }
}
