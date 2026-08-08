package com.roomly.invoice.service;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.text.NumberFormat;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

import org.springframework.stereotype.Component;

import com.lowagie.text.Document;
import com.lowagie.text.DocumentException;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import com.roomly.invoice.model.Invoice;
import com.roomly.invoice.model.InvoiceItem;
import com.roomly.invoice.model.InvoiceStatus;

/**
 * Builds the PDF from the frozen invoice row — never from live booking or room
 * prices — so a downloaded copy always matches what was issued.
 */
@Component
public class InvoicePdfGenerator {

    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("dd MMM yyyy", Locale.ENGLISH);
    private static final DateTimeFormatter DATETIME_FORMAT =
            DateTimeFormatter.ofPattern("dd MMM yyyy HH:mm", Locale.ENGLISH);
    private static final Locale ID_LOCALE = Locale.forLanguageTag("id-ID");

    private static final Color BRAND = new Color(15, 76, 92);
    private static final Color MUTED = new Color(100, 116, 139);
    private static final Color LINE = new Color(226, 232, 240);
    private static final Color HEADER_BG = new Color(241, 245, 249);

    public byte[] generate(Invoice invoice) {
        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Document document = new Document(PageSize.A4, 48, 48, 48, 48);
            PdfWriter.getInstance(document, out);
            document.open();

            addHeader(document, invoice);
            addDivider(document);
            addParties(document, invoice);
            addStaySummary(document, invoice);
            addLineItems(document, invoice);
            addTotals(document, invoice);
            addFooter(document, invoice);

            document.close();
            return out.toByteArray();
        } catch (Exception ex) {
            throw new IllegalStateException(
                    "Failed to generate PDF for invoice " + invoice.getInvoiceNumber() + ": " + ex.getMessage(),
                    ex);
        }
    }

    private void addHeader(Document document, Invoice invoice) throws DocumentException {
        Font brandFont = font(22, Font.BOLD, BRAND);
        Font titleFont = font(16, Font.BOLD, Color.DARK_GRAY);

        Paragraph brand = new Paragraph("Roomly", brandFont);
        brand.setSpacingAfter(2f);
        document.add(brand);

        Paragraph subtitle = new Paragraph("Hotel booking invoice", font(9, Font.NORMAL, MUTED));
        subtitle.setSpacingAfter(10f);
        document.add(subtitle);

        Paragraph title = new Paragraph("INVOICE", titleFont);
        title.setSpacingAfter(10f);
        document.add(title);

        PdfPTable meta = new PdfPTable(new float[] { 1f, 1f });
        meta.setWidthPercentage(100);
        meta.setSpacingAfter(6f);
        meta.addCell(labelValue("Invoice number", invoice.getInvoiceNumber()));
        meta.addCell(labelValue("Invoice date", formatDate(invoice.getInvoiceDate())));
        meta.addCell(labelValue("Status", invoice.getStatus().name()));
        meta.addCell(labelValue("Booking", invoice.getBookingCode()));
        document.add(meta);

        if (invoice.getStatus() == InvoiceStatus.VOID || invoice.getStatus() == InvoiceStatus.REFUNDED) {
            Font stampFont = font(11, Font.BOLD, new Color(185, 28, 28));
            Paragraph stamp = new Paragraph(
                    invoice.getStatus() == InvoiceStatus.VOID
                            ? "VOID — this invoice is no longer payable"
                            : "REFUNDED — payment for this invoice has been returned",
                    stampFont);
            stamp.setSpacingBefore(6f);
            stamp.setSpacingAfter(4f);
            document.add(stamp);
        }
    }

    private void addParties(Document document, Invoice invoice) throws DocumentException {
        PdfPTable parties = new PdfPTable(new float[] { 1f, 1f });
        parties.setWidthPercentage(100);
        parties.setSpacingBefore(10f);
        parties.setSpacingAfter(14f);

        parties.addCell(sectionCell("Bill to",
                textOrDash(invoice.getCustomerName()),
                textOrDash(invoice.getCustomerEmail()),
                "User #" + invoice.getUserId()));

        parties.addCell(sectionCell("Hotel",
                textOrDash(invoice.getHotelName()),
                textOrDash(invoice.getRoomName()),
                "Hotel #" + invoice.getHotelId()));

        document.add(parties);
    }

    private void addStaySummary(Document document, Invoice invoice) throws DocumentException {
        PdfPTable stay = new PdfPTable(new float[] { 1f, 1f, 1f });
        stay.setWidthPercentage(100);
        stay.setSpacingAfter(16f);

        stay.addCell(labelValue("Check-in", formatDate(invoice.getCheckInDate())));
        stay.addCell(labelValue("Check-out", formatDate(invoice.getCheckOutDate())));
        stay.addCell(labelValue("Nights", String.valueOf(invoice.getNightsCount())));

        if (invoice.getPaymentCode() != null) {
            stay.addCell(labelValue("Payment", invoice.getPaymentCode()));
            stay.addCell(labelValue("Method", textOrDash(invoice.getPaymentMethod())));
            stay.addCell(labelValue("Paid at",
                    invoice.getPaidAt() == null ? "-" : invoice.getPaidAt().format(DATETIME_FORMAT)));
        }

        document.add(stay);
    }

    private void addLineItems(Document document, Invoice invoice) throws DocumentException {
        PdfPTable table = new PdfPTable(new float[] { 4.5f, 1.2f, 2f, 2f });
        table.setWidthPercentage(100);
        table.setSpacingBefore(2f);
        table.setSpacingAfter(10f);

        table.addCell(headerCell("Description"));
        table.addCell(headerCell("Qty"));
        table.addCell(headerCell("Unit price"));
        table.addCell(headerCell("Amount"));

        if (invoice.getItems() == null || invoice.getItems().isEmpty()) {
            PdfPCell empty = new PdfPCell(new Phrase("No line items", font(9, Font.ITALIC, MUTED)));
            empty.setColspan(4);
            empty.setPadding(8f);
            empty.setBorderColor(LINE);
            table.addCell(empty);
        } else {
            for (InvoiceItem item : invoice.getItems()) {
                table.addCell(bodyCell(item.getDescription(), Element.ALIGN_LEFT));
                table.addCell(bodyCell(formatQty(item.getQuantity()), Element.ALIGN_RIGHT));
                table.addCell(bodyCell(money(invoice.getCurrency(), item.getUnitPrice()), Element.ALIGN_RIGHT));
                table.addCell(bodyCell(money(invoice.getCurrency(), item.getAmount()), Element.ALIGN_RIGHT));
            }
        }

        document.add(table);
    }

    private void addTotals(Document document, Invoice invoice) throws DocumentException {
        PdfPTable totals = new PdfPTable(new float[] { 3f, 1.5f });
        totals.setWidthPercentage(48);
        totals.setHorizontalAlignment(Element.ALIGN_RIGHT);
        totals.setSpacingBefore(4f);
        totals.setSpacingAfter(8f);

        totals.addCell(totalLabel("Subtotal"));
        totals.addCell(totalValue(money(invoice.getCurrency(), invoice.getSubtotalAmount()), false));
        totals.addCell(totalLabel("Tax"));
        totals.addCell(totalValue(money(invoice.getCurrency(), invoice.getTaxAmount()), false));
        totals.addCell(totalLabel("Service fee"));
        totals.addCell(totalValue(money(invoice.getCurrency(), invoice.getServiceFeeAmount()), false));
        totals.addCell(totalLabel("Discount"));
        totals.addCell(totalValue(money(invoice.getCurrency(), invoice.getDiscountAmount()), false));
        totals.addCell(totalLabel("Total"));
        totals.addCell(totalValue(money(invoice.getCurrency(), invoice.getTotalAmount()), true));

        document.add(totals);
    }

    private void addFooter(Document document, Invoice invoice) throws DocumentException {
        addDivider(document);

        Font footerFont = font(8, Font.NORMAL, MUTED);
        Paragraph snapshot = new Paragraph(
                "This document is a snapshot of the charges for booking "
                        + invoice.getBookingCode()
                        + ". Amounts do not change if room prices are updated later.",
                footerFont);
        snapshot.setSpacingBefore(12f);
        snapshot.setSpacingAfter(6f);
        document.add(snapshot);

        if (invoice.getVoidReason() != null && !invoice.getVoidReason().isBlank()) {
            document.add(new Paragraph("Void reason: " + invoice.getVoidReason(), footerFont));
        }

        String issued = invoice.getIssuedAt() != null
                ? invoice.getIssuedAt().format(DATETIME_FORMAT)
                : LocalDateTime.now().format(DATETIME_FORMAT);
        Paragraph generated = new Paragraph(
                "Generated by Roomly • " + invoice.getInvoiceNumber() + " • " + issued,
                footerFont);
        generated.setSpacingBefore(8f);
        document.add(generated);
    }

    private void addDivider(Document document) throws DocumentException {
        PdfPTable line = new PdfPTable(1);
        line.setWidthPercentage(100);
        line.setSpacingBefore(4f);
        line.setSpacingAfter(4f);
        PdfPCell cell = new PdfPCell();
        cell.setFixedHeight(1.2f);
        cell.setBorder(PdfPCell.NO_BORDER);
        cell.setBackgroundColor(LINE);
        line.addCell(cell);
        document.add(line);
    }

    private PdfPCell labelValue(String label, String value) {
        Phrase phrase = new Phrase();
        phrase.add(new Phrase(label + "\n", font(8, Font.NORMAL, MUTED)));
        phrase.add(new Phrase(value == null ? "-" : value, font(10, Font.BOLD, Color.DARK_GRAY)));
        PdfPCell cell = new PdfPCell(phrase);
        cell.setBorder(PdfPCell.NO_BORDER);
        cell.setPaddingBottom(8f);
        return cell;
    }

    private PdfPCell sectionCell(String title, String... lines) {
        Phrase phrase = new Phrase();
        phrase.add(new Phrase(title + "\n", font(8, Font.BOLD, MUTED)));
        for (String line : lines) {
            phrase.add(new Phrase(line + "\n", font(10, Font.NORMAL, Color.DARK_GRAY)));
        }
        PdfPCell cell = new PdfPCell(phrase);
        cell.setBorderColor(LINE);
        cell.setPadding(10f);
        cell.setBackgroundColor(HEADER_BG);
        return cell;
    }

    private PdfPCell headerCell(String text) {
        PdfPCell cell = new PdfPCell(new Phrase(text, font(9, Font.BOLD, Color.WHITE)));
        cell.setBackgroundColor(BRAND);
        cell.setPadding(7f);
        cell.setHorizontalAlignment(Element.ALIGN_CENTER);
        cell.setBorderColor(BRAND);
        return cell;
    }

    private PdfPCell bodyCell(String text, int align) {
        PdfPCell cell = new PdfPCell(new Phrase(text, font(9, Font.NORMAL, Color.DARK_GRAY)));
        cell.setPadding(7f);
        cell.setHorizontalAlignment(align);
        cell.setBorderColor(LINE);
        return cell;
    }

    private PdfPCell totalLabel(String text) {
        PdfPCell cell = new PdfPCell(new Phrase(text, font(9, Font.NORMAL, MUTED)));
        cell.setBorder(PdfPCell.NO_BORDER);
        cell.setPadding(4f);
        cell.setHorizontalAlignment(Element.ALIGN_RIGHT);
        return cell;
    }

    private PdfPCell totalValue(String text, boolean emphasize) {
        Font f = emphasize ? font(11, Font.BOLD, BRAND) : font(9, Font.BOLD, Color.DARK_GRAY);
        PdfPCell cell = new PdfPCell(new Phrase(text, f));
        cell.setBorder(PdfPCell.NO_BORDER);
        cell.setPadding(4f);
        cell.setHorizontalAlignment(Element.ALIGN_RIGHT);
        return cell;
    }

    private Font font(int size, int style, Color color) {
        return new Font(Font.HELVETICA, size, style, color);
    }

    private String formatDate(java.time.LocalDate date) {
        return date == null ? "-" : date.format(DATE_FORMAT);
    }

    private String formatQty(BigDecimal quantity) {
        if (quantity == null) {
            return "0";
        }
        return quantity.stripTrailingZeros().toPlainString();
    }

    private String money(String currency, BigDecimal amount) {
        BigDecimal value = amount == null ? BigDecimal.ZERO : amount;
        String code = currency == null || currency.isBlank() ? "IDR" : currency.trim().toUpperCase();
        NumberFormat format = NumberFormat.getNumberInstance(ID_LOCALE);
        if ("IDR".equals(code)) {
            format.setMinimumFractionDigits(0);
            format.setMaximumFractionDigits(0);
        } else {
            format.setMinimumFractionDigits(2);
            format.setMaximumFractionDigits(2);
        }
        return code + " " + format.format(value);
    }

    private String textOrDash(String value) {
        return value == null || value.isBlank() ? "-" : value;
    }
}
