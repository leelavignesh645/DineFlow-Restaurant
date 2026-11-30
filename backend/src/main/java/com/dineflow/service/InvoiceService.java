package com.dineflow.service;

import com.dineflow.entity.*;
import com.dineflow.enums.Role;
import com.dineflow.exception.ApiException;
import com.dineflow.repository.OrderRepository;
import com.lowagie.text.Document;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.FontFactory;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.format.DateTimeFormatter;

@Service
@RequiredArgsConstructor
public class InvoiceService {
    private final OrderRepository orders;

    @Transactional(readOnly = true)
    public byte[] pdf(User viewer, Long orderId) {
        RestaurantOrder o = orders.findById(orderId).orElseThrow(() -> ApiException.notFound("Order not found"));
        boolean staff = viewer.getRole() != Role.CUSTOMER;
        if (!staff && !o.getUser().getId().equals(viewer.getId())) throw ApiException.notFound("Order not found");
        if (o.isAwaitingPayment()) throw ApiException.bad("The invoice is available after payment");

        try {
            Document doc = new Document(PageSize.A4, 40, 40, 40, 40);
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            PdfWriter.getInstance(doc, out);
            doc.open();

            Font title = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 22);
            Font bold = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 10);
            Font normal = FontFactory.getFont(FontFactory.HELVETICA, 10);

            doc.add(new Paragraph("DineFlow", title));
            doc.add(new Paragraph("TAX INVOICE", bold));
            doc.add(new Paragraph(" "));
            doc.add(new Paragraph("Invoice no: DF-" + o.getId(), normal));
            doc.add(new Paragraph("Date: " + o.getCreatedAt().format(DateTimeFormatter.ofPattern("dd MMM yyyy, HH:mm")), normal));
            doc.add(new Paragraph("Customer: " + o.getUser().getName() + " (" + o.getUser().getEmail() + ")", normal));
            doc.add(new Paragraph("Order type: " + o.getOrderType()
                    + (o.getAddress() != null ? " - " + o.getAddress() : ""), normal));
            doc.add(new Paragraph("Payment: " + o.getPaymentMethod() + " (" + o.getPaymentStatus() + ")", normal));
            doc.add(new Paragraph(" "));

            PdfPTable t = new PdfPTable(new float[]{5, 1, 2, 2});
            t.setWidthPercentage(100);
            for (String h : new String[]{"Item", "Qty", "Price", "Amount"}) t.addCell(cell(h, bold, Element.ALIGN_LEFT, true));
            for (OrderItem i : o.getItems()) {
                BigDecimal amount = i.getPrice().multiply(BigDecimal.valueOf(i.getQuantity()));
                t.addCell(cell(i.getFoodName(), normal, Element.ALIGN_LEFT, false));
                t.addCell(cell(String.valueOf(i.getQuantity()), normal, Element.ALIGN_RIGHT, false));
                t.addCell(cell(rs(i.getPrice()), normal, Element.ALIGN_RIGHT, false));
                t.addCell(cell(rs(amount), normal, Element.ALIGN_RIGHT, false));
            }
            doc.add(t);
            doc.add(new Paragraph(" "));

            PdfPTable sum = new PdfPTable(new float[]{6, 2});
            sum.setWidthPercentage(60);
            sum.setHorizontalAlignment(Element.ALIGN_RIGHT);
            row(sum, "Subtotal", rs(o.getSubtotal()), normal);
            if (o.getDiscount() != null && o.getDiscount().signum() > 0)
                row(sum, "Discount" + (o.getCouponCode() != null ? " (" + o.getCouponCode() + ")" : ""), "- " + rs(o.getDiscount()), normal);
            row(sum, "Tax (5%)", rs(o.getTax()), normal);
            row(sum, "Delivery", rs(o.getDeliveryFee()), normal);
            row(sum, "TOTAL", rs(o.getTotal()), bold);
            doc.add(sum);

            doc.add(new Paragraph(" "));
            doc.add(new Paragraph("Thank you for ordering with DineFlow!", normal));
            doc.close();
            return out.toByteArray();
        } catch (Exception e) {
            throw new IllegalStateException("Could not build the invoice", e);
        }
    }

    private static String rs(BigDecimal v) {
        return "Rs. " + (v == null ? BigDecimal.ZERO : v).setScale(2, RoundingMode.HALF_UP);
    }

    private static PdfPCell cell(String text, Font font, int align, boolean header) {
        PdfPCell c = new PdfPCell(new Phrase(text, font));
        c.setHorizontalAlignment(align);
        c.setPadding(5);
        if (header) c.setBackgroundColor(new java.awt.Color(235, 235, 235));
        return c;
    }

    private static void row(PdfPTable t, String label, String value, Font font) {
        PdfPCell a = new PdfPCell(new Phrase(label, font));
        a.setBorder(PdfPCell.NO_BORDER);
        PdfPCell b = new PdfPCell(new Phrase(value, font));
        b.setBorder(PdfPCell.NO_BORDER);
        b.setHorizontalAlignment(Element.ALIGN_RIGHT);
        t.addCell(a);
        t.addCell(b);
    }
}
