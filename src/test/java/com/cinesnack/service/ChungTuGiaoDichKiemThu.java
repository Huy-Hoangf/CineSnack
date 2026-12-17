package com.cinesnack.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import com.cinesnack.account.entity.NguoiDung;
import com.cinesnack.account.service.DichVuNguoiDung;
import com.cinesnack.common.repository.KhoNhatKyQuanTri;
import com.cinesnack.payment.repository.KhoChungTuGiaoDich;
import com.cinesnack.payment.service.DichVuChungTuGiaoDich;
import java.time.Clock;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.server.ResponseStatusException;

class ChungTuGiaoDichKiemThu {

    @Test
    void nhanVienKhongDuocTaiLenChungTu() {
        var nguoiDung = mock(DichVuNguoiDung.class);
        when(nguoiDung.layTaiKhoanHoatDong("staff")).thenReturn(
            new NguoiDung(1, "staff", "", "NHAN_VIEN", "HOAT_DONG")
        );
        var kho = mock(KhoChungTuGiaoDich.class);
        var nhatKy = mock(KhoNhatKyQuanTri.class);
        var dichVu = new DichVuChungTuGiaoDich(kho, nguoiDung, nhatKy, Clock.systemUTC());
        assertEquals(
            403,
            assertThrows(ResponseStatusException.class, () ->
                dichVu.taiLen(
                    new MockMultipartFile(
                        "file",
                        "test.pdf",
                        "application/pdf",
                        "%PDF-1.4".getBytes()
                    ),
                    "staff"
                )
            )
                .getStatusCode()
                .value()
        );
        verifyNoInteractions(kho, nhatKy);
    }

    @Test
    void chungTuKhongDungDinhDangKhongDuocLuuVaKhongTinTenTep() {
        var nguoiDung = mock(DichVuNguoiDung.class);
        when(nguoiDung.layTaiKhoanHoatDong("admin")).thenReturn(
            new NguoiDung(2, "admin", "", "QUAN_TRI", "HOAT_DONG")
        );
        var kho = mock(KhoChungTuGiaoDich.class);
        var nhatKy = mock(KhoNhatKyQuanTri.class);
        var dichVu = new DichVuChungTuGiaoDich(kho, nguoiDung, nhatKy, Clock.systemUTC());
        assertEquals(
            400,
            assertThrows(ResponseStatusException.class, () ->
                dichVu.taiLen(
                    new MockMultipartFile(
                        "file",
                        "sao-ke.pdf",
                        "application/pdf",
                        "<script>bad</script>".getBytes()
                    ),
                    "admin"
                )
            )
                .getStatusCode()
                .value()
        );
        verifyNoInteractions(kho, nhatKy);
        var ketQua = dichVu.taiLen(
            new MockMultipartFile(
                "file",
                "../../private.pdf",
                "application/pdf",
                "%PDF-1.4\nTest".getBytes()
            ),
            "admin"
        );
        assertFalse(ketQua.ten().contains(".."));
        assertTrue(ketQua.sha256().matches("[a-f0-9]{64}"));
        verify(kho).luu(
            argThat(tep -> tep.nguoiTaiLen() == 2 && tep.ma().equals(ketQua.maSo())),
            any()
        );
        verify(nhatKy).ghi(
            eq(2L),
            any(),
            eq("TAI_CHUNG_TU"),
            eq("CHUNG_TU"),
            eq(ketQua.maSo()),
            anyString()
        );
    }
}
