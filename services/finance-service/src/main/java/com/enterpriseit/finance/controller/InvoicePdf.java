package com.enterpriseit.finance.controller;

import com.enterpriseit.finance.dto.InvoiceDtos.View;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts.FontName;

final class InvoicePdf {
    private InvoicePdf() {}

    static byte[] render(View invoice) throws IOException {
        try (var document = new PDDocument(); var output = new ByteArrayOutputStream()) {
            var page = new PDPage();
            document.addPage(page);
            try (var text = new PDPageContentStream(document, page)) {
                text.beginText();
                text.setFont(new PDType1Font(FontName.HELVETICA_BOLD), 22);
                text.newLineAtOffset(55, 730);
                text.showText("Enterprise IT - Invoice record");
                text.setFont(new PDType1Font(FontName.COURIER), 12);
                text.setLeading(22);
                text.newLine();
                text.newLine();
                String number = invoice.invoiceNumber().replaceAll("[^ -~]", "?");
                line(text, "Invoice number:");
                for (int start = 0; start < number.length(); start += 60) {
                    line(text, number.substring(start, Math.min(start + 60, number.length())));
                }
                line(text, "Purchase order: " + invoice.orderId());
                line(text, "Total: " + invoice.amount().toPlainString() + " " + invoice.currency());
                line(text, "Status: " + invoice.status());
                line(text, "Recorded: " + invoice.createdAt().toLocalDate());
                if (invoice.paidAt() != null) {
                    line(text, "Paid: " + invoice.paidAt().toLocalDate());
                }
                text.endText();
            }
            document.save(output);
            return output.toByteArray();
        }
    }

    private static void line(PDPageContentStream text, String value) throws IOException {
        text.showText(value);
        text.newLine();
    }
}
