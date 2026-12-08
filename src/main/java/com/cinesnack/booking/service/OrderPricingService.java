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
    private final DiscountRepository discounts;

    public OrderPricingService(OrderRepository khoDonHang, BookingCatalogRepository danhMucDatVe, Clock dongHo, DiscountRepository discounts) {
        this.khoDonHang = khoDonHang;
        this.danhMucDatVe = danhMucDatVe;
        this.dongHo = dongHo;
        this.discounts = discounts;
    }

    record FoodLine(
        Long maSanPham,
        Long maCombo,
        BookingCatalogRepository.Food matHang,
        int soLuong
    ) {}

    record PricedCart(Map<Long, BigDecimal> seats, List<FoodLine> food,
        LocalDateTime now, LocalDateTime expiresAt, BigDecimal subtotal) {}

    public OrderService.Quote preview(CreateOrderRequest request) {
        if (request.maGiamGia() == null) throw loiDuLieu("Vui lòng nhập mã giảm giá.");
        return quote(request, priceCart(request), false);
    }

    OrderService.Quote quote(CreateOrderRequest request, PricedCart cart, boolean reserve) {
        BigDecimal discount = request.maGiamGia() == null ? BigDecimal.ZERO :
            discounts.calculate(request.maGiamGia().toUpperCase(Locale.ROOT), cart.subtotal(), cart.now(), reserve);
        return new OrderService.Quote(cart.subtotal(), discount, cart.subtotal().subtract(discount));
    }

    PricedCart priceCart(CreateOrderRequest yeuCau) {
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
