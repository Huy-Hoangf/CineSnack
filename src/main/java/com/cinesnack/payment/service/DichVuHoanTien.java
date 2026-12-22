package com.cinesnack.payment.service;

import com.cinesnack.account.service.DichVuNguoiDung;
import com.cinesnack.booking.repository.KhoDonHang;
import com.cinesnack.common.repository.KhoNhatKyQuanTri;
import com.cinesnack.notification.KhoThongBaoDonHang;
import com.cinesnack.payment.repository.*;
import com.cinesnack.payment.repository.KhoHoanTien.*;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class DichVuHoanTien {

    public record XacNhan(
        @JsonProperty("evidenceId") @NotBlank @Pattern(regexp = "[a-f0-9-]{36}") String maChungTu,
        @JsonProperty("reference")
        @NotBlank
        @Pattern(regexp = "[A-Za-z0-9_-]{4,100}")
        String thamChieu,
        @JsonProperty("amount")
        @NotNull
        @DecimalMin("1")
        @Digits(integer = 10, fraction = 0)
        BigDecimal soTien,
        @JsonProperty("note") @NotBlank @Size(min = 10, max = 500) String ghiChu,
        @JsonProperty("confirmed") @AssertTrue boolean daXacMinh,
        @JsonProperty("reviewedScope") @AssertTrue boolean daDoiChieuDichVu
    ) {}

    private final KhoHoanTien kho;
    private final KhoDonHang donHang;
    private final KhoChungTuGiaoDich chungTu;
    private final KhoNhatKyQuanTri nhatKy;
    private final KhoThongBaoDonHang thongBao;
    private final DichVuNguoiDung nguoiDung;
    private final Clock dongHo;

    public DichVuHoanTien(
        KhoHoanTien kho,
        KhoDonHang donHang,
        KhoChungTuGiaoDich chungTu,
        KhoNhatKyQuanTri nhatKy,
        KhoThongBaoDonHang thongBao,
        DichVuNguoiDung nguoiDung,
        Clock dongHo
    ) {
        this.kho = kho;
        this.donHang = donHang;
        this.chungTu = chungTu;
        this.nhatKy = nhatKy;
        this.thongBao = thongBao;
        this.nguoiDung = nguoiDung;
        this.dongHo = dongHo;
    }

    private long quanTri(String thuDienTu) {
        var taiKhoan = nguoiDung.layTaiKhoanHoatDong(thuDienTu);
        if (!"QUAN_TRI".equals(taiKhoan.vaiTro())) throw loi(
            HttpStatus.FORBIDDEN,
            "Chỉ Admin được xử lý hoàn tiền."
        );
        return taiKhoan.maSo();
    }

    private YeuCau yeuCau(long ma, boolean khoa) {
        var ketQua = kho.tim(ma, khoa);
        if (ketQua == null) throw loi(HttpStatus.NOT_FOUND, "Không tìm thấy yêu cầu hoàn tiền.");
        return ketQua;
    }

    @Transactional(readOnly = true)
    public List<YeuCau> danhSach(
        int trang,
        int kichThuoc,
        String tim,
        String trangThai,
        String thuDienTu
    ) {
        quanTri(thuDienTu);
        return kho.danhSach(trang, kichThuoc, tim.trim(), trangThai);
    }

    @Transactional(readOnly = true)
    public ChiTietYeuCau chiTiet(long ma, String thuDienTu) {
        quanTri(thuDienTu);
        return new ChiTietYeuCau(yeuCau(ma, false), kho.chiTiet(ma));
    }

    @Transactional
    public ChiTietYeuCau chuanBi(long ma, String thuDienTu) {
        long quanTri = quanTri(thuDienTu);
        var truocKhoa = yeuCau(ma, false);
        var don = donHang.timVaKhoa(truocKhoa.maDon());
        if (don == null || !"DA_THANH_TOAN".equals(don.trangThai())) throw loi(
            HttpStatus.CONFLICT,
            "Đơn chưa có thanh toán hợp lệ để hoàn."
        );
        var dichVu = kho.khoaDichVu(don.maSo());
        var yeuCau = yeuCau(ma, true);
        if (
            yeuCau.chuanBiLuc() != null || !"CHO_XU_LY".equals(yeuCau.trangThai())
        ) return new ChiTietYeuCau(yeuCau, kho.chiTiet(ma));
        var tienThu = kho.tienDaThu(don.maSo());
        var cacDong = new ArrayList<PhanBoTienHoan.DongGia>();
        for (var dong : dichVu) {
            if (dong.soLuong() < 1 || dong.soLuong() > 1000) throw loi(
                HttpStatus.CONFLICT,
                "Số lượng snapshot không hợp lệ; cần đối chiếu dữ liệu."
            );
            for (int thuTu = 1; thuTu <= dong.soLuong(); thuTu++) cacDong.add(
                new PhanBoTienHoan.DongGia(dong.loai(), dong.ma(), thuTu, dong.gia())
            );
        }
        BigDecimal tongGoc = cacDong
            .stream()
            .map(PhanBoTienHoan.DongGia::giaGoc)
            .reduce(BigDecimal.ZERO, BigDecimal::add);
        if (
            tienThu.compareTo(don.tongTien()) != 0 ||
            tongGoc.subtract(don.tienGiam()).compareTo(tienThu) != 0
        ) throw loi(
            HttpStatus.CONFLICT,
            "Tiền thu, giá snapshot và giảm giá không khớp; cần đối soát riêng."
        );
        List<PhanBoTienHoan.KetQua> phanBo;
        try {
            phanBo = PhanBoTienHoan.phanBo(cacDong, tienThu);
        } catch (IllegalArgumentException loi) {
            throw loi(HttpStatus.CONFLICT, loi.getMessage());
        }
        var hopLe = new HashSet<String>();
        int soYeuCau = kho.soYeuCauCuaDon(don.maSo());
        for (var dong : dichVu) {
            if (!"HUY".equals(dong.trangThai()) || dong.daSuDung()) continue;
            boolean dungPhamVi = dong.loai().equals("VE")
                ? Objects.equals(dong.suatChieu(), yeuCau.suatChieuId())
                : Objects.equals(dong.suatHuy(), yeuCau.suatChieuId()) ||
                  (dong.suatHuy() == null && soYeuCau == 1);
            if (dungPhamVi) for (int thuTu = 1; thuTu <= dong.soLuong(); thuTu++) hopLe.add(
                dong.loai() + ":" + dong.ma() + ":" + thuTu
            );
        }
        var daGiu = kho.donViDaGiu(don.maSo());
        var duocHoan = phanBo
            .stream()
            .filter(
                dong ->
                    hopLe.contains(dong.loai() + ":" + dong.maChiTiet() + ":" + dong.thuTu()) &&
                    !daGiu.contains(dong.loai() + ":" + dong.maChiTiet() + ":" + dong.thuTu())
            )
            .toList();
        if (duocHoan.isEmpty()) throw loi(
            HttpStatus.CONFLICT,
            "Chưa xác định được dịch vụ bị hủy chưa sử dụng; cần đối soát riêng."
        );
        boolean toanBo = !yeuCau.doiSoatRieng() && soYeuCau == 1;
        if (toanBo && (duocHoan.size() != cacDong.size() || !daGiu.isEmpty())) {
            throw loi(HttpStatus.CONFLICT, "Chưa thể hoàn toàn bộ đơn. Cần kiểm tra dịch vụ và khoản đã hoàn.");
        }
        // Lưu chi tiết để kiểm tra lại khi xác nhận. Đơn đủ điều kiện hoàn đúng số đã thu.
        BigDecimal soTien = toanBo ? tienThu : duocHoan
            .stream()
            .map(PhanBoTienHoan.KetQua::thucThu)
            .reduce(BigDecimal.ZERO, BigDecimal::add);
        if (
            soTien.compareTo(yeuCau.gioiHan()) > 0 ||
            soTien.add(kho.tienDaHoan(don.maSo())).compareTo(tienThu) > 0
        ) throw loi(HttpStatus.CONFLICT, "Khoản hoàn vượt giới hạn thực thu.");
        for (var dong : duocHoan) kho.themChiTiet(yeuCau, dong);
        var hienTai = LocalDateTime.now(dongHo).withNano(0);
        kho.luuChuanBi(ma, soTien, hienTai);
        if (soTien.signum() == 0) kho.khongCanHoan(ma, quanTri, hienTai);
        nhatKy.ghi(
            quanTri,
            hienTai,
            "DOI_CHIEU_HOAN_TIEN",
            "YEU_CAU_HOAN",
            Long.toString(ma),
            "Đã xác định " +
                duocHoan.size() +
                " đơn vị dịch vụ bị hủy; cần hoàn " +
                soTien.toPlainString() +
                " VND."
        );
        return new ChiTietYeuCau(yeuCau(ma, false), kho.chiTiet(ma));
    }

    @Transactional
    public ChiTietYeuCau xacNhan(long ma, XacNhan xacNhan, String thuDienTu) {
        long quanTri = quanTri(thuDienTu);
        if (
            xacNhan == null ||
            !xacNhan.daXacMinh() ||
            !xacNhan.daDoiChieuDichVu() ||
            xacNhan.soTien() == null ||
            xacNhan.soTien().signum() <= 0 ||
            xacNhan.soTien().stripTrailingZeros().scale() > 0 ||
            xacNhan.maChungTu() == null ||
            xacNhan.thamChieu() == null ||
            !xacNhan.thamChieu().matches("[A-Za-z0-9_-]{4,100}") ||
            xacNhan.ghiChu() == null ||
            xacNhan.ghiChu().trim().length() < 10 ||
            xacNhan.ghiChu().length() > 500
        ) throw loi(
            HttpStatus.BAD_REQUEST,
            "Cần chứng từ, số tiền và xác nhận đã đối chiếu giao dịch hoàn cùng phạm vi dịch vụ."
        );
        var truocKhoa = yeuCau(ma, false);
        var don = donHang.timVaKhoa(truocKhoa.maDon());
        var dichVu = kho.khoaDichVu(truocKhoa.donHangId());
        var yeuCau = yeuCau(ma, true);
        String thamChieu = KhoGiaoDichNganHang.chuanHoaThamChieu(xacNhan.thamChieu());
        if ("DA_HOAN_TIEN".equals(yeuCau.trangThai())) {
            if (
                xacNhan.maChungTu().equals(yeuCau.chungTu()) &&
                thamChieu.equals(yeuCau.thamChieu()) &&
                xacNhan.soTien().compareTo(yeuCau.daHoan()) == 0 &&
                xacNhan.ghiChu().trim().equals(yeuCau.ghiChu())
            ) return new ChiTietYeuCau(yeuCau, kho.chiTiet(ma));
            throw loi(HttpStatus.CONFLICT, "Yêu cầu đã hoàn với bằng chứng khác.");
        }
        if (
            !"CHO_XU_LY".equals(yeuCau.trangThai()) ||
            yeuCau.chuanBiLuc() == null ||
            yeuCau.canHoan() == null ||
            xacNhan.soTien().compareTo(yeuCau.canHoan()) != 0
        ) throw loi(
            HttpStatus.CONFLICT,
            "Cần đối chiếu dịch vụ trước; số tiền phải đúng khoản hoàn đã phân bổ."
        );
        var chiTiet = kho.chiTiet(ma);
        if (chiTiet.isEmpty() || chiTiet.stream().map(ChiTiet::soTienHoan)
            .reduce(BigDecimal.ZERO, BigDecimal::add).compareTo(xacNhan.soTien()) != 0) {
            throw loi(HttpStatus.CONFLICT, "Chi tiết hoàn không khớp số tiền đã đối chiếu.");
        }
        for (var dong : chiTiet) {
            var goc = dichVu
                .stream()
                .filter(d -> d.loai().equals(dong.loai()) && d.ma() == dong.maDichVu())
                .findFirst()
                .orElseThrow();
            if (goc.daSuDung() || !"HUY".equals(goc.trangThai())) throw loi(
                HttpStatus.CONFLICT,
                "Dịch vụ đã thay đổi; chưa thể ghi nhận hoàn tiền."
            );
        }
        if (
            don == null ||
            kho.tienDaHoan(don.maSo()).add(xacNhan.soTien()).compareTo(kho.tienDaThu(don.maSo())) >
                0
        ) throw loi(HttpStatus.CONFLICT, "Tổng khoản hoàn vượt số tiền đã thu.");
        var tep = chungTu.tim(xacNhan.maChungTu(), true);
        if (tep == null || tep.nguoiTaiLen() != quanTri) throw loi(
            HttpStatus.BAD_REQUEST,
            "Chứng từ phải do Admin đang xử lý tải lên."
        );
        if (chungTu.daSuDung(tep.ma()) || kho.daDungThamChieu(thamChieu)) throw loi(
            HttpStatus.CONFLICT,
            "Chứng từ hoặc mã tham chiếu hoàn đã được sử dụng."
        );
        var hienTai = LocalDateTime.now(dongHo).withNano(0);
        kho.luuChiTra(thamChieu, ma, null, tep.ma(), xacNhan.soTien(), quanTri, hienTai);
        kho.hoanTat(
            ma,
            xacNhan.soTien(),
            quanTri,
            hienTai,
            tep.ma(),
            thamChieu,
            xacNhan.ghiChu().trim()
        );
        nhatKy.ghi(
            quanTri,
            hienTai,
            "XAC_NHAN_HOAN_TIEN",
            "YEU_CAU_HOAN",
            Long.toString(ma),
            "Đã xác minh hoàn " +
                xacNhan.soTien().toPlainString() +
                " VND; chứng từ " +
                tep.ma() +
                "; tham chiếu " +
                thamChieu
        );
        thongBao.tao(
            don.maSo(),
            "HOAN_TIEN:" + ma,
            "HOAN_TIEN",
            "Đã ghi nhận hoàn tiền đơn " + don.ma(),
            "CineSnack đã xác minh khoản hoàn " +
                xacNhan.soTien().toPlainString() +
                " VND cho các dịch vụ bị hủy. Mã tham chiếu: " +
                thamChieu +
                ". Vé và dịch vụ bị hủy không còn được sử dụng.",
            hienTai
        );
        return new ChiTietYeuCau(yeuCau(ma, false), chiTiet);
    }

    private ResponseStatusException loi(HttpStatus trangThai, String thongBao) {
        return new ResponseStatusException(trangThai, thongBao);
    }
}
