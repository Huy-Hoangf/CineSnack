package com.cinesnack.payment.service;

import com.cinesnack.account.service.DichVuNguoiDung;
import com.cinesnack.booking.repository.KhoDonHang;
import com.cinesnack.common.repository.KhoNhatKyQuanTri;
import com.cinesnack.payment.dto.YeuCauXacMinhChuyenKhoan;
import com.cinesnack.payment.entity.ThanhToan;
import com.cinesnack.payment.repository.*;
import java.time.Clock;
import java.time.LocalDateTime;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class DichVuXacMinhChuyenKhoan {

    private final KhoDonHang donHang;
    private final KhoThanhToan thanhToan;
    private final KhoGiaoDichNganHang nganHang;
    private final KhoChungTuGiaoDich chungTu;
    private final KhoNhatKyQuanTri nhatKy;
    private final DichVuNguoiDung nguoiDung;
    private final DichVuHoanTatThanhToan hoanTat;
    private final Clock dongHo;
    private final String taiKhoanNhan;

    public DichVuXacMinhChuyenKhoan(
        KhoDonHang donHang,
        KhoThanhToan thanhToan,
        KhoGiaoDichNganHang nganHang,
        KhoChungTuGiaoDich chungTu,
        KhoNhatKyQuanTri nhatKy,
        DichVuNguoiDung nguoiDung,
        DichVuHoanTatThanhToan hoanTat,
        Clock dongHo,
        @Value("${payment.qr.account-no:}") String taiKhoanNhan
    ) {
        this.donHang = donHang;
        this.thanhToan = thanhToan;
        this.nganHang = nganHang;
        this.chungTu = chungTu;
        this.nhatKy = nhatKy;
        this.nguoiDung = nguoiDung;
        this.hoanTat = hoanTat;
        this.dongHo = dongHo;
        this.taiKhoanNhan = taiKhoanNhan;
    }

    @Transactional
    public ThanhToan xacNhan(String maDon, YeuCauXacMinhChuyenKhoan yeuCau, String thuDienTu) {
        var quanTri = nguoiDung.layTaiKhoanHoatDong(thuDienTu);
        if (!"QUAN_TRI".equals(quanTri.vaiTro())) throw loi(
            HttpStatus.FORBIDDEN,
            "Chỉ Admin được xác minh chuyển khoản thủ công."
        );
        if (
            yeuCau == null ||
            !yeuCau.daXacMinh() ||
            yeuCau.maGiaoDich() == null ||
            !yeuCau.maGiaoDich().matches("[A-Za-z0-9_-]{4,100}") ||
            yeuCau.soTien() == null ||
            yeuCau.soTien().signum() <= 0 ||
            yeuCau.soTien().stripTrailingZeros().scale() > 0 ||
            yeuCau.soTien().precision() - yeuCau.soTien().scale() > 10 ||
            yeuCau.maChungTu() == null ||
            yeuCau.giaoDichLuc() == null ||
            yeuCau.giaoDichLuc().getNano() != 0 ||
            yeuCau.ghiChu() == null ||
            yeuCau.ghiChu().trim().length() < 10 ||
            yeuCau.ghiChu().length() > 500
        ) throw loi(
            HttpStatus.BAD_REQUEST,
            "Cần đầy đủ chứng từ, số tiền VND, thời điểm, ghi chú và xác nhận đã kiểm tra thực tế."
        );
        if (taiKhoanNhan.isBlank()) throw loi(
            HttpStatus.SERVICE_UNAVAILABLE,
            "Chưa cấu hình tài khoản nhận tiền của rạp."
        );
        if (!taiKhoanNhan.equals(yeuCau.taiKhoanNhan())) throw loi(
            HttpStatus.BAD_REQUEST,
            "Tài khoản nhận tiền không khớp cấu hình của rạp."
        );
        var don = donHang.timVaKhoa(maDon);
        if (don == null) throw loi(HttpStatus.NOT_FOUND, "Không tìm thấy đơn hàng.");
        var hienTai = LocalDateTime.now(dongHo).withNano(0);
        if (
            yeuCau.giaoDichLuc().isAfter(hienTai) || yeuCau.giaoDichLuc().isBefore(don.taoLuc())
        ) throw loi(HttpStatus.BAD_REQUEST, "Thời điểm giao dịch không phù hợp thời gian tạo đơn.");
        var giaoDichCu = nganHang.timVaKhoa(
            KhoGiaoDichNganHang.chuanHoaThamChieu(yeuCau.maGiaoDich())
        );
        if (giaoDichCu != null) {
            if (
                giaoDichCu.donHangId() == don.maSo() &&
                "THU_CONG".equals(giaoDichCu.nguon()) &&
                yeuCau.maChungTu().equals(giaoDichCu.chungTuId()) &&
                yeuCau.soTien().compareTo(giaoDichCu.soTien()) == 0 &&
                yeuCau.giaoDichLuc().equals(giaoDichCu.giaoDichLuc()) &&
                yeuCau.ghiChu().trim().equals(giaoDichCu.ghiChu())
            ) return thanhToan.timThanhToanThanhCong(don.maSo());
            throw loi(
                HttpStatus.CONFLICT,
                "Mã tham chiếu ngân hàng đã được sử dụng; cần xem chi tiết đối soát."
            );
        }
        var tep = chungTu.tim(yeuCau.maChungTu(), true);
        if (tep == null || tep.nguoiTaiLen() != quanTri.maSo()) throw loi(
            HttpStatus.BAD_REQUEST,
            "Chứng từ phải do Admin đang xác minh tải lên."
        );
        if (chungTu.daSuDung(tep.ma())) throw loi(
            HttpStatus.CONFLICT,
            "Chứng từ đã được dùng cho một giao dịch khác."
        );
        if (
            !"CHO_THANH_TOAN".equals(don.trangThai()) ||
            don.hetHanLuc() == null ||
            !don.hetHanLuc().isAfter(hienTai) ||
            !donHang.coTheThanhToan(don.maSo(), hienTai)
        ) throw loi(
            HttpStatus.CONFLICT,
            "Đơn hết hạn, đã thanh toán hoặc dịch vụ không còn được bán; cần đối soát riêng."
        );
        if (
            yeuCau.soTien().compareTo(don.tongTien()) != 0 ||
            donHang.tinhTongChiTiet(don.maSo()).compareTo(don.tongTien()) != 0
        ) throw loi(
            HttpStatus.BAD_REQUEST,
            "Số tiền chứng từ phải khớp đúng tổng tiền và chi tiết đơn."
        );
        var giaoDich = thanhToan.taoThanhToanChuyenKhoan(
            don.maSo(),
            don.tongTien(),
            KhoGiaoDichNganHang.chuanHoaThamChieu(yeuCau.maGiaoDich()),
            hienTai
        );
        nganHang.luuThuCong(giaoDich.maSo(), yeuCau, quanTri.maSo(), hienTai);
        hoanTat.hoanTatThanhToan(don, hienTai);
        nhatKy.ghi(
            quanTri.maSo(),
            hienTai,
            "XAC_MINH_CHUYEN_KHOAN",
            "DON_HANG",
            don.ma(),
            "Thanh toán #" +
                giaoDich.maSo() +
                "; chứng từ " +
                tep.ma() +
                "; tham chiếu " +
                giaoDich.maGiaoDich()
        );
        return giaoDich;
    }

    private ResponseStatusException loi(HttpStatus trangThai, String thongBao) {
        return new ResponseStatusException(trangThai, thongBao);
    }

    @Transactional(readOnly = true)
    public java.util.List<KhoGiaoDichNganHang.GiaoDich> lichSu(String maDon, String thuDienTu) {
        if (!"QUAN_TRI".equals(nguoiDung.layTaiKhoanHoatDong(thuDienTu).vaiTro())) throw loi(
            HttpStatus.FORBIDDEN,
            "Chỉ Admin được xem chứng từ ngân hàng."
        );
        var don = donHang.timTheoMa(maDon);
        if (don == null) throw loi(HttpStatus.NOT_FOUND, "Không tìm thấy đơn hàng.");
        return nganHang.layTheoDon(don.maSo());
    }
}
