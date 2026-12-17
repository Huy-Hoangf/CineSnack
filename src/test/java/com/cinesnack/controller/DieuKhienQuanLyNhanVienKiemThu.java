package com.cinesnack.controller;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.cinesnack.account.controller.DieuKhienQuanLyNhanVien;
import com.cinesnack.account.entity.NguoiDung;
import com.cinesnack.account.repository.KhoQuanLyNhanVien;
import com.cinesnack.account.service.DichVuNguoiDung;
import java.security.Principal;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.web.server.ResponseStatusException;

class DieuKhienQuanLyNhanVienKiemThu {

    @Test
    void quanTriSuaTenGhiNhanDungNguoiVaNhanVienKhongDuocQuanLy() {
        when(repository.doiHoTen(2, "Tên mới", 1)).thenReturn(1);
        controller.doiHoTen(2, new DieuKhienQuanLyNhanVien.Ten("  Tên mới  "), quanTri);
        verify(repository).doiHoTen(2, "Tên mới", 1);
        when(repository.doiTrangThaiCoNhatKy(2, "NGUNG_HOAT_DONG", 1)).thenReturn(1);
        controller.doiTrangThai(
            2,
            new DieuKhienQuanLyNhanVien.TrangThai("NGUNG_HOAT_DONG"),
            quanTri
        );
        verify(repository).doiTrangThaiCoNhatKy(2, "NGUNG_HOAT_DONG", 1);
        when(dichVuNguoiDung.layTaiKhoanHoatDong(quanTri.getName())).thenReturn(
            new NguoiDung(1, quanTri.getName(), "", "NHAN_VIEN", "HOAT_DONG")
        );
        assertEquals(
            403,
            assertThrows(ResponseStatusException.class, () ->
                controller.danhSach("", 0, 20, quanTri)
            )
                .getStatusCode()
                .value()
        );
        assertEquals(
            403,
            assertThrows(ResponseStatusException.class, () -> controller.lichSu(2, quanTri))
                .getStatusCode()
                .value()
        );
        assertEquals(
            403,
            assertThrows(ResponseStatusException.class, () ->
                controller.doiHoTen(2, new DieuKhienQuanLyNhanVien.Ten("Sai"), quanTri)
            )
                .getStatusCode()
                .value()
        );
        verify(repository, never()).doiHoTen(2, "Sai", 1);
    }

    final KhoQuanLyNhanVien repository = mock(KhoQuanLyNhanVien.class);
    final DichVuNguoiDung dichVuNguoiDung = mock(DichVuNguoiDung.class);
    final BCryptPasswordEncoder boMaHoa = new BCryptPasswordEncoder(4);
    final DieuKhienQuanLyNhanVien controller = new DieuKhienQuanLyNhanVien(
        repository,
        dichVuNguoiDung,
        new com.cinesnack.account.service.DichVuQuanLyNhanVien(repository,dichVuNguoiDung,boMaHoa,
            mock(com.cinesnack.common.repository.KhoNhatKyQuanTri.class),java.time.Clock.systemUTC())
    );
    final Principal quanTri = () -> "admin@example.com";

    DieuKhienQuanLyNhanVienKiemThu() {
        when(dichVuNguoiDung.layTaiKhoanHoatDong(quanTri.getName())).thenReturn(
            new NguoiDung(1, quanTri.getName(), "", "QUAN_TRI", "HOAT_DONG")
        );
    }

    @Test
    void tuChoiMatKhauQua72ByteTruocKhiMaHoaVaLuu() {
        for (String matKhau : new String[] { "x".repeat(73), "ế".repeat(25) }) {
            var yeuCau = new DieuKhienQuanLyNhanVien.YeuCauTao(
                "Nhân viên",
                "staff@example.com",
                matKhau,
                "NHAN_VIEN"
            );
            var loi = assertThrows(ResponseStatusException.class, () ->
                controller.taoNhanVien(yeuCau, quanTri)
            );
            assertEquals(400, loi.getStatusCode().value());
        }
        verifyNoInteractions(repository);
    }

    @Test
    void chapNhanDung72ByteVaChiLuuMaBam() {
        when(repository.timTheoThuDienTu("staff@example.com")).thenReturn(new com.cinesnack.account.dto.TaiKhoanNhanVien(2,"Nhân viên","staff@example.com","NHAN_VIEN","HOAT_DONG"));
        String matKhau = "x".repeat(72);
        controller.taoNhanVien(
            new DieuKhienQuanLyNhanVien.YeuCauTao(
                "Nhân viên",
                "STAFF@example.com",
                matKhau,
                "NHAN_VIEN"
            ),
            quanTri
        );
        var hash = org.mockito.ArgumentCaptor.forClass(String.class);
        verify(repository).taoNhanVien(
            eq("Nhân viên"),
            eq("staff@example.com"),
            hash.capture(),
            eq("NHAN_VIEN")
        );
        assertTrue(boMaHoa.matches(matKhau, hash.getValue()));
    }
}
