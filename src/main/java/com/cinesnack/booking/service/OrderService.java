package com.cinesnack.booking.service;

import com.cinesnack.account.entity.User;
import com.cinesnack.account.service.UserService;
import com.cinesnack.discount.DiscountRepository;
import com.cinesnack.booking.dto.CreateOrderRequest;
import com.cinesnack.booking.entity.*;
import com.cinesnack.booking.repository.OrderRepository;
import com.cinesnack.catalog.dto.RoomManagement;
import com.cinesnack.catalog.repository.BookingCatalogRepository;
import com.cinesnack.common.support.Codes;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.math.BigDecimal;
import java.time.*;
import java.time.temporal.ChronoUnit;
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
        @JsonProperty("snacks") List<OrderItem> dsBapNuoc
    ) {}

    private record FoodLine(
        Long maSanPham,
        Long maCombo,
        BookingCatalogRepository.Food matHang,
        int soLuong
    ) {}

    private final OrderRepository khoDonHang;
    private final BookingCatalogRepository danhMucDatVe;
    private final UserService dichVuNguoiDung;
    private final Clock dongHo;
    private final DiscountRepository discounts;

    public OrderService(
        OrderRepository khoDonHang,
        BookingCatalogRepository danhMucDatVe,
        UserService dichVuNguoiDung,
        Clock dongHo,
        DiscountRepository discounts
    ) {
        this.khoDonHang = khoDonHang;
        this.danhMucDatVe = danhMucDatVe;
        this.dichVuNguoiDung = dichVuNguoiDung;
        this.dongHo = dongHo;
        this.discounts = discounts;
    }

    @Transactional
    public Order taoDonHang(CreateOrderRequest yeuCau, String thuDienTu) {
        User nguoiDung = dichVuNguoiDung.layTaiKhoanHoatDong(thuDienTu);
        if (!"KHACH_HANG".equals(nguoiDung.vaiTro())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                "Tài khoản quản trị và nhân viên không được đặt vé online");
        }
        return taoDonHang(yeuCau, nguoiDung.maSo(), emailBatBuoc(yeuCau), true);
    }

    @Transactional
    public Order taoDonKhach(CreateOrderRequest yeuCau) {
        return taoDonHang(yeuCau, null, emailBatBuoc(yeuCau), true);
    }

    @Transactional
    public Order taoDonTaiQuay(
        CreateOrderRequest yeuCau,
        String thuDienTuNhanVien
    ) {
        if (
            !"NHAN_VIEN".equals(
                dichVuNguoiDung.layTaiKhoanHoatDong(thuDienTuNhanVien).vaiTro()
            )
        ) {
            throw new ResponseStatusException(
                HttpStatus.FORBIDDEN,
                "Chỉ nhân viên được tạo đơn tại quầy"
            );
        }
        String email = yeuCau.thuDienTu();
        return taoDonHang(
            yeuCau,
            null,
            email == null || email.isBlank() ? null : email,
            false
        );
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
        boolean laDonOnline
    ) {
        if (!laDonOnline && yeuCau.maGiamGia() != null)
            throw loiDuLieu("Mã giảm giá chỉ áp dụng cho đơn online.");
        var cart = priceCart(yeuCau);
        var quote = quote(yeuCau, cart, true);
        var tongTien = quote.total();
        if (laDonOnline && tongTien.compareTo(BigDecimal.ONE) < 0) {
            throw loiDuLieu("Tổng tiền đơn online phải lớn hơn 0 đồng.");
        }
        var giaTheoGhe = cart.seats();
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
        if (yeuCau.maGiamGia() != null)
            khoDonHang.luuGiamGia(maSo, yeuCau.maGiamGia().toUpperCase(Locale.ROOT), quote.discount());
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
            yeuCau.maGiamGia() == null ? null : yeuCau.maGiamGia().toUpperCase(Locale.ROOT),
            quote.discount()
        );
    }

    public record Quote(BigDecimal subtotal, BigDecimal discount, BigDecimal total) {}

    private record PricedCart(Map<Long, BigDecimal> seats, List<FoodLine> food,
        LocalDateTime now, LocalDateTime expiresAt, BigDecimal subtotal) {}

    @Transactional
    public Quote preview(CreateOrderRequest request) {
        if (request.maGiamGia() == null) throw loiDuLieu("Vui lòng nhập mã giảm giá.");
        return quote(request, priceCart(request), false);
    }

    private Quote quote(CreateOrderRequest request, PricedCart cart, boolean reserve) {
        BigDecimal discount = request.maGiamGia() == null ? BigDecimal.ZERO :
            discounts.calculate(request.maGiamGia().toUpperCase(Locale.ROOT), cart.subtotal(), cart.now(), reserve);
        return new Quote(cart.subtotal(), discount, cart.subtotal().subtract(discount));
    }

    private PricedCart priceCart(CreateOrderRequest yeuCau) {
        kiemTraLuaChon(yeuCau);
        var suatChieu = yeuCau.dsMaGhe().isEmpty()
            ? null
            : danhMucDatVe.timVaKhoaSuatChieu(yeuCau.maSuatChieu());
        LocalDateTime hienTai = LocalDateTime.now(dongHo).truncatedTo(
            ChronoUnit.SECONDS
        );
        LocalDateTime hetHan = hienTai.plusMinutes(15);
        Map<Long, BigDecimal> giaTheoGhe = new HashMap<>();

        if (!yeuCau.dsMaGhe().isEmpty()) {
            if (
                suatChieu == null ||
                !"SAP_CHIEU".equals(suatChieu.trangThai()) ||
                !suatChieu.batDau().isAfter(hienTai)
            ) {
                throw loiXungDot("Suất chiếu không còn nhận đặt vé");
            }
            if (suatChieu.batDau().isAfter(hienTai.plusDays(7))) {
                throw loiXungDot("Chỉ được đặt vé trước giờ chiếu tối đa 7 ngày.");
            }
            if (suatChieu.batDau().isBefore(hetHan)) hetHan =
                suatChieu.batDau();
            BigDecimal giaVe = suatChieu.gia();
            var coupleCodes = new HashSet<String>();
            for (long maGhe : yeuCau.dsMaGhe()) {
                var ghe = danhMucDatVe.timGhe(maGhe);
                if (
                    ghe == null ||
                    ghe.maPhong() != suatChieu.maPhong() ||
                    !"HOAT_DONG".equals(ghe.trangThai())
                ) {
                    throw loiDuLieu(
                        "Ghế không hợp lệ hoặc không thuộc phòng chiếu"
                    );
                }
                if (
                    khoDonHang.gheDaDuocDat(suatChieu.maSo(), maGhe)
                ) throw loiXungDot("Ghế đã được giữ hoặc bán");
                if ("COUPLE".equals(ghe.loai())) coupleCodes.add(ghe.maGhe());
                giaTheoGhe.put(
                    maGhe,
                    giaVe.add(
                        "VIP".equals(ghe.loai())
                            ? suatChieu.phuThuVip()
                            : BigDecimal.ZERO
                    )
                );
            }
            for (String code : coupleCodes) {
                String partner = RoomManagement.couplePartnerCode(code);
                if (partner == null || !coupleCodes.contains(partner)) {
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
                    luaChon.soLuong()
                )
            );
        }
        for (var luaChon : yeuCau.dsCombo()) {
            dsMatHang.add(
                taoDongBapNuoc(
                    null,
                    luaChon.maCombo(),
                    danhMucDatVe.timCombo(luaChon.maCombo()),
                    luaChon.soLuong()
                )
            );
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
                    .multiply(BigDecimal.valueOf(dongChiTiet.soLuong()))
            );
        if (
            tongTien.compareTo(new BigDecimal("9999999999.99")) > 0
        ) throw loiDuLieu("Tổng tiền vượt giới hạn");

        return new PricedCart(giaTheoGhe, dsMatHang, hienTai, hetHan, tongTien);
    }

    @Transactional(readOnly = true)
    public Details layChiTiet(String maDonHang, String thuDienTu) {
        Order donHang = layDonDuocPhepTruyCap(maDonHang, thuDienTu);
        return chiTiet(donHang);
    }

    private Details chiTiet(Order donHang) {
        return new Details(
            donHang,
            khoDonHang.layVe(donHang.maSo()),
            khoDonHang.layBapNuoc(donHang.maSo())
        );
    }

    @Transactional
    public Details giaoBapNuoc(
        String maDon,
        long chiTietId,
        String emailNhanVien
    ) {
        User nhanVien = dichVuNguoiDung.layTaiKhoanHoatDong(emailNhanVien);
        if (!nhanVien.laNhanVien()) throw new ResponseStatusException(
            HttpStatus.FORBIDDEN,
            "Chỉ nhân viên được giao bắp nước"
        );
        LocalDateTime luc = LocalDateTime.now(dongHo).truncatedTo(
            ChronoUnit.SECONDS
        );
        if (
            khoDonHang.giaoBapNuoc(maDon, chiTietId, nhanVien.maSo(), luc) != 1
        ) throw new ResponseStatusException(
            HttpStatus.CONFLICT,
            "Món không hợp lệ, chưa thanh toán hoặc đã giao"
        );
        return chiTiet(khoDonHang.timTheoMa(maDon));
    }

    @Transactional(readOnly = true)
    public List<OrderRepository.Pickup> choNhanBapNuoc(String emailNhanVien) {
        if (
            !dichVuNguoiDung.layTaiKhoanHoatDong(emailNhanVien).laNhanVien()
        ) throw new ResponseStatusException(
            HttpStatus.FORBIDDEN,
            "Chỉ nhân viên được xem món chờ nhận"
        );
        return khoDonHang.choNhanBapNuoc();
    }

    @Transactional
    public int giaoTheoHoaDon(String code, String email) {
        User staff = dichVuNguoiDung.layTaiKhoanHoatDong(email);
        if (!staff.laNhanVien()) throw new ResponseStatusException(
            HttpStatus.FORBIDDEN, "Chỉ nhân viên được giao bắp nước"
        );
        int count = khoDonHang.giaoTheoHoaDon(code.trim(), staff.maSo(),
            LocalDateTime.now(dongHo).truncatedTo(ChronoUnit.SECONDS));
        if (count == 0) throw new ResponseStatusException(HttpStatus.CONFLICT,
            "Hóa đơn không hợp lệ, chưa thanh toán hoặc đã nhận hết");
        return count;
    }

    public Order layDonDuocPhepTruyCap(String maDonHang, String thuDienTu) {
        User nguoiDung = dichVuNguoiDung.layTaiKhoanHoatDong(thuDienTu);
        Order donHang = khoDonHang.timTheoMa(maDonHang);
        dichVuNguoiDung.kiemTraQuyenTruyCapDon(nguoiDung, donHang);
        return donHang;
    }

    @Transactional(readOnly = true)
    public Details layChiTietKhach(String ma, Set<String> maDonTrongPhien) {
        return chiTiet(layDonKhachDuocPhepTruyCap(ma, maDonTrongPhien));
    }

    public Order layDonKhachDuocPhepTruyCap(
        String ma,
        Set<String> maDonTrongPhien
    ) {
        kiemTraMaDonKhach(ma, maDonTrongPhien);
        return kiemTraDonKhach(khoDonHang.timTheoMa(ma));
    }

    @Transactional(readOnly = true)
    public List<Order> layDanhSachKhach(
        Set<String> maDonTrongPhien,
        int trang,
        int kichThuoc
    ) {
        return khoDonHang.layDanhSachKhach(maDonTrongPhien, trang, kichThuoc);
    }

    private void kiemTraMaDonKhach(String ma, Set<String> maDonTrongPhien) {
        if (!maDonTrongPhien.contains(ma)) throw new ResponseStatusException(
            HttpStatus.FORBIDDEN,
            "Đơn không thuộc phiên này"
        );
    }

    private Order kiemTraDonKhach(Order donHang) {
        if (donHang == null) throw new ResponseStatusException(
            HttpStatus.NOT_FOUND,
            "Không tìm thấy đơn hàng"
        );
        if (donHang.maNguoiDung() != null) throw new ResponseStatusException(
            HttpStatus.FORBIDDEN,
            "Không có quyền truy cập đơn hàng này"
        );
        return donHang;
    }

    public List<Order> layDanhSach(String thuDienTu, int trang, int kichThuoc) {
        return khoDonHang.layDanhSach(
            dichVuNguoiDung.layTaiKhoanHoatDong(thuDienTu).maSo(),
            trang,
            kichThuoc
        );
    }

    public List<Order> layDanhSachQuanTri(
        String email,
        int trang,
        int kichThuoc
    ) {
        return layDanhSachQuanTri(email, "", "", trang, kichThuoc);
    }

    public List<Order> layDanhSachQuanTri(
        String email,
        String tuTim,
        String trangThai,
        int trang,
        int kichThuoc
    ) {
        if (
            !dichVuNguoiDung.layTaiKhoanHoatDong(email).laNhanVien()
        ) throw new ResponseStatusException(
            HttpStatus.FORBIDDEN,
            "Chỉ nhân viên được tra cứu toàn rạp"
        );
        return khoDonHang.layTatCa(tuTim, trangThai, trang, kichThuoc);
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
        kiemTraMaDonKhach(ma, maDonTrongPhien);
        return huyDonDaKhoa(kiemTraDonKhach(khoDonHang.timVaKhoa(ma)));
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

    private void kiemTraLuaChon(CreateOrderRequest yeuCau) {
        if (
            yeuCau.dsMaGhe().isEmpty() &&
            yeuCau.dsBapNuoc().isEmpty() &&
            yeuCau.dsCombo().isEmpty()
        ) {
            throw loiDuLieu("Đơn hàng phải có vé hoặc bắp nước");
        }
        if (yeuCau.dsMaGhe().isEmpty() != (yeuCau.maSuatChieu() == null)) {
            throw loiDuLieu(
                "Suất chiếu và danh sách ghế phải được chọn cùng nhau"
            );
        }
        if (new HashSet<>(yeuCau.dsMaGhe()).size() != yeuCau.dsMaGhe().size()) {
            throw loiDuLieu("Không được gửi ghế trùng nhau");
        }
        Set<Long> dsMaSanPham = new HashSet<>();
        for (var luaChon : yeuCau.dsBapNuoc()) {
            if (luaChon == null) throw loiDuLieu("Sản phẩm không hợp lệ");
            Long maSanPham = luaChon.maSanPham();
            if (maSanPham == null || !dsMaSanPham.add(maSanPham)) {
                throw loiDuLieu("Mã sản phẩm thiếu hoặc bị trùng");
            }
        }
        Set<Long> dsMaCombo = new HashSet<>();
        for (var luaChon : yeuCau.dsCombo()) {
            if (luaChon == null) throw loiDuLieu("Combo không hợp lệ");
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
        int soLuong
    ) {
        if (
            matHang == null || !"HOAT_DONG".equals(matHang.trangThai())
        ) throw loiXungDot("Sản phẩm hoặc combo không còn bán");
        return new FoodLine(maSanPham, maCombo, matHang, soLuong);
    }

    private ResponseStatusException loiDuLieu(String thongBao) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, thongBao);
    }

    private ResponseStatusException loiXungDot(String thongBao) {
        return new ResponseStatusException(HttpStatus.CONFLICT, thongBao);
    }
}
