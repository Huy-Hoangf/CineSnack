package com.cinesnack.service;

import static org.junit.jupiter.api.Assertions.*;

import com.cinesnack.catalog.service.TrangThaiSuatChieu;
import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;

class TrangThaiSuatChieuKiemThu {

    @Test
    void mocBatDauKetThucVaHuyCoHieuLucNhatQuan() {
        var batDau = LocalDateTime.of(2026, 12, 17, 19, 0);
        var ketThuc = batDau.plusMinutes(90);
        assertEquals(
            "SAP_CHIEU",
            TrangThaiSuatChieu.hieuLuc("DA_CHIEU", batDau, ketThuc, batDau.minusSeconds(1))
        );
        assertEquals(
            "DANG_CHIEU",
            TrangThaiSuatChieu.hieuLuc("SAP_CHIEU", batDau, ketThuc, batDau)
        );
        assertEquals(
            "DANG_CHIEU",
            TrangThaiSuatChieu.hieuLuc("SAP_CHIEU", batDau, ketThuc, ketThuc.minusSeconds(1))
        );
        assertEquals("DA_CHIEU", TrangThaiSuatChieu.hieuLuc("SAP_CHIEU", batDau, ketThuc, ketThuc));
        assertEquals(
            "HUY",
            TrangThaiSuatChieu.hieuLuc("HUY", batDau, ketThuc, batDau.minusDays(1))
        );
    }
}
