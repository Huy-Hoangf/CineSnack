package com.cinesnack.payment.repository;

import com.cinesnack.common.support.TienIchSql;
import com.cinesnack.payment.service.PhanBoTienHoan;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class KhoHoanTien {

    public record YeuCau(
        long ma,
        long donHangId,
        String maDon,
        long suatChieuId,
        BigDecimal gioiHan,
        boolean doiSoatRieng,
        String trangThai,
        BigDecimal canHoan,
        BigDecimal daHoan,
        Long nguoiTao,
        String taoLuc,
        String lyDo,
        Long nguoiXuLy,
        String xuLyLuc,
        String chungTu,
        String thamChieu,
        String ghiChu,
        String chuanBiLuc,
        String email,
        String hoTen
    ) {}

    public record DichVu(
        String loai,
        long ma,
        int soLuong,
        BigDecimal gia,
        String trangThai,
        Long suatChieu,
        boolean daSuDung,
        Long suatHuy
    ) {}

    public record ChiTiet(
        long ma,
        String loai,
        long maDichVu,
        int thuTu,
        BigDecimal giaGoc,
        BigDecimal tienGiam,
        BigDecimal soTienHoan
    ) {}

    public record ChiTietYeuCau(YeuCau yeuCau, List<ChiTiet> dichVu) {}

    private final JdbcTemplate truyVan;

    public KhoHoanTien(JdbcTemplate truyVan) {
        this.truyVan = truyVan;
    }

    private YeuCau doc(java.sql.ResultSet dong) throws java.sql.SQLException {
        return new YeuCau(
            dong.getLong("yeu_cau_id"),
            dong.getLong("don_hang_id"),
            dong.getString("ma_don_hang"),
            dong.getLong("suat_chieu_id"),
            dong.getBigDecimal("gioi_han_so_tien"),
            dong.getBoolean("can_duyet_thu_cong"),
            dong.getString("trang_thai"),
            dong.getBigDecimal("so_tien_can_hoan"),
            dong.getBigDecimal("so_tien_da_hoan"),
            dong.getObject("nguoi_tao_id", Long.class),
            dong.getString("tao_luc"),
            dong.getString("ly_do"),
            dong.getObject("nguoi_xu_ly_id", Long.class),
            dong.getString("xu_ly_luc"),
            dong.getString("chung_tu_id"),
            dong.getString("ma_tham_chieu_hoan"),
            dong.getString("ghi_chu"),
            dong.getString("chuan_bi_luc"),
            dong.getString("email_nhan_ve"),
            dong.getString("ten_khach")
        );
    }

    public List<YeuCau> danhSach(int trang, int kichThuoc, String tim, String trangThai) {
        return truyVan.query(
            """
            SELECT y.*,d.ma_don_hang,d.email_nhan_ve,(SELECT n.ho_ten FROM NGUOI_DUNG n WHERE n.nguoi_dung_id=d.nguoi_dung_id) ten_khach FROM YEU_CAU_HOAN_TIEN y JOIN DON_HANG d ON d.don_hang_id=y.don_hang_id
            WHERE (?='' OR CHARINDEX(?,d.ma_don_hang)>0) AND (?='' OR y.trang_thai=?)
            ORDER BY y.yeu_cau_id DESC OFFSET ? ROWS FETCH NEXT ? ROWS ONLY
            """,
            (dong, viTri) -> doc(dong),
            tim,
            tim,
            trangThai,
            trangThai,
            (long) trang * kichThuoc,
            kichThuoc
        );
    }

    public YeuCau tim(long ma, boolean khoa) {
        var ds = truyVan.query(
            "SELECT y.*,d.ma_don_hang,d.email_nhan_ve,(SELECT n.ho_ten FROM NGUOI_DUNG n WHERE n.nguoi_dung_id=d.nguoi_dung_id) ten_khach FROM YEU_CAU_HOAN_TIEN y " +
                (khoa ? "WITH (UPDLOCK,HOLDLOCK) " : "") +
                "JOIN DON_HANG d ON d.don_hang_id=y.don_hang_id WHERE y.yeu_cau_id=?",
            (dong, viTri) -> doc(dong),
            ma
        );
        return ds.isEmpty() ? null : ds.get(0);
    }

    public List<DichVu> khoaDichVu(long maDon) {
        var ve = truyVan.query(
            """
            SELECT ve_id,don_gia,trang_thai,suat_chieu_id,soat_ve_luc,
                (SELECT h.suat_chieu_id FROM HUY_SUAT_CHIEU h JOIN SUAT_CHIEU s ON s.suat_chieu_id=h.suat_chieu_id
                 WHERE h.suat_chieu_id=VE.suat_chieu_id AND s.trang_thai='HUY') suat_huy
            FROM VE WITH (UPDLOCK,HOLDLOCK)
            WHERE don_hang_id=? ORDER BY ve_id
            """,
            (dong, viTri) ->
                new DichVu(
                    "VE",
                    dong.getLong("ve_id"),
                    1,
                    dong.getBigDecimal("don_gia"),
                    dong.getString("trang_thai"),
                    dong.getLong("suat_chieu_id"),
                    dong.getTimestamp("soat_ve_luc") != null,
                    dong.getObject("suat_huy", Long.class)
                ),
            maDon
        );
        var bap = truyVan.query(
            """
            SELECT chi_tiet_id,so_luong,don_gia,trang_thai_phuc_vu,nhan_luc,suat_huy_id
            FROM CHI_TIET_HOA_DON_BONG_NUOC WITH (UPDLOCK,HOLDLOCK) WHERE don_hang_id=? ORDER BY chi_tiet_id
            """,
            (dong, viTri) ->
                new DichVu(
                    "BAP",
                    dong.getLong("chi_tiet_id"),
                    dong.getInt("so_luong"),
                    dong.getBigDecimal("don_gia"),
                    dong.getString("trang_thai_phuc_vu"),
                    null,
                    dong.getTimestamp("nhan_luc") != null,
                    dong.getObject("suat_huy_id", Long.class)
                ),
            maDon
        );
        var ketQua = new ArrayList<DichVu>(ve);
        ketQua.addAll(bap);
        return ketQua;
    }

    public BigDecimal tienDaThu(long maDon) {
        return truyVan.queryForObject(
            "SELECT COALESCE(SUM(so_tien),0) FROM THANH_TOAN WHERE don_hang_id=? AND trang_thai='THANH_CONG'",
            BigDecimal.class,
            maDon
        );
    }

    public BigDecimal tienDaHoanVaDangCho(long maDon, long truYeuCau) {
        return truyVan.queryForObject(
            """
            SELECT COALESCE(SUM(CASE WHEN trang_thai='DA_HOAN_TIEN' THEN so_tien_da_hoan
                ELSE so_tien_can_hoan END),0)
            FROM YEU_CAU_HOAN_TIEN WHERE don_hang_id=? AND yeu_cau_id<>?
              AND trang_thai IN ('DA_HOAN_TIEN','CHO_XU_LY')
            """, BigDecimal.class, maDon, truYeuCau
        );
    }

    public int soYeuCauCuaDon(long maDon) {
        return truyVan.queryForObject(
            "SELECT COUNT(*) FROM YEU_CAU_HOAN_TIEN WHERE don_hang_id=?",
            Integer.class,
            maDon
        );
    }

    public Set<String> donViDaGiu(long maDon) {
        return new HashSet<>(
            truyVan.query(
                """
                SELECT ve_id,chi_tiet_bap_id,thu_tu FROM CHI_TIET_YEU_CAU_HOAN_TIEN WHERE don_hang_id=?
                """,
                (dong, viTri) ->
                    (dong.getObject("ve_id") == null
                        ? "BAP:" + dong.getLong("chi_tiet_bap_id")
                        : "VE:" + dong.getLong("ve_id")) +
                    ":" +
                    dong.getInt("thu_tu"),
                maDon
            )
        );
    }

    public void themChiTiet(YeuCau yeuCau, PhanBoTienHoan.KetQua dong) {
        truyVan.update(
            """
            INSERT INTO CHI_TIET_YEU_CAU_HOAN_TIEN(yeu_cau_id,don_hang_id,ve_id,chi_tiet_bap_id,thu_tu,gia_goc,tien_giam,so_tien_hoan)
            VALUES(?,?,?,?,?,?,?,?)
            """,
            yeuCau.ma(),
            yeuCau.donHangId(),
            dong.loai().equals("VE") ? dong.maChiTiet() : null,
            dong.loai().equals("BAP") ? dong.maChiTiet() : null,
            dong.thuTu(),
            dong.giaGoc(),
            dong.tienGiam(),
            dong.thucThu()
        );
    }

    public List<ChiTiet> chiTiet(long maYeuCau) {
        return truyVan.query(
            "SELECT * FROM CHI_TIET_YEU_CAU_HOAN_TIEN WHERE yeu_cau_id=? ORDER BY chi_tiet_hoan_id",
            (dong, viTri) ->
                new ChiTiet(
                    dong.getLong("chi_tiet_hoan_id"),
                    dong.getObject("ve_id") == null ? "BAP" : "VE",
                    dong.getObject("ve_id") == null
                        ? dong.getLong("chi_tiet_bap_id")
                        : dong.getLong("ve_id"),
                    dong.getInt("thu_tu"),
                    dong.getBigDecimal("gia_goc"),
                    dong.getBigDecimal("tien_giam"),
                    dong.getBigDecimal("so_tien_hoan")
                ),
            maYeuCau
        );
    }

    public void luuChuanBi(long ma, BigDecimal soTien, LocalDateTime luc) {
        truyVan.update(
            "UPDATE YEU_CAU_HOAN_TIEN SET so_tien_can_hoan=?,chuan_bi_luc=? WHERE yeu_cau_id=? AND chuan_bi_luc IS NULL",
            soTien,
            luc,
            ma
        );
    }

    public boolean daDungThamChieu(String ma) {
        return (
            !truyVan
                .queryForList(
                    "SELECT yeu_cau_id FROM YEU_CAU_HOAN_TIEN WHERE UPPER(LTRIM(RTRIM(ma_tham_chieu_hoan)))=?",
                    Long.class,
                    ma
                )
                .isEmpty() ||
            !truyVan
                .queryForList(
                    "SELECT sepay_id FROM SEPAY_DOI_SOAT WHERE UPPER(LTRIM(RTRIM(tham_chieu_hoan)))=?",
                    Long.class,
                    ma
                )
                .isEmpty()
        );
    }

    public void hoanTat(
        long ma,
        BigDecimal soTien,
        long quanTri,
        LocalDateTime luc,
        String chungTu,
        String thamChieu,
        String ghiChu
    ) {
        if (
            truyVan.update(
                """
                UPDATE YEU_CAU_HOAN_TIEN SET trang_thai='DA_HOAN_TIEN',so_tien_da_hoan=?,nguoi_xu_ly_id=?,xu_ly_luc=?,
                    chung_tu_id=?,ma_tham_chieu_hoan=?,ghi_chu=? WHERE yeu_cau_id=? AND trang_thai='CHO_XU_LY'
                """,
                soTien,
                quanTri,
                luc,
                chungTu,
                thamChieu,
                ghiChu,
                ma
            ) != 1
        ) throw new IllegalStateException("Yêu cầu hoàn đã thay đổi.");
    }

    public void luuChiTra(
        String thamChieu,
        Long maHoan,
        Long maSePay,
        String chungTu,
        BigDecimal soTien,
        long quanTri,
        LocalDateTime luc
    ) {
        truyVan.update(
            """
            INSERT INTO CHUNG_TU_CHI_TRA(ma_tham_chieu,yeu_cau_hoan_id,sepay_id,chung_tu_id,so_tien,quan_tri_id,ghi_nhan_luc)
            VALUES(?,?,?,?,?,?,?)
            """,
            thamChieu,
            maHoan,
            maSePay,
            chungTu,
            soTien,
            quanTri,
            luc
        );
    }

    public void khongCanHoan(long ma, long quanTri, LocalDateTime luc) {
        truyVan.update(
            "UPDATE YEU_CAU_HOAN_TIEN SET trang_thai='KHONG_CAN_HOAN',so_tien_da_hoan=0,nguoi_xu_ly_id=?,xu_ly_luc=? WHERE yeu_cau_id=? AND so_tien_can_hoan=0",
            quanTri,
            luc,
            ma
        );
    }
}
