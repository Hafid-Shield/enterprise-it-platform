package com.enterpriseit.finance.controller;

import com.enterpriseit.finance.dto.InvoiceDtos.View;
import java.io.IOException;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.text.PDFTextStripper;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertTrue;

class InvoicePdfTest {
    @Test
    void rendersSavedInvoiceAndPaymentDetails() throws IOException {
        var orderId = UUID.randomUUID();
        var invoice = new View(UUID.randomUUID(), orderId, "INV-2026-52", new BigDecimal("129.95"),
                "USD", "PAID", OffsetDateTime.parse("2026-12-10T11:00:00Z"),
                OffsetDateTime.parse("2026-12-12T10:00:00Z"));

        try (var pdf = Loader.loadPDF(InvoicePdf.render(invoice))) {
            String text = new PDFTextStripper().getText(pdf);
            assertTrue(text.contains("INV-2026-52"));
            assertTrue(text.contains(orderId.toString()));
            assertTrue(text.contains("129.95 USD"));
            assertTrue(text.contains("Status: PAID"));
            assertTrue(text.contains("Paid: 2026-12-12"));
        }
    }
}
