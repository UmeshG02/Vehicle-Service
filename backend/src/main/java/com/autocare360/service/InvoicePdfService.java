package com.autocare360.service;

import com.autocare360.entity.Invoice;
import com.autocare360.entity.InvoiceItem;
import com.lowagie.text.*;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import org.springframework.stereotype.Service;

import java.awt.Color;
import java.io.ByteArrayOutputStream;

@Service
public class InvoicePdfService {

    private static final Color NAVY = new Color(15, 23, 42);
    private static final Color BLUE = new Color(37, 99, 235);
    private static final Color SLATE_BG = new Color(241, 245, 249);
    private static final Color BORDER = new Color(203, 213, 225);

    public byte[] generateInvoicePdf(Invoice invoice) {
        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Document doc = new Document(PageSize.A4, 36, 36, 36, 36);
            PdfWriter.getInstance(doc, out);
            doc.open();

            Font brandFont = new Font(Font.HELVETICA, 20, Font.BOLD, NAVY);
            Font subFont = new Font(Font.HELVETICA, 9, Font.NORMAL, Color.DARK_GRAY);
            Font sectionFont = new Font(Font.HELVETICA, 10, Font.BOLD, NAVY);
            Font bodyFont = new Font(Font.HELVETICA, 9, Font.NORMAL, Color.BLACK);
            Font boldFont = new Font(Font.HELVETICA, 9, Font.BOLD, NAVY);
            Font headerFont = new Font(Font.HELVETICA, 9, Font.BOLD, Color.WHITE);
            Font totalFont = new Font(Font.HELVETICA, 11, Font.BOLD, BLUE);

            // Header Banner
            PdfPTable header = new PdfPTable(2);
            header.setWidthPercentage(100);
            header.setWidths(new float[]{60f, 40f});

            PdfPCell brandCell = new PdfPCell();
            brandCell.setBorder(Rectangle.NO_BORDER);
            brandCell.addElement(new Paragraph("AutoCare360", brandFont));
            brandCell.addElement(new Paragraph(invoice.getServiceCenterName(), boldFont));
            brandCell.addElement(new Paragraph(invoice.getServiceCenterAddress(), subFont));
            brandCell.addElement(new Paragraph("Phone: " + invoice.getServiceCenterPhone(), subFont));
            if (invoice.getServiceCenterTaxId() != null && !invoice.getServiceCenterTaxId().isBlank()) {
                brandCell.addElement(new Paragraph("Tax ID: " + invoice.getServiceCenterTaxId(), subFont));
            }
            header.addCell(brandCell);

            PdfPCell invMeta = new PdfPCell();
            invMeta.setBorder(Rectangle.NO_BORDER);
            invMeta.setHorizontalAlignment(Element.ALIGN_RIGHT);
            Paragraph invTitle = new Paragraph("TAX INVOICE", new Font(Font.HELVETICA, 16, Font.BOLD, BLUE));
            invTitle.setAlignment(Element.ALIGN_RIGHT);
            invMeta.addElement(invTitle);
            invMeta.addElement(rightAligned("Invoice #: " + invoice.getInvoiceNumber(), boldFont));
            invMeta.addElement(rightAligned("Service Ref: " + invoice.getServiceRequest().getRequestNumber(), bodyFont));
            invMeta.addElement(rightAligned("Invoice Date: " + invoice.getInvoiceDate(), bodyFont));
            invMeta.addElement(rightAligned("Payment Status: " + invoice.getPaymentStatus().name().replace('_', ' '), boldFont));
            header.addCell(invMeta);

            doc.add(header);
            doc.add(spacer(14));

            // Customer & Vehicle info box
            PdfPTable parties = new PdfPTable(2);
            parties.setWidthPercentage(100);
            parties.setWidths(new float[]{50f, 50f});

            PdfPCell custCell = boxCell(SLATE_BG);
            custCell.addElement(new Paragraph("BILL TO", sectionFont));
            custCell.addElement(new Paragraph(invoice.getCustomer().getFullName(), boldFont));
            custCell.addElement(new Paragraph(invoice.getCustomer().getEmail(), bodyFont));
            custCell.addElement(new Paragraph(invoice.getCustomer().getMobileNumber(), bodyFont));
            parties.addCell(custCell);

            PdfPCell vehCell = boxCell(SLATE_BG);
            vehCell.addElement(new Paragraph("VEHICLE DETAILS", sectionFont));
            vehCell.addElement(new Paragraph(invoice.getVehicle().getManufacturer() + " " + invoice.getVehicle().getModel(), boldFont));
            vehCell.addElement(new Paragraph("Reg No: " + invoice.getVehicle().getRegistrationNumber(), bodyFont));
            vehCell.addElement(new Paragraph("Odometer: " + invoice.getServiceRequest().getCurrentMileage() + " km", bodyFont));
            parties.addCell(vehCell);

            doc.add(parties);
            doc.add(spacer(16));

            // Line items table
            PdfPTable itemsTable = new PdfPTable(6);
            itemsTable.setWidthPercentage(100);
            itemsTable.setWidths(new float[]{12f, 38f, 8f, 14f, 12f, 16f});

            String[] cols = {"Type", "Description", "Qty", "Unit Price", "Tax %", "Total (INR)"};
            for (String c : cols) {
                PdfPCell hc = new PdfPCell(new Phrase(c, headerFont));
                hc.setBackgroundColor(NAVY);
                hc.setPadding(6);
                hc.setBorderColor(NAVY);
                itemsTable.addCell(hc);
            }

            for (InvoiceItem item : invoice.getItems()) {
                itemsTable.addCell(tableCell(item.getItemType(), bodyFont, Element.ALIGN_LEFT));
                itemsTable.addCell(tableCell(item.getDescription(), bodyFont, Element.ALIGN_LEFT));
                itemsTable.addCell(tableCell(String.valueOf(item.getQuantity()), bodyFont, Element.ALIGN_CENTER));
                itemsTable.addCell(tableCell(item.getUnitPrice().toPlainString(), bodyFont, Element.ALIGN_RIGHT));
                itemsTable.addCell(tableCell(item.getTaxRate().toPlainString() + "%", bodyFont, Element.ALIGN_RIGHT));
                itemsTable.addCell(tableCell(item.getLineTotal().add(item.getTaxAmount()).toPlainString(), boldFont, Element.ALIGN_RIGHT));
            }
            doc.add(itemsTable);
            doc.add(spacer(14));

            // Totals summary
            PdfPTable totals = new PdfPTable(2);
            totals.setWidthPercentage(46);
            totals.setHorizontalAlignment(Element.ALIGN_RIGHT);
            totals.setWidths(new float[]{55f, 45f});

            addTotalRow(totals, "Labor Charges", invoice.getLaborCharges().toPlainString(), bodyFont);
            addTotalRow(totals, "Spare Parts", invoice.getPartsCharges().toPlainString(), bodyFont);
            addTotalRow(totals, "Additional Charges", invoice.getAdditionalCharges().toPlainString(), bodyFont);
            addTotalRow(totals, "Discount", "-" + invoice.getDiscountAmount().toPlainString(), bodyFont);
            addTotalRow(totals, "Subtotal", invoice.getSubtotal().toPlainString(), boldFont);
            addTotalRow(totals, "Total Tax", invoice.getTaxAmount().toPlainString(), bodyFont);
            addTotalRow(totals, "Grand Total (INR)", invoice.getGrandTotal().toPlainString(), totalFont);
            addTotalRow(totals, "Amount Paid", invoice.getAmountPaid().toPlainString(), bodyFont);
            addTotalRow(totals, "Outstanding Balance", invoice.getOutstandingAmount().toPlainString(), boldFont);
            doc.add(totals);

            if (invoice.getNotes() != null && !invoice.getNotes().isBlank()) {
                doc.add(spacer(16));
                doc.add(new Paragraph("Notes:", sectionFont));
                doc.add(new Paragraph(invoice.getNotes(), bodyFont));
            }

            doc.add(spacer(24));
            Paragraph footer = new Paragraph(
                    "Thank you for choosing AutoCare360. This is a computer-generated invoice. "
                            + "Recorded offline/simulated payments are clearly marked in payment history.",
                    new Font(Font.HELVETICA, 8, Font.ITALIC, Color.GRAY));
            footer.setAlignment(Element.ALIGN_CENTER);
            doc.add(footer);

            doc.close();
            return out.toByteArray();
        } catch (Exception e) {
            throw new IllegalStateException("Failed to generate invoice PDF", e);
        }
    }

    private Paragraph rightAligned(String text, Font font) {
        Paragraph p = new Paragraph(text, font);
        p.setAlignment(Element.ALIGN_RIGHT);
        return p;
    }

    private Paragraph spacer(float h) {
        Paragraph p = new Paragraph(" ");
        p.setSpacingBefore(h / 2f);
        p.setSpacingAfter(h / 2f);
        return p;
    }

    private PdfPCell boxCell(Color bg) {
        PdfPCell cell = new PdfPCell();
        cell.setBackgroundColor(bg);
        cell.setBorderColor(BORDER);
        cell.setPadding(8);
        return cell;
    }

    private PdfPCell tableCell(String text, Font font, int align) {
        PdfPCell cell = new PdfPCell(new Phrase(text, font));
        cell.setPadding(5);
        cell.setBorderColor(BORDER);
        cell.setHorizontalAlignment(align);
        return cell;
    }

    private void addTotalRow(PdfPTable table, String label, String value, Font font) {
        PdfPCell lc = new PdfPCell(new Phrase(label, font));
        lc.setBorder(Rectangle.BOTTOM);
        lc.setBorderColor(BORDER);
        lc.setPadding(4);
        PdfPCell vc = new PdfPCell(new Phrase(value, font));
        vc.setBorder(Rectangle.BOTTOM);
        vc.setBorderColor(BORDER);
        vc.setHorizontalAlignment(Element.ALIGN_RIGHT);
        vc.setPadding(4);
        table.addCell(lc);
        table.addCell(vc);
    }
}
