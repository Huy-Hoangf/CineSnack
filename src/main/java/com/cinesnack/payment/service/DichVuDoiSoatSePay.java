package com.cinesnack.payment.service;

import com.cinesnack.account.service.DichVuNguoiDung;
import com.cinesnack.payment.repository.KhoDoiSoatSePay;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class DichVuDoiSoatSePay {

    public record KetQua(
        @com.fasterxml.jackson.annotation.JsonProperty("status") String trangThai,
        @com.fasterxml.jackson.annotation.JsonProperty("note") String ghiChu,
        @com.fasterxml.jackson.annotation.JsonProperty("reference") String thamChieu,
        @com.fasterxml.jackson.annotation.JsonProperty("amount") BigDecimal soTien,
        @com.fasterxml.jackson.annotation.JsonProperty("confirmed") boolean daXacNhan,
        @com.fasterxml.jackson.annotation.JsonProperty("evidenceId") String maChungTu
    ) {
        public KetQua {
            thamChieu=com.cinesnack.payment.repository.KhoGiaoDichNganHang.chuanHoaThamChieu(thamChieu);
        }
        public KetQua(
            String trangThai,
            String ghiChu,
            String thamChieu,
            BigDecimal soTien,
            boolean daXacNhan
        ) {
            this(trangThai, ghiChu, thamChieu, soTien, daXacNhan, null);
        }
    }

    private final KhoDoiSoatSePay kho;
    private final DichVuNguoiDung nguoiDung;
    private final Clock dongHo;
    private final com.cinesnack.payment.repository.KhoChungTuGiaoDich chungTu;
    private final com.cinesnack.payment.repository.KhoHoanTien hoanTien;

    public DichVuDoiSoatSePay(
        KhoDoiSoatSePay kho,
        DichVuNguoiDung nguoiDung,
        Clock dongHo,
        com.cinesnack.payment.repository.KhoChungTuGiaoDich chungTu,
        com.cinesnack.payment.repository.KhoHoanTien hoanTien
    ) {
        this.kho = kho;
        this.nguoiDung = nguoiDung;
        this.dongHo = dongHo;
        this.chungTu = chungTu;
        this.hoanTien = hoanTien;
    }

    private long quanTri(String thuDienTu) {
        var taiKhoan = nguoiDung.layTaiKhoanHoatDong(thuDienTu);
        if (!"QUAN_TRI".equals(taiKhoan.vaiTro())) throw new ResponseStatusException(
            HttpStatus.FORBIDDEN
        );
        return taiKhoan.maSo();
    }

    @Transactional(readOnly = true)
    public List<KhoDoiSoatSePay.DongDoiSoat> danhSach(
        int trang,
        int kichThuoc,
        String q,
        String trangThai,
        String lyDo,
        String thuDienTu
    ) {
        quanTri(thuDienTu);
        return kho.danhSach(trang, kichThuoc, q.trim(), trangThai, lyDo);
    }

    @Transactional
    public void xuLy(long maSo, KetQua ketQua, String thuDienTu) {
        long maNguoiDung = quanTri(thuDienTu);
        if (
            ketQua == null ||
            !ketQua.daXacNhan() ||
            ketQua.ghiChu() == null ||
            ketQua.ghiChu().isBlank() ||
            ketQua.ghiChu().length() > 500 ||
            !List.of("DA_XU_LY", "DA_HOAN_TIEN").contains(
                ketQua.trangThai() == null ? "" : ketQua.trangThai()
            )
        ) throw new ResponseStatusException(
            HttpStatus.BAD_REQUEST,
            "Vui lòng xác nhận kết quả và nhập ghi chú hợp lệ"
        );
        boolean hoanTien = "DA_HOAN_TIEN".equals(ketQua.trangThai());
        if (
            hoanTien &&
            (ketQua.thamChieu() == null ||
                ketQua.thamChieu().isBlank() ||
                ketQua.thamChieu().length() > 100 ||
                ketQua.soTien() == null ||
                ketQua.soTien().signum() <= 0 ||
                ketQua.soTien().stripTrailingZeros().scale() > 0)
        ) throw new ResponseStatusException(
            HttpStatus.BAD_REQUEST,
            "Cần số tiền VND và mã tham chiếu hoàn tiền thực tế"
        );
        if (
            !hoanTien &&
            (ketQua.soTien() != null || ketQua.thamChieu() != null || ketQua.maChungTu() != null)
        ) throw new ResponseStatusException(
            HttpStatus.BAD_REQUEST,
            "Chỉ nhập thông tin hoàn khi đã hoàn tiền"
        );
        var hienTai = LocalDateTime.now(dongHo).withNano(0);
        if (hoanTien) {
            if (
                ketQua.maChungTu() == null || !ketQua.maChungTu().matches("[a-f0-9-]{36}")
            ) throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Cần chứng từ hoàn tiền thực tế đã tải lên."
            );
            var dong = kho.layVaKhoa(maSo);
            if ("CHO_XU_LY".equals(dong.get("trang_thai_xu_ly"))) {
                var tep = chungTu.tim(ketQua.maChungTu(), true);
                if (
                    tep == null || tep.nguoiTaiLen() != maNguoiDung
                ) throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Chứng từ phải do Admin đang xác minh tải lên."
                );
                if (
                    chungTu.daSuDung(tep.ma()) ||
                    this.hoanTien.daDungThamChieu(ketQua.thamChieu().trim())
                ) throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Chứng từ hoặc tham chiếu hoàn đã được sử dụng."
                );
                this.hoanTien.luuChiTra(
                    ketQua.thamChieu().trim(),
                    null,
                    maSo,
                    tep.ma(),
                    ketQua.soTien(),
                    maNguoiDung,
                    hienTai
                );
            }
        }
        kho.xuLy(maSo, ketQua, maNguoiDung, hienTai);
    }

    @Transactional(readOnly = true)
    public KhoDoiSoatSePay.ChiTiet chiTiet(long ma, String thuDienTu) {
        quanTri(thuDienTu);
        return kho.chiTiet(ma);
    }
}
