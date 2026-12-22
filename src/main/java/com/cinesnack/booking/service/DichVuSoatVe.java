package com.cinesnack.booking.service;

import com.cinesnack.account.service.DichVuNguoiDung;
import com.cinesnack.booking.entity.Ve;
import com.cinesnack.booking.repository.KhoSoatVe;
import com.cinesnack.catalog.service.DichVuChinhSachRap;
import java.time.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class DichVuSoatVe {

    private final KhoSoatVe khoDuLieu;
    private final DichVuNguoiDung dichVuNguoiDung;
    private final Clock dongHo;
    private final DichVuChinhSachRap chinhSach;

    public DichVuSoatVe(
        KhoSoatVe khoDuLieu,
        DichVuNguoiDung dichVuNguoiDung,
        Clock dongHo,
        DichVuChinhSachRap chinhSach
    ) {
        this.khoDuLieu = khoDuLieu;
        this.dichVuNguoiDung = dichVuNguoiDung;
        this.dongHo = dongHo;
        this.chinhSach = chinhSach;
    }

    public record KetQua(
        @com.fasterxml.jackson.annotation.JsonProperty("ticket") Ve ve,
        @com.fasterxml.jackson.annotation.JsonProperty("checkedAt") OffsetDateTime soatLuc,
        @com.fasterxml.jackson.annotation.JsonProperty("staffId") long maNhanVien
    ) {}

    public record KetQuaIn(
        @com.fasterxml.jackson.annotation.JsonProperty("ticket") Ve ve,
        @com.fasterxml.jackson.annotation.JsonProperty("printedAt") OffsetDateTime inLuc,
        @com.fasterxml.jackson.annotation.JsonProperty("staffId") long maNhanVien
    ) {}

    private LocalDateTime lucHienTai() {
        return LocalDateTime.now(dongHo.withZone(ZoneId.of("Asia/Ho_Chi_Minh"))).withNano(0);
    }

    @Transactional
    public KhoSoatVe.YeuCauInLai yeuCauInLai(String ma, String lyDo, String thuDienTu) {
        var nhanVien = dichVuNguoiDung.layTaiKhoanHoatDong(thuDienTu);
        if (!"NHAN_VIEN".equals(nhanVien.vaiTro())) throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        if (lyDo == null || lyDo.isBlank() || lyDo.length() > 500)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Cần nhập lý do in lại (tối đa 500 ký tự).");
        var yeuCau = khoDuLieu.taoYeuCauInLai(ma.trim(), nhanVien.maSo(), lyDo.trim(), lucHienTai());
        if (yeuCau == null) throw new ResponseStatusException(HttpStatus.CONFLICT,
            "Vé không đủ điều kiện in lại hoặc đã có yêu cầu đang chờ xử lý.");
        return yeuCau;
    }

    @Transactional(readOnly = true)
    public java.util.List<KhoSoatVe.YeuCauInLai> dsYeuCauInLai(String thuDienTu) {
        var nguoi = dichVuNguoiDung.layTaiKhoanHoatDong(thuDienTu);
        if (!nguoi.laNhanVien()) throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        return khoDuLieu.dsYeuCauInLai("QUAN_TRI".equals(nguoi.vaiTro()) ? null : nguoi.maSo());
    }

    @Transactional
    public void quyetDinhInLai(long id, boolean duyet, String ghiChu, String thuDienTu) {
        var quanTri = dichVuNguoiDung.layTaiKhoanHoatDong(thuDienTu);
        if (!"QUAN_TRI".equals(quanTri.vaiTro())) throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        if (ghiChu == null || ghiChu.isBlank() || ghiChu.length() > 500)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Cần nhập lý do quyết định.");
        if (!khoDuLieu.quyetDinhInLai(id, quanTri.maSo(), duyet, ghiChu.trim(), lucHienTai()))
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Yêu cầu đã xử lý hoặc vé không còn đủ điều kiện.");
    }

    @Transactional
    public KetQuaIn phatHanhVe(String ma, String thuDienTu) {
        var nhanVien = dichVuNguoiDung.layTaiKhoanHoatDong(thuDienTu);
        if (!"NHAN_VIEN".equals(nhanVien.vaiTro())) throw new ResponseStatusException(
            HttpStatus.FORBIDDEN,
            "Chỉ nhân viên được in vé."
        );
        LocalDateTime hienTai = LocalDateTime.now(
            dongHo.withZone(ZoneId.of("Asia/Ho_Chi_Minh"))
        ).withNano(0);
        if (
            khoDuLieu.danhDauDaIn(ma.trim(), nhanVien.maSo(), hienTai) != 1
        ) throw new ResponseStatusException(
            HttpStatus.CONFLICT,
            "Vé chưa thanh toán, đã in, đã soát hoặc không hợp lệ."
        );
        khoDuLieu.luuLichSuIn(
            ma.trim(),
            nhanVien.maSo(),
            hienTai,
            null,
            java.util.UUID.randomUUID().toString()
        );
        return new KetQuaIn(
            khoDuLieu.timThongTinVe(ma.trim()),
            hienTai.atOffset(ZoneOffset.ofHours(7)),
            nhanVien.maSo()
        );
    }

    @Transactional
    public KetQuaIn phatHanhVe(String ma, String thuDienTu, String lyDo, String maYeuCau) {
        if (maYeuCau == null) maYeuCau = java.util.UUID.randomUUID().toString();
        if (
            !maYeuCau.matches(
                "[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}"
            ) ||
            (lyDo != null && lyDo.length() > 500)
        ) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Thông tin yêu cầu in không hợp lệ."
            );
        }
        var nhanVien = dichVuNguoiDung.layTaiKhoanHoatDong(thuDienTu);
        if (!"NHAN_VIEN".equals(nhanVien.vaiTro())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Chỉ nhân viên được in vé.");
        }
        LocalDateTime luc = LocalDateTime.now(
            dongHo.withZone(ZoneId.of("Asia/Ho_Chi_Minh"))
        ).withNano(0);
        if (
            !khoDuLieu.ghiNhanYeuCauIn(
                ma.trim(),
                nhanVien.maSo(),
                luc,
                lyDo == null ? null : lyDo.trim(),
                maYeuCau.toLowerCase(java.util.Locale.ROOT)
            )
        ) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Vé không hợp lệ, đã soát, đã hủy hoặc chưa thanh toán. In lại phải được Admin duyệt."
            );
        }
        return new KetQuaIn(
            khoDuLieu.timThongTinVe(ma.trim()),
            luc.atOffset(ZoneOffset.ofHours(7)),
            nhanVien.maSo()
        );
    }

    @Transactional
    public java.util.List<KetQuaIn> phatHanhLoat(
        java.util.List<String> codes,
        String thuDienTu,
        String lyDo,
        String maYeuCau
    ) {
        if (
            codes.isEmpty() ||
            codes.size() > 100 ||
            codes
                .stream()
                .map(c -> c.trim().toUpperCase(java.util.Locale.ROOT))
                .distinct()
                .count() != codes.size()
        ) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Danh sách vé không hợp lệ hoặc bị trùng."
            );
        }
        String maChung = maYeuCau == null ? java.util.UUID.randomUUID().toString() : maYeuCau;
        // Stable lock ordering for overlapping batches from different terminals.
        return codes
            .stream()
            .sorted(String.CASE_INSENSITIVE_ORDER)
            .map(ma -> phatHanhVe(ma, thuDienTu, lyDo, maChung))
            .toList();
    }

    @Transactional
    public java.util.List<KetQuaIn> phatHanhLoat(java.util.List<String> codes, String thuDienTu) {
        if (
            codes.isEmpty() ||
            codes.size() > 100 ||
            codes
                .stream()
                .map(c -> c.trim().toUpperCase(java.util.Locale.ROOT))
                .distinct()
                .count() != codes.size()
        ) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Danh sách vé không hợp lệ hoặc bị trùng"
            );
        }
        return codes
            .stream()
            .map(ma -> phatHanhVe(ma, thuDienTu))
            .toList();
    }

    @Transactional
    public KetQua kiemVe(String ma, String thuDienTu) {
        var nhanVien = dichVuNguoiDung.layTaiKhoanHoatDong(thuDienTu);
        if (!nhanVien.laNhanVien()) throw new ResponseStatusException(
            HttpStatus.FORBIDDEN,
            "Chỉ nhân viên hoặc quản trị được soát vé."
        );
        LocalDateTime hienTai = LocalDateTime.now(
            dongHo.withZone(ZoneId.of("Asia/Ho_Chi_Minh"))
        ).withNano(0);
        if (
            khoDuLieu.kiemVe(
                ma.trim(),
                nhanVien.maSo(),
                hienTai,
                chinhSach.chinhSachHienTai().soPhutSoatTre()
            ) != 1
        ) throw new ResponseStatusException(
            HttpStatus.CONFLICT,
            "Vé không hợp lệ, đã soát, chưa thanh toán hoặc ngoài giờ soát theo chính sách rạp (mở từ 30 phút trước giờ chiếu, luôn trước khi kết thúc)."
        );
        return new KetQua(
            khoDuLieu.timThongTinVe(ma.trim()),
            hienTai.atOffset(ZoneOffset.ofHours(7)),
            nhanVien.maSo()
        );
    }
}
