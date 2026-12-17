package com.cinesnack.booking.service;

import com.cinesnack.account.service.UserService;
import com.cinesnack.booking.entity.Ticket;
import com.cinesnack.catalog.service.TheaterPolicyService;
import com.cinesnack.booking.repository.TicketCheckInRepository;
import java.time.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class TicketCheckInService {

    private final TicketCheckInRepository khoDuLieu;
    private final UserService dichVuNguoiDung;
    private final Clock dongHo;
    private final TheaterPolicyService chinhSach;

    public TicketCheckInService(
        TicketCheckInRepository khoDuLieu,
        UserService dichVuNguoiDung,
        Clock dongHo,
        TheaterPolicyService chinhSach
    ) {
        this.khoDuLieu = khoDuLieu;
        this.dichVuNguoiDung = dichVuNguoiDung;
        this.dongHo = dongHo;
        this.chinhSach = chinhSach;
    }

    public record Result(
        Ticket ticket,
        OffsetDateTime checkedAt,
        long staffId
    ) {}

    public record PrintResult(
        Ticket ticket,
        OffsetDateTime printedAt,
        long staffId
    ) {}

    @Transactional
    public PrintResult phatHanhVe(String code, String email) {
        var staff = dichVuNguoiDung.layTaiKhoanHoatDong(email);
        if (
            !"NHAN_VIEN".equals(staff.vaiTro())
        ) throw new ResponseStatusException(
            HttpStatus.FORBIDDEN,
            "Chỉ nhân viên được in vé."
        );
        LocalDateTime now = LocalDateTime.now(
            dongHo.withZone(ZoneId.of("Asia/Ho_Chi_Minh"))
        ).withNano(0);
        if (
            khoDuLieu.danhDauDaIn(code.trim(), staff.maSo(), now) != 1
        ) throw new ResponseStatusException(
            HttpStatus.CONFLICT,
            "Vé chưa thanh toán, đã in, đã soát hoặc không hợp lệ."
        );
        khoDuLieu.luuLichSuIn(code.trim(), staff.maSo(), now, null, java.util.UUID.randomUUID().toString());
        return new PrintResult(
            khoDuLieu.timThongTinVe(code.trim()),
            now.atOffset(ZoneOffset.ofHours(7)),
            staff.maSo()
        );
    }

    @Transactional
    public PrintResult phatHanhVe(String code, String email, String lyDo, String maYeuCau) {
        if (maYeuCau == null) maYeuCau = java.util.UUID.randomUUID().toString();
        if (!maYeuCau.matches("[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}") ||
            (lyDo != null && lyDo.length() > 500)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Thông tin yêu cầu in không hợp lệ.");
        }
        var nhanVien = dichVuNguoiDung.layTaiKhoanHoatDong(email);
        if (!"NHAN_VIEN".equals(nhanVien.vaiTro())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Chỉ nhân viên được in vé.");
        }
        LocalDateTime luc = LocalDateTime.now(dongHo.withZone(ZoneId.of("Asia/Ho_Chi_Minh"))).withNano(0);
        if (!khoDuLieu.ghiNhanYeuCauIn(code.trim(), nhanVien.maSo(), luc,
            lyDo == null ? null : lyDo.trim(), maYeuCau.toLowerCase(java.util.Locale.ROOT))) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                "Vé không hợp lệ, đã soát, đã hủy hoặc chưa thanh toán. In lại cần nhập lý do.");
        }
        return new PrintResult(khoDuLieu.timThongTinVe(code.trim()), luc.atOffset(ZoneOffset.ofHours(7)), nhanVien.maSo());
    }

    @Transactional
    public java.util.List<PrintResult> phatHanhLoat(java.util.List<String> codes, String email, String lyDo, String maYeuCau) {
        if (codes.isEmpty() || codes.size() > 100 ||
            codes.stream().map(c -> c.trim().toUpperCase(java.util.Locale.ROOT)).distinct().count() != codes.size()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Danh sách vé không hợp lệ hoặc bị trùng.");
        }
        String maChung = maYeuCau == null ? java.util.UUID.randomUUID().toString() : maYeuCau;
        // Stable lock ordering for overlapping batches from different terminals.
        return codes.stream().sorted(String.CASE_INSENSITIVE_ORDER)
            .map(code -> phatHanhVe(code, email, lyDo, maChung)).toList();
    }

    @Transactional
    public java.util.List<PrintResult> phatHanhLoat(java.util.List<String> codes, String email) {
        if (codes.isEmpty() || codes.size() > 100 ||
            codes.stream().map(c -> c.trim().toUpperCase(java.util.Locale.ROOT)).distinct().count() != codes.size()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Danh sách vé không hợp lệ hoặc bị trùng");
        }
        return codes.stream().map(code -> phatHanhVe(code, email)).toList();
    }

    @Transactional
    public Result kiemVe(String code, String email) {
        var staff = dichVuNguoiDung.layTaiKhoanHoatDong(email);
        if (!staff.laNhanVien()) throw new ResponseStatusException(
            HttpStatus.FORBIDDEN,
            "Chỉ nhân viên hoặc quản trị được soát vé."
        );
        LocalDateTime now = LocalDateTime.now(
            dongHo.withZone(ZoneId.of("Asia/Ho_Chi_Minh"))
        ).withNano(0);
        if (
            khoDuLieu.kiemVe(code.trim(), staff.maSo(), now, chinhSach.chinhSachHienTai().lateCheckInMinutes()) != 1
        ) throw new ResponseStatusException(
            HttpStatus.CONFLICT,
            "Vé không hợp lệ, đã soát, chưa thanh toán hoặc ngoài giờ soát theo chính sách rạp (mở từ 30 phút trước giờ chiếu, luôn trước khi kết thúc)."
        );
        return new Result(
            khoDuLieu.timThongTinVe(code.trim()),
            now.atOffset(ZoneOffset.ofHours(7)),
            staff.maSo()
        );
    }
}
