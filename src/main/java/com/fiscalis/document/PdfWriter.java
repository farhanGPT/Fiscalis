package com.fiscalis.document;

import com.lowagie.text.Chunk;
import com.lowagie.text.Document;
import com.lowagie.text.DocumentException;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.util.Map;

/**
 * Small OpenPDF helper that lays out every Fiscalis document the same way:
 * header band, title, a key/value table, optional body text and a footer. A4 page.
 */
public final class PdfWriter {

    private static final Color NAVY = new Color(13, 13, 15);
    private static final Color EMERALD = new Color(11, 43, 255);
    private static final Color MUTED = new Color(100, 116, 139);
    private static final Color BORDER = new Color(226, 232, 240);

    private PdfWriter() { }

    public static byte[] write(String title, Map<String, String> rows, String body, String footer) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        Document doc = new Document(PageSize.A4, 50, 50, 50, 50);
        try {
            com.lowagie.text.pdf.PdfWriter.getInstance(doc, out);
            doc.open();

            Font brand = new Font(Font.HELVETICA, 20, Font.BOLD, EMERALD);
            Font sub = new Font(Font.HELVETICA, 9, Font.NORMAL, MUTED);
            Font titleFont = new Font(Font.HELVETICA, 16, Font.BOLD, NAVY);
            Font keyFont = new Font(Font.HELVETICA, 10, Font.NORMAL, MUTED);
            Font valueFont = new Font(Font.HELVETICA, 11, Font.BOLD, NAVY);
            Font bodyFont = new Font(Font.TIMES_ROMAN, 11, Font.NORMAL, NAVY);

            doc.add(new Paragraph("Fiscalis", brand));
            doc.add(new Paragraph("Federal Board of Revenue - simulated IRIS portal (university project)", sub));
            doc.add(new Paragraph(" "));
            Paragraph t = new Paragraph(title, titleFont);
            t.setSpacingAfter(12);
            doc.add(t);

            PdfPTable table = new PdfPTable(2);
            table.setWidthPercentage(100);
            table.setWidths(new float[] {35, 65});
            for (Map.Entry<String, String> row : rows.entrySet()) {
                table.addCell(cell(new Phrase(row.getKey(), keyFont)));
                table.addCell(cell(new Phrase(row.getValue(), valueFont)));
            }
            doc.add(table);

            if (body != null && !body.isBlank()) {
                Paragraph p = new Paragraph(body, bodyFont);
                p.setSpacingBefore(18);
                p.setLeading(16);
                p.setAlignment(Element.ALIGN_JUSTIFIED);
                doc.add(p);
            }

            Paragraph f = new Paragraph(footer, sub);
            f.setSpacingBefore(30);
            doc.add(new Chunk(" "));
            doc.add(f);
            doc.close();
        } catch (DocumentException e) {
            throw new IllegalStateException("Could not create PDF: " + e.getMessage(), e);
        }
        return out.toByteArray();
    }

    private static PdfPCell cell(Phrase phrase) {
        PdfPCell cell = new PdfPCell(phrase);
        cell.setBorderColor(BORDER);
        cell.setPadding(8);
        return cell;
    }
}
