package com.cinesnack.payment.service;

import com.cinesnack.booking.repository.KhoDonHang;
import com.cinesnack.payment.repository.*;
import com.cinesnack.payment.repository.KhoGiaoDichNganHang.BangChungSePay;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Objects;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DichVuTiepNhanSePay {

    private final KhoDonHang donHang;
    private final KhoThanhToan thanhToan;
    private final KhoGiaoDichNganHang nganHang;
    private final DichVuThanhToanSePay sePay;
    private final Clock dongHo;

    public DichVuTiepNhanSePay(
        KhoDonHang donHang,
        KhoThanhToan thanhToan,
        KhoGiaoDichNganHang nganHang,
        DichVuThanhToanSePay sePay,
        Clock dongHo
    ) {
        this.donHang = donHang;
        this.thanhToan = thanhToan;
        this.nganHang = nganHang;
        this.sePay = sePay;
        this.dongHo = dongHo;
    }

    @Transactional
    public boolean nhan(BangChungSePay bangChung, String lyDoBatThuong) {
        var don = donHang.timVaKhoa(bangChung.maDon());
        var hienTai = LocalDateTime.now(dongHo).withNano(0);
        var daNhan = nganHang.timSePayVaKhoa(bangChung.maSePay());
        if (daNhan != null) {
            if (
                !Objects.equals(daNhan.maDon(), bangChung.maDon()) ||
                !Objects.equals(daNhan.taiKhoan(), bangChung.taiKhoan()) ||
                !Objects.equals(daNhan.maThamChieu(), bangChung.maThamChieu()) ||
                daNhan.soTien().compareTo(bangChung.soTien()) != 0
            ) return false;
            if (daNhan.thanhToanId() != null) return true;
        } else nganHang.luuSePay(bangChung, hienTai);
        if (lyDoBatThuong != null) {
            thanhToan.luuDoiSoatSePay(
                bangChung.maSePay(),
                bangChung.maDon(),
                bangChung.soTien(),
                don == null ? null : don.tongTien(),
                lyDoBatThuong,
                hienTai
            );
            return false;
        }
        // Bằng chứng đã chờ đối soát không được đổi kết quả chỉ vì webhook được gửi
        // lại.
        if (thanhToan.daDoiSoatSePay(bangChung.maSePay())) return false;
        String maThamChieu = KhoGiaoDichNganHang.chuanHoaThamChieu(bangChung.maThamChieu());
        var nganHangCu = maThamChieu == null ? null : nganHang.timVaKhoa(maThamChieu);
        if (nganHangCu != null) {
            if (
                don != null &&
                nganHangCu.donHangId() == don.maSo() &&
                nganHangCu.soTien().compareTo(bangChung.soTien()) == 0 &&
                nganHangCu.taiKhoanNhan().equals(bangChung.taiKhoan())
            ) {
                nganHang.lienKet(bangChung.maSePay(), nganHangCu.thanhToanId());
                return true;
            }
            thanhToan.luuDoiSoatSePay(
                bangChung.maSePay(),
                bangChung.maDon(),
                bangChung.soTien(),
                don == null ? null : don.tongTien(),
                "DON_DA_THANH_TOAN",
                hienTai
            );
            return false;
        }
        if (
            !sePay.xacNhanSePay(bangChung.maDon(), bangChung.maSePay(), bangChung.soTien())
        ) return false;
        var giaoDich = don == null ? null : thanhToan.timThanhToanThanhCong(don.maSo());
        if (giaoDich == null || !Long.toString(bangChung.maSePay()).equals(giaoDich.maGiaoDich())) {
            thanhToan.luuDoiSoatSePay(
                bangChung.maSePay(),
                bangChung.maDon(),
                bangChung.soTien(),
                don == null ? null : don.tongTien(),
                "DON_DA_THANH_TOAN",
                hienTai
            );
            return false;
        }
        if (maThamChieu != null) nganHang.luuTuDong(giaoDich.maSo(), bangChung, hienTai);
        nganHang.lienKet(bangChung.maSePay(), giaoDich.maSo());
        return true;
    }
}
