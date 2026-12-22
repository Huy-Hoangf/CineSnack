package com.cinesnack.notification;

import java.time.LocalDateTime;
import java.util.List;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class KhoThongBaoDonHang {

    public record ThongBao(
        long ma,
        String loai,
        String tieuDe,
        String noiDung,
        String taoLuc,
        boolean daDoc
    ) {}

    public record ThuCanGui(
        long ma,
        @com.fasterxml.jackson.annotation.JsonProperty("email") String thuDienTu,
        String tieuDe,
        String noiDung
    ) {}

    private final JdbcTemplate truyVan;

    public KhoThongBaoDonHang(JdbcTemplate truyVan) {
        this.truyVan = truyVan;
    }

    public String moTaSuat(long maSuat) {
        return truyVan.queryForObject("""
            SELECT p.ten_phim,r.ten_phong,s.bat_dau FROM SUAT_CHIEU s JOIN PHIM p ON p.phim_id=s.phim_id
            JOIN PHONG_CHIEU r ON r.phong_id=s.phong_id WHERE s.suat_chieu_id=?
            """, (r,i) -> r.getString(1) + " · " + r.getString(2) + " · " +
                r.getTimestamp(3).toLocalDateTime().format(java.time.format.DateTimeFormatter.ofPattern("HH:mm dd/MM/yyyy")), maSuat);
    }

    public void tao(
        long maDon,
        String suKien,
        String loai,
        String tieuDe,
        String noiDung,
        LocalDateTime luc
    ) {
        truyVan.update(
            """
            INSERT INTO THONG_BAO_DON_HANG(don_hang_id,ma_su_kien,loai,tieu_de,noi_dung,tao_luc,cap_nhat_luc)
            SELECT ?,?,?,?,?,?,? WHERE NOT EXISTS(SELECT 1 FROM THONG_BAO_DON_HANG WITH(UPDLOCK,HOLDLOCK) WHERE ma_su_kien=?)
            """,
            maDon,
            suKien,
            loai,
            tieuDe,
            noiDung,
            luc,
            luc,
            suKien
        );
    }

    public List<ThongBao> layTheoDon(long maDon) {
        return truyVan.query(
            "SELECT * FROM THONG_BAO_DON_HANG WHERE don_hang_id=? ORDER BY thong_bao_id DESC",
            (dong, viTri) ->
                new ThongBao(
                    dong.getLong("thong_bao_id"),
                    dong.getString("loai"),
                    dong.getString("tieu_de"),
                    dong.getString("noi_dung"),
                    dong.getString("tao_luc"),
                    dong.getTimestamp("doc_luc") != null
                ),
            maDon
        );
    }

    public List<ThuCanGui> choGui(LocalDateTime hienTai) {
        truyVan.update(
            "UPDATE THONG_BAO_DON_HANG SET trang_thai_thu='UNKNOWN',cap_nhat_luc=? WHERE trang_thai_thu='SENDING' AND cap_nhat_luc<?",
            hienTai,
            hienTai.minusMinutes(5)
        );
        truyVan.update(
            """
            UPDATE t SET trang_thai_thu='FAILED',cap_nhat_luc=? FROM THONG_BAO_DON_HANG t JOIN DON_HANG d ON d.don_hang_id=t.don_hang_id
            WHERE t.trang_thai_thu='PENDING' AND (d.email_nhan_ve IS NULL OR LEN(LTRIM(RTRIM(d.email_nhan_ve)))=0)
            """,
            hienTai
        );
        return truyVan.query(
            """
            SELECT TOP (5) t.thong_bao_id,d.email_nhan_ve,t.tieu_de,t.noi_dung FROM THONG_BAO_DON_HANG t
            JOIN DON_HANG d ON d.don_hang_id=t.don_hang_id WHERE t.trang_thai_thu='PENDING' ORDER BY t.thong_bao_id
            """,
            (dong, viTri) ->
                new ThuCanGui(
                    dong.getLong(1),
                    dong.getString(2),
                    dong.getString(3),
                    dong.getString(4)
                )
        );
    }

    public boolean nhanQuyenGui(long ma, LocalDateTime hienTai) {
        return (
            truyVan.update(
                "UPDATE THONG_BAO_DON_HANG SET trang_thai_thu='SENDING',cap_nhat_luc=? WHERE thong_bao_id=? AND trang_thai_thu='PENDING'",
                hienTai,
                ma
            ) == 1
        );
    }

    public void ketThucGui(long ma, String trangThai, LocalDateTime hienTai) {
        truyVan.update(
            "UPDATE THONG_BAO_DON_HANG SET trang_thai_thu=?,cap_nhat_luc=? WHERE thong_bao_id=? AND trang_thai_thu='SENDING'",
            trangThai,
            hienTai,
            ma
        );
    }
}
