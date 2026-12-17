package com.cinesnack.account.controller;

import com.cinesnack.account.dto.StaffAccount;
import com.cinesnack.account.entity.User;
import com.cinesnack.account.repository.AdminStaffRepository;
import com.cinesnack.account.service.UserService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.nio.charset.StandardCharsets;
import java.security.Principal;
import java.util.List;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/admin/staff")
@org.springframework.validation.annotation.Validated
public class AdminStaffController {

    private final AdminStaffRepository khoDuLieu;
    private final UserService dichVuNguoiDung;
    private final PasswordEncoder encoder;

    public AdminStaffController(
            AdminStaffRepository khoDuLieu,
            UserService dichVuNguoiDung,
            PasswordEncoder encoder) {
        this.khoDuLieu = khoDuLieu;
        this.dichVuNguoiDung = dichVuNguoiDung;
        this.encoder = encoder;
    }

    public record Create(
            @NotBlank @Size(max = 100) String name,
            @NotBlank @Email @Size(max = 150) String email,
            @NotBlank @Size(min = 8, max = 100) String password,
            @NotNull @Pattern(regexp = "NHAN_VIEN|QUAN_TRI") String role) {
    }

    public record Status(
            @NotNull @Pattern(regexp = "HOAT_DONG|NGUNG_HOAT_DONG") String status) {
    }

    private User yeuCauQuanTri(Principal principal) {
        var quanTri = dichVuNguoiDung.layTaiKhoanHoatDong(principal.getName());
        if (!"QUAN_TRI".equals(quanTri.vaiTro()))
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Chỉ quản trị được quản lý nhân viên");
        return quanTri;
    }

    @GetMapping
    public List<StaffAccount> danhSach(
            @RequestParam(defaultValue = "") @Size(max = 100) String q,
            @RequestParam(defaultValue = "0") @Min(0) @Max(1000000) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size, Principal principal) {
        yeuCauQuanTri(principal);
        return khoDuLieu.danhSach(q.trim(), page, size);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public StaffAccount taoNhanVien(
            @Valid @RequestBody Create yeuCau,
            Principal principal) {
        yeuCauQuanTri(principal);
        if (yeuCau.password().getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Mật khẩu không được vượt quá 72 byte");
        }
        String email = yeuCau
                .email()
                .trim()
                .toLowerCase(java.util.Locale.ROOT);
        try {
            khoDuLieu.taoNhanVien(
                    yeuCau.name().trim(),
                    email,
                    encoder.encode(yeuCau.password()),
                    yeuCau.role());
        } catch (DataIntegrityViolationException ex) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Email đã được sử dụng");
        }
        return khoDuLieu.timTheoThuDienTu(email);
    }

    @PutMapping("/{id}/status")
    public StaffAccount doiTrangThai(
            @PathVariable @Positive long id,
            @Valid @RequestBody Status yeuCau,
            Principal principal) {
        var quanTri = yeuCauQuanTri(principal);
        if (khoDuLieu.doiTrangThaiCoNhatKy(id, yeuCau.status(), quanTri.maSo()) != 1)
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Không tìm thấy nhân viên");
        return khoDuLieu.timTheoMa(id);
    }

    public record Ten(@NotBlank @Size(max = 100) String name) {
    }

    @PutMapping("/{id}/name")
    public StaffAccount doiHoTen(@PathVariable @Positive long id,
            @Valid @RequestBody Ten yeuCau, Principal principal) {
        var quanTri = yeuCauQuanTri(principal);
        if (khoDuLieu.doiHoTen(id, yeuCau.name().trim(), quanTri.maSo()) != 1)
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy nhân viên");
        return khoDuLieu.timTheoMa(id);
    }

    @GetMapping("/{id}/history")
    public List<AdminStaffRepository.NhatKy> lichSu(@PathVariable @Positive long id, Principal principal) {
        yeuCauQuanTri(principal);
        return khoDuLieu.lichSu(id);
    }
}
