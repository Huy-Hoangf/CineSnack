package com.cinesnack.security;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.cinesnack.account.config.BoLocTaiKhoanTrongPhien;
import com.cinesnack.account.entity.NguoiDung;
import com.cinesnack.account.repository.KhoNguoiDung;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.*;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.core.context.SecurityContextHolder;

class PhienTaiKhoanKiemThu {

    @AfterEach
    void donDep() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void khoaTaiKhoanGiuaPhienThuHoiPhienNgay() throws Exception {
        kiemTraThuHoi("hash-cu", "BI_KHOA");
    }

    @Test
    void doiMatKhauKhongChoDungPhienCu() throws Exception {
        kiemTraThuHoi("hash-moi", "HOAT_DONG");
    }

    private void kiemTraThuHoi(String matKhauMoi, String trangThaiMoi) throws Exception {
        var kho = mock(KhoNguoiDung.class);
        when(kho.timTheoThuDienTu("a@example.test")).thenReturn(
            new NguoiDung(1, "a@example.test", "hash-cu", "KHACH_HANG", "HOAT_DONG")
        );
        var boLoc = new BoLocTaiKhoanTrongPhien(kho);
        var yeuCau = new MockHttpServletRequest("GET", "/api/orders");
        var phanHoi = new MockHttpServletResponse();
        var xacThuc = new UsernamePasswordAuthenticationToken(
            "a@example.test",
            "",
            AuthorityUtils.createAuthorityList("ROLE_KHACH_HANG")
        );
        SecurityContextHolder.getContext().setAuthentication(xacThuc);
        yeuCau
            .getSession()
            .setAttribute("SPRING_SECURITY_CONTEXT", SecurityContextHolder.getContext());
        boLoc.ghiNhanDangNhap(yeuCau, "a@example.test");
        when(kho.timTheoThuDienTu("a@example.test")).thenReturn(
            new NguoiDung(1, "a@example.test", matKhauMoi, "KHACH_HANG", trangThaiMoi)
        );
        var chuoi = mock(jakarta.servlet.FilterChain.class);
        boLoc.doFilter(yeuCau, phanHoi, chuoi);
        assertEquals(401, phanHoi.getStatus());
        verifyNoInteractions(chuoi);
        assertNull(SecurityContextHolder.getContext().getAuthentication());
    }
}
