package com.cinesnack.catalog.repository;

import java.math.BigDecimal;
import java.time.LocalDate;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class KhoBaoCao {

    private final JdbcTemplate truyVan;

    public KhoBaoCao(JdbcTemplate truyVan) {
        this.truyVan = truyVan;
    }

    public record BaoCaoNgay(
        @com.fasterxml.jackson.annotation.JsonProperty("date") LocalDate ngay,
        @com.fasterxml.jackson.annotation.JsonProperty("orders") long soDonHang,
        @com.fasterxml.jackson.annotation.JsonProperty("tickets") long soVe,
        @com.fasterxml.jackson.annotation.JsonProperty("snacks") long soLuongBapNuoc,
        @com.fasterxml.jackson.annotation.JsonProperty("ticketRevenue") BigDecimal doanhThuVeGoc,
        @com.fasterxml.jackson.annotation.JsonProperty("snackRevenue")
        BigDecimal doanhThuBapNuocGoc,
        @com.fasterxml.jackson.annotation.JsonProperty("discountTotal") BigDecimal tongTienGiam,
        @com.fasterxml.jackson.annotation.JsonProperty("totalRevenue") BigDecimal tongTienDaThu,
        @com.fasterxml.jackson.annotation.JsonProperty("refundTotal") BigDecimal tongTienDaHoan,
        @com.fasterxml.jackson.annotation.JsonProperty("netRevenue") BigDecimal doanhThuThuan
    ) {
        public BaoCaoNgay(
            LocalDate ngay,
            long soDonHang,
            long soVe,
            long soLuongBapNuoc,
            BigDecimal doanhThuVeGoc,
            BigDecimal doanhThuBapNuocGoc,
            BigDecimal tongTienGiam,
            BigDecimal tongTienDaThu
        ) {
            this(
                ngay,
                soDonHang,
                soVe,
                soLuongBapNuoc,
                doanhThuVeGoc,
                doanhThuBapNuocGoc,
                tongTienGiam,
                tongTienDaThu,
                BigDecimal.ZERO,
                tongTienDaThu
            );
        }
    }

    public java.util.List<BaoCaoNgay> khoangNgay(LocalDate tu, LocalDate den) {
        return khoangNgay(tu, den, false);
    }

    public java.util.List<BaoCaoNgay> khoangNgay(
        LocalDate tu,
        LocalDate den,
        boolean theoNgayChieu
    ) {
        // Each ticket order belongs to one show. Group before joining to count
        // the paid order and its discount once, even if it contains several seats.
        // HUY on a paid order cancels service, not money. Pending refund requests
        // must preserve the original paid ticket/snack snapshots and revenue.
        String lienKetSuat = theoNgayChieu
            ? """
                JOIN (
                  SELECT v.don_hang_id, MIN(s.bat_dau) starts_at
                  FROM VE v JOIN SUAT_CHIEU s ON s.suat_chieu_id=v.suat_chieu_id
                  WHERE v.trang_thai IN ('DA_THANH_TOAN','DA_SOAT','HUY')
                  GROUP BY v.don_hang_id
                ) booked ON booked.don_hang_id=d.don_hang_id
              """
            : "";
        String cotNgay = theoNgayChieu ? "booked.starts_at" : "t.paid_at";
        var cacDong = truyVan.query(
            """
            WITH paid AS (
              SELECT d.don_hang_id, d.tien_giam, t.da_thu tong_tien, CAST(%1$s AS date) report_date
              FROM DON_HANG d JOIN (
                SELECT don_hang_id, MIN(thanh_toan_luc) paid_at, SUM(so_tien) da_thu FROM THANH_TOAN
                WHERE trang_thai='THANH_CONG' GROUP BY don_hang_id
              ) t ON t.don_hang_id=d.don_hang_id
              %2$s
              WHERE d.trang_thai='DA_THANH_TOAN' AND %1$s>=? AND %1$s<?
            )
            SELECT p.report_date, COUNT(*) orders, SUM(COALESCE(v.quantity,0)) tickets,
              SUM(COALESCE(s.quantity,0)) snacks,
              SUM(COALESCE(v.revenue,0)) ticket_revenue,
              SUM(COALESCE(s.revenue,0)) snack_revenue,
              SUM(COALESCE(p.tien_giam,0)) discount_total, SUM(p.tong_tien) total_revenue
            FROM paid p LEFT JOIN (
              SELECT don_hang_id, COUNT(*) quantity, SUM(don_gia) revenue FROM VE
              WHERE trang_thai IN ('DA_THANH_TOAN','DA_SOAT','HUY') GROUP BY don_hang_id
            ) v ON v.don_hang_id=p.don_hang_id LEFT JOIN (
              SELECT don_hang_id, SUM(CAST(so_luong AS bigint)) quantity, SUM(so_luong*don_gia) revenue
              FROM CHI_TIET_HOA_DON_BONG_NUOC
              WHERE trang_thai_phuc_vu IN ('CHO_NHAN','DA_NHAN','HUY') GROUP BY don_hang_id
            ) s ON s.don_hang_id=p.don_hang_id
            GROUP BY p.report_date ORDER BY p.report_date
            """.formatted(cotNgay, lienKetSuat),
            (r, i) -> {
                BigDecimal ve = r.getBigDecimal("ticket_revenue");
                BigDecimal bapNuoc = r.getBigDecimal("snack_revenue");
                return new BaoCaoNgay(
                    r.getDate("report_date").toLocalDate(),
                    r.getLong("orders"),
                    r.getLong("tickets"),
                    r.getLong("snacks"),
                    ve,
                    bapNuoc,
                    r.getBigDecimal("discount_total"),
                    r.getBigDecimal("total_revenue")
                );
            },
            tu.atStartOfDay(),
            den.plusDays(1).atStartOfDay()
        );
        var theoNgay = new java.util.HashMap<LocalDate, BaoCaoNgay>();
        cacDong.forEach(dong -> theoNgay.put(dong.ngay(), dong));
        String ngayHoan = theoNgayChieu ? "b.bat_dau" : "y.xu_ly_luc";
        String ketNoiSuat = theoNgayChieu
            ? "JOIN (SELECT v.don_hang_id,MIN(s.bat_dau) bat_dau FROM VE v JOIN SUAT_CHIEU s ON s.suat_chieu_id=v.suat_chieu_id GROUP BY v.don_hang_id) b ON b.don_hang_id=y.don_hang_id"
            : "";
        var tienHoan = truyVan.queryForList(
            "SELECT CAST(" +
                ngayHoan +
                " AS date) ngay,SUM(y.so_tien_da_hoan) so_tien FROM YEU_CAU_HOAN_TIEN y " +
                ketNoiSuat +
                " WHERE y.trang_thai='DA_HOAN_TIEN' AND " +
                ngayHoan +
                ">=? AND " +
                ngayHoan +
                "<? GROUP BY CAST(" +
                ngayHoan +
                " AS date)",
            tu.atStartOfDay(),
            den.plusDays(1).atStartOfDay()
        );
        var hoanTheoNgay = new java.util.HashMap<LocalDate, BigDecimal>();
        for (var dong : tienHoan)
            hoanTheoNgay.put(
                LocalDate.parse(dong.get("ngay").toString()),
                (BigDecimal) dong.get("so_tien")
            );
        return tu
            .datesUntil(den.plusDays(1))
            .map(ngayBaoCao -> {
                var ngay = theoNgay.getOrDefault(
                    ngayBaoCao,
                    new BaoCaoNgay(
                        ngayBaoCao,
                        0,
                        0,
                        0,
                        BigDecimal.ZERO,
                        BigDecimal.ZERO,
                        BigDecimal.ZERO,
                        BigDecimal.ZERO
                    )
                );
                var hoan = hoanTheoNgay.getOrDefault(ngayBaoCao, BigDecimal.ZERO);
                return new BaoCaoNgay(
                    ngay.ngay(),
                    ngay.soDonHang(),
                    ngay.soVe(),
                    ngay.soLuongBapNuoc(),
                    ngay.doanhThuVeGoc(),
                    ngay.doanhThuBapNuocGoc(),
                    ngay.tongTienGiam(),
                    ngay.tongTienDaThu(),
                    hoan,
                    ngay.tongTienDaThu().subtract(hoan)
                );
            })
            .toList();
    }

    public BaoCaoNgay baoCaoNgay(LocalDate ngay) {
        return khoangNgay(ngay, ngay).get(0);
    }
}
