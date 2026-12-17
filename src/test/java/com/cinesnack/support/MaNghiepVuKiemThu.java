package com.cinesnack.support;

import static org.junit.jupiter.api.Assertions.*;

import com.cinesnack.common.support.MaNghiepVu;
import org.junit.jupiter.api.Test;

class MaNghiepVuKiemThu {

    @Test
    void maDonVeThanhToanVaHoaDonVuaCotSql() {
        for (String prefix : new String[] { "DH", "VE", "TM", "HDV", "HDB" }) {
            String ma = MaNghiepVu.taoMa(prefix);
            assertTrue(ma.startsWith(prefix));
            assertTrue(ma.length() <= 30, ma);
            assertNotEquals(ma, MaNghiepVu.taoMa(prefix));
        }
    }
}
