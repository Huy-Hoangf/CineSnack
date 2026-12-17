package com.cinesnack.membership;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.util.List;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class KhoHangThanhVien {
    public record Hang(String maHang,String tenHang,@com.fasterxml.jackson.annotation.JsonFormat(shape=com.fasterxml.jackson.annotation.JsonFormat.Shape.STRING) BigDecimal chiTieuToiThieu,@com.fasterxml.jackson.annotation.JsonFormat(shape=com.fasterxml.jackson.annotation.JsonFormat.Shape.STRING) BigDecimal phanTramGiam,@com.fasterxml.jackson.annotation.JsonFormat(shape=com.fasterxml.jackson.annotation.JsonFormat.Shape.STRING) BigDecimal giamToiDa) {}
    public record CauHinh(
        @NotBlank @Size(max=50) String tenHang,
        @NotNull @DecimalMin("0") @Digits(integer=17,fraction=2) BigDecimal chiTieuToiThieu,
        @NotNull @DecimalMin("0") @DecimalMax("100") @Digits(integer=3,fraction=2) BigDecimal phanTramGiam,
        @NotNull @DecimalMin("0") @Digits(integer=10,fraction=2) BigDecimal giamToiDa) {}
    private final JdbcTemplate truyVan;
    public KhoHangThanhVien(JdbcTemplate truyVan) { this.truyVan=truyVan; }
    public List<Hang> danhSach() { return doc(false); }
    public List<Hang> khoaDanhSach() { return doc(true); }
    private List<Hang> doc(boolean khoa) {
        return truyVan.query("SELECT * FROM HANG_THANH_VIEN "+(khoa?"WITH (UPDLOCK,HOLDLOCK) ":"")+"ORDER BY chi_tieu_toi_thieu,ma_hang",
            (dong,viTri)->new Hang(dong.getString("ma_hang"),dong.getString("ten_hang"),dong.getBigDecimal("chi_tieu_toi_thieu"),dong.getBigDecimal("phan_tram_giam"),dong.getBigDecimal("giam_toi_da")));
    }
    public void capNhat(String maHang,CauHinh cauHinh) {
        truyVan.update("UPDATE HANG_THANH_VIEN SET ten_hang=?,chi_tieu_toi_thieu=?,phan_tram_giam=?,giam_toi_da=? WHERE ma_hang=?",
            cauHinh.tenHang().trim(),cauHinh.chiTieuToiThieu(),cauHinh.phanTramGiam(),cauHinh.giamToiDa(),maHang);
    }
}
