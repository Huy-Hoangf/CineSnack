package com.cinesnack.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import com.cinesnack.account.repository.KhoKhoiPhuc;
import com.cinesnack.account.service.BoXuLyThuKhoiPhuc;
import com.cinesnack.account.service.DichVuKhoiPhuc;
import com.cinesnack.booking.repository.KhoDonHang;
import com.cinesnack.payment.service.DichVuGuiThuGmail;
import java.time.*;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.support.TransactionCallback;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.server.ResponseStatusException;

class KhoiPhucKiemThu {

    final Clock dongHo = Clock.fixed(Instant.parse("2026-12-17T00:00:00Z"), ZoneOffset.ofHours(7));

    @Test
    void thuChiLuuHashVaKhongTuGuiLaiKhiKetQuaChuaXacDinh() {
        var kho = mock(KhoKhoiPhuc.class);
        var gmail = mock(DichVuGuiThuGmail.class);
        var giaoDich = mock(TransactionTemplate.class);
        when(giaoDich.execute(any())).thenAnswer(lan ->
            ((TransactionCallback<?>) lan.getArgument(0)).doInTransaction(
                mock(org.springframework.transaction.TransactionStatus.class)
            )
        );
        when(kho.choGui(any())).thenReturn(List.of("yeu-cau"), List.of());
        when(kho.nhanQuyenGui(eq("yeu-cau"), anyString(), any())).thenReturn(
            new KhoKhoiPhuc.YeuCau(
                "yeu-cau",
                "MAT_KHAU",
                "khach@example.test",
                1L,
                null,
                LocalDateTime.now(dongHo).plusMinutes(15),
                null
            )
        );
        when(gmail.guiThongBao(anyString(), anyString(), anyString())).thenReturn(
            DichVuGuiThuGmail.KetQua.UNKNOWN
        );
        var xuLy = new BoXuLyThuKhoiPhuc(kho, gmail, giaoDich, dongHo, "http://localhost:8080");
        xuLy.guiDangCho();
        xuLy.guiDangCho();
        var noiDung = ArgumentCaptor.forClass(String.class);
        var hash = ArgumentCaptor.forClass(String.class);
        verify(gmail, times(1)).guiThongBao(
            eq("khach@example.test"),
            anyString(),
            noiDung.capture()
        );
        verify(kho).nhanQuyenGui(eq("yeu-cau"), hash.capture(), any());
        var tim = java.util.regex.Pattern.compile("token=([A-Za-z0-9_-]{43})").matcher(
            noiDung.getValue()
        );
        assertTrue(tim.find());
        assertEquals(DichVuKhoiPhuc.bam(tim.group(1)), hash.getValue());
        assertNotEquals(tim.group(1), hash.getValue());
        assertTrue(noiDung.getValue().contains("#loai=MAT_KHAU"));
        verify(kho).ketThucGui("yeu-cau", "UNKNOWN");
    }

    @Test
    void tokenHetHanTaiKhoanKhoaVaMatKhauQua72ByteKhongDuocCapNhat() {
        var kho = mock(KhoKhoiPhuc.class);
        var maHoa = mock(PasswordEncoder.class);
        var dichVu = new DichVuKhoiPhuc(kho, mock(KhoDonHang.class), maHoa, dongHo);
        String token = DichVuKhoiPhuc.taoToken();
        assertThrows(ResponseStatusException.class, () ->
            dichVu.datLaiMatKhau(token, "ắ".repeat(25))
        );
        verifyNoInteractions(kho, maHoa);
        var hetHan = new KhoKhoiPhuc.YeuCau(
            "1",
            "MAT_KHAU",
            "khach@example.test",
            1L,
            null,
            LocalDateTime.now(dongHo),
            null
        );
        when(kho.timToken(anyString(), anyBoolean())).thenReturn(hetHan);
        assertThrows(ResponseStatusException.class, () ->
            dichVu.datLaiMatKhau(token, "MatKhauMoi123")
        );
        verify(kho, never()).doiMatKhau(anyLong(), anyString(), anyString());
        var conHan = new KhoKhoiPhuc.YeuCau(
            "1",
            "MAT_KHAU",
            "khach@example.test",
            1L,
            null,
            LocalDateTime.now(dongHo).plusMinutes(10),
            null
        );
        when(kho.timToken(anyString(), anyBoolean())).thenReturn(conHan);
        when(maHoa.encode(anyString())).thenReturn("hash-moi");
        when(kho.doiMatKhau(anyLong(), anyString(), anyString())).thenReturn(false);
        assertThrows(ResponseStatusException.class, () ->
            dichVu.datLaiMatKhau(token, "MatKhauMoi123")
        );
        verify(kho, never()).danhDauDaDung(any(), any());
    }
    @Test
    void khongKhoiPhucDonTaiQuayHoacDonCuChuaXacDinhKenhBan() {
        for (String kenh : new String[]{"TAI_QUAY", null}) {
            var kho = mock(KhoKhoiPhuc.class);
            var khoDon = mock(KhoDonHang.class);
            var dichVu = new DichVuKhoiPhuc(kho, khoDon, mock(PasswordEncoder.class), dongHo);
            String token = DichVuKhoiPhuc.taoToken();
            when(kho.timToken(anyString(), anyBoolean())).thenReturn(new KhoKhoiPhuc.YeuCau(
                "yc", "DON_KHACH", "khach@example.test", null, 1L,
                LocalDateTime.now(dongHo).plusMinutes(10), null));
            when(kho.layMaDon(1L)).thenReturn("DH001");
            when(khoDon.timVaKhoa("DH001")).thenReturn(new com.cinesnack.booking.entity.DonHang(
                1L, null, "DH001", "khach@example.test", java.math.BigDecimal.TEN,
                "CHO_THANH_TOAN", LocalDateTime.now(dongHo).plusMinutes(5), LocalDateTime.now(dongHo)));
            when(khoDon.layNguonTaoDon(1L)).thenReturn(new KhoDonHang.NguonTaoDon(kenh, null));
            assertThrows(ResponseStatusException.class, () -> dichVu.khoiPhucDon(token));
            verify(kho, never()).danhDauDaDung(any(), any());
        }
    }
}

