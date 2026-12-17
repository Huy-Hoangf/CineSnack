package com.cinesnack.service;

import com.cinesnack.account.entity.User;
import com.cinesnack.account.service.UserService;
import com.cinesnack.payment.service.SepayReviewService;
import com.cinesnack.payment.repository.SepayReviewRepository;
import java.math.BigDecimal;
import java.time.Clock;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import org.springframework.web.server.ResponseStatusException;

class SepayReviewServiceTest {
    final UserService nguoiDung = mock(UserService.class);
    final SepayReviewRepository kho = mock(SepayReviewRepository.class);
    final SepayReviewService dichVu = new SepayReviewService(kho, nguoiDung, Clock.systemUTC(),mock(com.cinesnack.payment.repository.KhoChungTuGiaoDich.class),mock(com.cinesnack.payment.repository.KhoHoanTien.class));

    @Test void nhanVienKhongDuocXuLyTien() {
        when(nguoiDung.layTaiKhoanHoatDong("staff")).thenReturn(new User(2,"staff","hash","NHAN_VIEN","HOAT_DONG"));
        assertEquals(403, assertThrows(ResponseStatusException.class,
            () -> dichVu.xuLy(1, new SepayReviewService.KetQua("DA_XU_LY", "Da doi chieu", null, null, true), "staff")).getStatusCode().value());
        verifyNoInteractions(kho);
    }

    @Test void hoanTienPhaiCoThamChieuVaXacNhan() {
        when(nguoiDung.layTaiKhoanHoatDong("admin")).thenReturn(new User(1,"admin","hash","QUAN_TRI","HOAT_DONG"));
        assertThrows(ResponseStatusException.class, () -> dichVu.xuLy(1,
            new SepayReviewService.KetQua("DA_HOAN_TIEN", "Hoan chuyen nham", "", BigDecimal.TEN, true), "admin"));
        assertThrows(ResponseStatusException.class, () -> dichVu.xuLy(1,
            new SepayReviewService.KetQua("DA_HOAN_TIEN", "Hoan chuyen nham", "REF1", BigDecimal.TEN, false), "admin"));
        verifyNoInteractions(kho);
    }
}
