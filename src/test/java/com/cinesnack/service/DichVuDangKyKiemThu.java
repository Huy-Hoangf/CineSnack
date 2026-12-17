package com.cinesnack.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.cinesnack.account.dto.YeuCauDangKy;
import com.cinesnack.account.repository.KhoNguoiDung;
import com.cinesnack.account.service.DichVuDangKy;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.web.server.ResponseStatusException;

class DichVuDangKyKiemThu {

    private final KhoNguoiDung repository = mock(KhoNguoiDung.class);
    private final BCryptPasswordEncoder boMaHoa = new BCryptPasswordEncoder();
    private final DichVuDangKy dichVu = new DichVuDangKy(repository, boMaHoa);

    @Test
    void luuMatKhauDaMaHoa() {
        dichVu.dangKy(new YeuCauDangKy(" An ", " an@example.com ", "matkhau123"));
        verify(repository).taoKhachHang(
            eq("An"),
            eq("an@example.com"),
            argThat(hash -> boMaHoa.matches("matkhau123", hash))
        );
    }

    @Test
    void tuChoiThuDienTuTrung() {
        doThrow(new DuplicateKeyException("duplicate"))
            .when(repository)
            .taoKhachHang(any(), any(), any());
        var loi = assertThrows(ResponseStatusException.class, () ->
            dichVu.dangKy(new YeuCauDangKy("An", "an@example.com", "matkhau123"))
        );
        assertEquals(409, loi.getStatusCode().value());
    }

    @Test
    void tuChoiMatKhauQuaGioiHanByteBcrypt() {
        var loi = assertThrows(ResponseStatusException.class, () ->
            dichVu.dangKy(new YeuCauDangKy("An", "an@example.com", "á".repeat(37)))
        );
        assertEquals(400, loi.getStatusCode().value());
        verifyNoInteractions(repository);
    }
}
