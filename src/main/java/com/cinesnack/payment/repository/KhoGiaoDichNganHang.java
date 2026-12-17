package com.cinesnack.payment.repository;

import com.cinesnack.common.support.TienIchSql;
import com.cinesnack.payment.dto.YeuCauXacMinhChuyenKhoan;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class KhoGiaoDichNganHang {

    public record GiaoDich(
        String maThamChieu,
        long thanhToanId,
        long donHangId,
        String taiKhoanNhan,
        BigDecimal soTien,
        LocalDateTime giaoDichLuc,
        String nguon,
        String chungTuId,
        Long nguoiXacMinhId,
        LocalDateTime xacMinhLuc,
        String ghiChu
    ) {}

    public record BangChungSePay(
        long maSePay,
        String maDon,
        String maThamChieu,
        String taiKhoan,
        BigDecimal soTien,
        LocalDateTime giaoDichLuc,
        String noiDung,
        String bamNoiDung,
        Long thanhToanId
    ) {}

    private final JdbcTemplate truyVan;

    public KhoGiaoDichNganHang(JdbcTemplate truyVan) {
        this.truyVan = truyVan;
    }

    public GiaoDich timVaKhoa(String ma) {
        var ds = truyVan.query(
            """
            SELECT g.*,t.don_hang_id FROM GIAO_DICH_NGAN_HANG g WITH (UPDLOCK,HOLDLOCK)
            JOIN THANH_TOAN t ON t.thanh_toan_id=g.thanh_toan_id WHERE g.ma_tham_chieu=?
            """,
            (dong, viTri) ->
                new GiaoDich(
                    dong.getString("ma_tham_chieu"),
                    dong.getLong("thanh_toan_id"),
                    dong.getLong("don_hang_id"),
                    dong.getString("tai_khoan_nhan"),
                    dong.getBigDecimal("so_tien"),
                    TienIchSql.docThoiGian(dong, "giao_dich_luc"),
                    dong.getString("nguon"),
                    dong.getString("chung_tu_id"),
                    dong.getObject("nguoi_xac_minh_id", Long.class),
                    TienIchSql.docThoiGian(dong, "xac_minh_luc"),
                    dong.getString("ghi_chu")
                ),
            ma
        );
        return ds.isEmpty() ? null : ds.get(0);
    }

    public void luuThuCong(
        long thanhToan,
        YeuCauXacMinhChuyenKhoan yeuCau,
        long quanTri,
        LocalDateTime hienTai
    ) {
        truyVan.update(
            """
            INSERT INTO GIAO_DICH_NGAN_HANG(ma_tham_chieu,thanh_toan_id,tai_khoan_nhan,so_tien,giao_dich_luc,
                nguon,chung_tu_id,nguoi_xac_minh_id,xac_minh_luc,ghi_chu)
            VALUES(?,?,?,?,?,'THU_CONG',?,?,?,?)
            """,
            chuanHoaThamChieu(yeuCau.maGiaoDich()),
            thanhToan,
            yeuCau.taiKhoanNhan(),
            yeuCau.soTien(),
            yeuCau.giaoDichLuc(),
            yeuCau.maChungTu(),
            quanTri,
            hienTai,
            yeuCau.ghiChu().trim()
        );
    }

    public void luuTuDong(long thanhToan, BangChungSePay bangChung, LocalDateTime hienTai) {
        truyVan.update(
            """
            INSERT INTO GIAO_DICH_NGAN_HANG(ma_tham_chieu,thanh_toan_id,tai_khoan_nhan,so_tien,giao_dich_luc,nguon,xac_minh_luc)
            VALUES(?,?,?,?,?,'SEPAY',?)
            """,
            chuanHoaThamChieu(bangChung.maThamChieu()),
            thanhToan,
            bangChung.taiKhoan(),
            bangChung.soTien(),
            bangChung.giaoDichLuc(),
            hienTai
        );
    }

    public BangChungSePay timSePayVaKhoa(long ma) {
        var ds = truyVan.query(
            "SELECT * FROM SEPAY_GIAO_DICH WITH (UPDLOCK,HOLDLOCK) WHERE sepay_id=?",
            (dong, viTri) ->
                new BangChungSePay(
                    dong.getLong("sepay_id"),
                    dong.getString("ma_don_hang"),
                    dong.getString("ma_tham_chieu"),
                    dong.getString("tai_khoan_nhan"),
                    dong.getBigDecimal("so_tien"),
                    TienIchSql.docThoiGian(dong, "giao_dich_luc"),
                    dong.getString("noi_dung"),
                    dong.getString("bam_noi_dung"),
                    dong.getObject("thanh_toan_id", Long.class)
                ),
            ma
        );
        return ds.isEmpty() ? null : ds.get(0);
    }

    public void luuSePay(BangChungSePay bangChung, LocalDateTime hienTai) {
        truyVan.update(
            """
            INSERT INTO SEPAY_GIAO_DICH(sepay_id,ma_don_hang,ma_tham_chieu,tai_khoan_nhan,so_tien,giao_dich_luc,noi_dung,bam_noi_dung,nhan_luc)
            VALUES(?,?,?,?,?,?,?,?,?)
            """,
            bangChung.maSePay(),
            bangChung.maDon(),
            bangChung.maThamChieu(),
            bangChung.taiKhoan(),
            bangChung.soTien(),
            bangChung.giaoDichLuc(),
            bangChung.noiDung(),
            bangChung.bamNoiDung(),
            hienTai
        );
    }

    public void lienKet(long maSePay, long thanhToan) {
        truyVan.update(
            "UPDATE SEPAY_GIAO_DICH SET thanh_toan_id=? WHERE sepay_id=? AND thanh_toan_id IS NULL",
            thanhToan,
            maSePay
        );
    }

    public List<GiaoDich> layTheoDon(long maDon) {
        var dsMa = truyVan.queryForList(
            "SELECT g.ma_tham_chieu FROM GIAO_DICH_NGAN_HANG g JOIN THANH_TOAN t ON t.thanh_toan_id=g.thanh_toan_id WHERE t.don_hang_id=?",
            String.class,
            maDon
        );
        return dsMa.stream().map(this::timVaKhoa).toList();
    }

    public static String chuanHoaThamChieu(String ma) {
        return ma == null || ma.isBlank() ? null : ma.trim().toUpperCase(java.util.Locale.ROOT);
    }
}
