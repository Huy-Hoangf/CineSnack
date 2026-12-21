package com.cinesnack.service;

import static org.junit.jupiter.api.Assertions.*;

import com.cinesnack.catalog.dto.DanhMucQuanTri;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;

class KiemTraDuLieuDanhMucKiemThu {

    private static final ValidatorFactory boTao = Validation.buildDefaultValidatorFactory();
    private static final Validator boKiemTra = boTao.getValidator();

    @AfterAll
    static void dong() {
        boTao.close();
    }

    @Test
    void phimTuChoiAnhKhongAnToanVaTrangThaiLa() {
        var yeuCau = new DanhMucQuanTri.YeuCauPhim(
            "Phim",
            "Hài",
            "Nội dung",
            "Diễn viên",
            100,
            "T13",
            "javascript:alert(1)",
            "UNKNOWN"
        );
        var cacTruong = boKiemTra
            .validate(yeuCau)
            .stream()
            .map(v -> v.getPropertyPath().toString())
            .toList();
        assertTrue(cacTruong.contains("duongDanAnh"));
        assertTrue(cacTruong.contains("trangThai"));
    }

    @Test
    void phimTuChoiMoTaVaDienVienQuaDai() {
        var yeuCau = new DanhMucQuanTri.YeuCauPhim(
            "Phim",
            "Hài",
            "a".repeat(2001),
            "b".repeat(501),
            100,
            "T13",
            null,
            "DANG_CHIEU"
        );
        var cacTruong = boKiemTra
            .validate(yeuCau)
            .stream()
            .map(v -> v.getPropertyPath().toString())
            .toList();
        assertTrue(cacTruong.contains("moTa"));
        assertTrue(cacTruong.contains("dienVien"));
    }

    @Test
    void lichChieuTuChoiGiaLeVaMaKhongHopLe() {
        var yeuCau = new DanhMucQuanTri.YeuCauSuatChieu(
            0L,
            -1L,
            OffsetDateTime.parse("2026-10-15T10:00:00+07:00"),
            new BigDecimal("0.5"),
            "SAP_CHIEU"
        );
        var cacTruong = boKiemTra
            .validate(yeuCau)
            .stream()
            .map(v -> v.getPropertyPath().toString())
            .toList();
        assertTrue(cacTruong.contains("maPhim"));
        assertTrue(cacTruong.contains("maPhong"));
        assertTrue(cacTruong.contains("gia"));
    }

    @Test
    void phimVaLichHopLeKhopTrangThaiCoSoDuLieu() {
        assertTrue(
            boKiemTra
                .validate(
                    new DanhMucQuanTri.YeuCauPhim(
                        "Phim",
                        "Hài",
                        "Nội dung",
                        "Diễn viên",
                        100,
                        "P",
                        "/assets/images/movies/dune.jpg",
                        "NGUNG_CHIEU"
                    )
                )
                .isEmpty()
        );
        assertTrue(
            boKiemTra
                .validate(
                    new DanhMucQuanTri.YeuCauSuatChieu(
                        1L,
                        2L,
                        OffsetDateTime.parse("2026-10-15T10:00:00+07:00"),
                        new BigDecimal("80000"),
                        "SAP_CHIEU"
                    )
                )
                .isEmpty()
        );
    }

    @Test
    void tuChoiTrangThaiThuCongVaGiaBangKhong() {
        var gio = OffsetDateTime.parse("2026-10-15T10:00:00+07:00");
        for (var trangThai : new String[] {"DA_CHIEU", "DANG_CHIEU", "HUY"}) {
            var sua = new DanhMucQuanTri.YeuCauSuatChieu(1L, 2L, gio, BigDecimal.TEN, trangThai);
            assertFalse(boKiemTra.validate(sua).isEmpty(), trangThai);
        }
        var mienPhi = new DanhMucQuanTri.YeuCauSuatChieu(1L, 2L, gio, BigDecimal.ZERO, "SAP_CHIEU");
        assertFalse(boKiemTra.validate(mienPhi).isEmpty());
        var theoBangGia = new DanhMucQuanTri.YeuCauSuatChieu(1L, 2L, gio, null, null, "SAP_CHIEU", "POLICY");
        assertTrue(boKiemTra.validate(theoBangGia).isEmpty());
    }
}
