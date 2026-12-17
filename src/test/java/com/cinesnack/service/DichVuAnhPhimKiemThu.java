package com.cinesnack.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.cinesnack.catalog.dto.DanhMucQuanTri;
import com.cinesnack.catalog.service.DichVuAnhDanhMuc;
import com.cinesnack.catalog.service.DichVuAnhPhim;
import com.cinesnack.catalog.service.DichVuQuanLyDanhMuc;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

class DichVuAnhPhimKiemThu {

    private final DichVuQuanLyDanhMuc danhMuc = mock(DichVuQuanLyDanhMuc.class);
    private final DichVuAnhDanhMuc posters = mock(DichVuAnhDanhMuc.class);
    private final DichVuAnhPhim dichVu = new DichVuAnhPhim(danhMuc, posters);
    private final DanhMucQuanTri.YeuCauPhim phim = new DanhMucQuanTri.YeuCauPhim(
        "Phim",
        "Hành động",
        "Nội dung",
        "Diễn viên",
        120,
        "T13",
        null,
        "SAP_CHIEU",
        "Đạo diễn",
        "https://example.com/trailer"
    );
    private final MockMultipartFile tep = new MockMultipartFile(
        "poster",
        "p.png",
        "image/png",
        new byte[] { 1 }
    );

    @AfterEach
    void cleanup() {
        if (
            TransactionSynchronizationManager.isSynchronizationActive()
        ) TransactionSynchronizationManager.clearSynchronization();
    }

    @Test
    void xoaAnhMoiKhiHoanTac() {
        TransactionSynchronizationManager.initSynchronization();
        when(posters.luu(tep)).thenReturn("/posters/test.png");
        doThrow(new IllegalStateException()).when(danhMuc).luuPhim(isNull(), any(), eq("admin"));
        assertThrows(IllegalStateException.class, () ->
            dichVu.luuAnhPhim(null, phim, tep, "admin")
        );
        TransactionSynchronizationManager.getSynchronizations().forEach(s ->
            s.afterCompletion(TransactionSynchronization.STATUS_ROLLED_BACK)
        );
        verify(posters).xoaAnhMoi("/posters/test.png");
    }

    @Test
    void giuAnhMoiKhiGhiThanhCong() {
        TransactionSynchronizationManager.initSynchronization();
        when(posters.luu(tep)).thenReturn("/posters/test.png");
        dichVu.luuAnhPhim(null, phim, tep, "admin");
        TransactionSynchronizationManager.getSynchronizations().forEach(s ->
            s.afterCompletion(TransactionSynchronization.STATUS_COMMITTED)
        );
        verify(posters, never()).xoaAnhMoi(anyString());
        verify(danhMuc).luuPhim(
            isNull(),
            argThat(
                r ->
                    "/posters/test.png".equals(r.duongDanAnh()) &&
                    "Nội dung".equals(r.moTa()) &&
                    "Diễn viên".equals(r.dienVien()) &&
                    "Đạo diễn".equals(r.daoDien()) &&
                    "https://example.com/trailer".equals(r.duongDanTrailer())
            ),
            eq("admin")
        );
    }
}
