package com.cinesnack.catalog.service;

import com.cinesnack.account.service.DichVuNguoiDung;
import com.cinesnack.booking.repository.KhoDonHang;
import com.cinesnack.catalog.repository.KhoHuySuat;
import com.cinesnack.payment.service.DichVuHoanTien;
import java.time.Clock;
import java.time.LocalDateTime;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class DichVuHuySuat {

    private final KhoHuySuat kho;
    private final KhoDonHang don;
    private final DichVuNguoiDung dichVuNguoiDung;
    private final Clock dongHo;
    private final DichVuHoanTien hoanTien;

    public DichVuHuySuat(
        KhoHuySuat kho,
        KhoDonHang don,
        DichVuNguoiDung dichVuNguoiDung,
        Clock dongHo,
        DichVuHoanTien hoanTien
    ) {
        this.kho = kho;
        this.don = don;
        this.dichVuNguoiDung = dichVuNguoiDung;
        this.dongHo = dongHo;
        this.hoanTien = hoanTien;
    }

    private long quanTri(String thuDienTu) {
        var nguoiDung = dichVuNguoiDung.layTaiKhoanHoatDong(thuDienTu);
        if (!"QUAN_TRI".equals(nguoiDung.vaiTro())) throw new ResponseStatusException(
            HttpStatus.FORBIDDEN,
            "Chỉ quản trị được hủy suất chiếu."
        );
        return nguoiDung.maSo();
    }

    @Transactional(readOnly = true)
    public KhoHuySuat.XemTruoc xemTruoc(long maSuat, String thuDienTu) {
        quanTri(thuDienTu);
        return yeuCauSuat(maSuat);
    }

    private KhoHuySuat.XemTruoc yeuCauSuat(long maSuat) {
        var suat = kho.xemTruoc(maSuat);
        if (suat == null) throw new ResponseStatusException(
            HttpStatus.NOT_FOUND,
            "Không tìm thấy suất chiếu."
        );
        return suat;
    }

    @Transactional
    public KhoHuySuat.XemTruoc huy(long maSuat, String lyDo, boolean xacNhan, String thuDienTu) {
        return xuLy(maSuat, lyDo, xacNhan, thuDienTu, false, null);
    }

    @Transactional
    public KhoHuySuat.XemTruoc dungKhanCap(long maSuat, String lyDo, boolean xacNhan, String thuDienTu) {
        return xuLy(maSuat, lyDo, xacNhan, thuDienTu, true, null);
    }

    @Transactional(propagation = org.springframework.transaction.annotation.Propagation.REQUIRES_NEW)
    public void dungTrongPhong(long phong, long suat, String lyDo, String taiKhoan) {
        xuLy(suat, lyDo, true, taiKhoan, true, phong);
    }

    private KhoHuySuat.XemTruoc xuLy(long maSuat, String lyDo, boolean xacNhan, String thuDienTu, boolean khanCap, Long phong) {
        long maQuanTri = quanTri(thuDienTu);
        if (
            !xacNhan || lyDo == null || lyDo.isBlank() || lyDo.trim().length() > 500
        ) throw new ResponseStatusException(
            HttpStatus.BAD_REQUEST,
            "Cần lý do và xác nhận hủy suất chiếu."
        );
        // Same order→show lock direction as payment. After taking the show lock,
        // detect an order created during discovery and roll back instead of reversing locks.
        var cacMa = kho.maDonAnhHuong(maSuat);
        for (var ma : cacMa) don.timVaKhoa(ma);
        if (phong != null && !kho.khoaPhongDangNgung(phong))
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Phòng chưa tạm ngừng.");
        if (!kho.khoaSuat(maSuat)) throw new ResponseStatusException(
            HttpStatus.NOT_FOUND,
            "Không tìm thấy suất chiếu."
        );
        if (phong != null && !kho.thuocPhong(maSuat, phong))
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Suất không thuộc phòng này.");
        if (!cacMa.equals(kho.maDonAnhHuong(maSuat))) throw new ResponseStatusException(
            HttpStatus.CONFLICT,
            "Có đơn mới vừa tạo; hãy xem lại ảnh hưởng trước khi hủy."
        );
        kho.khoaVe(maSuat);
        var suat = yeuCauSuat(maSuat);
        if (suat.daGhiNhanHuy()) return suat;
        var hienTai = LocalDateTime.now(dongHo).withNano(0);
        if ("HUY".equals(suat.trangThai())) throw new ResponseStatusException(
            HttpStatus.CONFLICT,
            "Suất đã hủy nhưng thiếu lịch sử hủy. Cần kiểm tra thủ công."
        );
        if (!suat.ketThuc().isAfter(hienTai)) throw new ResponseStatusException(
            HttpStatus.CONFLICT, "Suất chiếu đã kết thúc."
        );
        if (!khanCap && !suat.batDau().isAfter(hienTai)) throw new ResponseStatusException(
            HttpStatus.CONFLICT,
            "Không thể hủy suất đã bắt đầu."
        );
        if (!khanCap && suat.veDaSoat() > 0) throw new ResponseStatusException(
            HttpStatus.CONFLICT,
            "Không thể hủy suất đã có vé được soát."
        );
        if (!khanCap && kho.coBapNuocDaNhan(maSuat)) throw new ResponseStatusException(
            HttpStatus.CONFLICT,
            "Không thể hủy toàn suất vì khách đã nhận bắp nước. Cần quản lý kiểm tra riêng."
        );
        if (!khanCap && kho.coDonChuaTraHonHop(maSuat)) throw new ResponseStatusException(
            HttpStatus.CONFLICT,
            "Có đơn chưa trả tiền thuộc nhiều suất; cần xử lý thủ công để giữ đúng giảm giá và phần không bị ảnh hưởng."
        );
        kho.ghiNhanHuy(maSuat, maQuanTri, lyDo.trim(), hienTai, khanCap);
        kho.taoYeuCauHoan(maSuat);
        kho.voHieuHoaVeVaDonChuaTra(maSuat);
        // Cùng giao dịch hủy suất. Chỉ tính khoản cần hoàn, chưa ghi nhận chi tiền.
        for (long maHoan : kho.maHoanToanBo(maSuat)) {
            try {
                hoanTien.chuanBi(maHoan, thuDienTu);
            } catch (ResponseStatusException loi) {
                if (!khanCap || loi.getStatusCode().value() != 409) throw loi;
                kho.canDoiChieu(maHoan);
            }
        }
        kho.thongBaoHuy(maSuat, lyDo.strip(), khanCap, hienTai, suat.donLienQuan());
        return yeuCauSuat(maSuat);
    }
}
