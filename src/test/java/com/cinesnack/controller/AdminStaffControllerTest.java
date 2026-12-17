package com.cinesnack.controller;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.cinesnack.account.controller.AdminStaffController;
import com.cinesnack.account.entity.User;
import com.cinesnack.account.repository.AdminStaffRepository;
import com.cinesnack.account.service.UserService;
import java.security.Principal;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.web.server.ResponseStatusException;

class AdminStaffControllerTest {

    @Test
    void quanTriSuaTenGhiNhanDungNguoiVaNhanVienKhongDuocQuanLy() {
        when(repository.doiHoTen(2,"Tên mới",1)).thenReturn(1);
        controller.doiHoTen(2,new AdminStaffController.Ten("  Tên mới  "),admin);
        verify(repository).doiHoTen(2,"Tên mới",1);
        when(repository.doiTrangThaiCoNhatKy(2,"NGUNG_HOAT_DONG",1)).thenReturn(1);
        controller.doiTrangThai(2,new AdminStaffController.Status("NGUNG_HOAT_DONG"),admin);
        verify(repository).doiTrangThaiCoNhatKy(2,"NGUNG_HOAT_DONG",1);
        when(dichVuNguoiDung.layTaiKhoanHoatDong(admin.getName())).thenReturn(
            new User(1,admin.getName(),"","NHAN_VIEN","HOAT_DONG"));
        assertEquals(403,assertThrows(ResponseStatusException.class,()->
            controller.danhSach("",0,20,admin)).getStatusCode().value());
        assertEquals(403,assertThrows(ResponseStatusException.class,()->
            controller.lichSu(2,admin)).getStatusCode().value());
        assertEquals(403,assertThrows(ResponseStatusException.class,()->
            controller.doiHoTen(2,new AdminStaffController.Ten("Sai"),admin)).getStatusCode().value());
        verify(repository,never()).doiHoTen(2,"Sai",1);
    }

    final AdminStaffRepository repository = mock(AdminStaffRepository.class);
    final UserService dichVuNguoiDung = mock(UserService.class);
    final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder(4);
    final AdminStaffController controller = new AdminStaffController(
        repository,
        dichVuNguoiDung,
        encoder
    );
    final Principal admin = () -> "admin@example.com";

    AdminStaffControllerTest() {
        when(dichVuNguoiDung.layTaiKhoanHoatDong(admin.getName())).thenReturn(
            new User(1, admin.getName(), "", "QUAN_TRI", "HOAT_DONG")
        );
    }

    @Test
    void tuChoiMatKhauQua72ByteTruocKhiMaHoaVaLuu() {
        for (String password : new String[] {
            "x".repeat(73),
            "ế".repeat(25),
        }) {
            var yeuCau = new AdminStaffController.Create(
                "Nhân viên",
                "staff@example.com",
                password,
                "NHAN_VIEN"
            );
            var error = assertThrows(ResponseStatusException.class, () ->
                controller.taoNhanVien(yeuCau, admin)
            );
            assertEquals(400, error.getStatusCode().value());
        }
        verifyNoInteractions(repository);
    }

    @Test
    void chapNhanDung72ByteVaChiLuuMaBam() {
        String password = "x".repeat(72);
        controller.taoNhanVien(
            new AdminStaffController.Create(
                "Nhân viên",
                "STAFF@example.com",
                password,
                "NHAN_VIEN"
            ),
            admin
        );
        var hash = org.mockito.ArgumentCaptor.forClass(String.class);
        verify(repository).taoNhanVien(
            eq("Nhân viên"),
            eq("staff@example.com"),
            hash.capture(),
            eq("NHAN_VIEN")
        );
        assertTrue(encoder.matches(password, hash.getValue()));
    }
}
