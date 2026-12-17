package com.cinesnack.payment.service;

import static org.junit.jupiter.api.Assertions.assertTrue;

import com.cinesnack.booking.entity.Ve;
import com.cinesnack.invoice.entity.HoaDon;
import com.google.zxing.BinaryBitmap;
import com.google.zxing.RGBLuminanceSource;
import com.google.zxing.ReaderException;
import com.google.zxing.common.HybridBinarizer;
import com.google.zxing.oned.Code128Reader;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.util.HashSet;
import java.util.List;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.rendering.PDFRenderer;
import org.apache.pdfbox.text.PDFTextStripper;
import org.junit.jupiter.api.Test;

class BoTaoPdfHoaDonKiemThu {

    @Test
    void maVachPdfGiaiDuocDayDuMaVeVaMaNhanBapNuoc() throws Exception {
        var chiTiet = chiTiet();
        var ve = chiTiet.cacVe().get(0);
        String ticketCode = "VE" + "a1b2c3d4".repeat(3) + "1234";
        String pickupCode = "HDB" + "a1b2c3d4".repeat(3) + "123";
        var actual = new ChiTietThuThanhToan(
            List.of(
                chiTiet.cacHoaDon().get(0),
                new HoaDon(
                    2,
                    1,
                    pickupCode,
                    "BONG_NUOC",
                    "test@example.com",
                    new BigDecimal("34000"),
                    chiTiet.cacHoaDon().get(1).phatHanhLuc(),
                    chiTiet.cacHoaDon().get(1).dsDong()
                )
            ),
            List.of(
                new Ve(
                    ve.maSo(),
                    ve.maSuatChieu(),
                    ve.maGhe(),
                    ve.nhanGhe(),
                    ticketCode,
                    ve.donGia(),
                    ve.trangThai(),
                    ve.tenPhim(),
                    ve.tenPhong(),
                    ve.batDau(),
                    false
                )
            ),
            true
        );
        byte[] pdf = new BoTaoPdfHoaDon().taoPdf(
            new ThanhToanDaXacNhan("DH123", "test@example.com", new BigDecimal("123000")),
            actual
        );
        var decoded = new HashSet<String>();
        try (var document = Loader.loadPDF(pdf)) {
            var renderer = new PDFRenderer(document);
            for (int trang = 0; trang < document.getNumberOfPages(); trang++) {
                var anh = renderer.renderImageWithDPI(trang, 150);
                int width = anh.getWidth(),
                    height = anh.getHeight();
                var pixels = anh.getRGB(0, 0, width, height, null, 0, width);
                var bitmap = new BinaryBitmap(
                    new HybridBinarizer(new RGBLuminanceSource(width, height, pixels))
                );
                var reader = new Code128Reader();
                for (int y = 0; y < height; y += 8) {
                    try {
                        decoded.add(
                            reader.decodeRow(y, bitmap.getBlackRow(y, null), null).getText()
                        );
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
    void inHaiHoaDonVaMaKemChuTiengViet() throws Exception {
        var thanhToan = new ThanhToanDaXacNhan(
            "DH123",
            "test@example.com",
            new BigDecimal("123000")
        );
        byte[] pdf = new BoTaoPdfHoaDon().taoPdf(thanhToan, chiTiet());
        try (var document = Loader.loadPDF(pdf)) {
            var text = new PDFTextStripper().getText(document);
            for (String expected : List.of(
                "Hóa đơn vé",
                "Hóa đơn bắp nước",
                "Bắp rang bơ",
                "HDV123",
                "VE123",
                "HDB123",
                "Đã thanh toán"
            )) {
                assertTrue(text.contains(expected), text);
            }
        }
    }

    static ChiTietThuThanhToan chiTiet() {
        var time = LocalDateTime.parse("2026-11-26T18:00:00");
        var ve = new Ve(
            1,
            1,
            1,
            "A1",
            "VE123",
            new BigDecimal("89000"),
            "DA_THANH_TOAN",
            "Vé xem phim",
            "Phòng 1",
            OffsetDateTime.parse("2026-11-26T19:00:00+07:00"),
            false
        );
        return new ChiTietThuThanhToan(
            List.of(
                new HoaDon(
                    1,
                    1,
                    "HDV123",
                    "VE",
                    "test@example.com",
                    new BigDecimal("89000"),
                    time,
                    List.of(
                        new HoaDon.DongDichVu(
                            "VE",
                            "Vé xem phim • Phòng 1 • Ghế A1",
                            1,
                            new BigDecimal("89000")
                        )
                    )
                ),
                new HoaDon(
                    2,
                    1,
                    "HDB123",
                    "BONG_NUOC",
                    "test@example.com",
                    new BigDecimal("34000"),
                    time,
                    List.of(
                        new HoaDon.DongDichVu(
                            "BONG_NUOC",
                            "Bắp rang bơ",
                            1,
                            new BigDecimal("34000")
                        )
                    )
                )
            ),
            List.of(ve),
            true
        );
    }
}
