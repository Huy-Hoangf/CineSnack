package com.cinesnack.service;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import com.cinesnack.account.entity.NguoiDung;
import com.cinesnack.account.service.DichVuNguoiDung;
import com.cinesnack.common.repository.KhoNhatKyQuanTri;
import com.cinesnack.membership.*;
import java.math.BigDecimal;
import java.time.*;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

class QuanLyHangThanhVienKiemThu {
    @Test void thayDoiHangCanAdminNguongDungThuTuVaGhiNhatKy() {
        var kho=mock(KhoHangThanhVien.class);
        var taiKhoan=mock(DichVuNguoiDung.class);
        var nhatKy=mock(KhoNhatKyQuanTri.class);
        var dongHo=Clock.fixed(Instant.parse("2026-12-17T00:00:00Z"),ZoneOffset.ofHours(7));
        var dichVu=new DichVuQuanLyHangThanhVien(kho,taiKhoan,nhatKy,dongHo);
        when(taiKhoan.layTaiKhoanHoatDong("admin")).thenReturn(new NguoiDung(1,"admin","hash","QUAN_TRI","HOAT_DONG"));
        when(taiKhoan.layTaiKhoanHoatDong("staff")).thenReturn(new NguoiDung(2,"staff","hash","NHAN_VIEN","HOAT_DONG"));
        var coBan=new KhoHangThanhVien.Hang("CLASSIC","Cơ bản",BigDecimal.ZERO,BigDecimal.ZERO,BigDecimal.ZERO);
        var bac=new KhoHangThanhVien.Hang("SILVER","Bạc",new BigDecimal("1000000"),BigDecimal.TEN,new BigDecimal("50000"));
        var vang=new KhoHangThanhVien.Hang("GOLD","Vàng",new BigDecimal("3000000"),BigDecimal.TEN,new BigDecimal("50000"));
        when(kho.khoaDanhSach()).thenReturn(List.of(coBan,bac,vang));
        var moi=new KhoHangThanhVien.CauHinh("Bạc mới",new BigDecimal("1500000"),new BigDecimal("12"),new BigDecimal("60000.00"));
        assertThrows(ResponseStatusException.class,()->dichVu.capNhat("SILVER",moi,"staff"));
        verifyNoInteractions(kho,nhatKy);
        dichVu.capNhat("SILVER",moi,"admin");
        var thuTu=inOrder(kho,nhatKy);
        thuTu.verify(kho).khoaDanhSach();thuTu.verify(kho).capNhat("SILVER",moi);
        thuTu.verify(nhatKy).ghi(eq(1L),any(),eq("DOI_HANG_THANH_VIEN"),eq("HANG_THANH_VIEN"),eq("SILVER"),contains("1500000"));
        assertThrows(ResponseStatusException.class,()->dichVu.capNhat("SILVER",new KhoHangThanhVien.CauHinh("Bạc",new BigDecimal("4000000"),BigDecimal.TEN,BigDecimal.TEN),"admin"));
        var gioiHanLe = new KhoHangThanhVien.CauHinh(
            "Bạc", new BigDecimal("1500000"), BigDecimal.TEN, new BigDecimal("1000.50")
        );
        assertEquals(400, assertThrows(ResponseStatusException.class,
            () -> dichVu.capNhat("SILVER", gioiHanLe, "admin")).getStatusCode().value());
        verify(kho,times(1)).capNhat(anyString(),any());
    }
}
