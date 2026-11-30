package com.cinesnack.payment.service;

import static org.junit.jupiter.api.Assertions.assertTrue;

import com.cinesnack.booking.entity.Ticket;
import com.cinesnack.invoice.entity.Invoice;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.util.List;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.text.PDFTextStripper;
import org.apache.pdfbox.rendering.PDFRenderer;
import com.google.zxing.BinaryBitmap;
import com.google.zxing.RGBLuminanceSource;
import com.google.zxing.common.HybridBinarizer;
import com.google.zxing.oned.Code128Reader;
import com.google.zxing.ReaderException;
import java.util.HashSet;
import org.junit.jupiter.api.Test;

class PaymentInvoicePdfTest {

    @Test
    void renderedPdfBarcodesDecodeToFullTicketAndPickupCodes() throws Exception {
        var details = details();
        var ticket = details.tickets().get(0);
        String ticketCode = "VE" + "a1b2c3d4".repeat(3) + "1234";
        String pickupCode = "HDB" + "a1b2c3d4".repeat(3) + "123";
        var actual = new PaymentEmailDetails(List.of(details.invoices().get(0),
            new Invoice(2, 1, pickupCode, "BONG_NUOC", "test@example.com", new BigDecimal("34000"),
                details.invoices().get(1).phatHanhLuc(), details.invoices().get(1).dsDong())),
            List.of(new Ticket(ticket.maSo(), ticket.maSuatChieu(), ticket.maGhe(), ticket.nhanGhe(),
                ticketCode, ticket.donGia(), ticket.trangThai(), ticket.tenPhim(), ticket.tenPhong(),
                ticket.batDau(), false)), true);
        byte[] pdf = new PaymentInvoicePdf().render(new PaymentConfirmed("DH123", "test@example.com", new BigDecimal("123000")), actual);
        var decoded = new HashSet<String>();
        try (var document = Loader.loadPDF(pdf)) {
            var renderer = new PDFRenderer(document);
            for (int page = 0; page < document.getNumberOfPages(); page++) {
                var image = renderer.renderImageWithDPI(page, 150);
                int width = image.getWidth(), height = image.getHeight();
                var pixels = image.getRGB(0, 0, width, height, null, 0, width);
                var bitmap = new BinaryBitmap(new HybridBinarizer(new RGBLuminanceSource(width, height, pixels)));
                var reader = new Code128Reader();
                for (int y = 0; y < height; y += 8) {
                    try {
                        decoded.add(reader.decodeRow(y, bitmap.getBlackRow(y, null), null).getText());
                    } catch (ReaderException ignored) {
                        // Most scan lines contain invoice text rather than a barcode.
                    }
                }
            }
        }
        assertTrue(decoded.contains(ticketCode), decoded.toString());
        assertTrue(decoded.contains(pickupCode), decoded.toString());
    }

    @Test
    void printsBothInvoicesAndTheirCodesWithVietnameseText() throws Exception {
        var payment = new PaymentConfirmed("DH123", "test@example.com", new BigDecimal("123000"));
        byte[] pdf = new PaymentInvoicePdf().render(payment, details());
        try (var document = Loader.loadPDF(pdf)) {
            var text = new PDFTextStripper().getText(document);
            for (String expected : List.of("Hóa đơn vé", "Hóa đơn bắp nước", "Bắp rang bơ", "HDV123", "VE123", "HDB123", "Đã thanh toán")) {
                assertTrue(text.contains(expected), text);
            }
        }
    }

    static PaymentEmailDetails details() {
        var time = LocalDateTime.parse("2026-11-26T18:00:00");
        var ticket = new Ticket(1, 1, 1, "A1", "VE123", new BigDecimal("89000"),
            "DA_THANH_TOAN", "Vé xem phim", "Phòng 1", OffsetDateTime.parse("2026-11-26T19:00:00+07:00"), false);
        return new PaymentEmailDetails(
            List.of(
                new Invoice(1, 1, "HDV123", "VE", "test@example.com", new BigDecimal("89000"), time,
                    List.of(new Invoice.Line("VE", "Vé xem phim • Phòng 1 • Ghế A1", 1, new BigDecimal("89000")))),
                new Invoice(2, 1, "HDB123", "BONG_NUOC", "test@example.com", new BigDecimal("34000"), time,
                    List.of(new Invoice.Line("BONG_NUOC", "Bắp rang bơ", 1, new BigDecimal("34000"))))
            ), List.of(ticket), true
        );
    }
}
