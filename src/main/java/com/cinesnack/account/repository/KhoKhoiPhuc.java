package com.cinesnack.account.repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class KhoKhoiPhuc {

    private final JdbcTemplate truyVan;

    public KhoKhoiPhuc(JdbcTemplate truyVan) {
        this.truyVan = truyVan;
    }

    public record YeuCau(
        String ma,
        String loai,
        @com.fasterxml.jackson.annotation.JsonProperty("email") String thuDienTu,
        Long nguoiDung,
        Long donHang,
        LocalDateTime hetHan,
        LocalDateTime daDung
    ) {}

    public void them(
        String loai,
        String thuDienTu,
        String emailHash,
        String ipHash,
        String maDon,
        LocalDateTime luc
    ) {
        // Khóa cả khi chưa có yêu cầu nào trong cửa sổ 15 phút.
        truyVan.queryForList("SELECT pg_advisory_xact_lock(hashtextextended(?, 1))", ipHash);
        truyVan.queryForList("SELECT pg_advisory_xact_lock(hashtextextended(?, 2))", emailHash);
        int theoIp = truyVan.queryForObject(
            "SELECT COUNT(*) FROM YEU_CAU_KHOI_PHUC WHERE ip_hash=? AND tao_luc>=?",
            Integer.class,
            ipHash,
            luc.minusMinutes(15)
        );
        int theoEmail = truyVan.queryForObject(
            "SELECT COUNT(*) FROM YEU_CAU_KHOI_PHUC WHERE email_hash=? AND tao_luc>=?",
            Integer.class,
            emailHash,
            luc.minusMinutes(15)
        );
        if (theoIp >= 10 || theoEmail >= 3) return;
        Long nguoiDung = null,
            donHang = null;
        if ("MAT_KHAU".equals(loai)) {
            var ds = truyVan.queryForList(
                "SELECT nguoi_dung_id FROM NGUOI_DUNG WHERE email=? AND vai_tro='KHACH_HANG' AND trang_thai='HOAT_DONG'",
                Long.class,
                thuDienTu
            );
            if (!ds.isEmpty()) nguoiDung = ds.get(0);
        } else {
            var ds = truyVan.queryForList(
                "SELECT don_hang_id FROM DON_HANG WHERE ma_don_hang=? AND email_nhan_ve=? AND nguoi_dung_id IS NULL AND kenh_ban='ONLINE'",
                Long.class,
                maDon,
                thuDienTu
            );
            if (!ds.isEmpty()) donHang = ds.get(0);
        }
        truyVan.update(
            """
            INSERT INTO YEU_CAU_KHOI_PHUC(yeu_cau_id,loai,email,email_hash,ip_hash,nguoi_dung_id,don_hang_id,tao_luc)
            VALUES(?,?,?,?,?,?,?,?)
            """,
            UUID.randomUUID().toString(),
            loai,
            thuDienTu,
            emailHash,
            ipHash,
            nguoiDung,
            donHang,
            luc
        );
    }

    public List<String> choGui(LocalDateTime luc) {
        truyVan.update(
            "UPDATE YEU_CAU_KHOI_PHUC SET trang_thai_thu='UNKNOWN' WHERE trang_thai_thu='SENDING' AND gui_luc<?",
            luc.minusMinutes(5)
        );
        return truyVan.queryForList(
            "SELECT yeu_cau_id FROM YEU_CAU_KHOI_PHUC WHERE trang_thai_thu='PENDING' ORDER BY tao_luc,yeu_cau_id FETCH FIRST 5 ROWS ONLY",
            String.class
        );
    }

    public YeuCau nhanQuyenGui(String ma, String hash, LocalDateTime luc) {
        int soDong = truyVan.update(
            """
            UPDATE YEU_CAU_KHOI_PHUC SET trang_thai_thu='SENDING',gui_luc=?,token_hash=?,het_han_luc=?
            WHERE yeu_cau_id=? AND trang_thai_thu='PENDING'
            """,
            luc,
            hash,
            luc.plusMinutes(15),
            ma
        );
        return soDong == 1 ? tim("yeu_cau_id", ma, false) : null;
    }

    public String layMaDon(long ma) {
        return truyVan.queryForObject(
            "SELECT ma_don_hang FROM DON_HANG WHERE don_hang_id=?",
            String.class,
            ma
        );
    }
    public String layMaYeuCauDon(long ma) {
        return truyVan.queryForObject("SELECT ma_yeu_cau FROM DON_HANG WHERE don_hang_id=?",String.class,ma);
    }

    public YeuCau timToken(String hash, boolean khoa) {
        return tim("token_hash", hash, khoa);
    }

    private YeuCau tim(String cot, String giaTri, boolean khoa) {
        var ds = truyVan.query(
            "SELECT * FROM YEU_CAU_KHOI_PHUC " +
                "WHERE " +
                cot +
                "=?" + (khoa ? " FOR UPDATE" : ""),
            (d, i) ->
                new YeuCau(
                    d.getString("yeu_cau_id"),
                    d.getString("loai"),
                    d.getString("email"),
                    d.getObject("nguoi_dung_id", Long.class),
                    d.getObject("don_hang_id", Long.class),
                    d.getTimestamp("het_han_luc") == null
                        ? null
                        : d.getTimestamp("het_han_luc").toLocalDateTime(),
                    d.getTimestamp("su_dung_luc") == null
                        ? null
                        : d.getTimestamp("su_dung_luc").toLocalDateTime()
                ),
            giaTri
        );
        return ds.isEmpty() ? null : ds.get(0);
    }

    public void ketThucGui(String ma, String trangThai) {
        truyVan.update(
            "UPDATE YEU_CAU_KHOI_PHUC SET trang_thai_thu=? WHERE yeu_cau_id=? AND trang_thai_thu='SENDING'",
            trangThai,
            ma
        );
    }

    public void khoaNguoiDung(long ma) {
        truyVan.queryForList(
            "SELECT nguoi_dung_id FROM NGUOI_DUNG WHERE nguoi_dung_id=? FOR UPDATE",
            ma
        );
    }

    public boolean doiMatKhau(long ma, String thuDienTu, String hash) {
        return (
            truyVan.update(
                "UPDATE NGUOI_DUNG SET mat_khau_hash=? WHERE nguoi_dung_id=? AND email=? AND vai_tro='KHACH_HANG' AND trang_thai='HOAT_DONG'",
                hash,
                ma,
                thuDienTu
            ) == 1
        );
    }

    public void danhDauDaDung(YeuCau yeuCau, LocalDateTime luc) {
        if (yeuCau.nguoiDung() != null) truyVan.update(
            "UPDATE YEU_CAU_KHOI_PHUC SET su_dung_luc=? WHERE nguoi_dung_id=? AND su_dung_luc IS NULL",
            luc,
            yeuCau.nguoiDung()
        );
        else truyVan.update(
            "UPDATE YEU_CAU_KHOI_PHUC SET su_dung_luc=? WHERE yeu_cau_id=? AND su_dung_luc IS NULL",
            luc,
            yeuCau.ma()
        );
    }
}
