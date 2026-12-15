package com.enterpriseit.finance.service;

import com.enterpriseit.finance.dao.Invoice;
import com.enterpriseit.finance.repository.InvoiceRepository;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class InvoiceServiceTest {
    private final UUID companyId = UUID.randomUUID();
    private final UUID orderId = UUID.randomUUID();
    private final Invoice invoice = new Invoice(UUID.randomUUID(), companyId, orderId, "INV-1",
            new BigDecimal("129.95"), "USD", "PENDING", OffsetDateTime.now(), null);
    private final InvoiceRepository records = mock(InvoiceRepository.class);
    private final DirectoryClient directory = mock(DirectoryClient.class);
    private final InvoiceService service = new InvoiceService(records, directory);

    @BeforeEach
    void findInvoice() {
        when(records.findForUpdateByCompanyIdAndId(companyId, invoice.getId())).thenReturn(Optional.of(invoice));
    }

    @ParameterizedTest
    @CsvSource({
        ", USD, true, Purchase order has no agreed total or currency",
        "129.95, , true, Purchase order has no agreed total or currency",
        "130.00, USD, true, Invoice amount and currency must match the purchase order",
        "129.95, EUR, true, Invoice amount and currency must match the purchase order",
        "129.95, USD, false, Delivery must be marked delivered before approval"
    })
    void refusesApproval(BigDecimal total, String currency, boolean delivered, String message) {
        when(directory.requireOrder(companyId, orderId)).thenReturn(new DirectoryClient.Order(orderId, total, currency));
        when(directory.hasDeliveredOrder(companyId, orderId)).thenReturn(delivered);

        var failure = assertThrows(ServiceFailure.class, () -> service.approve(companyId, invoice.getId()));

        assertEquals(ServiceFailure.Kind.CONFLICT, failure.kind());
        assertEquals(message, failure.getMessage());
        assertEquals("PENDING", invoice.getStatus());
    }

    @Test
    void approvesMatchingDeliveredOrder() {
        when(directory.requireOrder(companyId, orderId))
                .thenReturn(new DirectoryClient.Order(orderId, new BigDecimal("129.950"), "USD"));
        when(directory.hasDeliveredOrder(companyId, orderId)).thenReturn(true);

        service.approve(companyId, invoice.getId());

        assertEquals("APPROVED", invoice.getStatus());
    }
}
