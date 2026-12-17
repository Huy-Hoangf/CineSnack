package com.cinesnack.payment.repository;

import java.time.LocalDateTime;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class KhoChungTuGiaoDich {

    public record ChungTu(
        String ma,
        String tenTep,
        String loaiNoiDung,
        byte[] noiDung,
        String bamSha256,
        long nguoiTaiLen
    ) {}

    private final JdbcTemplate truyVan;

    public KhoChungTuGiaoDich(JdbcTemplate truyVan) {
        this.truyVan = truyVan;
    }

    public void luu(ChungTu chungTu, LocalDateTime hienTai) {
        truyVan.update(
            """
            INSERT INTO CHUNG_TU_GIAO_DICH(chung_tu_id,ten_tep,loai_noi_dung,noi_dung,bam_sha256,nguoi_tai_len_id,tai_len_luc)
            VALUES(?,?,?,?,?,?,?)
            """,
            chungTu.ma(),
            chungTu.tenTep(),
            chungTu.loaiNoiDung(),
            chungTu.noiDung(),
            chungTu.bamSha256(),
            chungTu.nguoiTaiLen(),
            hienTai
        );
    }

    public ChungTu tim(String ma, boolean khoa) {
        var danhSach = truyVan.query(
            "SELECT * FROM CHUNG_TU_GIAO_DICH " +
                (khoa ? "WITH (UPDLOCK,HOLDLOCK) " : "") +
                "WHERE chung_tu_id=?",
            (dong, viTri) ->
                new ChungTu(
                    dong.getString("chung_tu_id"),
                    dong.getString("ten_tep"),
                    dong.getString("loai_noi_dung"),
                    dong.getBytes("noi_dung"),
                    dong.getString("bam_sha256"),
                    dong.getLong("nguoi_tai_len_id")
                ),
            ma
        );
        return danhSach.isEmpty() ? null : danhSach.get(0);
    }

    public boolean daSuDung(String ma) {
        return (
            truyVan.queryForObject(
                """
                SELECT (SELECT COUNT(*) FROM GIAO_DICH_NGAN_HANG WHERE chung_tu_id=?)
                    +(SELECT COUNT(*) FROM YEU_CAU_HOAN_TIEN WHERE chung_tu_id=?)
                    +(SELECT COUNT(*) FROM SEPAY_DOI_SOAT WHERE chung_tu_id=?)
                """,
                Integer.class,
                ma,
                ma,
                ma
            ) > 0
        );
    }
}
