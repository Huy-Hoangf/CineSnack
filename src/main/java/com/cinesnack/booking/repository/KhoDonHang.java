package com.cinesnack.booking.repository;

import com.cinesnack.booking.entity.*;
import com.cinesnack.common.support.TienIchSql;
import java.math.BigDecimal;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class KhoDonHang {

    private final JdbcTemplate truyVan;
    private final KhoVeTrongDon khoVe;
    private final KhoBapNuocTrongDon khoBapNuoc;

    public KhoDonHang(JdbcTemplate truyVan) {
        this(truyVan, new KhoVeTrongDon(truyVan), new KhoBapNuocTrongDon(truyVan));
    }

    @org.springframework.beans.factory.annotation.Autowired
    public KhoDonHang(JdbcTemplate truyVan, KhoVeTrongDon khoVe, KhoBapNuocTrongDon khoBapNuoc) {
        this.truyVan = truyVan;
        this.khoVe = khoVe;
        this.khoBapNuoc = khoBapNuoc;
    }

    public DonHang timVaKhoa(String ma) {
        return timTheoMa(
            "SELECT * FROM DON_HANG WITH (UPDLOCK, HOLDLOCK) WHERE ma_don_hang = ?",
            ma
        );
    }

    public DonHang timTheoMa(String ma) {
        return timTheoMa("SELECT * FROM DON_HANG WHERE ma_don_hang = ?", ma);
    }

    public String layTrangThaiDoiSoat(String ma) {
        // Only a summary is exposed after the caller's order ownership check.
        var ds = truyVan.queryForList(
            "SELECT trang_thai_xu_ly FROM SEPAY_DOI_SOAT WHERE ma_don_hang=?",
            String.class,
            ma
        );
        if (ds.isEmpty()) return null;
        if (ds.contains("CHO_XU_LY")) return "CHO_XU_LY";
        return ds.stream().allMatch("DA_HOAN_TIEN"::equals) ? "DA_HOAN_TIEN" : "DA_XU_LY";
    }

    public record YeuCauDaTao(DonHang donHang, String dauVanTay) {}

    public YeuCauDaTao timYeuCauDaKhoa(
        String phamVi,
        String maYeuCau
    ) {
        if (!org.springframework.transaction.support
                .TransactionSynchronizationManager
                .isActualTransactionActive()) {
            throw new IllegalStateException(
                "Kiểm tra mã yêu cầu phải nằm trong transaction."
            );
        }

        if (phamVi == null || phamVi.isBlank()
                || phamVi.length() > 80
                || maYeuCau == null
                || !maYeuCau.matches("[A-Za-z0-9_-]{1,64}")) {
            throw new IllegalArgumentException(
                "Phạm vi hoặc mã yêu cầu không hợp lệ."
            );
        }

        // Đọc thông thường, không giữ khóa phạm vi trên bảng đơn hàng.
        var donCu = timYeuCauDaTao(phamVi, maYeuCau);

        if (donCu != null) {
            return donCu;
        }

        // Tuần tự hóa việc tạo đơn trong cùng phạm vi.
        // Khóa được giải phóng khi transaction kết thúc.
        String taiNguyen = "CineSnack:TaoDon:"
            + phamVi.toUpperCase(java.util.Locale.ROOT);

        Integer ketQua = truyVan.execute(
            (org.springframework.jdbc.core.ConnectionCallback<Integer>)
                ketNoi -> {
                    if (ketNoi.getAutoCommit()) {
                        throw new IllegalStateException(
                            "Kết nối tạo đơn chưa có transaction."
                        );
                    }

                    try (var lenh = ketNoi.prepareCall(
                        "{? = call sys.sp_getapplock(?, ?, ?, ?, ?)}"
                    )) {
                        lenh.registerOutParameter(
                            1, java.sql.Types.INTEGER
                        );

                        lenh.setString(2, taiNguyen);
                        lenh.setString(3, "Exclusive");
                        lenh.setString(4, "Transaction");
                        lenh.setInt(5, 10000);
                        lenh.setString(6, "public");

                        lenh.execute();

                        return lenh.getInt(1);
                    }
                }
        );

        if (ketQua == null || ketQua < 0) {
            if (Integer.valueOf(-1).equals(ketQua)) {
                throw new org.springframework.web.server
                    .ResponseStatusException(
                        org.springframework.http.HttpStatus.CONFLICT,
                        "Yêu cầu tạo đơn đang được xử lý. "
                            + "Vui lòng thử lại với cùng mã yêu cầu."
                    );
            }

            throw new IllegalStateException(
                "Không lấy được khóa tạo đơn: " + ketQua
            );
        }

        // Kiểm tra lại sau khi lấy khóa để tránh tạo đơn trùng.
        return timYeuCauDaTao(phamVi, maYeuCau);
    }

    private YeuCauDaTao timYeuCauDaTao(
        String phamVi,
        String maYeuCau
    ) {
        var danhSach = truyVan.query(
            """
            SELECT *
            FROM DON_HANG
            WHERE pham_vi_yeu_cau = CONVERT(VARCHAR(80), ?)
              AND ma_yeu_cau = CONVERT(VARCHAR(64), ?)
              AND ma_yeu_cau IS NOT NULL
            """,
            (dong, viTri) -> new YeuCauDaTao(
                docDonHang(dong),
                dong.getString("dau_van_tay_yeu_cau")
            ),
            phamVi,
            maYeuCau
        );

        return danhSach.isEmpty()
            ? null
            : danhSach.get(0);
    }

    public List<YeuCauDaTao> timYeuCauDonKhachDaCapQuyen(String maYeuCau,Set<String> cacMaDon) {
        if(cacMaDon.isEmpty() || maYeuCau==null)return List.of();
        if(cacMaDon.size()>100)throw new IllegalArgumentException("Số đơn trong phiên vượt giới hạn.");
        var thamSo=new ArrayList<Object>();thamSo.add(maYeuCau);thamSo.addAll(cacMaDon.stream().sorted().toList());
        return truyVan.query("SELECT * FROM DON_HANG WHERE nguoi_dung_id IS NULL AND ma_yeu_cau=? AND ma_don_hang IN ("+
            String.join(",",Collections.nCopies(cacMaDon.size(),"?"))+")",
            (dong,viTri)->new YeuCauDaTao(docDonHang(dong),dong.getString("dau_van_tay_yeu_cau")),thamSo.toArray());
    }

    public void luuMaYeuCau(long maDon, String phamVi, String maYeuCau, String dauVanTay) {
        truyVan.update(
            """
            UPDATE DON_HANG SET pham_vi_yeu_cau=?,ma_yeu_cau=?,dau_van_tay_yeu_cau=?
            WHERE don_hang_id=?
            """,
            phamVi,
            maYeuCau,
            dauVanTay,
            maDon
        );
    }

    private DonHang timTheoMa(String cauLenh, String ma) {
        var ds = truyVan.query(cauLenh, (dong, viTri) -> docDonHang(dong), ma);
        return ds.isEmpty() ? null : ds.get(0);
    }

    public List<DonHang> layDanhSach(long maNguoiDung, int trang, int kichThuoc) {
        return truyVan.query(
            "SELECT * FROM DON_HANG WHERE nguoi_dung_id=? ORDER BY don_hang_id DESC OFFSET ? ROWS FETCH NEXT ? ROWS ONLY",
            (dong, viTri) -> docDonHang(dong),
            maNguoiDung,
            (long) trang * kichThuoc,
            kichThuoc
        );
    }

    public List<DonHang> layDanhSachKhach(Set<String> maDon, int trang, int kichThuoc) {
        if (maDon.isEmpty()) return List.of();

        String cacDauHoi = String.join(",", Collections.nCopies(maDon.size(), "?"));
        List<Object> thamSo = new ArrayList<>(maDon);
        thamSo.add((long) trang * kichThuoc);
        thamSo.add(kichThuoc);
        return truyVan.query(
            "SELECT * FROM DON_HANG WHERE nguoi_dung_id IS NULL AND ma_don_hang IN (" +
                cacDauHoi +
                ") ORDER BY don_hang_id DESC OFFSET ? ROWS FETCH NEXT ? ROWS ONLY",
            (dong, viTri) -> docDonHang(dong),
            thamSo.toArray()
        );
    }

    public List<DonHang> layTatCa(int trang, int kichThuoc) {
        return layTatCa("", "", trang, kichThuoc);
    }

    public List<DonHang> layTatCa(String tuTim, String trangThai, int trang, int kichThuoc) {
        return truyVan.query(
            """
            SELECT * FROM DON_HANG
            WHERE (?='' OR trang_thai=?) AND (ma_don_hang LIKE ? OR email_nhan_ve LIKE ?)
            ORDER BY don_hang_id DESC OFFSET ? ROWS FETCH NEXT ? ROWS ONLY
            """,
            (dong, viTri) -> docDonHang(dong),
            trangThai,
            trangThai,
            "%" + tuTim + "%",
            "%" + tuTim + "%",
            (long) trang * kichThuoc,
            kichThuoc
        );
    }

    public long taoDonHang(
        Long maNguoiDung,
        String ma,
        String thuDienTu,
        BigDecimal tong,
        LocalDateTime hetHan,
        LocalDateTime hienTai
    ) {
        return TienIchSql.themVaLayMa(
            truyVan,
            """
            INSERT INTO DON_HANG(nguoi_dung_id,ma_don_hang,email_nhan_ve,tong_tien,trang_thai,het_han_luc,tao_luc)
            OUTPUT INSERTED.don_hang_id VALUES(?,?,?,?,'CHO_THANH_TOAN',?,?)
            """,
            maNguoiDung,
            ma,
            thuDienTu,
            tong,
            hetHan,
            hienTai
        );
    }

    public void luuNguonTaoDon(long maDon, String kenhBan, Long nhanVienTaoId) {
        if (
            truyVan.update(
                "UPDATE DON_HANG SET kenh_ban=?,nhan_vien_tao_id=? WHERE don_hang_id=? AND kenh_ban IS NULL",
                kenhBan,
                nhanVienTaoId,
                maDon
            ) != 1
        ) {
            throw new IllegalStateException("Không lưu được nguồn tạo đơn hàng");
        }
    }

    public boolean laDonTaiQuay(long maDon) {
        return Integer.valueOf(1).equals(
            truyVan.queryForObject(
                "SELECT COUNT(*) FROM DON_HANG WHERE don_hang_id=? AND kenh_ban='TAI_QUAY' AND nhan_vien_tao_id IS NOT NULL",
                Integer.class,
                maDon
            )
        );
    }

    public record NguonTaoDon(String kenhBan, Long nhanVienTaoId) {}

    public NguonTaoDon layNguonTaoDon(long maDon) {
        return truyVan.queryForObject(
            "SELECT kenh_ban,nhan_vien_tao_id FROM DON_HANG WHERE don_hang_id=?",
            (dong, viTri) ->
                new NguonTaoDon(
                    dong.getString("kenh_ban"),
                    dong.getObject("nhan_vien_tao_id", Long.class)
                ),
            maDon
        );
    }

    public List<com.cinesnack.notification.KhoThongBaoDonHang.ThongBao> layThongBaoDon(long maDon) {
        return new com.cinesnack.notification.KhoThongBaoDonHang(truyVan).layTheoDon(maDon);
    }

    public void luuGiamGia(long maSo, String ma, BigDecimal soTien) {
        truyVan.update(
            "UPDATE DON_HANG SET ma_giam_gia=?,tien_giam=? WHERE don_hang_id=?",
            ma,
            soTien,
            maSo
        );
    }

    public record HangThanhVien(
        String maHang,
        String tenHang,
        BigDecimal tongChiTieu,
        BigDecimal chiTieuToiThieu,
        BigDecimal phanTramGiam,
        BigDecimal giamToiDa,
        String maHangTiepTheo,
        String tenHangTiepTheo,
        BigDecimal conThieu,
        BigDecimal tienDo
    ) {
        public HangThanhVien(
            String maHang,
            String tenHang,
            BigDecimal tongChiTieu,
            BigDecimal chiTieuToiThieu,
            BigDecimal phanTramGiam,
            BigDecimal giamToiDa
        ) {
            this(
                maHang,
                tenHang,
                tongChiTieu,
                chiTieuToiThieu,
                phanTramGiam,
                giamToiDa,
                null,
                null,
                BigDecimal.ZERO,
                new BigDecimal("100")
            );
        }
    }

    private record HangKeTiep(String ma, String ten, BigDecimal nguong) {}

    // Chi tiêu thực tế giữ lịch sử đơn đã trả và trừ đúng khoản đã hoàn được xác minh.
    public HangThanhVien layHangThanhVien(long maNguoiDung) {
        var dsHang = truyVan.query(
            """
            SELECT TOP (1) h.*, c.tong_chi_tieu
            FROM HANG_THANH_VIEN h
            CROSS JOIN (
                SELECT COALESCE(SUM(d.tong_tien-COALESCE(h.so_tien,0)),0) AS tong_chi_tieu
                FROM DON_HANG d LEFT JOIN (
                    SELECT don_hang_id,SUM(so_tien_da_hoan) so_tien FROM YEU_CAU_HOAN_TIEN
                    WHERE trang_thai='DA_HOAN_TIEN' GROUP BY don_hang_id
                ) h ON h.don_hang_id=d.don_hang_id
                WHERE d.nguoi_dung_id=? AND d.trang_thai='DA_THANH_TOAN'
            ) c
            WHERE h.chi_tieu_toi_thieu <= c.tong_chi_tieu
            ORDER BY h.chi_tieu_toi_thieu DESC
            """,
            (dong, viTri) ->
                new HangThanhVien(
                    dong.getString("ma_hang"),
                    dong.getString("ten_hang"),
                    dong.getBigDecimal("tong_chi_tieu"),
                    dong.getBigDecimal("chi_tieu_toi_thieu"),
                    dong.getBigDecimal("phan_tram_giam"),
                    dong.getBigDecimal("giam_toi_da")
                ),
            maNguoiDung
        );
        if (dsHang.isEmpty()) throw new IllegalStateException("Thiếu cấu hình hạng thành viên.");
        var hang = dsHang.get(0);
        var dsHangSau = truyVan.query(
            """
            SELECT TOP (1) ma_hang,ten_hang,chi_tieu_toi_thieu FROM HANG_THANH_VIEN
            WHERE chi_tieu_toi_thieu>? ORDER BY chi_tieu_toi_thieu
            """,
            (dong, viTri) ->
                new HangKeTiep(
                    dong.getString("ma_hang"),
                    dong.getString("ten_hang"),
                    dong.getBigDecimal("chi_tieu_toi_thieu")
                ),
            hang.chiTieuToiThieu()
        );
        if (dsHangSau.isEmpty()) return hang;
        var hangSau = dsHangSau.get(0);
        var nguong = hangSau.nguong();
        var conThieu = nguong.subtract(hang.tongChiTieu()).max(BigDecimal.ZERO);
        var tienDo = hang
            .tongChiTieu()
            .subtract(hang.chiTieuToiThieu())
            .max(BigDecimal.ZERO)
            .multiply(new BigDecimal("100"))
            .divide(nguong.subtract(hang.chiTieuToiThieu()), 2, java.math.RoundingMode.DOWN)
            .min(new BigDecimal("100"));
        return new HangThanhVien(
            hang.maHang(),
            hang.tenHang(),
            hang.tongChiTieu(),
            hang.chiTieuToiThieu(),
            hang.phanTramGiam(),
            hang.giamToiDa(),
            hangSau.ma(),
            hangSau.ten(),
            conThieu,
            tienDo
        );
    }

    public void luuUuDai(long maDonHang, String maGiamGia, BigDecimal tienGiam, String maHang) {
        truyVan.update(
            """
            UPDATE DON_HANG SET ma_giam_gia=?,tien_giam=?,hang_thanh_vien_luc_mua=?
            WHERE don_hang_id=?
            """,
            maGiamGia,
            tienGiam,
            maHang,
            maDonHang
        );
    }

    public boolean gheDaDuocDat(long maSuat, long maGhe) {
        return khoVe.gheDaDuocDat(maSuat, maGhe);
    }

    public void themVe(long maDon, long maSuat, long maGhe, BigDecimal gia) {
        khoVe.themVe(maDon, maSuat, maGhe, gia);
    }

    public void themBapNuoc(
        long maDon,
        Long maSanPham,
        Long maCombo,
        String ten,
        int soLuong,
        BigDecimal gia
    ) {
        khoBapNuoc.themBapNuoc(maDon, maSanPham, maCombo, ten, soLuong, gia);
    }

    public List<Ve> layVe(long maDon) {
        return khoVe.layVe(maDon);
    }

    public List<MatHangTrongDon> layBapNuoc(long maDon) {
        return khoBapNuoc.layBapNuoc(maDon);
    }

    public BigDecimal tinhTongChiTiet(long maDon) {
        return truyVan.queryForObject(
            """
            SELECT COALESCE((SELECT SUM(v.don_gia) FROM VE v WHERE v.don_hang_id=?),0)
                 + COALESCE((SELECT SUM(c.so_luong*c.don_gia) FROM CHI_TIET_HOA_DON_BONG_NUOC c WHERE c.don_hang_id=?),0)
                 - (SELECT tien_giam FROM DON_HANG WHERE don_hang_id=?)
            """,
            BigDecimal.class,
            maDon,
            maDon,
            maDon
        );
    }

    public boolean coTheThanhToan(long maDon, LocalDateTime luc) {
        Integer sai = truyVan.queryForObject(
            """
            SELECT
            (SELECT COUNT(*) FROM VE v
             JOIN SUAT_CHIEU s ON s.suat_chieu_id=v.suat_chieu_id JOIN GHE g ON g.ghe_id=v.ghe_id
             JOIN PHONG_CHIEU r WITH (HOLDLOCK) ON r.phong_id=s.phong_id JOIN PHIM p ON p.phim_id=s.phim_id
             WHERE v.don_hang_id=? AND (v.trang_thai<>'CHO_THANH_TOAN' OR s.trang_thai='HUY' OR s.bat_dau<=? OR g.phong_id<>s.phong_id OR g.trang_thai<>'HOAT_DONG' OR r.trang_thai<>'HOAT_DONG' OR p.trang_thai<>'DANG_CHIEU'))
            + (SELECT COUNT(*) FROM CHI_TIET_HOA_DON_BONG_NUOC c
               WHERE c.don_hang_id=? AND c.trang_thai_phuc_vu<>'CHO_THANH_TOAN')
            """,
            Integer.class,
            maDon,
            luc,
            maDon
        );
        Integer n = truyVan.queryForObject(
            """
            SELECT (SELECT COUNT(*) FROM VE v WHERE v.don_hang_id=?)
                 + (SELECT COUNT(*) FROM CHI_TIET_HOA_DON_BONG_NUOC c WHERE c.don_hang_id=?)
            """,
            Integer.class,
            maDon,
            maDon
        );
        return sai != null && sai == 0 && n != null && n > 0;
    }

    public int doiTrangThai(long maDon, String cu, String moi) {
        return truyVan.update(
            "UPDATE DON_HANG SET trang_thai=? WHERE don_hang_id=? AND trang_thai=?",
            moi,
            maDon,
            cu
        );
    }

    public void xacNhanChiTietDaThanhToan(long maDon) {
        doiChiTiet(maDon, "DA_THANH_TOAN", "CHO_NHAN");
    }

    public int giaoBapNuoc(String maDon, long chiTietId, long nhanVienId, LocalDateTime luc) {
        return khoBapNuoc.giaoBapNuoc(maDon, chiTietId, nhanVienId, luc);
    }

    public int giaoTheoHoaDon(String ma, long maNhanVien, LocalDateTime hienTai) {
        return khoBapNuoc.giaoTheoHoaDon(ma, maNhanVien, hienTai);
    }

    public record MonChoNhan(
        @com.fasterxml.jackson.annotation.JsonProperty("orderCode") String maDonHang,
        @com.fasterxml.jackson.annotation.JsonProperty("email") String thuDienTu,
        @com.fasterxml.jackson.annotation.JsonProperty("itemId") long maMatHang,
        @com.fasterxml.jackson.annotation.JsonProperty("name") String ten,
        @com.fasterxml.jackson.annotation.JsonProperty("quantity") int soLuong
    ) {}

    public List<MonChoNhan> choNhanBapNuoc() {
        return khoBapNuoc.choNhanBapNuoc();
    }

    public void dongChiTiet(long maDon, String trangThai) {
        doiChiTiet(maDon, trangThai, trangThai);
    }

    private void doiChiTiet(long maDon, String ve, String bap) {
        truyVan.update(
            "UPDATE VE SET trang_thai=? WHERE don_hang_id=? AND trang_thai='CHO_THANH_TOAN'",
            ve,
            maDon
        );
        truyVan.update(
            "UPDATE CHI_TIET_HOA_DON_BONG_NUOC SET trang_thai_phuc_vu=? WHERE don_hang_id=? AND trang_thai_phuc_vu='CHO_THANH_TOAN'",
            bap,
            maDon
        );
    }

    public List<String> layMaDonHetHan(LocalDateTime luc) {
        return truyVan.queryForList(
            "SELECT TOP(100) ma_don_hang FROM DON_HANG WHERE trang_thai='CHO_THANH_TOAN' AND het_han_luc<=? ORDER BY het_han_luc,don_hang_id",
            String.class,
            luc
        );
    }

    private DonHang docDonHang(ResultSet d) throws SQLException {
        return new DonHang(
            d.getLong("don_hang_id"),
            d.getObject("nguoi_dung_id", Long.class),
            d.getString("ma_don_hang"),
            d.getString("email_nhan_ve"),
            d.getBigDecimal("tong_tien"),
            d.getString("trang_thai"),
            TienIchSql.docThoiGian(d, "het_han_luc"),
            TienIchSql.docThoiGian(d, "tao_luc"),
            d.getString("ma_giam_gia"),
            d.getBigDecimal("tien_giam")
        );
    }
}
