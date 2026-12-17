package com.cinesnack.payment.service;

import com.cinesnack.invoice.entity.HoaDon;
import com.google.zxing.oned.Code128Writer;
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
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDType0Font;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

@Component
public class BoTaoPdfHoaDon {

    private static final Color BLUE = new Color(7, 73, 124);
    private static final Color INK = new Color(23, 37, 54);
    private static final float MARGIN = 52;
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private record Dong(
        String text,
        @com.fasterxml.jackson.annotation.JsonProperty("size") float kichThuoc,
        Color color,
        String maVach
    ) {
        Dong(String text, float kichThuoc, Color color) {
            this(text, kichThuoc, color, null);
        }
    }

    public byte[] taoPdf(
        ThanhToanDaXacNhan thanhToan,
        ChiTietThuThanhToan chiTiet
    ) throws IOException {
        try (
            var document = new PDDocument();
            var duLieuByte = new ByteArrayOutputStream();
            var fontFile = new ClassPathResource("fonts/NotoSans-Regular.ttf").getInputStream()
        ) {
            var font = PDType0Font.load(document, fontFile);
            int pageNumber = 0;
            for (var invoice : chiTiet.cacHoaDon()) {
                var cacDong = new ArrayList<Dong>();
                for (Dong dong : taoCacDong(thanhToan, chiTiet, invoice)) {
                    if (dong.maVach() != null) cacDong.add(dong);
                    else for (String dongChiTiet : ngatDong(font, dong))
                        cacDong.add(new Dong(dongChiTiet, dong.kichThuoc(), dong.color()));
                }
                int viTri = 0;
                while (viTri < cacDong.size()) {
                    pageNumber++;
                    var trang = new PDPage(PDRectangle.A4);
                    document.addPage(trang);
                    try (var stream = new PDPageContentStream(document, trang)) {
                        float y = PDRectangle.A4.getHeight() - MARGIN;
                        veChu(
                            stream,
                            font,
                            new Dong("CINESNACK  /  XÁC NHẬN THANH TOÁN", 11, BLUE),
                            y
                        );
                        stream.setStrokingColor(BLUE);
                        stream.moveTo(MARGIN, y - 12);
                        stream.lineTo(PDRectangle.A4.getWidth() - MARGIN, y - 12);
                        stream.stroke();
                        y -= 28;
                        while (viTri < cacDong.size()) {
                            Dong dong = cacDong.get(viTri);
                            float leading = dong.maVach() == null ? dong.kichThuoc() + 6 : 98;
                            if (y - leading < MARGIN) break;
                            if (dong.maVach() == null) veChu(
                                stream,
                                font,
                                dong,
                                y - dong.kichThuoc()
                            );
                            else maVach(stream, font, dong.maVach(), y);
                            y -= leading;
                            viTri++;
                        }
                        veChu(stream, font, new Dong("Trang " + pageNumber, 9, BLUE), 28);
                    }
                }
            }
            document.save(duLieuByte);
            return duLieuByte.toByteArray();
        }
    }

    private List<Dong> taoCacDong(
        ThanhToanDaXacNhan thanhToan,
        ChiTietThuThanhToan chiTiet,
        HoaDon invoice
    ) {
        var cacDong = new ArrayList<Dong>();
        cacDong.add(
            new Dong(
                "VE".equals(invoice.loai()) ? "Vé xem phim & hóa đơn" : "Phiếu nhận bắp nước",
                23,
                BLUE
            )
        );
        cacDong.add(new Dong("Mã đơn " + thanhToan.maDonHang(), 11, INK));
        cacDong.add(
            new Dong("Đã thanh toán • Tổng đơn " + dinhDangTien(thanhToan.tongTien()), 12, BLUE)
        );
        boolean cacVe = "VE".equals(invoice.loai());
        cacDong.add(new Dong("", 4, INK));
        cacDong.add(new Dong(cacVe ? "Hóa đơn vé" : "Hóa đơn bắp nước", 15, BLUE));
        cacDong.add(
            new Dong(
                "Mã hóa đơn " + invoice.ma() + "  •  " + TIME.format(invoice.phatHanhLuc()),
                10,
                INK
            )
        );
        for (var matHang : invoice.dsDong()) {
            cacDong.add(
                new Dong(
                    matHang.soLuong() +
                        " × " +
                        matHang.moTa() +
                        "  •  " +
                        dinhDangTien(
                            matHang.donGia().multiply(BigDecimal.valueOf(matHang.soLuong()))
                        ),
                    11,
                    INK
                )
            );
        }
        cacDong.add(
            new Dong("Số tiền đã thanh toán " + dinhDangTien(invoice.tongTien()), 12, BLUE)
        );
        if (cacVe) {
            for (var ve : chiTiet.cacVe()) {
                cacDong.add(new Dong("", 5, INK));
                cacDong.add(new Dong(ve.tenPhim(), 17, BLUE));
                cacDong.add(new Dong(ve.tenPhong() + " • " + TIME.format(ve.batDau()), 12, INK));
                cacDong.add(new Dong("GHẾ " + ve.nhanGhe(), 21, BLUE));
                cacDong.add(new Dong("Mã in vé ghế " + ve.nhanGhe() + "  •  " + ve.ma(), 11, INK));
                cacDong.add(new Dong("", 0, INK, ve.ma()));
                cacDong.add(new Dong("Xuất trình mã tại rạp để in vé hoặc soát vé.", 10, INK));
            }
        } else {
            cacDong.add(new Dong("Mã nhận bắp nước  •  " + invoice.ma(), 11, INK));
            cacDong.add(new Dong("", 0, INK, invoice.ma()));
            cacDong.add(
                new Dong("Xuất trình mã tại quầy bắp nước để nhận các món trong hóa đơn.", 10, INK)
            );
        }
        return cacDong;
    }

    private static void maVach(
        PDPageContentStream stream,
        PDType0Font font,
        String ma,
        float y
    ) throws IOException {
        boolean[] modules = new Code128Writer().encode(ma);
        float pitch = Math.min(
            1.2f,
            (PDRectangle.A4.getWidth() - 2 * MARGIN) / (modules.length + 24)
        );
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
        stream.newLineAtOffset(
            (PDRectangle.A4.getWidth() - (font.getStringWidth(ma) * 10) / 1000) / 2,
            y - 78
        );
        stream.showText(ma);
        stream.endText();
    }

    private static String dinhDangTien(BigDecimal soTien) {
        return (
            NumberFormat.getNumberInstance(Locale.forLanguageTag("vi-VN")).format(soTien) + " VND"
        );
    }

    private static List<String> ngatDong(PDType0Font font, Dong dong) throws IOException {
        float maxWidth = PDRectangle.A4.getWidth() - 2 * MARGIN;
        var cacDongChiTiet = new ArrayList<String>();
        var hienTai = new StringBuilder();
        float width = 0;
        String text = Normalizer.normalize(dong.text(), Normalizer.Form.NFC).replaceAll(
            "\\s+",
            " "
        );
        for (int i = 0; i < text.length(); ) {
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
            glyphWidth *= dong.kichThuoc() / 1000;
            if (width + glyphWidth > maxWidth) {
                cacDongChiTiet.add(hienTai.toString().stripTrailing());
                hienTai.setLength(0);
                width = 0;
            }
            hienTai.append(glyph);
            width += glyphWidth;
        }
        cacDongChiTiet.add(hienTai.toString().strip());
        return cacDongChiTiet;
    }

    private static void veChu(
        PDPageContentStream stream,
        PDType0Font font,
        Dong dong,
        float y
    ) throws IOException {
        stream.beginText();
        stream.setFont(font, dong.kichThuoc());
        stream.setNonStrokingColor(dong.color());
        stream.newLineAtOffset(MARGIN, y);
        stream.showText(dong.text());
        stream.endText();
    }
}
