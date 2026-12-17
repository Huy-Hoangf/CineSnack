package com.cinesnack.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.cinesnack.catalog.dto.DanhMuc;
import com.cinesnack.catalog.repository.KhoDanhMuc;
import com.cinesnack.catalog.service.DichVuDanhMuc;
import java.time.Clock;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

class DichVuDanhMucPhimKiemThu {

    @Test
    void traPhimSapChieuTheoIdKhongPhuThuocTrangLoc() {
        var kho = mock(KhoDanhMuc.class);
        var phim = new DanhMuc.Phim(
            123,
            "Phim sắp chiếu",
            "Hoạt hình",
            "Nội dung",
            "Diễn viên",
            90,
            "P",
            null,
            "SAP_CHIEU"
        );
        when(kho.timPhim(123)).thenReturn(phim);
        assertEquals(phim, new DichVuDanhMuc(kho, Clock.systemUTC()).layPhimTheoMa(123));
    }

    @Test
    void phimKhongConHienThiTra404() {
        var kho = mock(KhoDanhMuc.class);
        var loi = assertThrows(ResponseStatusException.class, () ->
            new DichVuDanhMuc(kho, Clock.systemUTC()).layPhimTheoMa(999)
        );
        assertEquals(404, loi.getStatusCode().value());
    }
}
