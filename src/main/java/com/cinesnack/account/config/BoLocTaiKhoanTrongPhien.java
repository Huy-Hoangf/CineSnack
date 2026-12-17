package com.cinesnack.account.config;

import com.cinesnack.account.entity.NguoiDung;
import com.cinesnack.account.repository.KhoNguoiDung;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/** Kiểm tra lại tài khoản mỗi yêu cầu, kể cả khi phiên đăng nhập vẫn còn. */
@Component
public class BoLocTaiKhoanTrongPhien extends OncePerRequestFilter {

    private static final String DAU_PHIEN = "cinesnack.dau-phien";
    private final KhoNguoiDung kho;

    public BoLocTaiKhoanTrongPhien(KhoNguoiDung kho) {
        this.kho = kho;
    }

    public void ghiNhanDangNhap(HttpServletRequest yeuCau, String thuDienTu) {
        var nguoiDung = kho.timTheoThuDienTu(thuDienTu);
        if (nguoiDung != null) yeuCau.getSession().setAttribute(DAU_PHIEN, dau(nguoiDung));
    }

    private String dau(NguoiDung nguoiDung) {
        try {
            String noiDung = nguoiDung.matKhauHash() + ":" + nguoiDung.vaiTro();
            return HexFormat.of().formatHex(
                MessageDigest.getInstance("SHA-256").digest(
                    noiDung.getBytes(StandardCharsets.UTF_8)
                )
            );
        } catch (java.security.NoSuchAlgorithmException loi) {
            throw new IllegalStateException(loi);
        }
    }

    @Override
    protected void doFilterInternal(
        HttpServletRequest yeuCau,
        HttpServletResponse phanHoi,
        FilterChain chuoi
    ) throws ServletException, IOException {
        var xacThuc = SecurityContextHolder.getContext().getAuthentication();
        if (
            xacThuc != null &&
            xacThuc.isAuthenticated() &&
            !(xacThuc instanceof
                org.springframework.security.authentication.AnonymousAuthenticationToken)
        ) {
            var nguoiDung = kho.timTheoThuDienTu(xacThuc.getName());
            var phien = yeuCau.getSession(false);
            boolean phienDangNhap =
                phien != null && phien.getAttribute("SPRING_SECURITY_CONTEXT") != null;
            boolean hopLe =
                nguoiDung != null &&
                "HOAT_DONG".equals(nguoiDung.trangThai()) &&
                xacThuc
                    .getAuthorities()
                    .stream()
                    .anyMatch(quyen -> quyen.getAuthority().equals("ROLE_" + nguoiDung.vaiTro())) &&
                (!phienDangNhap || dau(nguoiDung).equals(phien.getAttribute(DAU_PHIEN)));
            if (!hopLe) {
                if (phien != null) phien.invalidate();
                SecurityContextHolder.clearContext();
                phanHoi.sendError(401, "Phiên đăng nhập không còn hợp lệ. Vui lòng đăng nhập lại.");
                return;
            }
        }
        chuoi.doFilter(yeuCau, phanHoi);
    }
}
