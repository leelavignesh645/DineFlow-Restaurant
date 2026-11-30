package com.dineflow.service;

import com.dineflow.dto.response.ReportTable;
import com.lowagie.text.Document;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.FontFactory;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.Rectangle;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import java.io.ByteArrayOutputStream;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

public final class PdfExporter {
    private PdfExporter() {}

    public static byte[] table(ReportTable t) {
        try {
            Rectangle size = t.headers().size() > 6 ? PageSize.A4.rotate() : PageSize.A4;
            Document doc = new Document(size, 30, 30, 30, 30);
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            PdfWriter.getInstance(doc, out);
            doc.open();

            Font title = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 16);
            Font small = FontFactory.getFont(FontFactory.HELVETICA, 9);
            Font bold = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 9);

            doc.add(new Paragraph("DineFlow - " + t.title(), title));
            doc.add(new Paragraph("Generated " + LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd MMM yyyy, HH:mm")), small));
            doc.add(new Paragraph(" "));

            PdfPTable table = new PdfPTable(t.headers().size());
            table.setWidthPercentage(100);
            table.setHeaderRows(1);
            for (String h : t.headers()) {
                PdfPCell c = new PdfPCell(new Phrase(h, bold));
                c.setBackgroundColor(new java.awt.Color(235, 235, 235));
                c.setPadding(4);
                table.addCell(c);
            }
            for (List<Object> row : t.rows()) {
                for (Object v : row) {
                    PdfPCell c = new PdfPCell(new Phrase(String.valueOf(v), small));
                    c.setPadding(4);
                    if (v instanceof Number) c.setHorizontalAlignment(Element.ALIGN_RIGHT);
                    table.addCell(c);
                }
            }
            doc.add(table);
            doc.close();
            return out.toByteArray();
        } catch (Exception e) {
            throw new IllegalStateException("Could not build the PDF", e);
        }
    }
}
