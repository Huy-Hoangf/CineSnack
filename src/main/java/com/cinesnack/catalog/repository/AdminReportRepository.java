package com.cinesnack.catalog.repository;

import java.math.BigDecimal;
import java.time.LocalDate;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class AdminReportRepository {

    private final JdbcTemplate truyVan;

    public AdminReportRepository(JdbcTemplate truyVan) {
        this.truyVan = truyVan;
    }

    public record Daily(
        LocalDate date,
        long orders,
        long tickets,
        long snacks,
        BigDecimal ticketRevenue,
        BigDecimal snackRevenue,
        BigDecimal discountTotal,
        BigDecimal totalRevenue
    ) {}

    public java.util.List<Daily> khoangNgay(LocalDate from, LocalDate to) {
        return khoangNgay(from, to, false);
    }

    public java.util.List<Daily> khoangNgay(LocalDate from, LocalDate to, boolean byShowtime) {
        // Each ticket order belongs to one show. Group before joining to count
        // the paid order and its discount once, even if it contains several seats.
        String showJoin = byShowtime ? """
              JOIN (
                SELECT v.don_hang_id, MIN(s.bat_dau) starts_at
                FROM VE v JOIN SUAT_CHIEU s ON s.suat_chieu_id=v.suat_chieu_id
                WHERE v.trang_thai IN ('DA_THANH_TOAN','DA_SOAT') AND s.trang_thai<>'HUY'
                GROUP BY v.don_hang_id
              ) booked ON booked.don_hang_id=d.don_hang_id
            """ : "";
        String dateColumn = byShowtime ? "booked.starts_at" : "t.paid_at";
        var rows = truyVan.query(
            """
            WITH paid AS (
              SELECT d.don_hang_id, d.tien_giam, d.tong_tien, CAST(%1$s AS date) report_date
              FROM DON_HANG d JOIN (
                SELECT don_hang_id, MIN(thanh_toan_luc) paid_at FROM THANH_TOAN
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
              WHERE trang_thai IN ('DA_THANH_TOAN','DA_SOAT') GROUP BY don_hang_id
            ) v ON v.don_hang_id=p.don_hang_id LEFT JOIN (
              SELECT don_hang_id, SUM(CAST(so_luong AS bigint)) quantity, SUM(so_luong*don_gia) revenue
              FROM CHI_TIET_HOA_DON_BONG_NUOC
              WHERE trang_thai_phuc_vu IN ('CHO_NHAN','DA_NHAN') GROUP BY don_hang_id
            ) s ON s.don_hang_id=p.don_hang_id
            GROUP BY p.report_date ORDER BY p.report_date
            """.formatted(dateColumn, showJoin),
            (r, i) -> {
                BigDecimal ticket = r.getBigDecimal("ticket_revenue");
                BigDecimal snack = r.getBigDecimal("snack_revenue");
                return new Daily(r.getDate("report_date").toLocalDate(), r.getLong("orders"),
                    r.getLong("tickets"), r.getLong("snacks"), ticket, snack,
                    r.getBigDecimal("discount_total"), r.getBigDecimal("total_revenue"));
            }, from.atStartOfDay(), to.plusDays(1).atStartOfDay());
        var byDate = new java.util.HashMap<LocalDate, Daily>();
        rows.forEach(row -> byDate.put(row.date(), row));
        return from.datesUntil(to.plusDays(1)).map(date -> byDate.getOrDefault(date,
            new Daily(date, 0, 0, 0, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO))).toList();
    }

    public Daily baoCaoNgay(LocalDate date) {
        return khoangNgay(date, date).get(0);
    }
}
