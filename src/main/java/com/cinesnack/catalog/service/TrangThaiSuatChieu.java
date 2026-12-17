package com.cinesnack.catalog.service;

import java.time.LocalDateTime;

public final class TrangThaiSuatChieu {

    private TrangThaiSuatChieu() {}

    public static String hieuLuc(
        String daLuu,
        LocalDateTime batDau,
        LocalDateTime ketThuc,
        LocalDateTime hienTai
    ) {
        if ("HUY".equals(daLuu)) return "HUY";
        if (!hienTai.isBefore(ketThuc)) return "DA_CHIEU";
        return hienTai.isBefore(batDau) ? "SAP_CHIEU" : "DANG_CHIEU";
    }
}
