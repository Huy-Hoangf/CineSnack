package com.cinesnack.payment.service;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.text.Normalizer;
import java.text.NumberFormat;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import com.cinesnack.invoice.entity.Invoice;
import com.google.zxing.oned.Code128Writer;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDType0Font;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

@Component
public class PaymentInvoicePdf {

    private static final Color BLUE = new Color(7, 73, 124);
    private static final Color INK = new Color(23, 37, 54);
    private static final float MARGIN = 52;
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private record Row(String text, float size, Color color, String maVach) {
        Row(String text, float size, Color color) { this(text, size, color, null); }
    }

    public byte[] taoPdf(PaymentConfirmed payment, PaymentEmailDetails details) throws IOException {
        try (var document = new PDDocument();
             var bytes = new ByteArrayOutputStream();
             var fontFile = new ClassPathResource("fonts/NotoSans-Regular.ttf").getInputStream()) {
            var font = PDType0Font.load(document, fontFile);
            int pageNumber = 0;
            for (var invoice : details.invoices()) {
                var rows = new ArrayList<Row>();
                for (Row row : taoCacDong(payment, details, invoice)) {
                    if (row.maVach() != null) rows.add(row);
                    else for (String line : ngatDong(font, row)) rows.add(new Row(line, row.size(), row.color()));
                }
                int index = 0;
                while (index < rows.size()) {
                    pageNumber++;
                    var page = new PDPage(PDRectangle.A4);
                    document.addPage(page);
                    try (var stream = new PDPageContentStream(document, page)) {
                        float y = PDRectangle.A4.getHeight() - MARGIN;
                        veChu(stream, font, new Row("CINESNACK  /  XÁC NHẬN THANH TOÁN", 11, BLUE), y);
                        stream.setStrokingColor(BLUE);
                        stream.moveTo(MARGIN, y - 12);
                        stream.lineTo(PDRectangle.A4.getWidth() - MARGIN, y - 12);
                        stream.stroke();
                        y -= 28;
                        while (index < rows.size()) {
                            Row row = rows.get(index);
                            float leading = row.maVach() == null ? row.size() + 6 : 98;
                            if (y - leading < MARGIN) break;
                            if (row.maVach() == null) veChu(stream, font, row, y - row.size());
                            else maVach(stream, font, row.maVach(), y);
                            y -= leading;
                            index++;
                        }
                        veChu(stream, font, new Row("Trang " + pageNumber, 9, BLUE), 28);
                    }
                }
            }
            document.save(bytes);
            return bytes.toByteArray();
        }
    }

    private List<Row> taoCacDong(PaymentConfirmed payment, PaymentEmailDetails details, Invoice invoice) {
        var rows = new ArrayList<Row>();
        rows.add(new Row("VE".equals(invoice.loai()) ? "Vé xem phim & hóa đơn" : "Phiếu nhận bắp nước", 23, BLUE));
        rows.add(new Row("Mã đơn " + payment.orderCode(), 11, INK));
        rows.add(new Row("Đã thanh toán • Tổng đơn " + dinhDangTien(payment.total()), 12, BLUE));
        boolean tickets = "VE".equals(invoice.loai());
        rows.add(new Row("", 4, INK));
        rows.add(new Row(tickets ? "Hóa đơn vé" : "Hóa đơn bắp nước", 15, BLUE));
        rows.add(new Row("Mã hóa đơn " + invoice.ma() + "  •  " + TIME.format(invoice.phatHanhLuc()), 10, INK));
        for (var item : invoice.dsDong()) {
            rows.add(new Row(item.soLuong() + " × " + item.moTa() + "  •  "
                + dinhDangTien(item.donGia().multiply(BigDecimal.valueOf(item.soLuong()))), 11, INK));
        }
        rows.add(new Row("Số tiền đã thanh toán " + dinhDangTien(invoice.tongTien()), 12, BLUE));
        if (tickets) {
            for (var ticket : details.tickets()) {
                rows.add(new Row("", 5, INK));
                rows.add(new Row(ticket.tenPhim(), 17, BLUE));
                rows.add(new Row(ticket.tenPhong() + " • " + TIME.format(ticket.batDau()), 12, INK));
                rows.add(new Row("GHẾ " + ticket.nhanGhe(), 21, BLUE));
                rows.add(new Row("Mã in vé ghế " + ticket.nhanGhe() + "  •  " + ticket.ma(), 11, INK));
                rows.add(new Row("", 0, INK, ticket.ma()));
                rows.add(new Row("Xuất trình mã tại rạp để in vé hoặc soát vé.", 10, INK));
            }
        } else {
            rows.add(new Row("Mã nhận bắp nước  •  " + invoice.ma(), 11, INK));
            rows.add(new Row("", 0, INK, invoice.ma()));
            rows.add(new Row("Xuất trình mã tại quầy bắp nước để nhận các món trong hóa đơn.", 10, INK));
        }
        return rows;
    }

    private static void maVach(PDPageContentStream stream, PDType0Font font, String code, float y) throws IOException {
        boolean[] modules = new Code128Writer().encode(code);
        float pitch = Math.min(1.2f, (PDRectangle.A4.getWidth() - 2 * MARGIN) / (modules.length + 24));
        float width = (modules.length + 24) * pitch;
        float x = (PDRectangle.A4.getWidth() - width) / 2;
        stream.setNonStrokingColor(Color.WHITE);
        stream.addRect(x, y - 64, width, 66);
        stream.fill();
        stream.setNonStrokingColor(Color.BLACK);
        for (int i = 0; i < modules.length; i++) {
            if (modules[i]) stream.addRect(x + (12 + i) * pitch, y - 60, pitch, 56);
        }
        stream.fill();
        stream.beginText();
        stream.setFont(font, 10);
        stream.newLineAtOffset((PDRectangle.A4.getWidth() - font.getStringWidth(code) * 10 / 1000) / 2, y - 78);
        stream.showText(code);
        stream.endText();
    }

    private static String dinhDangTien(BigDecimal amount) {
        return NumberFormat.getNumberInstance(Locale.forLanguageTag("vi-VN")).format(amount) + " VND";
    }

    private static List<String> ngatDong(PDType0Font font, Row row) throws IOException {
        float maxWidth = PDRectangle.A4.getWidth() - 2 * MARGIN;
        var lines = new ArrayList<String>();
        var current = new StringBuilder();
        float width = 0;
        String text = Normalizer.normalize(row.text(), Normalizer.Form.NFC).replaceAll("\\s+", " ");
        for (int i = 0; i < text.length();) {
            int codePoint = text.codePointAt(i);
            i += Character.charCount(codePoint);
            String glyph = new String(Character.toChars(codePoint));
            float glyphWidth;
            try {
                glyphWidth = font.getStringWidth(glyph);
            } catch (IllegalArgumentException e) {
                glyph = "?";
                glyphWidth = font.getStringWidth(glyph);
            }
            glyphWidth *= row.size() / 1000;
            if (width + glyphWidth > maxWidth) {
                lines.add(current.toString().stripTrailing());
                current.setLength(0);
                width = 0;
            }
            current.append(glyph);
            width += glyphWidth;
        }
        lines.add(current.toString().strip());
        return lines;
    }

    private static void veChu(PDPageContentStream stream, PDType0Font font, Row row, float y) throws IOException {
        stream.beginText();
        stream.setFont(font, row.size());
        stream.setNonStrokingColor(row.color());
        stream.newLineAtOffset(MARGIN, y);
        stream.showText(row.text());
        stream.endText();
    }
}
