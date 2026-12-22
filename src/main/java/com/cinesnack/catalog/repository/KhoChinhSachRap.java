package com.cinesnack.catalog.repository;

import com.cinesnack.catalog.dto.ChinhSachRap;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class KhoChinhSachRap {

    private final JdbcTemplate truyVan;

    public KhoChinhSachRap(JdbcTemplate truyVan) {
        this.truyVan = truyVan;
    }

    public boolean khoaPhong(long maPhong) {
        return !truyVan
            .query(
                "SELECT phong_id FROM PHONG_CHIEU WITH (UPDLOCK,HOLDLOCK) WHERE phong_id=? AND trang_thai<>'DA_XOA'",
                (r, i) -> r.getLong(1),
                maPhong
            )
            .isEmpty();
    }

    public boolean phongTonTai(long maPhong) {
        return (
            truyVan.queryForObject(
                "SELECT COUNT(*) FROM PHONG_CHIEU WHERE phong_id=? AND trang_thai<>'DA_XOA'",
                Integer.class,
                maPhong
            ) > 0
        );
    }

    public ChinhSachRap.BangGiaPhong bangGia(long maPhong) {
        var cacDong = truyVan.query(
            "SELECT * FROM BANG_GIA_PHONG WHERE phong_id=?",
            (r, i) ->
                new ChinhSachRap.BangGiaPhong(
                    r.getBigDecimal("gia_thuong_ngay_thuong"),
                    r.getBigDecimal("gia_vip_ngay_thuong"),
                    r.getBigDecimal("gia_thuong_cuoi_tuan"),
                    r.getBigDecimal("gia_vip_cuoi_tuan"),
                    r.getBigDecimal("gia_couple_ngay_thuong"),
                    r.getBigDecimal("gia_couple_cuoi_tuan")
                ),
            maPhong
        );
        return cacDong.isEmpty() ? null : cacDong.get(0);
    }

    // Room row lock held by service serializes initial insert and later writes.
    public void luuBangGia(long maPhong, ChinhSachRap.BangGiaPhong p) {
        int ketQuaCapNhat = truyVan.update(
            "UPDATE BANG_GIA_PHONG SET gia_thuong_ngay_thuong=?,gia_vip_ngay_thuong=?,gia_thuong_cuoi_tuan=?,gia_vip_cuoi_tuan=?,gia_couple_ngay_thuong=?,gia_couple_cuoi_tuan=? WHERE phong_id=?",
            p.giaThuongTrongTuan(),
            p.giaVipTrongTuan(),
            p.giaThuongCuoiTuan(),
            p.giaVipCuoiTuan(),
            p.giaCoupleTrongTuan(),
            p.giaCoupleCuoiTuan(),
            maPhong
        );
        if (ketQuaCapNhat == 0) truyVan.update(
            "INSERT INTO BANG_GIA_PHONG(phong_id,gia_thuong_ngay_thuong,gia_vip_ngay_thuong,gia_thuong_cuoi_tuan,gia_vip_cuoi_tuan,gia_couple_ngay_thuong,gia_couple_cuoi_tuan) VALUES(?,?,?,?,?,?,?)",
            maPhong,
            p.giaThuongTrongTuan(),
            p.giaVipTrongTuan(),
            p.giaThuongCuoiTuan(),
            p.giaVipCuoiTuan(),
            p.giaCoupleTrongTuan(),
            p.giaCoupleCuoiTuan()
        );
    }

    public ChinhSachRap.CauHinh chinhSach() {
        return truyVan.queryForObject(
            "SELECT gioi_han_soat_muon_phut FROM CHINH_SACH_RAP WHERE chinh_sach_id=1",
            (r, i) -> new ChinhSachRap.CauHinh((Integer) r.getObject(1))
        );
    }

    public void luuChinhSach(ChinhSachRap.CauHinh p) {
        truyVan.update(
            "UPDATE CHINH_SACH_RAP SET gioi_han_soat_muon_phut=? WHERE chinh_sach_id=1",
            p.soPhutSoatTre()
        );
    }
}
