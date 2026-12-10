package com.meterflow.service;

import com.meterflow.domain.Invoice;
import com.meterflow.domain.Customer;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;

import org.springframework.stereotype.Service;

@Service
public class InvoicePdfService {

    private String safe(String value) {
        if (value == null) return "";
        return value.replaceAll("[^\\x20-\\x7E]", "?");
    }

    private void text(PDPageContentStream cs, String value,
                      float x, float y, float size,
                      PDType1Font font) throws IOException {
        cs.beginText();
        cs.setFont(font, size);
        cs.newLineAtOffset(x, y);
        cs.showText(safe(value));
        cs.endText();
    }

    public byte[] generate(Invoice invoice, Customer customer) {
        try (PDDocument document = new PDDocument();
             ByteArrayOutputStream output = new ByteArrayOutputStream()) {

            PDPage page = new PDPage(PDRectangle.A4);
            document.addPage(page);

            PDType1Font regular = new PDType1Font(
                Standard14Fonts.FontName.HELVETICA
            );
            PDType1Font bold = new PDType1Font(
                Standard14Fonts.FontName.HELVETICA_BOLD
            );

            try (PDPageContentStream cs =
                 new PDPageContentStream(document, page)) {

                // Header
                cs.setNonStrokingColor(0.0941f, 0.2549f, 0.2039f);
                cs.addRect(0, 730, 595, 112);
                cs.fill();

                cs.setNonStrokingColor(1.0f, 1.0f, 1.0f);
                text(cs, "METERFLOW", 48,
                     797, 25, bold);
                text(cs, "USAGE-BASED BILLING CONTROL CENTRE",
                     48, 778, 9, regular);

                text(cs, "TAX INVOICE", 420, 797, 16, bold);
                text(cs, "Invoice #" + invoice.getId(),
                     420, 778, 10, regular);

                // Invoice details
                cs.setNonStrokingColor(35, 45, 45);
                text(cs, "BILL TO", 48, 690, 10, bold);
                text(cs, customer.getName(), 48, 669, 13, bold);
                text(cs, customer.getEmail(), 48, 650, 10, regular);

                text(cs, "INVOICE DETAILS", 350, 690, 10, bold);
                text(cs, "Invoice ID: " + invoice.getId(),
                     350, 669, 10, regular);
                text(cs, "Billing Period: " + invoice.getPeriodKey(),
                     350, 650, 10, regular);

                String date = invoice.getCreatedAt()
                    .atZone(ZoneOffset.UTC)
                    .format(DateTimeFormatter.ofPattern(
                        "dd MMM yyyy 'UTC'"
                    ));

                text(cs, "Generated: " + date,
                     350, 631, 10, regular);

                // Table header
                cs.setNonStrokingColor(237, 244, 240);
                cs.addRect(48, 570, 499, 35);
                cs.fill();

                cs.setNonStrokingColor(35, 55, 48);
                text(cs, "DESCRIPTION", 62, 583, 10, bold);
                text(cs, "AMOUNT", 445, 583, 10, bold);

                // Invoice amount
                cs.setNonStrokingColor(40, 50, 45);
                text(cs, "Usage-based billing charges",
                     62, 542, 11, regular);
                text(cs, invoice.getCurrency() + " " +
                     invoice.getSubtotal().toPlainString(),
                     445, 542, 10, regular);

                cs.setStrokingColor(220, 225, 220);
                cs.moveTo(48, 520);
                cs.lineTo(547, 520);
                cs.stroke();

                text(cs, "Subtotal", 350, 490, 11, regular);
                text(cs, invoice.getCurrency() + " " +
                     invoice.getSubtotal().toPlainString(),
                     445, 490, 10, regular);

                text(cs, "Tax", 350, 466, 11, regular);
                text(cs, invoice.getCurrency() + " " +
                     invoice.getTax().toPlainString(),
                     445, 466, 10, regular);

                // Grand total
                cs.setNonStrokingColor(0.0941f, 0.2549f, 0.2039f);
                cs.addRect(330, 410, 217, 37);
                cs.fill();

                cs.setNonStrokingColor(1.0f, 1.0f, 1.0f);
                text(cs, "GRAND TOTAL", 343, 424, 11, bold);
                text(cs, invoice.getCurrency() + " " +
                     invoice.getTotal().toPlainString(),
                     455, 424, 10, bold);

                // Footer
                cs.setNonStrokingColor(0.3529f, 0.3922f, 0.3725f);
                text(cs, "Invoice Status: " + invoice.getStatus(),
                     48, 340, 10, regular);
                text(cs, "Generated by MeterFlow Billing System",
                     48, 80, 10, regular);
                text(cs, "Thank you for your business.",
                     48, 62, 9, regular);
            }

            document.save(output);
            return output.toByteArray();

        } catch (IOException e) {
            throw new IllegalStateException(
                "Unable to generate invoice PDF", e
            );
        }
    }
}
