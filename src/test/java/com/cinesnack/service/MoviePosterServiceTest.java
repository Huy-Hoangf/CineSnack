package com.cinesnack.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.cinesnack.catalog.dto.AdminCatalog;
import com.cinesnack.catalog.service.AdminCatalogService;
import com.cinesnack.catalog.service.MoviePosterService;
import com.cinesnack.catalog.service.PosterService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

class MoviePosterServiceTest {

    private final AdminCatalogService catalog = mock(AdminCatalogService.class);
    private final PosterService posters = mock(PosterService.class);
    private final MoviePosterService dichVu = new MoviePosterService(
        catalog,
        posters
    );
    private final AdminCatalog.MovieRequest movie =
        new AdminCatalog.MovieRequest(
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
    private final MockMultipartFile file = new MockMultipartFile(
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
        when(posters.luu(file)).thenReturn("/posters/test.png");
        doThrow(new IllegalStateException())
            .when(catalog)
            .luuPhim(isNull(), any(), eq("admin"));
        assertThrows(IllegalStateException.class, () ->
            dichVu.luuAnhPhim(null, movie, file, "admin")
        );
        TransactionSynchronizationManager.getSynchronizations().forEach(s ->
            s.afterCompletion(TransactionSynchronization.STATUS_ROLLED_BACK)
        );
        verify(posters).xoaAnhMoi("/posters/test.png");
    }

    @Test
    void giuAnhMoiKhiGhiThanhCong() {
        TransactionSynchronizationManager.initSynchronization();
        when(posters.luu(file)).thenReturn("/posters/test.png");
        dichVu.luuAnhPhim(null, movie, file, "admin");
        TransactionSynchronizationManager.getSynchronizations().forEach(s ->
            s.afterCompletion(TransactionSynchronization.STATUS_COMMITTED)
        );
        verify(posters, never()).xoaAnhMoi(anyString());
        verify(catalog).luuPhim(
            isNull(),
            argThat(
                r ->
                    "/posters/test.png".equals(r.posterUrl()) &&
                    "Nội dung".equals(r.description()) &&
                    "Diễn viên".equals(r.actors()) &&
                    "Đạo diễn".equals(r.director()) &&
                    "https://example.com/trailer".equals(r.trailerUrl())
            ),
            eq("admin")
        );
    }
}
