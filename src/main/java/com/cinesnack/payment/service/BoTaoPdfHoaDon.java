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

    private static final Color MAU_XANH = new Color(7, 73, 124);
    private static final Color MAU_MUC = new Color(23, 37, 54);
    private static final float LE_TRANG = 52;
    private static final DateTimeFormatter DINH_DANG_GIO = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private record Dong(
        String noiDungDong,
        @com.fasterxml.jackson.annotation.JsonProperty("size") float kichThuoc,
        Color mauChu,
        String maVach
    ) {
        Dong(String noiDungDong, float kichThuoc, Color mauChu) {
            this(noiDungDong, kichThuoc, mauChu, null);
        }
    }

    public byte[] taoPdf(
        ThanhToanDaXacNhan thanhToan,
        ChiTietThuThanhToan chiTiet
    ) throws IOException {
        try (
            var taiLieu = new PDDocument();
            var duLieuByte = new ByteArrayOutputStream();
            var tepPhongChu = new ClassPathResource("fonts/NotoSans-Regular.ttf").getInputStream()
        ) {
            var phongChu = PDType0Font.load(taiLieu, tepPhongChu);
            int soTrang = 0;
            for (var hoaDonHienTai : chiTiet.cacHoaDon()) {
                var cacDong = new ArrayList<Dong>();
                for (Dong dong : taoCacDong(thanhToan, chiTiet, hoaDonHienTai)) {
                    if (dong.maVach() != null) cacDong.add(dong);
                    else for (String dongChiTiet : ngatDong(phongChu, dong))
                        cacDong.add(new Dong(dongChiTiet, dong.kichThuoc(), dong.mauChu()));
                }
                int viTri = 0;
                while (viTri < cacDong.size()) {
                    soTrang++;
                    var trang = new PDPage(PDRectangle.A4);
                    taiLieu.addPage(trang);
                    try (var luongGhi = new PDPageContentStream(taiLieu, trang)) {
                        float y = PDRectangle.A4.getHeight() - LE_TRANG;
                        veChu(
                            luongGhi,
                            phongChu,
                            new Dong("CINESNACK  /  XÁC NHẬN THANH TOÁN", 11, MAU_XANH),
                            y
                        );
                        luongGhi.setStrokingColor(MAU_XANH);
                        luongGhi.moveTo(LE_TRANG, y - 12);
                        luongGhi.lineTo(PDRectangle.A4.getWidth() - LE_TRANG, y - 12);
                        luongGhi.stroke();
                        y -= 28;
                        while (viTri < cacDong.size()) {
                            Dong dong = cacDong.get(viTri);
                            float khoangDong = dong.maVach() == null ? dong.kichThuoc() + 6 : 98;
                            if (y - khoangDong < LE_TRANG) break;
                            if (dong.maVach() == null) veChu(
                                luongGhi,
                                phongChu,
                                dong,
                                y - dong.kichThuoc()
                            );
                            else maVach(luongGhi, phongChu, dong.maVach(), y);
                            y -= khoangDong;
                            viTri++;
                        }
                        veChu(luongGhi, phongChu, new Dong("Trang " + soTrang, 9, MAU_XANH), 28);
                    }
                }
            }
            taiLieu.save(duLieuByte);
            return duLieuByte.toByteArray();
        }
    }

    private List<Dong> taoCacDong(
        ThanhToanDaXacNhan thanhToan,
        ChiTietThuThanhToan chiTiet,
        HoaDon hoaDonHienTai
    ) {
        var cacDong = new ArrayList<Dong>();
        cacDong.add(
            new Dong(
                "VE".equals(hoaDonHienTai.loai()) ? "Vé xem phim & hóa đơn" : "Phiếu nhận bắp nước",
                23,
                MAU_XANH
            )
        );
        cacDong.add(new Dong("Mã đơn " + thanhToan.maDonHang(), 11, MAU_MUC));
        cacDong.add(
            new Dong("Đã thanh toán • Tổng đơn " + dinhDangTien(thanhToan.tongTien()), 12, MAU_XANH)
        );
        boolean cacVe = "VE".equals(hoaDonHienTai.loai());
        cacDong.add(new Dong("", 4, MAU_MUC));
        cacDong.add(new Dong(cacVe ? "Hóa đơn vé" : "Hóa đơn bắp nước", 15, MAU_XANH));
        cacDong.add(
            new Dong(
                "Mã hóa đơn " + hoaDonHienTai.ma() + "  •  " + DINH_DANG_GIO.format(hoaDonHienTai.phatHanhLuc()),
                10,
                MAU_MUC
            )
        );
        for (var matHang : hoaDonHienTai.dsDong()) {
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
                    MAU_MUC
                )
            );
        }
        cacDong.add(
            new Dong("Số tiền đã thanh toán " + dinhDangTien(hoaDonHienTai.tongTien()), 12, MAU_XANH)
        );
        if (cacVe) {
            for (var ve : chiTiet.cacVe()) {
                cacDong.add(new Dong("", 5, MAU_MUC));
                cacDong.add(new Dong(ve.tenPhim(), 17, MAU_XANH));
                cacDong.add(new Dong(ve.tenPhong() + " • " + DINH_DANG_GIO.format(ve.batDau()), 12, MAU_MUC));
                cacDong.add(new Dong("GHẾ " + ve.nhanGhe(), 21, MAU_XANH));
                cacDong.add(new Dong("Mã in vé ghế " + ve.nhanGhe() + "  •  " + ve.ma(), 11, MAU_MUC));
                cacDong.add(new Dong("", 0, MAU_MUC, ve.ma()));
                cacDong.add(new Dong("Xuất trình mã tại rạp để in vé hoặc soát vé.", 10, MAU_MUC));
            }
        } else {
            cacDong.add(new Dong("Mã nhận bắp nước  •  " + hoaDonHienTai.ma(), 11, MAU_MUC));
            cacDong.add(new Dong("", 0, MAU_MUC, hoaDonHienTai.ma()));
            cacDong.add(
                new Dong("Xuất trình mã tại quầy bắp nước để nhận các món trong hóa đơn.", 10, MAU_MUC)
            );
        }
        return cacDong;
    }

    private static void maVach(
        PDPageContentStream luongGhi,
        PDType0Font phongChu,
        String ma,
        float y
    ) throws IOException {
        boolean[] cacVach = new Code128Writer().encode(ma);
        float buocVach = Math.min(
            1.2f,
            (PDRectangle.A4.getWidth() - 2 * LE_TRANG) / (cacVach.length + 24)
        );
        float chieuRong = (cacVach.length + 24) * buocVach;
        float x = (PDRectangle.A4.getWidth() - chieuRong) / 2;
        luongGhi.setNonStrokingColor(Color.WHITE);
        luongGhi.addRect(x, y - 64, chieuRong, 66);
        luongGhi.fill();
        luongGhi.setNonStrokingColor(Color.BLACK);
        for (int i = 0; i < cacVach.length; i++) {
            if (cacVach[i]) luongGhi.addRect(x + (12 + i) * buocVach, y - 60, buocVach, 56);
        }
        luongGhi.fill();
        luongGhi.beginText();
        luongGhi.setFont(phongChu, 10);
        luongGhi.newLineAtOffset(
            (PDRectangle.A4.getWidth() - (phongChu.getStringWidth(ma) * 10) / 1000) / 2,
            y - 78
        );
        luongGhi.showText(ma);
        luongGhi.endText();
    }

    private static String dinhDangTien(BigDecimal soTien) {
        return (
            NumberFormat.getNumberInstance(Locale.forLanguageTag("vi-VN")).format(soTien) + " VND"
        );
    }

    private static List<String> ngatDong(PDType0Font phongChu, Dong dong) throws IOException {
        float rongToiDa = PDRectangle.A4.getWidth() - 2 * LE_TRANG;
        var cacDongChiTiet = new ArrayList<String>();
        var hienTai = new StringBuilder();
        float chieuRong = 0;
        String noiDungDong = Normalizer.normalize(dong.noiDungDong(), Normalizer.Form.NFC).replaceAll(
            "\\s+",
            " "
        );
        for (int i = 0; i < noiDungDong.length(); ) {
            int maKyTu = noiDungDong.codePointAt(i);
            i += Character.charCount(maKyTu);
            String kyTu = new String(Character.toChars(maKyTu));
            float rongKyTu;
            try {
                rongKyTu = phongChu.getStringWidth(kyTu);
            } catch (IllegalArgumentException e) {
                kyTu = "?";
                rongKyTu = phongChu.getStringWidth(kyTu);
            }
            rongKyTu *= dong.kichThuoc() / 1000;
            if (chieuRong + rongKyTu > rongToiDa) {
                cacDongChiTiet.add(hienTai.toString().stripTrailing());
                hienTai.setLength(0);
                chieuRong = 0;
            }
            hienTai.append(kyTu);
            chieuRong += rongKyTu;
        }
        cacDongChiTiet.add(hienTai.toString().strip());
        return cacDongChiTiet;
    }

    private static void veChu(
        PDPageContentStream luongGhi,
        PDType0Font phongChu,
        Dong dong,
        float y
    ) throws IOException {
        luongGhi.beginText();
        luongGhi.setFont(phongChu, dong.kichThuoc());
        luongGhi.setNonStrokingColor(dong.mauChu());
        luongGhi.newLineAtOffset(LE_TRANG, y);
        luongGhi.showText(dong.noiDungDong());
        luongGhi.endText();
    }
}
