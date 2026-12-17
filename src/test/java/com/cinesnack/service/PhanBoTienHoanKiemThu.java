package com.cinesnack.service;

import static org.junit.jupiter.api.Assertions.*;

import com.cinesnack.payment.service.PhanBoTienHoan;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;

class PhanBoTienHoanKiemThu {

    @Test
    void phanBoPhanLeBaoToanTongThucThuVaOnDinhKhiDaoThuTu() {
        var ds = List.of(
            new PhanBoTienHoan.DongGia("VE", 1, 1, new BigDecimal("100")),
            new PhanBoTienHoan.DongGia("VE", 2, 1, new BigDecimal("100")),
            new PhanBoTienHoan.DongGia("BAP", 3, 1, new BigDecimal("100"))
        );
        var ketQua = PhanBoTienHoan.phanBo(ds, new BigDecimal("200"));
        assertEquals(
            0,
            new BigDecimal("200").compareTo(
                ketQua
                    .stream()
                    .map(PhanBoTienHoan.KetQua::thucThu)
                    .reduce(BigDecimal.ZERO, BigDecimal::add)
            )
        );
        assertEquals(
            0,
            new BigDecimal("100").compareTo(
                ketQua
                    .stream()
                    .map(PhanBoTienHoan.KetQua::tienGiam)
                    .reduce(BigDecimal.ZERO, BigDecimal::add)
            )
        );
        assertEquals(
            ketQua,
            PhanBoTienHoan.phanBo(List.of(ds.get(2), ds.get(1), ds.get(0)), new BigDecimal("200"))
        );
        for (var dong : ketQua)
            assertTrue(
                dong.thucThu().signum() >= 0 && dong.thucThu().compareTo(dong.giaGoc()) <= 0
            );
    }

    @Test
    void chiHoanPhanDichVuBiHuySauKhiPhanBoGiamGia() {
        var ds = List.of(
            new PhanBoTienHoan.DongGia("VE", 1, 1, new BigDecimal("80000")),
            new PhanBoTienHoan.DongGia("BAP", 2, 1, new BigDecimal("20000"))
        );
        var ve = PhanBoTienHoan.phanBo(ds, new BigDecimal("90000"))
            .stream()
            .filter(dong -> dong.loai().equals("VE"))
            .findFirst()
            .orElseThrow();
        assertEquals(0, new BigDecimal("72000").compareTo(ve.thucThu()));
    }

    @Test
    void khongSuyDoanGiaLeHoacSoTienThuVuotGiaGoc() {
        assertThrows(IllegalArgumentException.class, () ->
            PhanBoTienHoan.phanBo(
                List.of(new PhanBoTienHoan.DongGia("VE", 1, 1, new BigDecimal("0.5"))),
                BigDecimal.ONE
            )
        );
        assertThrows(IllegalArgumentException.class, () ->
            PhanBoTienHoan.phanBo(
                List.of(new PhanBoTienHoan.DongGia("VE", 1, 1, BigDecimal.TEN)),
                new BigDecimal("11")
            )
        );
    }
}
