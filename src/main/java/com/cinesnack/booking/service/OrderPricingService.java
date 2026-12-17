package com.cinesnack.booking.service;

import com.cinesnack.discount.DiscountRepository;
import com.cinesnack.booking.dto.CreateOrderRequest;
import com.cinesnack.booking.entity.*;
import com.cinesnack.booking.repository.OrderRepository;
import com.cinesnack.catalog.dto.RoomManagement;
import com.cinesnack.catalog.repository.BookingCatalogRepository;
import java.math.BigDecimal;
import java.time.*;
import java.time.temporal.ChronoUnit;
import java.util.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class OrderPricingService {
    private final OrderRepository khoDonHang;
    private final BookingCatalogRepository danhMucDatVe;
    private final Clock dongHo;
    private final DiscountRepository khoGiamGia;

    public OrderPricingService(OrderRepository khoDonHang, BookingCatalogRepository danhMucDatVe, Clock dongHo,
            DiscountRepository khoGiamGia) {
        this.khoDonHang = khoDonHang;
        this.danhMucDatVe = danhMucDatVe;
        this.dongHo = dongHo;
        this.khoGiamGia = khoGiamGia;
    }

    record FoodLine(
            Long maSanPham,
            Long maCombo,
            BookingCatalogRepository.Food matHang,
            int soLuong) {
    }

    record PricedCart(Map<Long, BigDecimal> dsGhe, List<FoodLine> food,
            LocalDateTime now, LocalDateTime expiresAt, BigDecimal subtotal) {
    }

    public OrderService.Quote xemTruoc(CreateOrderRequest yeuCau) {
        return xemTruocUuDai(yeuCau, null);
    }

    public OrderService.Quote xemTruocUuDai(CreateOrderRequest yeuCau, Long maNguoiDung) {
        return tinhUuDai(yeuCau, tinhGiaGioHang(yeuCau), false, maNguoiDung);
    }

    OrderService.Quote tinhUuDai(CreateOrderRequest yeuCau, PricedCart gioHang,
            boolean khoaLuot, Long maNguoiDung) {
        var hang = maNguoiDung == null ? null : khoDonHang.layHangThanhVien(maNguoiDung);
        BigDecimal tongTien = gioHang.subtotal();
        BigDecimal giamThanhVien = hang == null ? BigDecimal.ZERO
                : tinhGiamThanhVien(tongTien,
                        hang.phanTramGiam(), hang.giamToiDa());
        String maGiamGia = yeuCau.maGiamGia() == null ? null : yeuCau.maGiamGia().toUpperCase(Locale.ROOT);
        BigDecimal giamVoucher = maGiamGia == null ? BigDecimal.ZERO
                : khoGiamGia.tinhGiamGia(maGiamGia,
                        tongTien, gioHang.now(), khoaLuot, maNguoiDung, hang == null ? null : hang.tongChiTieu());
        // Neu bang nhau, uu tien thanh vien de khong tieu hao voucher.
        boolean dungVoucher = giamVoucher.compareTo(giamThanhVien) > 0;
        BigDecimal tienGiam = dungVoucher ? giamVoucher : giamThanhVien;
        String nguonUuDai = dungVoucher ? "VOUCHER" : tienGiam.signum() > 0 ? "THANH_VIEN" : "KHONG";
        return new OrderService.Quote(tongTien, tienGiam, tongTien.subtract(tienGiam),
                dungVoucher ? maGiamGia : null, hang == null ? null : hang.maHang(), nguonUuDai);
    }

    static BigDecimal tinhGiamThanhVien(BigDecimal tongTien, BigDecimal phanTram, BigDecimal giamToiDa) {
        return tongTien.multiply(phanTram).movePointLeft(2)
                .setScale(0, java.math.RoundingMode.DOWN).min(giamToiDa)
                .min(tongTien.subtract(BigDecimal.ONE).max(BigDecimal.ZERO));
    }

    PricedCart tinhGiaGioHang(CreateOrderRequest yeuCau) {
        kiemTraLuaChon(yeuCau);
        var suatChieu = yeuCau.dsMaGhe().isEmpty()
                ? null
                : danhMucDatVe.timVaKhoaSuatChieu(yeuCau.maSuatChieu());
        LocalDateTime hienTai = LocalDateTime.now(dongHo).truncatedTo(
                ChronoUnit.SECONDS);
        LocalDateTime hetHan = hienTai.plusMinutes(15);
        Map<Long, BigDecimal> giaTheoGhe = new HashMap<>();

        if (!yeuCau.dsMaGhe().isEmpty()) {
            if (suatChieu == null ||
                    !"SAP_CHIEU".equals(suatChieu.trangThai()) ||
                    !suatChieu.batDau().isAfter(hienTai)) {
                throw loiXungDot("Suất chiếu không còn nhận đặt vé");
            }
            if (suatChieu.batDau().isAfter(hienTai.plusDays(7))) {
                throw loiXungDot("Chỉ được đặt vé trước giờ chiếu tối đa 7 ngày.");
            }
            if (suatChieu.batDau().isBefore(hetHan))
                hetHan = suatChieu.batDau();
            BigDecimal giaVe = suatChieu.gia();
            var maCacGheDoi = new HashSet<String>();
            for (long maGhe : yeuCau.dsMaGhe()) {
                var ghe = danhMucDatVe.timGhe(maGhe);
                if (ghe == null ||
                        ghe.maPhong() != suatChieu.maPhong() ||
                        !"HOAT_DONG".equals(ghe.trangThai())) {
                    throw loiDuLieu(
                            "Ghế không hợp lệ hoặc không thuộc phòng chiếu");
                }
                if (khoDonHang.gheDaDuocDat(suatChieu.maSo(), maGhe))
                    throw loiXungDot("Ghế đã được giữ hoặc bán");
                if ("COUPLE".equals(ghe.loai()))
                    maCacGheDoi.add(ghe.maGhe());
                boolean tinhGiaVip = "VIP".equals(ghe.loai()) || "COUPLE".equals(ghe.loai());
                giaTheoGhe.put(maGhe, giaVe.add(tinhGiaVip ? suatChieu.phuThuVip() : BigDecimal.ZERO));
            }
            for (String code : maCacGheDoi) {
                String partner = RoomManagement.maGheGhepCap(code);
                if (partner == null || !maCacGheDoi.contains(partner)) {
                    throw loiDuLieu("Vui lòng chọn đủ hai chỗ trong cặp ghế Couple.");
                }
            }
        }

        List<FoodLine> dsMatHang = new ArrayList<>();
        for (var luaChon : yeuCau.dsBapNuoc()) {
            dsMatHang.add(
                    taoDongBapNuoc(
                            luaChon.maSanPham(),
                            null,
                            danhMucDatVe.timSanPham(luaChon.maSanPham()),
                            luaChon.soLuong()));
        }
        for (var luaChon : yeuCau.dsCombo()) {
            dsMatHang.add(
                    taoDongBapNuoc(
                            null,
                            luaChon.maCombo(),
                            danhMucDatVe.timCombo(luaChon.maCombo()),
                            luaChon.soLuong()));
        }
        BigDecimal tongTien = BigDecimal.ZERO;
        for (BigDecimal giaGhe : giaTheoGhe.values()) {
            tongTien = tongTien.add(giaGhe);
        }
        for (var dongChiTiet : dsMatHang)
            tongTien = tongTien.add(
                    dongChiTiet
                            .matHang()
                            .gia()
                            .multiply(BigDecimal.valueOf(dongChiTiet.soLuong())));
        if (tongTien.compareTo(new BigDecimal("9999999999.99")) > 0)
            throw loiDuLieu("Tổng tiền vượt giới hạn");

        return new PricedCart(giaTheoGhe, dsMatHang, hienTai, hetHan, tongTien);
    }

    private void kiemTraLuaChon(CreateOrderRequest yeuCau) {
        if (yeuCau.dsMaGhe().isEmpty() &&
                yeuCau.dsBapNuoc().isEmpty() &&
                yeuCau.dsCombo().isEmpty()) {
            throw loiDuLieu("Đơn hàng phải có vé hoặc bắp nước");
        }
        if (yeuCau.dsMaGhe().isEmpty() != (yeuCau.maSuatChieu() == null)) {
            throw loiDuLieu(
                    "Suất chiếu và danh sách ghế phải được chọn cùng nhau");
        }
        if (new HashSet<>(yeuCau.dsMaGhe()).size() != yeuCau.dsMaGhe().size()) {
            throw loiDuLieu("Không được gửi ghế trùng nhau");
        }
        Set<Long> dsMaSanPham = new HashSet<>();
        for (var luaChon : yeuCau.dsBapNuoc()) {
            if (luaChon == null)
                throw loiDuLieu("Sản phẩm không hợp lệ");
            Long maSanPham = luaChon.maSanPham();
            if (maSanPham == null || !dsMaSanPham.add(maSanPham)) {
                throw loiDuLieu("Mã sản phẩm thiếu hoặc bị trùng");
            }
        }
        Set<Long> dsMaCombo = new HashSet<>();
        for (var luaChon : yeuCau.dsCombo()) {
            if (luaChon == null)
                throw loiDuLieu("Combo không hợp lệ");
            Long maCombo = luaChon.maCombo();
            if (maCombo == null || !dsMaCombo.add(maCombo)) {
                throw loiDuLieu("Mã combo thiếu hoặc bị trùng");
            }
        }
    }

    private FoodLine taoDongBapNuoc(
            Long maSanPham,
            Long maCombo,
            BookingCatalogRepository.Food matHang,
            int soLuong) {
        if (matHang == null || !"HOAT_DONG".equals(matHang.trangThai()))
            throw loiXungDot("Sản phẩm hoặc combo không còn bán");
        return new FoodLine(maSanPham, maCombo, matHang, soLuong);
    }

    private ResponseStatusException loiDuLieu(String thongBao) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, thongBao);
    }

    private ResponseStatusException loiXungDot(String thongBao) {
        return new ResponseStatusException(HttpStatus.CONFLICT, thongBao);
    }
}
