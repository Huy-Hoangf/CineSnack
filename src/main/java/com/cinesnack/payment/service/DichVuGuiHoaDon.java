package com.cinesnack.payment.service;

import com.cinesnack.account.service.DichVuNguoiDung;
import com.cinesnack.booking.entity.DonHang;
import com.cinesnack.booking.repository.KhoDonHang;
import com.cinesnack.booking.security.DichVuTokenDonKhach;
import com.cinesnack.payment.repository.KhoThanhToan;
import com.cinesnack.payment.repository.KhoThanhToan.LanGuiThu;
import java.io.IOException;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.server.ResponseStatusException;

@Service
public class DichVuGuiHoaDon {

    private static final Logger LOG = LoggerFactory.getLogger(DichVuGuiHoaDon.class);
    private final KhoThanhToan khoThanhToan;
    private final KhoDonHang khoDonHang;
    private final DichVuNguoiDung dichVuNguoiDung;
    private final DichVuTokenDonKhach tokenDonKhach;
    private final DichVuGuiThuGmail gmail;
    private final DichVuChiTietThuThanhToan chiTiet;
    private final BoTaoPdfHoaDon pdf;
    private final TransactionTemplate giaoDich;
    private final Clock dongHo;

    public DichVuGuiHoaDon(
        KhoThanhToan khoThanhToan,
        KhoDonHang khoDonHang,
        DichVuNguoiDung dichVuNguoiDung,
        DichVuTokenDonKhach tokenDonKhach,
        DichVuGuiThuGmail gmail,
        DichVuChiTietThuThanhToan chiTiet,
        BoTaoPdfHoaDon pdf,
        PlatformTransactionManager manager,
        Clock dongHo
    ) {
        this.khoThanhToan = khoThanhToan;
        this.khoDonHang = khoDonHang;
        this.dichVuNguoiDung = dichVuNguoiDung;
        this.tokenDonKhach = tokenDonKhach;
        this.gmail = gmail;
        this.chiTiet = chiTiet;
        this.pdf = pdf;
        this.giaoDich = new TransactionTemplate(manager);
        this.dongHo = dongHo;
    }

    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    public void guiSauThanhToan(ThanhToanDaXacNhan thanhToan) {
        Long maLanGui = khoThanhToan.batDauGuiHoaDon(thanhToan.maDonHang(), hienTai());
        if (maLanGui != null) guiThu(maLanGui, thanhToan);
    }

    public void xuLyHangDoi() {
        LocalDateTime hienTai = hienTai();
        khoThanhToan.danhDauGuiChuaXacDinh(hienTai.minusMinutes(5), hienTai);
        for (String maDon : khoThanhToan.layMaDonChoGui(5)) {
            try {
                DonHang don = khoDonHang.timTheoMa(maDon);
                if (don == null || !"DA_THANH_TOAN".equals(don.trangThai())) continue;
                guiSauThanhToan(
                    new ThanhToanDaXacNhan(
                        don.ma(),
                        don.thuDienTu(),
                        don.tongTien(),
                        tokenDonKhach.tao(don)
                    )
                );
            } catch (RuntimeException loi) {
                LOG.warn("Không xử lý được hàng đợi hóa đơn cho đơn {}", maDon);
            }
        }
    }

    @Transactional(readOnly = true)
    public List<LanGuiThu> lichSu(String ma, String emailNhanVien) {
        maNhanVien(emailNhanVien);
        DonHang donHang = yeuCauDaThanhToan(khoDonHang.timTheoMa(ma));
        LocalDateTime mocGio = hienTai().minusMinutes(2);
        return khoThanhToan
            .lichSuGuiHoaDon(donHang.maSo(), 25)
            .stream()
            .map(lanThu -> trangThaiHienThi(lanThu, mocGio))
            .toList();
    }

    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    public void guiLai(String ma, long maLanGuiDuKien, String emailNhanVien) {
        giaoDich.executeWithoutResult(trangThai -> {
            long maNhanVien = maNhanVien(emailNhanVien);
            DonHang donHang = yeuCauDaThanhToan(khoDonHang.timVaKhoa(ma));
            if (donHang.thuDienTu() == null || donHang.thuDienTu().isBlank()) {
                throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Đơn chưa có email nhận hóa đơn"
                );
            }
            LocalDateTime hienTai = hienTai();
            var lanCuoi = khoThanhToan
                .lichSuGuiHoaDon(donHang.maSo(), 1)
                .stream()
                .findFirst()
                .orElse(null);
            if (lanCuoi == null || lanCuoi.maSo() != maLanGuiDuKien) {
                throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Trạng thái gửi đã thay đổi hoặc chưa thể gửi lại"
                );
            }
            boolean thatBai = "FAILED".equals(lanCuoi.trangThai());
            if ("PENDING".equals(lanCuoi.trangThai())) {
                thatBai = khoThanhToan.danhDauQuaHanChoGui(
                    maLanGuiDuKien,
                    hienTai.minusMinutes(2),
                    hienTai
                );
            }
            if (!thatBai) {
                throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Trạng thái gửi đã thay đổi hoặc chưa thể gửi lại"
                );
            }
            khoThanhToan.taoLanGuiLai(donHang.maSo(), maNhanVien, hienTai);
        });
        // Bản ghi PENDING đã commit; worker thực hiện gửi và tạo file đính kèm.
    }

    private void guiThu(long maLanGui, ThanhToanDaXacNhan thanhToan) {
        ChiTietThuThanhToan chiTietThu;
        byte[] tepDinhKem;
        try {
            chiTietThu = chiTiet.taiDonDaThanhToan(thanhToan.maDonHang());
            tepDinhKem = pdf.taoPdf(thanhToan, chiTietThu);
        } catch (IOException | RuntimeException e) {
            LOG.error("Không chuẩn bị được hóa đơn cho đơn {}", thanhToan.maDonHang(), e);
            khoThanhToan.ketThucGuiHoaDon(maLanGui, "FAILED", hienTai());
            return;
        }
        DichVuGuiThuGmail.KetQua ketQua;
        try {
            ketQua = java.util.Objects.requireNonNull(
                gmail.guiThu(thanhToan, chiTietThu, tepDinhKem)
            );
        } catch (RuntimeException e) {
            LOG.warn("Chưa xác định được kết quả gửi cho đơn {}", thanhToan.maDonHang(), e);
            ketQua = DichVuGuiThuGmail.KetQua.UNKNOWN;
        }
        khoThanhToan.ketThucGuiHoaDon(maLanGui, ketQua.name(), hienTai());
    }

    private LanGuiThu trangThaiHienThi(LanGuiThu lanThu, LocalDateTime mocGio) {
        if (lanThu.capNhatLuc().toLocalDateTime().isAfter(mocGio)) return lanThu;
        String trangThai = switch (lanThu.trangThai()) {
            case "PENDING" -> "FAILED";
            case "SENDING" -> "UNKNOWN";
            default -> lanThu.trangThai();
        };
        return new LanGuiThu(lanThu.maSo(), lanThu.maNhanVien(), trangThai, lanThu.capNhatLuc());
    }

    private DonHang yeuCauDaThanhToan(DonHang donHang) {
        if (donHang == null) throw new ResponseStatusException(
            HttpStatus.NOT_FOUND,
            "Không tìm thấy đơn hàng"
        );
        if (!"DA_THANH_TOAN".equals(donHang.trangThai())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Đơn chưa thanh toán");
        }
        return donHang;
    }

    private long maNhanVien(String thuDienTu) {
        var nhanVien = dichVuNguoiDung.layTaiKhoanHoatDong(thuDienTu);
        if (!nhanVien.laNhanVien()) throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        return nhanVien.maSo();
    }

    private LocalDateTime hienTai() {
        return LocalDateTime.now(dongHo).truncatedTo(ChronoUnit.SECONDS);
    }
}
