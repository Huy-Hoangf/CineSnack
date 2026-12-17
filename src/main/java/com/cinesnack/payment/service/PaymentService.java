package com.cinesnack.payment.service;

import com.cinesnack.account.service.UserService;
import com.cinesnack.booking.entity.Order;
import com.cinesnack.booking.repository.OrderRepository;
import com.cinesnack.booking.security.GuestOrderTokenService;
import com.cinesnack.invoice.service.InvoiceService;
import com.cinesnack.payment.entity.Payment;
import com.cinesnack.payment.repository.PaymentRepository;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class PaymentService {

    public record Receipt(
        @JsonProperty("payment") Payment giaoDich,
        @JsonProperty("change") BigDecimal tienThua
    ) {}

    private final OrderRepository khoDonHang;
    private final PaymentRepository khoThanhToan;
    private final UserService dichVuNguoiDung;
    private final Clock dongHo;
    private final PaymentCompletionService completion;
    private final SepayPaymentService sepay;

    public PaymentService(
        OrderRepository khoDonHang,
        PaymentRepository khoThanhToan,
        InvoiceService dichVuHoaDon,
        UserService dichVuNguoiDung,
        Clock dongHo,
        ApplicationEventPublisher events,
        GuestOrderTokenService guestTokens
    ) {
        this(khoDonHang, khoThanhToan, dichVuNguoiDung, dongHo,
            new PaymentCompletionService(khoDonHang, khoThanhToan, dichVuHoaDon, events, guestTokens));
    }

    private PaymentService(OrderRepository orders, PaymentRepository payments,
        UserService dichVuNguoiDung, Clock dongHo, PaymentCompletionService completion) {
        this(orders, payments, dichVuNguoiDung, dongHo, completion,
            new SepayPaymentService(orders, payments, dichVuNguoiDung, dongHo, completion));
    }

    @Autowired
    public PaymentService(OrderRepository khoDonHang, PaymentRepository khoThanhToan,
        UserService dichVuNguoiDung, Clock dongHo,
        PaymentCompletionService completion, SepayPaymentService sepay) {
        this.khoDonHang = khoDonHang;
        this.khoThanhToan = khoThanhToan;
        this.dichVuNguoiDung = dichVuNguoiDung;
        this.dongHo = dongHo;
        this.completion = completion;
        this.sepay = sepay;
    }

    public PaymentService(
        OrderRepository khoDonHang,
        PaymentRepository khoThanhToan,
        InvoiceService dichVuHoaDon,
        UserService dichVuNguoiDung,
        Clock dongHo,
        ApplicationEventPublisher events
    ) {
        this(
            khoDonHang,
            khoThanhToan,
            dichVuHoaDon,
            dichVuNguoiDung,
            dongHo,
            events,
            null
        );
    }

    @Transactional
    public Receipt thanhToanTaiQuay(
        String maDonHang,
        BigDecimal tienKhachDua,
        String thuDienTu
    ) {
        var nhanVien = dichVuNguoiDung.layTaiKhoanHoatDong(thuDienTu);
        if (!nhanVien.laNhanVien()) {
            throw new ResponseStatusException(
                HttpStatus.FORBIDDEN,
                "Chỉ nhân viên được xác nhận tiền mặt"
            );
        }
        if (
            tienKhachDua == null ||
            tienKhachDua.signum() < 0 ||
            tienKhachDua.stripTrailingZeros().scale() > 0 ||
            tienKhachDua.compareTo(new BigDecimal("999999999999")) > 0
        ) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Số tiền khách đưa không hợp lệ"
            );
        }
        Order donHang = khoDonHang.timVaKhoa(maDonHang);
        if (donHang == null) throw new ResponseStatusException(
            HttpStatus.NOT_FOUND,
            "Không tìm thấy đơn hàng"
        );
        if (!khoDonHang.laDonTaiQuay(donHang.maSo())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                "Chỉ được thu tiền mặt cho đơn tại quầy có thông tin nhân viên tạo đơn");
        }
        if ("DA_THANH_TOAN".equals(donHang.trangThai())) {
            Payment daCo = khoThanhToan.timThanhToanThanhCong(donHang.maSo());
            if (daCo != null && "TIEN_MAT".equals(daCo.phuongThuc())
                && daCo.soTien().compareTo(donHang.tongTien()) == 0
                && daCo.nhanVienThanhToanId() != null && daCo.tienKhachDua() != null
                && daCo.tienThua() != null) {
                return new Receipt(daCo, daCo.tienThua());
            }
            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Đơn đã được thanh toán"
            );
        }
        if (tienKhachDua.compareTo(donHang.tongTien()) < 0) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Số tiền khách đưa chưa đủ"
            );
        }
        BigDecimal tienThua = tienKhachDua.subtract(donHang.tongTien());
        LocalDateTime hienTai = LocalDateTime.now(dongHo).truncatedTo(
            ChronoUnit.SECONDS
        );
        if (
            !"CHO_THANH_TOAN".equals(donHang.trangThai()) ||
            (donHang.hetHanLuc() != null &&
                !donHang.hetHanLuc().isAfter(hienTai))
        ) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Đơn không còn được thanh toán"
            );
        }
        if (
            !khoDonHang.coTheThanhToan(donHang.maSo(), hienTai) ||
            khoDonHang
                .tinhTongChiTiet(donHang.maSo())
                .compareTo(donHang.tongTien()) != 0
        ) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Chi tiết đơn hàng không còn hợp lệ"
            );
        }
        Payment giaoDich = khoThanhToan.taoThanhToanTienMat(
            donHang.maSo(),
            donHang.tongTien(),
            hienTai,
            nhanVien.maSo(),
            tienKhachDua,
            tienThua
        );
        completion.hoanTatThanhToan(donHang, hienTai);
        return new Receipt(giaoDich, tienThua);
    }

    /** API cũ không có chứng từ không được phép làm phát sinh thanh toán. */
    public Payment xacNhanChuyenKhoan(String maDonHang, String maGiaoDich,
        BigDecimal soTienNhan, String thuDienTu) {
        var taiKhoan=dichVuNguoiDung.layTaiKhoanHoatDong(thuDienTu);
        if (!"QUAN_TRI".equals(taiKhoan.vaiTro())) throw new ResponseStatusException(
            HttpStatus.FORBIDDEN,"Chỉ Admin được xác minh chuyển khoản thủ công.");
        throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
            "Cần chứng từ và đầy đủ thông tin xác minh; mã giao dịch nhập tay không phải bằng chứng thanh toán.");
    }

    @Transactional
    public boolean xacNhanSePay(String maDon, long idSePay, BigDecimal soTienNhan) {
        return sepay.xacNhanSePay(maDon, idSePay, soTienNhan);
    }

    @Transactional
    public void ghiNhanSePayBatThuong(String maDon, long maSePay, BigDecimal soTien, String lyDo) {
        if (!List.of("SAI_TAI_KHOAN", "SAI_NOI_DUNG").contains(lyDo)) {
            throw new IllegalArgumentException("Nguyên nhân đối soát không hợp lệ");
        }
        var don = khoDonHang.timVaKhoa(maDon);
        if (khoThanhToan.daNhanSePay(maSePay) || khoThanhToan.daDoiSoatSePay(maSePay)) return;
        khoThanhToan.luuDoiSoatSePay(maSePay, maDon, soTien,
            don == null ? null : don.tongTien(), lyDo, LocalDateTime.now(dongHo).withNano(0));
    }

    @Transactional(readOnly = true)
    public List<PaymentRepository.SepayReview> layDoiSoat(int page, int size, String search, String email) {
        return sepay.layDoiSoat(page, size, search, email);
    }

    @Transactional(readOnly = true)
    public List<Payment> layDanhSach(String maDonHang, String thuDienTu) {
        var nguoiDung = dichVuNguoiDung.layTaiKhoanHoatDong(thuDienTu);
        Order donHang = khoDonHang.timTheoMa(maDonHang);
        dichVuNguoiDung.kiemTraQuyenTruyCapDon(nguoiDung, donHang);
        return khoThanhToan.layDanhSach(donHang.maSo());
    }
}
