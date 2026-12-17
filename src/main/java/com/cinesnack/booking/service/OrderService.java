package com.cinesnack.booking.service;

import com.cinesnack.account.entity.User;
import com.cinesnack.account.service.UserService;
import com.cinesnack.discount.DiscountRepository;
import com.cinesnack.booking.dto.CreateOrderRequest;
import com.cinesnack.booking.entity.*;
import com.cinesnack.booking.repository.OrderRepository;
import com.cinesnack.catalog.repository.BookingCatalogRepository;
import com.cinesnack.common.support.Codes;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class OrderService {

    public record Details(
        @JsonProperty("order") Order donHang,
        @JsonProperty("tickets") List<Ticket> dsVe,
        @JsonProperty("snacks") List<OrderItem> dsBapNuoc,
        @JsonProperty("paymentReview") String trangThaiDoiSoat,
        @JsonProperty("salesSource") OrderRepository.NguonTaoDon nguonTaoDon,
        @JsonProperty("orderNotifications") List<com.cinesnack.notification.KhoThongBaoDonHang.ThongBao> dsThongBao
    ) {
        public Details(Order donHang,List<Ticket> dsVe,List<OrderItem> dsBapNuoc,String trangThaiDoiSoat,OrderRepository.NguonTaoDon nguonTaoDon) {
            this(donHang,dsVe,dsBapNuoc,trangThaiDoiSoat,nguonTaoDon,List.of());
        }
        public Details(Order donHang, List<Ticket> dsVe, List<OrderItem> dsBapNuoc, String trangThaiDoiSoat) {
            this(donHang, dsVe, dsBapNuoc, trangThaiDoiSoat, null);
        }
        public Details(Order donHang, List<Ticket> dsVe, List<OrderItem> dsBapNuoc) {
            this(donHang, dsVe, dsBapNuoc, null);
        }
    }

    private final OrderRepository khoDonHang;
    private final UserService dichVuNguoiDung;
    private final OrderPricingService pricing;
    private final OrderQueryService query;
    private final SnackPickupService pickup;

    public OrderService(OrderRepository orders, BookingCatalogRepository catalog,
        UserService dichVuNguoiDung, Clock dongHo, DiscountRepository khoGiamGia) {
        this(orders, dichVuNguoiDung, new OrderPricingService(orders, catalog, dongHo, khoGiamGia),
            new OrderQueryService(orders, dichVuNguoiDung),
            new SnackPickupService(orders, dichVuNguoiDung, dongHo, new OrderQueryService(orders, dichVuNguoiDung)));
    }

    @org.springframework.beans.factory.annotation.Autowired
    public OrderService(OrderRepository khoDonHang, UserService dichVuNguoiDung,
        OrderPricingService pricing, OrderQueryService query, SnackPickupService pickup) {
        this.khoDonHang = khoDonHang;
        this.dichVuNguoiDung = dichVuNguoiDung;
        this.pricing = pricing;
        this.query = query;
        this.pickup = pickup;
    }

    @Transactional
    public Order taoDonHang(CreateOrderRequest yeuCau, String thuDienTu) {
        User nguoiDung = dichVuNguoiDung.layTaiKhoanHoatDong(thuDienTu);
        if (!"KHACH_HANG".equals(nguoiDung.vaiTro())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                "Tài khoản quản trị và nhân viên không được đặt vé online");
        }
        return taoDonCoMaYeuCau(yeuCau, nguoiDung.maSo(), emailBatBuoc(yeuCau), true, "KHACH:" + nguoiDung.maSo(), null);
    }

    @Transactional
    public Order taoDonKhach(CreateOrderRequest yeuCau) {
        if (yeuCau.maYeuCau() != null) throw loiDuLieu("Yêu cầu tạo đơn khách cần phiên hợp lệ.");
        return taoDonHang(yeuCau, null, emailBatBuoc(yeuCau), true, null);
    }

    @Transactional
    public Order taoDonKhach(CreateOrderRequest yeuCau, String maPhamViPhien) {
        if (maPhamViPhien == null || maPhamViPhien.isBlank()) throw loiDuLieu("Phiên khách không hợp lệ.");
        return taoDonCoMaYeuCau(yeuCau, null, emailBatBuoc(yeuCau), true, "KHACH_VANG:" + maPhamViPhien, null);
    }

    @Transactional
    public Order taoDonTaiQuay(
        CreateOrderRequest yeuCau,
        String thuDienTuNhanVien
    ) {
        var nhanVien = dichVuNguoiDung.layTaiKhoanHoatDong(thuDienTuNhanVien);
        if (!"NHAN_VIEN".equals(nhanVien.vaiTro())) {
            throw new ResponseStatusException(
                HttpStatus.FORBIDDEN,
                "Chỉ nhân viên được tạo đơn tại quầy"
            );
        }
        String email = yeuCau.thuDienTu();
        return taoDonCoMaYeuCau(
            yeuCau,
            null,
            email == null || email.isBlank() ? null : email,
            false,
            "QUAY:" + nhanVien.maSo(),
            nhanVien.maSo()
        );
    }

    private Order taoDonCoMaYeuCau(CreateOrderRequest yeuCau, Long maNguoiDung,
        String emailNhanVe, boolean laDonOnline, String phamVi, Long nhanVienTaoId) {
        if (yeuCau.maYeuCau() == null) return taoDonHang(yeuCau, maNguoiDung, emailNhanVe, laDonOnline, nhanVienTaoId);
        String dauVanTay = dauVanTayYeuCau(yeuCau);
        var daTao = khoDonHang.timYeuCauDaKhoa(phamVi, yeuCau.maYeuCau());
        if (daTao != null) {
            if (!dauVanTay.equals(daTao.dauVanTay())) throw loiXungDot(
                "Mã yêu cầu đã dùng cho giỏ khác. Hãy xác nhận tạo giỏ mới."
            );
            return daTao.donHang();
        }
        var donHang = taoDonHang(yeuCau, maNguoiDung, emailNhanVe, laDonOnline, nhanVienTaoId);
        khoDonHang.luuMaYeuCau(donHang.maSo(), phamVi, yeuCau.maYeuCau(), dauVanTay);
        return donHang;
    }

    public static String dauVanTayYeuCau(CreateOrderRequest yeuCau) {
        String noiDung = String.join("|",
            Base64.getEncoder().encodeToString(Objects.toString(yeuCau.thuDienTu(), "").trim()
                .getBytes(java.nio.charset.StandardCharsets.UTF_8)),
            Objects.toString(yeuCau.maSuatChieu(), ""),
            yeuCau.dsMaGhe().stream().sorted().toList().toString(),
            yeuCau.dsBapNuoc().stream().map(muc -> muc.maSanPham() + ":" + muc.soLuong()).sorted().toList().toString(),
            yeuCau.dsCombo().stream().map(muc -> muc.maCombo() + ":" + muc.soLuong()).sorted().toList().toString(),
            Objects.toString(yeuCau.maGiamGia(), "").toUpperCase(Locale.ROOT));
        return bamSha256(noiDung);
    }

    public static String bamSha256(String noiDung) {
        try {
            return HexFormat.of().formatHex(java.security.MessageDigest.getInstance("SHA-256")
                .digest(noiDung.getBytes(java.nio.charset.StandardCharsets.UTF_8)));
        } catch (java.security.NoSuchAlgorithmException loi) {
            throw new IllegalStateException("Thiếu SHA-256", loi);
        }
    }

    private String emailBatBuoc(CreateOrderRequest yeuCau) {
        if (yeuCau.thuDienTu() == null || yeuCau.thuDienTu().isBlank()) {
            throw loiDuLieu("Vui lòng nhập email nhận vé");
        }
        return yeuCau.thuDienTu();
    }

    private Order taoDonHang(
        CreateOrderRequest yeuCau,
        Long maNguoiDung,
        String emailNhanVe,
        boolean laDonOnline,
        Long nhanVienTaoId
    ) {
        if (!laDonOnline && yeuCau.maGiamGia() != null)
            throw loiDuLieu("Mã giảm giá chỉ áp dụng cho đơn online.");
        var cart = pricing.tinhGiaGioHang(yeuCau);
        if (laDonOnline && cart.subtotal().compareTo(BigDecimal.ONE) < 0)
            throw loiDuLieu("Tổng tiền đơn online phải lớn hơn 0 đồng.");
        var quote = pricing.tinhUuDai(yeuCau, cart, true, maNguoiDung);
        var tongTien = quote.total();
        if (laDonOnline && tongTien.compareTo(BigDecimal.ONE) < 0) {
            throw loiDuLieu("Tổng tiền đơn online phải lớn hơn 0 đồng.");
        }
        var giaTheoGhe = cart.dsGhe();
        var dsMatHang = cart.food();
        var hienTai = cart.now();
        var hetHan = cart.expiresAt();
        String maDonHang = Codes.taoMa("DH");
        long maSo = khoDonHang.taoDonHang(
            maNguoiDung,
            maDonHang,
            emailNhanVe,
            tongTien,
            hetHan,
            hienTai
        );
        khoDonHang.luuNguonTaoDon(maSo, laDonOnline ? "ONLINE" : "TAI_QUAY", nhanVienTaoId);
        if (quote.hangThanhVien() != null || quote.discount().signum() > 0)
            khoDonHang.luuUuDai(maSo, quote.maGiamGiaApDung(), quote.discount(), quote.hangThanhVien());
        for (long maGhe : yeuCau.dsMaGhe())
            khoDonHang.themVe(
                maSo,
                yeuCau.maSuatChieu(),
                maGhe,
                giaTheoGhe.get(maGhe)
            );
        for (var dongChiTiet : dsMatHang)
            khoDonHang.themBapNuoc(
                maSo,
                dongChiTiet.maSanPham(),
                dongChiTiet.maCombo(),
                dongChiTiet.matHang().ten(),
                dongChiTiet.soLuong(),
                dongChiTiet.matHang().gia()
            );
        return new Order(
            maSo,
            maNguoiDung,
            maDonHang,
            emailNhanVe,
            tongTien,
            "CHO_THANH_TOAN",
            hetHan,
            hienTai,
            quote.maGiamGiaApDung(),
            quote.discount()
        );
    }

    public record Quote(BigDecimal subtotal, BigDecimal discount, BigDecimal total,
        String maGiamGiaApDung, String hangThanhVien, String nguonUuDai) {
        public Quote(BigDecimal subtotal, BigDecimal discount, BigDecimal total) {
            this(subtotal,discount,total,null,null,"KHONG");
        }
    }

    @Transactional
    public Order huyDonHang(String maDonHang, String thuDienTu) {
        User nguoiDung = dichVuNguoiDung.layTaiKhoanHoatDong(thuDienTu);
        Order donHang = khoDonHang.timVaKhoa(maDonHang);
        dichVuNguoiDung.kiemTraQuyenTruyCapDon(nguoiDung, donHang);
        return huyDonDaKhoa(donHang);
    }

    @Transactional
    public Order huyDonKhach(String ma, Set<String> maDonTrongPhien) {
        query.kiemTraMaDonKhach(ma, maDonTrongPhien);
        return huyDonDaKhoa(query.kiemTraDonKhach(khoDonHang.timVaKhoa(ma)));
    }

    private Order huyDonDaKhoa(Order donHang) {
        if ("HUY".equals(donHang.trangThai())) return donHang;
        if (!"CHO_THANH_TOAN".equals(donHang.trangThai())) throw loiXungDot(
            "Chỉ được hủy đơn chưa thanh toán"
        );
        if (
            khoDonHang.doiTrangThai(donHang.maSo(), "CHO_THANH_TOAN", "HUY") !=
            1
        ) throw loiXungDot("Đơn hàng đã thay đổi");
        khoDonHang.dongChiTiet(donHang.maSo(), "HUY");
        return new Order(
            donHang.maSo(),
            donHang.maNguoiDung(),
            donHang.ma(),
            donHang.thuDienTu(),
            donHang.tongTien(),
            "HUY",
            donHang.hetHanLuc(),
            donHang.taoLuc(),
            donHang.maGiamGia(),
            donHang.tienGiam()
        );
    }

    @Transactional
    public Quote xemTruoc(CreateOrderRequest yeuCau) {
        return pricing.xemTruoc(yeuCau);
    }

    @Transactional
    public Quote xemTruocUuDai(CreateOrderRequest yeuCau, String thuDienTu) {
        Long maNguoiDung = null;
        if (thuDienTu != null) {
            User nguoiDung = dichVuNguoiDung.layTaiKhoanHoatDong(thuDienTu);
            if (!"KHACH_HANG".equals(nguoiDung.vaiTro()))
                throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Chỉ khách hàng được nhận ưu đãi online.");
            maNguoiDung = nguoiDung.maSo();
        }
        return pricing.xemTruocUuDai(yeuCau, maNguoiDung);
    }

    @Transactional(readOnly = true)
    public Details layChiTiet(String maDonHang, String thuDienTu) {
        return query.layChiTiet(maDonHang, thuDienTu);
    }

    public Order layDonDuocPhepTruyCap(String maDonHang, String thuDienTu) {
        return query.layDonDuocPhepTruyCap(maDonHang, thuDienTu);
    }

    @Transactional(readOnly = true)
    public Details layChiTietKhach(String ma, Set<String> maDonTrongPhien) {
        return query.layChiTietKhach(ma, maDonTrongPhien);
    }

    public Order layDonKhachDuocPhepTruyCap(
        String ma,
        Set<String> maDonTrongPhien
    ) {
        return query.layDonKhachDuocPhepTruyCap(ma, maDonTrongPhien);
    }

    @Transactional(readOnly = true)
    public List<Order> layDanhSachKhach(
        Set<String> maDonTrongPhien,
        int trang,
        int kichThuoc
    ) {
        return query.layDanhSachKhach(maDonTrongPhien, trang, kichThuoc);
    }

    public List<Order> layDanhSach(String thuDienTu, int trang, int kichThuoc) {
        return query.layDanhSach(thuDienTu, trang, kichThuoc);
    }

    public List<Order> layDanhSachQuanTri(
        String email,
        int trang,
        int kichThuoc
    ) {
        return query.layDanhSachQuanTri(email, trang, kichThuoc);
    }

    public List<Order> layDanhSachQuanTri(
        String email,
        String tuTim,
        String trangThai,
        int trang,
        int kichThuoc
    ) {
        return query.layDanhSachQuanTri(email, tuTim, trangThai, trang, kichThuoc);
    }

    @Transactional
    public Details giaoBapNuoc(
        String maDon,
        long chiTietId,
        String emailNhanVien
    ) {
        return pickup.giaoBapNuoc(maDon, chiTietId, emailNhanVien);
    }

    @Transactional(readOnly = true)
    public List<OrderRepository.Pickup> choNhanBapNuoc(String emailNhanVien) {
        return pickup.choNhanBapNuoc(emailNhanVien);
    }

    @Transactional
    public int giaoTheoHoaDon(String code, String email) {
        return pickup.giaoTheoHoaDon(code, email);
    }
    private ResponseStatusException loiDuLieu(String thongBao) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, thongBao);
    }

    private ResponseStatusException loiXungDot(String thongBao) {
        return new ResponseStatusException(HttpStatus.CONFLICT, thongBao);
    }
}
