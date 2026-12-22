package com.cinesnack.service;

import static org.junit.jupiter.api.Assertions.*;

import com.cinesnack.account.repository.KhoNguoiDung;
import com.cinesnack.account.service.DichVuNguoiDung;
import com.cinesnack.booking.dto.YeuCauTaoDon;
import com.cinesnack.booking.repository.KhoDonHang;
import com.cinesnack.booking.service.DichVuDonHang;
import com.cinesnack.catalog.dto.DanhMucQuanTri;
import com.cinesnack.catalog.repository.KhoDanhMucDatVe;
import com.cinesnack.catalog.repository.KhoQuanLyPhim;
import com.cinesnack.catalog.repository.KhoQuanLySuatChieu;
import com.cinesnack.catalog.service.DichVuQuanLyDanhMuc;
import com.cinesnack.common.support.TienIchSql;
import com.cinesnack.invoice.repository.KhoHoaDon;
import com.cinesnack.invoice.service.DichVuHoaDon;
import com.cinesnack.payment.repository.KhoThanhToan;
import com.cinesnack.payment.service.DichVuThanhToan;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;
import javax.sql.DataSource;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.*;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;
import org.springframework.transaction.annotation.*;

/** Kiểm thử opt-in trên database thử nghiệm riêng; Spring rollback mỗi test. */
@SpringJUnitConfig(ThanhToanSqlServerTichHop.CauHinh.class)
@org.springframework.test.context.TestPropertySource(
    properties = "payment.qr.account-no=0000000001"
)
@EnabledIfEnvironmentVariable(named = "CINESNACK_TEST_DB_URL", matches = ".+")
@Transactional
class ThanhToanSqlServerTichHop {

    @Configuration
    @EnableTransactionManagement
    @Import({
        com.cinesnack.membership.KhoHangThanhVien.class,
        com.cinesnack.membership.DichVuQuanLyHangThanhVien.class,
        com.cinesnack.account.repository.KhoQuanLyNhanVien.class,
        com.cinesnack.account.service.DichVuQuanLyNhanVien.class,
        com.cinesnack.discount.DichVuQuanLyUuDai.class,
        com.cinesnack.catalog.repository.KhoQuanLyPhong.class,
        com.cinesnack.catalog.service.DichVuQuanLyPhong.class,
        com.cinesnack.catalog.repository.KhoBaoCaoVanHanh.class,
        com.cinesnack.catalog.service.DichVuBaoCaoVanHanh.class,
        com.cinesnack.catalog.repository.KhoQuanLyBapNuoc.class,
        com.cinesnack.catalog.repository.KhoThanhPhanCombo.class,
        com.cinesnack.catalog.service.DichVuQuanLyBapNuoc.class,
        com.cinesnack.account.repository.KhoKhoiPhuc.class,
        com.cinesnack.account.service.DichVuKhoiPhuc.class,
        com.cinesnack.payment.repository.KhoHoanTien.class,
        com.cinesnack.payment.service.DichVuHoanTien.class,
        com.cinesnack.notification.KhoThongBaoDonHang.class,
        com.cinesnack.common.repository.KhoNhatKyQuanTri.class,
        com.cinesnack.payment.repository.KhoChungTuGiaoDich.class,
        com.cinesnack.payment.repository.KhoGiaoDichNganHang.class,
        com.cinesnack.payment.service.DichVuXacMinhChuyenKhoan.class,
        com.cinesnack.payment.service.DichVuTiepNhanSePay.class,
        DichVuDonHang.class,
        com.cinesnack.booking.security.DichVuTokenDonKhach.class,
        com.cinesnack.discount.KhoUuDai.class,
        DichVuThanhToan.class,
        DichVuHoaDon.class,
        DichVuNguoiDung.class,
        KhoDonHang.class,
        com.cinesnack.booking.repository.KhoVeTrongDon.class,
        com.cinesnack.booking.repository.KhoBapNuocTrongDon.class,
        com.cinesnack.booking.service.DichVuTinhGiaDonHang.class,
        com.cinesnack.booking.service.DichVuTraCuuDon.class,
        com.cinesnack.booking.service.DichVuGiaoBapNuoc.class,
        com.cinesnack.payment.service.DichVuHoanTatThanhToan.class,
        com.cinesnack.payment.service.DichVuThanhToanSePay.class,
        KhoDanhMucDatVe.class,
        KhoThanhToan.class,
        KhoHoaDon.class,
        KhoNguoiDung.class,
        KhoQuanLyPhim.class,
        KhoQuanLySuatChieu.class,
        DichVuQuanLyDanhMuc.class,
        com.cinesnack.catalog.service.DichVuChinhSachRap.class,
        com.cinesnack.catalog.repository.KhoChinhSachRap.class,
        com.cinesnack.booking.service.DichVuSoatVe.class,
        com.cinesnack.booking.repository.KhoSoatVe.class,
        com.cinesnack.catalog.service.DichVuHuySuat.class,
        com.cinesnack.catalog.repository.KhoHuySuat.class,
        com.cinesnack.payment.service.DichVuDoiSoatSePay.class,
        com.cinesnack.payment.repository.KhoDoiSoatSePay.class,
    })
    static class CauHinh {

        @Bean
        @Primary
        org.springframework.security.crypto.password.PasswordEncoder boMaHoa() {
            return new org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder(4);
        }

        @Bean
        DataSource nguonDuLieu() {
            return new DriverManagerDataSource(
                System.getenv("CINESNACK_TEST_DB_URL"),
                System.getenv("CINESNACK_TEST_DB_USER"),
                System.getenv("CINESNACK_TEST_DB_PASSWORD")
            );
        }

        @Bean
        JdbcTemplate truyVan(DataSource nguonDuLieu) {
            return new JdbcTemplate(nguonDuLieu);
        }

        @Bean
        DataSourceTransactionManager boQuanLyGiaoDich(DataSource nguonDuLieu) {
            return new DataSourceTransactionManager(nguonDuLieu);
        }

        @Bean
        Clock dongHo() {
            return Clock.system(ZoneId.of("Asia/Ho_Chi_Minh"));
        }
    }

    @Autowired
    JdbcTemplate truyVan;
    @Autowired com.cinesnack.catalog.service.DichVuQuanLyPhong quanLyPhong;
    @Autowired KhoDonHang khoDonHang;
    @Autowired com.cinesnack.account.service.DichVuQuanLyNhanVien quanLyNhanVien;
    @Autowired com.cinesnack.discount.DichVuQuanLyUuDai quanLyUuDai;
    @Autowired org.springframework.transaction.PlatformTransactionManager boQuanLyGiaoDich;

    @Autowired
    DichVuDonHang dichVuDonHang;

    @Autowired
    DichVuThanhToan dichVuThanhToan;

    @Autowired
    DichVuHoaDon dichVuHoaDon;

    @Autowired
    Clock dongHo;

    @Autowired
    DichVuQuanLyDanhMuc quanLy;

    @Autowired
    com.cinesnack.booking.service.DichVuSoatVe inVe;

    @Autowired
    com.cinesnack.catalog.service.DichVuHuySuat huySuat;

    @Autowired
    com.cinesnack.payment.service.DichVuDoiSoatSePay doiSoat;

    @Autowired
    com.cinesnack.payment.service.DichVuXacMinhChuyenKhoan xacMinhChuyenKhoan;

    @Autowired
    com.cinesnack.payment.service.DichVuTiepNhanSePay tiepNhanSePay;

    @Autowired
    com.cinesnack.payment.service.DichVuHoanTien hoanTien;

    @Autowired
    com.cinesnack.account.service.DichVuKhoiPhuc khoiPhuc;

    @Autowired
    com.cinesnack.account.repository.KhoKhoiPhuc khoKhoiPhuc;

    @Autowired
    com.cinesnack.catalog.service.DichVuBaoCaoVanHanh baoCaoVanHanh;

    @Autowired
    com.cinesnack.catalog.service.DichVuQuanLyBapNuoc danhMucBap;

    @Autowired com.cinesnack.membership.DichVuQuanLyHangThanhVien quanLyHang;

    @Test
    void capNhatHangThanhVienGhiAuditVaKhongSuaSnapshotDonCu() {
        String quanTri="hang-admin-"+UUID.randomUUID()+"@example.test";
        taoNguoiDung(quanTri,"QUAN_TRI");
        var cu=quanLyHang.danhSach(quanTri).get(1);
        var moi=new com.cinesnack.membership.KhoHangThanhVien.CauHinh("Hạng kiểm thử",cu.chiTieuToiThieu(),new BigDecimal("11"),new BigDecimal("55000"));
        quanLyHang.capNhat(cu.maHang(),moi,quanTri);
        assertEquals("Hạng kiểm thử",quanLyHang.danhSach(quanTri).get(1).tenHang());
        assertEquals(1,truyVan.queryForObject("SELECT COUNT(*) FROM NHAT_KY_QUAN_TRI WHERE hanh_dong='DOI_HANG_THANH_VIEN' AND nguoi_thuc_hien_id=(SELECT nguoi_dung_id FROM NGUOI_DUNG WHERE email=?)",Integer.class,quanTri));
        quanLyHang.capNhat(cu.maHang(),moi,quanTri);
        assertEquals(1,truyVan.queryForObject("SELECT COUNT(*) FROM NHAT_KY_QUAN_TRI WHERE hanh_dong='DOI_HANG_THANH_VIEN' AND nguoi_thuc_hien_id=(SELECT nguoi_dung_id FROM NGUOI_DUNG WHERE email=?)",Integer.class,quanTri));
    }

    @Test
    @Transactional(propagation=Propagation.NOT_SUPPORTED)
    void loiAuditDoiHangRollbackCauHinhUuDai() {
        String quanTri="hang-rollback-"+UUID.randomUUID()+"@example.test";taoNguoiDung(quanTri,"QUAN_TRI");
        long ma=truyVan.queryForObject("SELECT nguoi_dung_id FROM NGUOI_DUNG WHERE email=?",Long.class,quanTri);
        var cu=quanLyHang.danhSach(quanTri).get(1);
        String rangBuoc="CK_TEST_HANG_"+UUID.randomUUID().toString().replace("-","");
        truyVan.execute("ALTER TABLE NHAT_KY_QUAN_TRI ADD CONSTRAINT "+rangBuoc+" CHECK(NOT(nguoi_thuc_hien_id="+ma+" AND hanh_dong='DOI_HANG_THANH_VIEN'))");
        try {
            assertThrows(org.springframework.dao.DataIntegrityViolationException.class,()->quanLyHang.capNhat(cu.maHang(),new com.cinesnack.membership.KhoHangThanhVien.CauHinh("Không được lưu",cu.chiTieuToiThieu(),cu.phanTramGiam(),cu.giamToiDa()),quanTri));
            assertEquals(cu,quanLyHang.danhSach(quanTri).get(1));
        } finally {truyVan.execute("ALTER TABLE NHAT_KY_QUAN_TRI DROP CONSTRAINT "+rangBuoc);}
    }

    @Test
    void khoiPhucMatKhauLuuHashDungMotLanVaChanTaiKhoanKhoa() {
        String thuDienTu = "reset-" + UUID.randomUUID() + "@example.test";
        taoNguoiDung(thuDienTu, "KHACH_HANG");
        khoiPhuc.yeuCau("MAT_KHAU", thuDienTu, null, "ip-" + UUID.randomUUID());
        String ma = truyVan.queryForObject(
            "SELECT yeu_cau_id FROM YEU_CAU_KHOI_PHUC WHERE email=?",
            String.class,
            thuDienTu
        );
        String token = com.cinesnack.account.service.DichVuKhoiPhuc.taoToken();
        khoKhoiPhuc.nhanQuyenGui(
            ma,
            com.cinesnack.account.service.DichVuKhoiPhuc.bam(token),
            LocalDateTime.now(dongHo).withNano(0)
        );
        assertNotEquals(
            token,
            truyVan.queryForObject(
                "SELECT token_hash FROM YEU_CAU_KHOI_PHUC WHERE yeu_cau_id=?",
                String.class,
                ma
            )
        );
        khoiPhuc.datLaiMatKhau(token, "MatKhauMoi123");
        String hash = truyVan.queryForObject(
            "SELECT mat_khau_hash FROM NGUOI_DUNG WHERE email=?",
            String.class,
            thuDienTu
        );
        assertTrue(
            new org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder().matches(
                "MatKhauMoi123",
                hash
            )
        );
        assertThrows(org.springframework.web.server.ResponseStatusException.class, () ->
            khoiPhuc.datLaiMatKhau(token, "KhongDuocLap123")
        );
    }

    @Test
    void yeuCauKhoiPhucKhongLienKetDonTaiQuayHayKenhBanChuaXacDinh() {
        var don = dichVuDonHang.taoDonKhach(taoGioGheKiemThu(), "phien-kiem-thu-" + java.util.UUID.randomUUID());
        String nhanVien="counter-recovery-"+UUID.randomUUID()+"@example.test";taoNguoiDung(nhanVien,"NHAN_VIEN");
        Long maNhanVien=truyVan.queryForObject("SELECT nguoi_dung_id FROM NGUOI_DUNG WHERE email=?",Long.class,nhanVien);
        for (String kenh : new String[]{"TAI_QUAY", null}) {
            truyVan.update("UPDATE DON_HANG SET kenh_ban=?,nhan_vien_tao_id=? WHERE don_hang_id=?",kenh,kenh==null?null:maNhanVien,don.maSo());
            khoiPhuc.yeuCau("DON_KHACH",don.thuDienTu(),don.ma(),"ip-"+UUID.randomUUID());
        }
        assertEquals(0,truyVan.queryForObject("SELECT COUNT(*) FROM YEU_CAU_KHOI_PHUC WHERE don_hang_id=?",Integer.class,don.maSo()));
    }

    @Test
    void tokenDaPhatHanhKhongDungDuocNeuDonKhongConLaGuestOnline() {
        var don = dichVuDonHang.taoDonKhach(taoGioGheKiemThu(), "phien-kiem-thu-" + java.util.UUID.randomUUID());
        khoiPhuc.yeuCau("DON_KHACH",don.thuDienTu(),don.ma(),"ip-"+UUID.randomUUID());
        String ma=truyVan.queryForObject("SELECT yeu_cau_id FROM YEU_CAU_KHOI_PHUC WHERE don_hang_id=?",String.class,don.maSo());
        String token=com.cinesnack.account.service.DichVuKhoiPhuc.taoToken();
        khoKhoiPhuc.nhanQuyenGui(ma,com.cinesnack.account.service.DichVuKhoiPhuc.bam(token),LocalDateTime.now(dongHo).withNano(0));
        String nhanVien="token-counter-"+UUID.randomUUID()+"@example.test";taoNguoiDung(nhanVien,"NHAN_VIEN");
        Long maNhanVien=truyVan.queryForObject("SELECT nguoi_dung_id FROM NGUOI_DUNG WHERE email=?",Long.class,nhanVien);
        truyVan.update("UPDATE DON_HANG SET kenh_ban='TAI_QUAY',nhan_vien_tao_id=? WHERE don_hang_id=?",maNhanVien,don.maSo());
        assertThrows(org.springframework.web.server.ResponseStatusException.class,()->khoiPhuc.khoiPhucDon(token));
        assertNull(truyVan.queryForObject("SELECT su_dung_luc FROM YEU_CAU_KHOI_PHUC WHERE yeu_cau_id=?",java.sql.Timestamp.class,ma));
    }

    @Test
    void baoCaoKhongTinhGheGiuDaHetHanVaTruDungGheDangGiu() {
        var gio=taoGioGheKiemThu();
        var don=dichVuDonHang.taoDonKhach(gio,"phien-kiem-thu-" + java.util.UUID.randomUUID());
        var ngay=truyVan.queryForObject("SELECT CAST(bat_dau AS date) FROM SUAT_CHIEU WHERE suat_chieu_id=?",java.sql.Date.class,gio.maSuatChieu()).toLocalDate();
        var khoBaoCao=new com.cinesnack.catalog.repository.KhoBaoCaoVanHanh(truyVan);
        assertEquals(1,khoBaoCao.cacSuat(ngay,ngay).stream().filter(d->d.maSuat()==gio.maSuatChieu()).findFirst().orElseThrow().dangGiu());
        var luc=LocalDateTime.now(dongHo).withNano(0);
        truyVan.update("UPDATE DON_HANG SET tao_luc=?,het_han_luc=? WHERE don_hang_id=?",luc.minusMinutes(30),luc.minusMinutes(15),don.maSo());
        assertEquals(0,khoBaoCao.cacSuat(ngay,ngay).stream().filter(d->d.maSuat()==gio.maSuatChieu()).findFirst().orElseThrow().dangGiu());
    }

    @Test
    void khoiPhucDonKhachKhongGiaHanGheVaTokenHetHanKhongDuocDung() {
        var don = dichVuDonHang.taoDonKhach(taoGioGheKiemThu(), "phien-kiem-thu-" + java.util.UUID.randomUUID());
        khoiPhuc.yeuCau("DON_KHACH", don.thuDienTu(), don.ma(), "ip-" + UUID.randomUUID());
        String ma = truyVan.queryForObject(
            "SELECT yeu_cau_id FROM YEU_CAU_KHOI_PHUC WHERE don_hang_id=?",
            String.class,
            don.maSo()
        );
        String token = com.cinesnack.account.service.DichVuKhoiPhuc.taoToken();
        khoKhoiPhuc.nhanQuyenGui(
            ma,
            com.cinesnack.account.service.DichVuKhoiPhuc.bam(token),
            LocalDateTime.now(dongHo).withNano(0)
        );
        var phucHoi = khoiPhuc.khoiPhucDon(token);
        assertEquals(don.maSo(), phucHoi.maSo());
        assertEquals(don.hetHanLuc(), phucHoi.hetHanLuc());
        assertThrows(org.springframework.web.server.ResponseStatusException.class, () ->
            khoiPhuc.khoiPhucDon(token)
        );
    }

    @Test
    void comboDaMuaGiuSnapshotKeCaKhiDoiTenSanPham() {
        var bap = danhMucBap.taoMatHang(
            true,
            "Tên bắp lúc mua",
            "BAP",
            new BigDecimal("10000"),
            "HOAT_DONG"
        );
        var combo = danhMucBap.taoMatHang(
            false,
            "Combo snapshot",
            null,
            new BigDecimal("18000"),
            "NGUNG_HOAT_DONG"
        );
        var phan = new com.cinesnack.catalog.repository.KhoThanhPhanCombo.ThanhPhan(
            bap.maSo(),
            null,
            2,
            null
        );
        danhMucBap.luuThanhPhan(combo.maSo(), List.of(phan));
        danhMucBap.capNhatMatHang(false, combo.maSo(), null, null, combo.gia(), "HOAT_DONG");
        var don = dichVuDonHang.taoDonKhach(
            new YeuCauTaoDon(
                "snapshot@example.test",
                null,
                List.of(),
                List.of(),
                List.of(new YeuCauTaoDon.LuaChonCombo(combo.maSo(), 1))
            , null, java.util.UUID.randomUUID().toString())
        , "phien-kiem-thu-" + java.util.UUID.randomUUID());
        danhMucBap.capNhatMatHang(
            true,
            bap.maSo(),
            "Tên mới sau mua",
            null,
            bap.gia(),
            "HOAT_DONG"
        );
        String snapshot = truyVan.queryForObject(
            "SELECT thanh_phan_luc_mua FROM CHI_TIET_HOA_DON_BONG_NUOC WHERE don_hang_id=?",
            String.class,
            don.maSo()
        );
        assertTrue(snapshot.contains("Tên bắp lúc mua"));
        assertFalse(snapshot.contains("Tên mới sau mua"));
        assertTrue(
            dichVuDonHang
                .layChiTietKhach(don.ma(), Set.of(don.ma()))
                .dsBapNuoc()
                .get(0)
                .thanhPhanLucMua()
                .contains("Tên bắp lúc mua")
        );
        assertThrows(org.springframework.web.server.ResponseStatusException.class, () ->
            danhMucBap.luuThanhPhan(combo.maSo(), List.of(phan))
        );
    }

    @Test
    void gioiHanTheoEmailVaKhongGanTaiKhoanKhongTonTai() {
        String thuDienTu = "missing-" + UUID.randomUUID() + "@example.test",
            ip = "ip-" + UUID.randomUUID();
        for (int i = 0; i < 5; i++) khoiPhuc.yeuCau("MAT_KHAU", thuDienTu, null, ip);
        assertEquals(
            3,
            truyVan.queryForObject(
                "SELECT COUNT(*) FROM YEU_CAU_KHOI_PHUC WHERE email=?",
                Integer.class,
                thuDienTu
            )
        );
        assertEquals(
            0,
            truyVan.queryForObject(
                "SELECT COUNT(*) FROM YEU_CAU_KHOI_PHUC WHERE email=? AND nguoi_dung_id IS NOT NULL",
                Integer.class,
                thuDienTu
            )
        );
    }

    @Test
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    void haiSessionDungCungTokenKhachChiMotLanDuocCapQuyen() throws Exception {
        var don = dichVuDonHang.taoDonKhach(taoGioGheKiemThu(), "phien-kiem-thu-" + java.util.UUID.randomUUID());
        khoiPhuc.yeuCau("DON_KHACH", don.thuDienTu(), don.ma(), "ip-" + UUID.randomUUID());
        String ma = truyVan.queryForObject(
            "SELECT yeu_cau_id FROM YEU_CAU_KHOI_PHUC WHERE don_hang_id=?",
            String.class,
            don.maSo()
        );
        String token = com.cinesnack.account.service.DichVuKhoiPhuc.taoToken();
        khoKhoiPhuc.nhanQuyenGui(
            ma,
            com.cinesnack.account.service.DichVuKhoiPhuc.bam(token),
            LocalDateTime.now(dongHo).withNano(0)
        );
        var ketQua = chayDongThoi(() -> {
            try {
                khoiPhuc.khoiPhucDon(token);
                return true;
            } catch (org.springframework.web.server.ResponseStatusException loi) {
                assertEquals(400, loi.getStatusCode().value());
                return false;
            }
        });
        assertNotEquals(ketQua.get(0), ketQua.get(1));
        assertEquals(
            don.hetHanLuc(),
            truyVan
                .queryForObject(
                    "SELECT het_han_luc FROM DON_HANG WHERE don_hang_id=?",
                    java.sql.Timestamp.class,
                    don.maSo()
                )
                .toLocalDateTime()
        );
    }

    @Test
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    void adminXacMinhChungTuVaWebhookDenSauChiLienKetMotThanhToan() {
        String thuDienTu = "manual-" + UUID.randomUUID() + "@example.test";
        taoNguoiDung(thuDienTu, "QUAN_TRI");
        long quanTri = truyVan.queryForObject(
            "SELECT nguoi_dung_id FROM NGUOI_DUNG WHERE email=?",
            Long.class,
            thuDienTu
        );
        var don = dichVuDonHang.taoDonKhach(taoGioGheKiemThu(), "phien-kiem-thu-" + java.util.UUID.randomUUID());
        var gio = don.taoLuc();
        String maChungTu = UUID.randomUUID().toString();
        new com.cinesnack.payment.repository.KhoChungTuGiaoDich(truyVan).luu(
            new com.cinesnack.payment.repository.KhoChungTuGiaoDich.ChungTu(
                maChungTu,
                "chung-tu.pdf",
                "application/pdf",
                "%PDF-1.4\nKiem thu chung tu".getBytes(java.nio.charset.StandardCharsets.UTF_8),
                "a".repeat(64),
                quanTri
            ),
            gio
        );
        String thamChieu = "BANK-" + UUID.randomUUID();
        var yeuCau = new com.cinesnack.payment.dto.YeuCauXacMinhChuyenKhoan(
            thamChieu,
            don.tongTien(),
            "0000000001",
            gio,
            maChungTu,
            "Đã đối chiếu sao kê và mã đơn thực tế",
            true
        );
        var thanhToan = xacMinhChuyenKhoan.xacNhan(don.ma(), yeuCau, thuDienTu);
        assertEquals(
            thanhToan.maSo(),
            xacMinhChuyenKhoan.xacNhan(don.ma(), yeuCau, thuDienTu).maSo()
        );
        long maSePay = java.util.concurrent.ThreadLocalRandom.current().nextLong(
            1,
            Long.MAX_VALUE - 5
        );
        var bangChung = new com.cinesnack.payment.repository.KhoGiaoDichNganHang.BangChungSePay(
            maSePay,
            don.ma(),
            thamChieu,
            "0000000001",
            don.tongTien(),
            gio,
            "{\"referenceCode\":\"" + thamChieu + "\"}",
            "b".repeat(64),
            null
        );
        assertTrue(tiepNhanSePay.nhan(bangChung, null));
        assertTrue(tiepNhanSePay.nhan(bangChung, null));
        kiemTraChiMotLanPhatHanh(don.maSo());
        assertEquals(
            thanhToan.maSo(),
            truyVan.queryForObject(
                "SELECT thanh_toan_id FROM SEPAY_GIAO_DICH WHERE sepay_id=?",
                Long.class,
                maSePay
            )
        );
        assertEquals(
            0,
            truyVan.queryForObject(
                "SELECT COUNT(*) FROM SEPAY_DOI_SOAT WHERE sepay_id=?",
                Integer.class,
                maSePay
            )
        );
        assertEquals(
            1,
            truyVan.queryForObject(
                "SELECT COUNT(*) FROM NHAT_KY_QUAN_TRI WHERE hanh_dong='XAC_MINH_CHUYEN_KHOAN' AND ma_doi_tuong=?",
                Integer.class,
                don.ma()
            )
        );
        var donKhac = dichVuDonHang.taoDonKhach(taoGioGheKiemThu(), "phien-kiem-thu-" + java.util.UUID.randomUUID());
        var chungTuDaDung = new com.cinesnack.payment.dto.YeuCauXacMinhChuyenKhoan(
            "OTHER-" + UUID.randomUUID(),
            donKhac.tongTien(),
            "0000000001",
            donKhac.taoLuc(),
            maChungTu,
            "Đã xác minh nhưng thử dùng lại chứng từ",
            true
        );
        assertEquals(
            409,
            assertThrows(org.springframework.web.server.ResponseStatusException.class, () ->
                xacMinhChuyenKhoan.xacNhan(donKhac.ma(), chungTuDaDung, thuDienTu)
            )
                .getStatusCode()
                .value()
        );
        assertEquals(
            0,
            truyVan.queryForObject(
                "SELECT COUNT(*) FROM THANH_TOAN WHERE don_hang_id=?",
                Integer.class,
                donKhac.maSo()
            )
        );
        assertEquals(
            "CHO_THANH_TOAN",
            truyVan.queryForObject(
                "SELECT trang_thai FROM DON_HANG WHERE don_hang_id=?",
                String.class,
                donKhac.maSo()
            )
        );
    }

    @Test
    void huySuatGiuHoaDonVaTienThuChiTaoYeuCauHoan() {
        String hauTo = UUID.randomUUID().toString();
        String quanTri = "cancel-admin-" + hauTo + "@example.test";
        String nhanVien = "cancel-staff-" + hauTo + "@example.test";
        taoNguoiDung(quanTri, "QUAN_TRI");
        taoNguoiDung(nhanVien, "NHAN_VIEN");
        long phong = TienIchSql.themVaLayMa(
            truyVan,
            "INSERT INTO PHONG_CHIEU(ten_phong,loai_phong,trang_thai) OUTPUT INSERTED.phong_id VALUES(?,'2D','HOAT_DONG')",
            "Cancel-" + hauTo
        );
        long gheTra = TienIchSql.themVaLayMa(
            truyVan,
            "INSERT INTO GHE(phong_id,ma_ghe,loai_ghe,trang_thai) OUTPUT INSERTED.ghe_id VALUES(?,'A1','THUONG','HOAT_DONG')",
            phong
        );
        long gheGiu = TienIchSql.themVaLayMa(
            truyVan,
            "INSERT INTO GHE(phong_id,ma_ghe,loai_ghe,trang_thai) OUTPUT INSERTED.ghe_id VALUES(?,'A2','THUONG','HOAT_DONG')",
            phong
        );
        var phim = quanLy.luuPhim(
            null,
            new DanhMucQuanTri.YeuCauPhim(
                "Cancel " + hauTo,
                "Hành động",
                "Nội dung",
                "Diễn viên",
                90,
                "T13",
                "",
                "DANG_CHIEU",
                null,
                null,
                "2D"
            ),
            quanTri
        );
        var suat = quanLy.luuSuatChieu(
            null,
            new DanhMucQuanTri.YeuCauSuatChieu(
                phim.maSo(),
                phong,
                OffsetDateTime.now(dongHo).plusHours(3).withNano(0),
                new BigDecimal("80000"),
                "SAP_CHIEU"
            ),
            quanTri
        );
        var tra = dichVuDonHang.taoDonTaiQuay(
            new YeuCauTaoDon(
                "cancel-paid@example.test",
                suat.maSo(),
                List.of(gheTra),
                List.of(),
                List.of()
            , null, java.util.UUID.randomUUID().toString()),
            nhanVien
        );
        var giu = dichVuDonHang.taoDonKhach(
            new YeuCauTaoDon(
                "cancel-held@example.test",
                suat.maSo(),
                List.of(gheGiu),
                List.of(),
                List.of()
            , null, java.util.UUID.randomUUID().toString())
        , "phien-kiem-thu-" + java.util.UUID.randomUUID());
        var bienLai = dichVuThanhToan.thanhToanTaiQuay(
            tra.ma(),
            new BigDecimal("100000"),
            nhanVien
        );
        assertNotNull(bienLai.giaoDich().nhanVienThanhToanId());
        assertEquals(0, bienLai.giaoDich().tienThua().compareTo(new BigDecimal("20000")));
        var xem = huySuat.xemTruoc(suat.maSo(), quanTri);
        assertEquals(1, xem.donDaTra());
        assertEquals(1, xem.veDangGiu());
        var ketQua = huySuat.huy(suat.maSo(), "Mất điện", true, quanTri);
        assertTrue(ketQua.daGhiNhanHuy());
        assertEquals("HUY", ketQua.trangThai());
        assertEquals(1, ketQua.yeuCauHoan().size());
        assertEquals("CHO_XU_LY", ketQua.yeuCauHoan().get(0).trangThai());
        assertEquals(0, ketQua.yeuCauHoan().get(0).mucToiDa().compareTo(tra.tongTien()));
        assertFalse(ketQua.yeuCauHoan().get(0).duyetThuCong());
        huySuat.huy(suat.maSo(), "Gửi lại", true, quanTri);
        assertEquals(
            1,
            truyVan.queryForObject(
                "SELECT COUNT(*) FROM YEU_CAU_HOAN_TIEN WHERE suat_chieu_id=?",
                Integer.class,
                suat.maSo()
            )
        );
        assertEquals(
            "DA_THANH_TOAN",
            truyVan.queryForObject(
                "SELECT trang_thai FROM DON_HANG WHERE don_hang_id=?",
                String.class,
                tra.maSo()
            )
        );
        assertEquals(
            "HUY",
            truyVan.queryForObject(
                "SELECT trang_thai FROM DON_HANG WHERE don_hang_id=?",
                String.class,
                giu.maSo()
            )
        );
        assertEquals(
            0,
            truyVan.queryForObject(
                "SELECT COUNT(*) FROM VE WHERE suat_chieu_id=? AND trang_thai<>'HUY'",
                Integer.class,
                suat.maSo()
            )
        );
        assertEquals(
            1,
            truyVan.queryForObject(
                "SELECT COUNT(*) FROM HOA_DON_VE WHERE don_hang_id=? AND trang_thai='DA_THANH_TOAN'",
                Integer.class,
                tra.maSo()
            )
        );
        assertFalse(dichVuThanhToan.xacNhanSePay(giu.ma(), 991234567L, new BigDecimal("80000")));
        long maHoan = truyVan.queryForObject(
            "SELECT yeu_cau_id FROM YEU_CAU_HOAN_TIEN WHERE don_hang_id=?",
            Long.class,
            tra.maSo()
        );
        var chuanBi = hoanTien.chuanBi(maHoan, quanTri);
        assertEquals(0, tra.tongTien().compareTo(chuanBi.yeuCau().canHoan()));
        var chungTu = taiChungTuKiemThu(quanTri);
        var xacNhan = new com.cinesnack.payment.service.DichVuHoanTien.XacNhan(
            chungTu,
            "REF-" + UUID.randomUUID(),
            tra.tongTien(),
            "Đã đối chiếu hoàn đủ tiền do hủy suất",
            true,
            true
        );
        assertEquals(
            "DA_HOAN_TIEN",
            hoanTien.xacNhan(maHoan, xacNhan, quanTri).yeuCau().trangThai()
        );
        hoanTien.xacNhan(maHoan, xacNhan, quanTri);
        assertEquals(
            1,
            truyVan.queryForObject(
                "SELECT COUNT(*) FROM NHAT_KY_QUAN_TRI WHERE hanh_dong='XAC_NHAN_HOAN_TIEN' AND ma_doi_tuong=?",
                Integer.class,
                Long.toString(maHoan)
            )
        );
        assertEquals(
            1,
            truyVan.queryForObject(
                "SELECT COUNT(*) FROM THANH_TOAN WHERE don_hang_id=?",
                Integer.class,
                tra.maSo()
            )
        );
        assertEquals(
            1,
            truyVan.queryForObject(
                "SELECT COUNT(*) FROM THONG_BAO_DON_HANG WHERE don_hang_id=? AND loai='HOAN_TIEN'",
                Integer.class,
                tra.maSo()
            )
        );
    }

    private String taiChungTuKiemThu(String thuDienTu) {
        long quanTri = truyVan.queryForObject(
            "SELECT nguoi_dung_id FROM NGUOI_DUNG WHERE email=?",
            Long.class,
            thuDienTu
        );
        String ma = UUID.randomUUID().toString();
        new com.cinesnack.payment.repository.KhoChungTuGiaoDich(truyVan).luu(
            new com.cinesnack.payment.repository.KhoChungTuGiaoDich.ChungTu(
                ma,
                "hoan.pdf",
                "application/pdf",
                "%PDF-1.4\nChung tu kiem thu".getBytes(java.nio.charset.StandardCharsets.UTF_8),
                "c".repeat(64),
                quanTri
            ),
            LocalDateTime.now(dongHo).withNano(0)
        );
        return ma;
    }

    @org.junit.jupiter.params.ParameterizedTest
    @org.junit.jupiter.params.provider.CsvSource({"false,false", "true,false", "true,true"})
    void hoanTheoSnapshotVaDieuChinhChiTieuDoanhThuNhungGiuVoucher(boolean daNhanBap, boolean khanCap) {
        String hauTo = UUID.randomUUID().toString(),
            thuDienTu = "refund-customer-" + hauTo + "@example.test";
        String quanTri = "refund-admin-" + hauTo + "@example.test",
            nhanVien = "refund-staff-" + hauTo + "@example.test";
        taoNguoiDung(thuDienTu, "KHACH_HANG");
        taoNguoiDung(quanTri, "QUAN_TRI");
        taoNguoiDung(nhanVien, "NHAN_VIEN");
        var gio = taoGioGheKiemThu();
        long sanPham = TienIchSql.themVaLayMa(
            truyVan,
            "INSERT INTO SAN_PHAM(ten_san_pham,loai_san_pham,gia_ban,trang_thai) OUTPUT INSERTED.san_pham_id VALUES(?,'BAP',20000,'HOAT_DONG')",
            "Refund " + hauTo
        );
        String voucher = hauTo.replace("-", "");
        var hienTai = LocalDateTime.now(dongHo);
        new com.cinesnack.discount.KhoUuDai(truyVan).taoMaGiamGia(
            new com.cinesnack.discount.KhoUuDai.CauHinh(
                voucher,
                "SO_TIEN",
                new BigDecimal("10000"),
                BigDecimal.ZERO,
                null,
                hienTai.minusHours(1),
                hienTai.plusHours(1),
                1
            )
        );
        var don = dichVuDonHang.taoDonHang(
            new YeuCauTaoDon(
                thuDienTu,
                gio.maSuatChieu(),
                gio.dsMaGhe(),
                List.of(new YeuCauTaoDon.LuaChonSanPham(sanPham, 1)),
                List.of(),
                voucher,
                UUID.randomUUID().toString()
            ),
            thuDienTu
        );
        assertEquals(0, new BigDecimal("90000").compareTo(don.tongTien()));
        assertTrue(
            dichVuThanhToan.xacNhanSePay(
                don.ma(),
                java.util.concurrent.ThreadLocalRandom.current().nextLong(1, Long.MAX_VALUE),
                don.tongTien()
            )
        );
        var ngayChieu = truyVan
            .queryForObject(
                "SELECT CAST(bat_dau AS date) FROM SUAT_CHIEU WHERE suat_chieu_id=?",
                java.sql.Date.class,
                gio.maSuatChieu()
            )
            .toLocalDate();
        long maPhim = truyVan.queryForObject(
            "SELECT phim_id FROM SUAT_CHIEU WHERE suat_chieu_id=?",
            Long.class,
            gio.maSuatChieu()
        );
        var baoCao = baoCaoVanHanh.xem(ngayChieu, ngayChieu, quanTri);
        var phimBaoCao = baoCao
            .phimBanChay()
            .stream()
            .filter(p -> p.ma() == maPhim)
            .findFirst()
            .orElseThrow();
        assertEquals(1, phimBaoCao.soVe());
        assertEquals(0, new BigDecimal("72000").compareTo(phimBaoCao.tienVeSauGiam()));
        var lapDay = baoCao
            .lapDay()
            .stream()
            .filter(p -> p.loai().equals("SUAT") && p.ma() == gio.maSuatChieu())
            .findFirst()
            .orElseThrow();
        assertEquals(1L, lapDay.sucChua());
        assertEquals(0, new BigDecimal("100").compareTo(lapDay.tyLe()));
        long bap = truyVan.queryForObject(
            "SELECT chi_tiet_id FROM CHI_TIET_HOA_DON_BONG_NUOC WHERE don_hang_id=?",
            Long.class,
            don.maSo()
        );
        if (daNhanBap) {
            dichVuDonHang.giaoBapNuoc(don.ma(), bap, nhanVien);
            if (!khanCap) {
                assertEquals(409, assertThrows(org.springframework.web.server.ResponseStatusException.class,
                    () -> huySuat.huy(gio.maSuatChieu(), "Sự cố thiết bị chiếu", true, quanTri)).getStatusCode().value());
                assertEquals(0, truyVan.queryForObject("SELECT COUNT(*) FROM YEU_CAU_HOAN_TIEN WHERE don_hang_id=?", Integer.class, don.maSo()));
                return;
            }
            truyVan.update("""
                UPDATE VE SET trang_thai='DA_SOAT',soat_ve_luc=?,nhan_vien_soat_id=
                (SELECT nguoi_dung_id FROM NGUOI_DUNG WHERE email=?) WHERE don_hang_id=?
                """, hienTai, nhanVien, don.maSo());
            huySuat.dungKhanCap(gio.maSuatChieu(), "Sự cố thiết bị chiếu", true, quanTri);
            huySuat.dungKhanCap(gio.maSuatChieu(), "Sự cố thiết bị chiếu", true, quanTri);
            assertEquals(1, truyVan.queryForObject("""
                SELECT COUNT(*) FROM VE WHERE don_hang_id=? AND trang_thai='DA_SOAT'
                AND soat_ve_luc IS NOT NULL AND nhan_vien_soat_id IS NOT NULL
                """, Integer.class, don.maSo()));
        } else huySuat.huy(gio.maSuatChieu(), "Sự cố thiết bị chiếu", true, quanTri);
        long maHoan = truyVan.queryForObject(
            "SELECT yeu_cau_id FROM YEU_CAU_HOAN_TIEN WHERE don_hang_id=?",
            Long.class,
            don.maSo()
        );
        var chiTiet = hoanTien.chuanBi(maHoan, quanTri);
        var soTien = new BigDecimal(daNhanBap ? "72000" : "90000");
        assertEquals(daNhanBap, chiTiet.yeuCau().doiSoatRieng());
        assertEquals(0, soTien.compareTo(chiTiet.yeuCau().canHoan()));
        assertEquals(daNhanBap ? 1 : 2, chiTiet.dichVu().size());
        var khoBaoCao = new com.cinesnack.catalog.repository.KhoBaoCao(truyVan);
        var ngay = LocalDate.now(dongHo);
        var truoc = khoBaoCao.baoCaoNgay(ngay);
        var ketQua = hoanTien.xacNhan(
            maHoan,
            new com.cinesnack.payment.service.DichVuHoanTien.XacNhan(
                taiChungTuKiemThu(quanTri),
                "REF-" + UUID.randomUUID(),
                soTien,
                "Đã xác minh tiền hoàn đúng phần dịch vụ bị hủy",
                true,
                true
            ),
            quanTri
        );
        assertEquals("DA_HOAN_TIEN", ketQua.yeuCau().trangThai());
        var sau = khoBaoCao.baoCaoNgay(ngay);
        assertEquals(0, truoc.tongTienDaThu().compareTo(sau.tongTienDaThu()));
        assertEquals(0, soTien.compareTo(sau.tongTienDaHoan().subtract(truoc.tongTienDaHoan())));
        assertEquals(0, soTien.compareTo(truoc.doanhThuThuan().subtract(sau.doanhThuThuan())));
        long khach = truyVan.queryForObject(
            "SELECT nguoi_dung_id FROM NGUOI_DUNG WHERE email=?",
            Long.class,
            thuDienTu
        );
        var hang = new KhoDonHang(truyVan).layHangThanhVien(khach);
        assertEquals(0, new BigDecimal(daNhanBap ? "18000" : "0").compareTo(hang.tongChiTieu()));
        assertEquals(
            1,
            truyVan.queryForObject(
                "SELECT COUNT(*) FROM DON_HANG WHERE ma_giam_gia=? AND trang_thai='DA_THANH_TOAN'",
                Integer.class,
                voucher
            )
        );
        assertEquals(
            daNhanBap ? "DA_NHAN" : "HUY",
            truyVan.queryForObject(
                "SELECT trang_thai_phuc_vu FROM CHI_TIET_HOA_DON_BONG_NUOC WHERE chi_tiet_id=?",
                String.class,
                bap
            )
        );
    }

    @Test
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    void loiGhiAuditHoanTienRollbackTrangThaiVaThongBao() {
        String quanTri = "refund-rollback-" + UUID.randomUUID() + "@example.test";
        taoNguoiDung(quanTri, "QUAN_TRI");
        var gio = taoGioGheKiemThu();
        var don = dichVuDonHang.taoDonKhach(gio, "phien-kiem-thu-" + java.util.UUID.randomUUID());
        dichVuThanhToan.xacNhanSePay(
            don.ma(),
            java.util.concurrent.ThreadLocalRandom.current().nextLong(1, Long.MAX_VALUE),
            don.tongTien()
        );
        huySuat.huy(gio.maSuatChieu(), "Kiểm thử rollback hoàn", true, quanTri);
        long ma = truyVan.queryForObject(
            "SELECT yeu_cau_id FROM YEU_CAU_HOAN_TIEN WHERE don_hang_id=?",
            Long.class,
            don.maSo()
        );
        hoanTien.chuanBi(ma, quanTri);
        var xacNhan = new com.cinesnack.payment.service.DichVuHoanTien.XacNhan(
            taiChungTuKiemThu(quanTri),
            "REF-" + UUID.randomUUID(),
            don.tongTien(),
            "Đã xác minh giao dịch hoàn tiền kiểm thử",
            true,
            true
        );
        String rangBuoc = "CK_TEST_REFUND_" + UUID.randomUUID().toString().replace("-", "");
        truyVan.execute(
            "ALTER TABLE NHAT_KY_QUAN_TRI ADD CONSTRAINT " +
                rangBuoc +
                " CHECK(NOT(hanh_dong='XAC_NHAN_HOAN_TIEN' AND ma_doi_tuong='" +
                ma +
                "'))"
        );
        try {
            assertThrows(org.springframework.dao.DataIntegrityViolationException.class, () ->
                hoanTien.xacNhan(ma, xacNhan, quanTri)
            );
            assertEquals(
                "CHO_XU_LY",
                truyVan.queryForObject(
                    "SELECT trang_thai FROM YEU_CAU_HOAN_TIEN WHERE yeu_cau_id=?",
                    String.class,
                    ma
                )
            );
            assertNull(
                truyVan.queryForObject(
                    "SELECT so_tien_da_hoan FROM YEU_CAU_HOAN_TIEN WHERE yeu_cau_id=?",
                    BigDecimal.class,
                    ma
                )
            );
            assertEquals(
                0,
                truyVan.queryForObject(
                    "SELECT COUNT(*) FROM THONG_BAO_DON_HANG WHERE don_hang_id=? AND loai='HOAN_TIEN'",
                    Integer.class,
                    don.maSo()
                )
            );
        } finally {
            truyVan.execute("ALTER TABLE NHAT_KY_QUAN_TRI DROP CONSTRAINT " + rangBuoc);
        }
    }

    @BeforeEach
    void dungDatabaseVaTuyChonSqlServer() {
        String coSoDuLieu = truyVan.queryForObject("SELECT DB_NAME()", String.class);
        assertTrue(
            coSoDuLieu != null && coSoDuLieu.matches("(?i)CineSnack_Test_[a-z0-9_]+"),
            "Chỉ chạy kiểm thử trên database có tiền tố CineSnack_Test_"
        );
        truyVan.execute(
            "SET ANSI_NULLS ON; SET ANSI_PADDING ON; SET ANSI_WARNINGS ON; SET ARITHABORT ON; SET CONCAT_NULL_YIELDS_NULL ON; SET QUOTED_IDENTIFIER ON; SET NUMERIC_ROUNDABORT OFF;"
        );
    }

    @Test
    void chuTrinhQuanTriKhachNhanVienGiuHoaDonVaLichSu() {
        String suffix = UUID.randomUUID().toString();
        String quanTri = "admin-" + suffix + "@example.com",
            nhanVien = "staff-" + suffix + "@example.com";
        String guestEmail = "guest-" + suffix + "@example.com";
        taoNguoiDung(quanTri, "QUAN_TRI");
        taoNguoiDung(nhanVien, "NHAN_VIEN");
        taoNguoiDung(guestEmail, "KHACH_HANG");
        long phong = TienIchSql.themVaLayMa(
            truyVan,
            "INSERT INTO PHONG_CHIEU(ten_phong,loai_phong,trang_thai) OUTPUT INSERTED.phong_id VALUES(?,'2D','HOAT_DONG')",
            "IT-" + suffix
        );
        long ghe = TienIchSql.themVaLayMa(
            truyVan,
            "INSERT INTO GHE(phong_id,ma_ghe,loai_ghe,trang_thai) OUTPUT INSERTED.ghe_id VALUES(?,'A1','THUONG','HOAT_DONG')",
            phong
        );
        long sanPham = TienIchSql.themVaLayMa(
            truyVan,
            "INSERT INTO SAN_PHAM(ten_san_pham,loai_san_pham,gia_ban,trang_thai) OUTPUT INSERTED.san_pham_id VALUES(N'Bắp IT','BONG',59000,'HOAT_DONG')"
        );
        var movieRequest = new DanhMucQuanTri.YeuCauPhim(
            "Phim IT " + suffix,
            "Hành động",
            "Nội dung",
            "Diễn viên",
            90,
            "T13",
            "",
            "DANG_CHIEU",
            null,
            null,
            "2D"
        );
        var phim = quanLy.luuPhim(null, movieRequest, quanTri);
        var batDau = OffsetDateTime.now(dongHo).plusHours(3).withNano(0);
        var showRequest = new DanhMucQuanTri.YeuCauSuatChieu(
            phim.maSo(),
            phong,
            batDau,
            new BigDecimal("80000"),
            "SAP_CHIEU"
        );
        var suatChieu = quanLy.luuSuatChieu(null, showRequest, quanTri);
        assertEquals(batDau.plusMinutes(90), suatChieu.ketThuc());
        suatChieu = quanLy.luuSuatChieu(
            suatChieu.maSo(),
            new DanhMucQuanTri.YeuCauSuatChieu(
                phim.maSo(),
                phong,
                batDau,
                new BigDecimal("90000"),
                "SAP_CHIEU"
            ),
            quanTri
        );
        assertEquals(0, suatChieu.gia().compareTo(new BigDecimal("90000")));
        var discountCode = UUID.randomUUID().toString().replace("-", "");
        var hienTai = LocalDateTime.now(dongHo);
        new com.cinesnack.discount.KhoUuDai(truyVan).taoMaGiamGia(
            new com.cinesnack.discount.KhoUuDai.CauHinh(
                discountCode,
                "PHAN_TRAM",
                BigDecimal.TEN,
                BigDecimal.ZERO,
                null,
                hienTai.minusHours(1),
                hienTai.plusHours(1),
                2
            )
        );
        var donHang = dichVuDonHang.taoDonKhach(
            new YeuCauTaoDon(
                guestEmail,
                suatChieu.maSo(),
                List.of(ghe),
                List.of(new YeuCauTaoDon.LuaChonSanPham(sanPham, 1)),
                List.of(),
                discountCode
            , java.util.UUID.randomUUID().toString())
        , "phien-kiem-thu-" + java.util.UUID.randomUUID());
        assertNull(donHang.maNguoiDung());
        assertEquals(0, donHang.tongTien().compareTo(new BigDecimal("134100")));
        var ownedCodes = Set.of(donHang.ma());
        var chiTiet = dichVuDonHang.layChiTietKhach(donHang.ma(), ownedCodes);
        assertEquals(phim.ten(), chiTiet.dsVe().get(0).tenPhim());
        assertEquals(
            0,
            truyVan.queryForObject(
                "SELECT (SELECT COUNT(*) FROM HOA_DON_VE WHERE don_hang_id=?) + (SELECT COUNT(*) FROM HOA_DON_BONG_NUOC WHERE don_hang_id=?)",
                Integer.class,
                donHang.maSo(),
                donHang.maSo()
            )
        );
        assertTrue(
            dichVuDonHang
                .layDanhSachQuanTri(nhanVien, guestEmail, "", 0, 20)
                .stream()
                .anyMatch(o -> o.ma().equals(donHang.ma()))
        );
        assertEquals(
            403,
            assertThrows(org.springframework.web.server.ResponseStatusException.class, () ->
                dichVuDonHang.layChiTiet(donHang.ma(), guestEmail)
            )
                .getStatusCode()
                .value()
        );
        assertEquals(
            403,
            assertThrows(org.springframework.web.server.ResponseStatusException.class, () ->
                dichVuDonHang.layChiTietKhach(donHang.ma(), Set.of())
            )
                .getStatusCode()
                .value()
        );
        long maSuat = suatChieu.maSo();
        assertEquals(
            409,
            assertThrows(org.springframework.web.server.ResponseStatusException.class, () ->
                quanLy.xoaSuatChieu(maSuat, quanTri)
            )
                .getStatusCode()
                .value()
        );
        assertEquals(
            409,
            assertThrows(org.springframework.web.server.ResponseStatusException.class, () ->
                dichVuThanhToan.thanhToanTaiQuay(donHang.ma(), new BigDecimal("150000"), nhanVien)
            )
                .getStatusCode()
                .value()
        );
        long maSePay = java.util.concurrent.ThreadLocalRandom.current().nextLong(1, Long.MAX_VALUE);
        assertTrue(dichVuThanhToan.xacNhanSePay(donHang.ma(), maSePay, donHang.tongTien()));
        assertTrue(dichVuThanhToan.xacNhanSePay(donHang.ma(), maSePay, donHang.tongTien()));
        assertEquals(
            1,
            truyVan.queryForObject(
                "SELECT COUNT(*) FROM THANH_TOAN WHERE don_hang_id=?",
                Integer.class,
                donHang.maSo()
            )
        );
        String maVe = dichVuDonHang.layChiTietKhach(donHang.ma(), ownedCodes).dsVe().get(0).ma();
        String maIn = UUID.randomUUID().toString();
        inVe.phatHanhVe(maVe, nhanVien, null, maIn);
        inVe.phatHanhVe(maVe, nhanVien, null, maIn);
        var lucInDau = truyVan.queryForObject(
            "SELECT in_ve_luc FROM VE WHERE ma_ve=?",
            java.sql.Timestamp.class,
            maVe
        );
        assertThrows(org.springframework.web.server.ResponseStatusException.class,
            () -> inVe.phatHanhVe(maVe, nhanVien, "Het giay", UUID.randomUUID().toString()));
        var yeuCauInLai = inVe.yeuCauInLai(maVe, "Het giay", nhanVien);
        inVe.quyetDinhInLai(yeuCauInLai.id(), true, "Da kiem tra may in", quanTri);
        inVe.phatHanhVe(maVe, nhanVien, "Het giay", UUID.randomUUID().toString());
        assertEquals(
            2,
            truyVan.queryForObject(
                "SELECT COUNT(*) FROM LICH_SU_IN_VE h JOIN VE v ON v.ve_id=h.ve_id WHERE v.ma_ve=?",
                Integer.class,
                maVe
            )
        );
        assertEquals(
            lucInDau,
            truyVan.queryForObject(
                "SELECT in_ve_luc FROM VE WHERE ma_ve=?",
                java.sql.Timestamp.class,
                maVe
            )
        );
        var cacHoaDon = dichVuHoaDon.layHoaDonKhach(donHang.ma(), ownedCodes);
        assertEquals(2, cacHoaDon.size());
        assertEquals(
            0,
            cacHoaDon
                .stream()
                .map(com.cinesnack.invoice.entity.HoaDon::tongTien)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .compareTo(donHang.tongTien())
        );
        for (var invoice : cacHoaDon) {
            var lineTotal = invoice
                .dsDong()
                .stream()
                .map(dongChiTiet ->
                    dongChiTiet.donGia().multiply(BigDecimal.valueOf(dongChiTiet.soLuong()))
                )
                .reduce(BigDecimal.ZERO, BigDecimal::add);
            assertEquals(0, invoice.tongTien().compareTo(lineTotal));
        }
        assertEquals(
            409,
            assertThrows(org.springframework.web.server.ResponseStatusException.class, () ->
                quanLy.xoaPhim(phim.maSo(), quanTri)
            )
                .getStatusCode()
                .value()
        );
        assertEquals(
            "DANG_CHIEU",
            quanLy
                .dsPhim(quanTri, 0, 100)
                .stream()
                .filter(m -> m.maSo() == phim.maSo())
                .findFirst()
                .orElseThrow()
                .trangThai()
        );
        // Only archive after service obligations have ended; retain invoices and
        // history.
        truyVan.update(
            "UPDATE SUAT_CHIEU SET bat_dau=DATEADD(DAY,-1,bat_dau),ket_thuc=DATEADD(DAY,-1,ket_thuc) WHERE suat_chieu_id=?",
            maSuat
        );
        quanLy.xoaPhim(phim.maSo(), quanTri);
        assertEquals(
            "NGUNG_CHIEU",
            quanLy
                .dsPhim(quanTri, 0, 100)
                .stream()
                .filter(m -> m.maSo() == phim.maSo())
                .findFirst()
                .orElseThrow()
                .trangThai()
        );
        assertEquals(cacHoaDon, dichVuHoaDon.layHoaDonKhach(donHang.ma(), ownedCodes));
        var unused = quanLy.luuPhim(null, movieRequest, quanTri);
        var unusedShow = quanLy.luuSuatChieu(
            null,
            new DanhMucQuanTri.YeuCauSuatChieu(
                unused.maSo(),
                phong,
                batDau.plusHours(3),
                new BigDecimal("75000"),
                "SAP_CHIEU"
            ),
            quanTri
        );
        quanLy.xoaSuatChieu(unusedShow.maSo(), quanTri);
        quanLy.xoaPhim(unused.maSo(), quanTri);
        assertTrue(
            quanLy
                .dsPhim(quanTri, 0, 100)
                .stream()
                .noneMatch(m -> m.maSo() == unused.maSo())
        );
    }

    @Test
    void thuTienMotLanVaGiuNguyenHoaDon() {
        String hauTo = UUID.randomUUID().toString();
        String khachHang = "customer-" + hauTo + "@example.com";
        String nhanVien = "staff-" + hauTo + "@example.com";
        taoNguoiDung(khachHang, "KHACH_HANG");
        taoNguoiDung(nhanVien, "NHAN_VIEN");
        long phong = TienIchSql.themVaLayMa(
            truyVan,
            """
            INSERT INTO PHONG_CHIEU(ten_phong, loai_phong, trang_thai)
            OUTPUT INSERTED.phong_id VALUES (?, '2D', 'HOAT_DONG')
            """,
            "IT-" + hauTo
        );
        long phim = TienIchSql.themVaLayMa(
            truyVan,
            """
            INSERT INTO PHIM(ten_phim, the_loai, thoi_luong_phut, phan_loai_do_tuoi, trang_thai)
            OUTPUT INSERTED.phim_id VALUES (N'Phim kiểm thử', N'Hành động', 90, 'T13', 'DANG_CHIEU')
            """
        );
        LocalDateTime batDau = LocalDateTime.now(dongHo).plusHours(1).withNano(0);
        long suatChieu = TienIchSql.themVaLayMa(
            truyVan,
            """
            DECLARE @ids TABLE(id BIGINT);
            INSERT INTO SUAT_CHIEU(phim_id, phong_id, bat_dau, ket_thuc, gia_co_ban, trang_thai)
            OUTPUT INSERTED.suat_chieu_id INTO @ids VALUES (?, ?, ?, ?, 80000, 'SAP_CHIEU'); SELECT id FROM @ids
            """,
            phim,
            phong,
            batDau,
            batDau.plusMinutes(90)
        );
        long ghe = TienIchSql.themVaLayMa(
            truyVan,
            """
            INSERT INTO GHE(phong_id, ma_ghe, loai_ghe, trang_thai)
            OUTPUT INSERTED.ghe_id VALUES (?, 'A1', 'THUONG', 'HOAT_DONG')
            """,
            phong
        );
        long sanPham = TienIchSql.themVaLayMa(
            truyVan,
            """
            INSERT INTO SAN_PHAM(ten_san_pham, loai_san_pham, gia_ban, trang_thai)
            OUTPUT INSERTED.san_pham_id VALUES (N'Bắp kiểm thử', 'BONG', 59000, 'HOAT_DONG')
            """
        );
        var donHang = dichVuDonHang.taoDonTaiQuay(
            new YeuCauTaoDon(
                khachHang,
                suatChieu,
                List.of(ghe),
                List.of(new YeuCauTaoDon.LuaChonSanPham(sanPham, 1)),
                List.of()
            , null, java.util.UUID.randomUUID().toString()),
            nhanVien
        );
        var lanDau = dichVuThanhToan.thanhToanTaiQuay(
            donHang.ma(),
            new BigDecimal("150000"),
            nhanVien
        );
        var lapLai = dichVuThanhToan.thanhToanTaiQuay(
            donHang.ma(),
            new BigDecimal("900000"),
            nhanVien
        );
        assertEquals(lanDau.giaoDich().maSo(), lapLai.giaoDich().maSo());
        assertEquals(0, lanDau.tienThua().compareTo(lapLai.tienThua()));
        assertEquals(0, lanDau.giaoDich().tienKhachDua().compareTo(new BigDecimal("150000")));
        assertEquals(0, lanDau.tienThua().compareTo(new BigDecimal("11000")));
        var hoaDon = dichVuHoaDon.layHoaDon(donHang.ma(), nhanVien);
        assertEquals(2, hoaDon.size());
        truyVan.update(
            "UPDATE SAN_PHAM SET gia_ban = 99999, ten_san_pham = N'Đổi tên' WHERE san_pham_id = ?",
            sanPham
        );
        truyVan.update("UPDATE PHIM SET ten_phim = N'Đổi tên phim' WHERE phim_id = ?", phim);
        assertEquals(hoaDon, dichVuHoaDon.layHoaDon(donHang.ma(), nhanVien));
        assertEquals(
            1,
            truyVan.queryForObject(
                "SELECT COUNT(*) FROM THANH_TOAN WHERE don_hang_id = ?",
                Integer.class,
                donHang.maSo()
            )
        );
        assertEquals(
            "CHO_NHAN",
            truyVan.queryForObject(
                "SELECT c.trang_thai_phuc_vu FROM CHI_TIET_HOA_DON_BONG_NUOC c JOIN HOA_DON_BONG_NUOC h ON h.hoa_don_bong_nuoc_id=c.hoa_don_bong_nuoc_id WHERE h.don_hang_id = ?",
                String.class,
                donHang.maSo()
            )
        );
        String quanTri = "cancel-" + hauTo + "@example.test";
        taoNguoiDung(quanTri, "QUAN_TRI");
        assertEquals(1, huySuat.xemTruoc(suatChieu, quanTri).donDaTra());
        var ketQuaHuy = huySuat.huy(suatChieu, "Su co ky thuat", true, quanTri);
        assertEquals("HUY", ketQuaHuy.trangThai());
        assertEquals(1, ketQuaHuy.yeuCauHoan().size());
        assertEquals("CHO_XU_LY", ketQuaHuy.yeuCauHoan().get(0).trangThai());
        assertEquals(0, ketQuaHuy.yeuCauHoan().get(0).mucToiDa().compareTo(donHang.tongTien()));
        assertEquals(1, huySuat.huy(suatChieu, "Su co ky thuat", true, quanTri).yeuCauHoan().size());
        assertEquals(
            List.of("HUY"),
            truyVan.queryForList(
                "SELECT trang_thai FROM VE WHERE don_hang_id=?",
                String.class,
                donHang.maSo()
            )
        );
        assertEquals(hoaDon, dichVuHoaDon.layHoaDon(donHang.ma(), nhanVien));
        String maVeHuy = truyVan.queryForObject(
            "SELECT ma_ve FROM VE WHERE don_hang_id=?",
            String.class,
            donHang.maSo()
        );
        assertEquals(
            409,
            assertThrows(org.springframework.web.server.ResponseStatusException.class, () ->
                inVe.phatHanhVe(maVeHuy, nhanVien, "In ve huy", UUID.randomUUID().toString())
            )
                .getStatusCode()
                .value()
        );
    }

    @org.junit.jupiter.params.ParameterizedTest
    @org.junit.jupiter.params.provider.CsvSource({ "SO_TIEN,12000,12000", "PHAN_TRAM,25,13000" })
    void giamGiaTuXemTruocDenThanhToan(String loai, String giaTri, String expected) {
        var khoGiamGia = new com.cinesnack.discount.KhoUuDai(truyVan);
        String ma = UUID.randomUUID().toString().replace("-", "");
        var hienTai = LocalDateTime.now(dongHo);
        String nhanVien = ma + "@example.test";
        taoNguoiDung(nhanVien, "NHAN_VIEN");
        long sanPham = TienIchSql.themVaLayMa(
            truyVan,
            """
            INSERT INTO SAN_PHAM(ten_san_pham,loai_san_pham,gia_ban,trang_thai)
            OUTPUT INSERTED.san_pham_id VALUES(N'Bắp IT','BONG',59000,'HOAT_DONG')
            """
        );
        khoGiamGia.taoMaGiamGia(
            new com.cinesnack.discount.KhoUuDai.CauHinh(
                ma,
                loai,
                new BigDecimal(giaTri),
                BigDecimal.ONE,
                loai.equals("PHAN_TRAM") ? new BigDecimal("13000") : null,
                hienTai.minusMinutes(1),
                hienTai.plusHours(1),
                1
            )
        );
        var gioHang = new YeuCauTaoDon(
            "guest@example.test",
            null,
            List.of(),
            List.of(new YeuCauTaoDon.LuaChonSanPham(sanPham, 1)),
            List.of(),
            ma
        , java.util.UUID.randomUUID().toString());
        var xemTruoc = dichVuDonHang.xemTruoc(gioHang);
        assertEquals(0, xemTruoc.tienGiam().compareTo(new BigDecimal(expected)));
        var donHang = dichVuDonHang.taoDonKhach(gioHang, "phien-kiem-thu-" + java.util.UUID.randomUUID());
        assertEquals(0, donHang.tongTien().compareTo(xemTruoc.tongTien()));
        long maSePay = java.util.concurrent.ThreadLocalRandom.current().nextLong(1, Long.MAX_VALUE);
        assertTrue(dichVuThanhToan.xacNhanSePay(donHang.ma(), maSePay, donHang.tongTien()));
        var cacHoaDon = dichVuHoaDon.layHoaDonKhach(donHang.ma(), Set.of(donHang.ma()));
        assertEquals(0, cacHoaDon.get(0).tongTien().compareTo(xemTruoc.tongTien()));
        var stored = dichVuDonHang.layChiTietKhach(donHang.ma(), Set.of(donHang.ma())).donHang();
        assertEquals(ma.toUpperCase(Locale.ROOT), stored.maGiamGia());
        assertThrows(org.springframework.web.server.ResponseStatusException.class, () ->
            dichVuDonHang.taoDonKhach(gioHang, "phien-kiem-thu-" + java.util.UUID.randomUUID())
        );
    }

    @Test
    void sePayGhiMotGiaoDichVaPhatHanhHoaDon() {
        long sanPham = TienIchSql.themVaLayMa(
            truyVan,
            """
            INSERT INTO SAN_PHAM(ten_san_pham,loai_san_pham,gia_ban,trang_thai)
            OUTPUT INSERTED.san_pham_id VALUES(N'Bắp IT SePay','BONG',59000,'HOAT_DONG')
            """
        );
        var don = dichVuDonHang.taoDonKhach(
            new YeuCauTaoDon(
                "sepay@example.test",
                null,
                List.of(),
                List.of(new YeuCauTaoDon.LuaChonSanPham(sanPham, 1)),
                List.of(),
                null
            , java.util.UUID.randomUUID().toString())
        , "phien-kiem-thu-" + java.util.UUID.randomUUID());
        long idSePay = java.util.concurrent.ThreadLocalRandom.current().nextLong(1, Long.MAX_VALUE);
        assertFalse(dichVuThanhToan.xacNhanSePay(don.ma(), idSePay, BigDecimal.ONE));
        assertFalse(dichVuThanhToan.xacNhanSePay(don.ma(), idSePay, BigDecimal.ONE));
        assertEquals(
            List.of("SAI_SO_TIEN"),
            truyVan.queryForList(
                "SELECT ly_do FROM SEPAY_DOI_SOAT WHERE sepay_id=?",
                String.class,
                idSePay
            )
        );
        assertFalse(dichVuThanhToan.xacNhanSePay(don.ma(), idSePay, don.tongTien()));
        assertEquals(
            1,
            truyVan.queryForObject(
                "SELECT COUNT(*) FROM SEPAY_DOI_SOAT WHERE sepay_id=?",
                Integer.class,
                idSePay
            )
        );
        assertEquals(
            0,
            BigDecimal.ONE.compareTo(
                truyVan.queryForObject(
                    "SELECT so_tien_nhan FROM SEPAY_DOI_SOAT WHERE sepay_id=?",
                    BigDecimal.class,
                    idSePay
                )
            )
        );
        assertEquals(
            0,
            truyVan.queryForObject(
                "SELECT COUNT(*) FROM THANH_TOAN WHERE don_hang_id=?",
                Integer.class,
                don.maSo()
            )
        );
        String quanTri = "review-" + UUID.randomUUID() + "@example.test";
        taoNguoiDung(quanTri, "QUAN_TRI");
        var hoanNgoaiLe = new com.cinesnack.payment.service.DichVuDoiSoatSePay.KetQua(
            "DA_HOAN_TIEN",
            "Da doi chieu thu cong",
            "IT-REF-" + idSePay,
            BigDecimal.ONE,
            true,
            taiChungTuKiemThu(quanTri)
        );
        doiSoat.xuLy(idSePay, hoanNgoaiLe, quanTri);
        doiSoat.xuLy(idSePay, hoanNgoaiLe, quanTri);
        assertEquals(
            List.of("DA_HOAN_TIEN"),
            truyVan.queryForList(
                "SELECT trang_thai_xu_ly FROM SEPAY_DOI_SOAT WHERE sepay_id=?",
                String.class,
                idSePay
            )
        );
        assertEquals(
            0,
            truyVan.queryForObject(
                "SELECT COUNT(*) FROM THANH_TOAN WHERE don_hang_id=?",
                Integer.class,
                don.maSo()
            )
        );
        long idHopLe = idSePay == Long.MAX_VALUE - 1 ? idSePay - 1 : idSePay + 1;
        assertTrue(dichVuThanhToan.xacNhanSePay(don.ma(), idHopLe, don.tongTien()));
        assertTrue(dichVuThanhToan.xacNhanSePay(don.ma(), idHopLe, don.tongTien()));
        assertEquals(
            List.of("PENDING"),
            truyVan.queryForList(
                "SELECT trang_thai FROM LICH_SU_GUI_HOA_DON WHERE don_hang_id=?",
                String.class,
                don.maSo()
            )
        );
        assertEquals(
            1,
            truyVan.queryForObject(
                "SELECT COUNT(*) FROM THANH_TOAN WHERE don_hang_id=? AND nha_cung_cap='SEPAY' AND ma_giao_dich=?",
                Integer.class,
                don.maSo(),
                Long.toString(idHopLe)
            )
        );
        assertEquals(1, dichVuHoaDon.layHoaDonKhach(don.ma(), Set.of(don.ma())).size());
    }

    @Test
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    void chiMotLanThanhToanLayDuocUuDaiCuoi() throws Exception {
        String ma = UUID.randomUUID().toString().replace("-", "").toUpperCase(Locale.ROOT);
        long sanPham = TienIchSql.themVaLayMa(
            truyVan,
            """
            INSERT INTO SAN_PHAM(ten_san_pham,loai_san_pham,gia_ban,trang_thai)
            OUTPUT INSERTED.san_pham_id VALUES(?, 'BONG', 10000, 'HOAT_DONG')
            """,
            "IT-" + ma
        );
        var boLuong = java.util.concurrent.Executors.newFixedThreadPool(2);
        try {
            var khoGiamGia = new com.cinesnack.discount.KhoUuDai(truyVan);
            var hienTai = LocalDateTime.now(dongHo);
            khoGiamGia.taoMaGiamGia(
                new com.cinesnack.discount.KhoUuDai.CauHinh(
                    ma,
                    "SO_TIEN",
                    BigDecimal.ONE,
                    BigDecimal.ZERO,
                    null,
                    hienTai.minusHours(1),
                    hienTai.plusHours(1),
                    1
                )
            );
            var gioHang = new YeuCauTaoDon(
                "guest@example.test",
                null,
                List.of(),
                List.of(new YeuCauTaoDon.LuaChonSanPham(sanPham, 1)),
                List.of(),
                ma
            , java.util.UUID.randomUUID().toString());
            var batDau = new java.util.concurrent.CyclicBarrier(2);
            java.util.concurrent.Callable<Boolean> checkout = () -> {
                batDau.await(10, java.util.concurrent.TimeUnit.SECONDS);
                try {
                    dichVuDonHang.taoDonKhach(gioHang, "phien-kiem-thu-" + java.util.UUID.randomUUID());
                    return true;
                } catch (org.springframework.web.server.ResponseStatusException ex) {
                    assertEquals("Mã giảm giá đã hết lượt.", ex.getReason());
                    return false;
                }
            };
            var dau = boLuong.submit(checkout);
            var sau = boLuong.submit(checkout);
            assertNotEquals(
                dau.get(30, java.util.concurrent.TimeUnit.SECONDS),
                sau.get(30, java.util.concurrent.TimeUnit.SECONDS)
            );
            truyVan.update("UPDATE DON_HANG SET trang_thai='HUY' WHERE ma_giam_gia=?", ma);
            assertEquals(0, dichVuDonHang.xemTruoc(gioHang).tienGiam().compareTo(BigDecimal.ONE));
        } finally {
            boLuong.shutdownNow();
            truyVan.update("DELETE FROM CHI_TIET_HOA_DON_BONG_NUOC WHERE san_pham_id=?", sanPham);
            truyVan.update("DELETE FROM DON_HANG WHERE ma_giam_gia=?", ma);
            truyVan.update("DELETE FROM MA_GIAM_GIA WHERE ma=?", ma);
            truyVan.update("DELETE FROM SAN_PHAM WHERE san_pham_id=?", sanPham);
        }
    }

    @Test
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    void haiKhachTranhCungGheChiMotDonDuocGiu() throws Exception {
        var yeuCau = taoGioGheKiemThu();
        var ketQua = chayDongThoi(() -> {
            try {
                return dichVuDonHang.taoDonKhach(yeuCau, "phien-kiem-thu-" + java.util.UUID.randomUUID()).maSo();
            } catch (org.springframework.web.server.ResponseStatusException loi) {
                assertEquals(409, loi.getStatusCode().value());
                return null;
            }
        });
        assertEquals(1, ketQua.stream().filter(Objects::nonNull).count());
        assertEquals(
            1,
            truyVan.queryForObject(
                "SELECT COUNT(*) FROM VE WHERE suat_chieu_id=? AND ghe_id=? AND trang_thai='CHO_THANH_TOAN'",
                Integer.class,
                yeuCau.maSuatChieu(),
                yeuCau.dsMaGhe().get(0)
            )
        );
    }

    @Test
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    void haiYeuCauCungKhoaTraVeCungMotDon() throws Exception {
        var gio = taoGioGheKiemThu();
        String khoa = UUID.randomUUID().toString();
        var yeuCau = new YeuCauTaoDon(
            gio.thuDienTu(),
            gio.maSuatChieu(),
            gio.dsMaGhe(),
            List.of(),
            List.of(),
            null,
            khoa
        );
        var ketQua = chayDongThoi(() -> dichVuDonHang.taoDonKhach(yeuCau, khoa).maSo());
        assertEquals(ketQua.get(0), ketQua.get(1));
        assertEquals(
            1,
            truyVan.queryForObject(
                "SELECT COUNT(*) FROM DON_HANG WHERE pham_vi_yeu_cau=? AND ma_yeu_cau=?",
                Integer.class,
                "KHACH_VANG:" + khoa,
                khoa
            )
        );
        assertEquals(
            1,
            truyVan.queryForObject(
                "SELECT COUNT(*) FROM VE WHERE don_hang_id=?",
                Integer.class,
                ketQua.get(0)
            )
        );
    }

    @Test
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    void bonKhachTranhCungCapCoupleChiMotDonGiuDuHaiGhe() throws Exception {
        var gio = taoGioGheKiemThu();
        long phong = truyVan.queryForObject(
            "SELECT phong_id FROM GHE WHERE ghe_id=?",
            Long.class,
            gio.dsMaGhe().get(0)
        );
        truyVan.update("UPDATE GHE SET loai_ghe='COUPLE' WHERE ghe_id=?", gio.dsMaGhe().get(0));
        long gheHai = TienIchSql.themVaLayMa(
            truyVan,
            "INSERT INTO GHE(phong_id,ma_ghe,loai_ghe,trang_thai) OUTPUT INSERTED.ghe_id VALUES(?,'A2','COUPLE','HOAT_DONG')",
            phong
        );
        var mucToiDa = new YeuCauTaoDon(
            gio.thuDienTu(),
            gio.maSuatChieu(),
            List.of(gheHai, gio.dsMaGhe().get(0)),
            List.of(),
            List.of()
        , null, java.util.UUID.randomUUID().toString());
        var luong = java.util.concurrent.Executors.newFixedThreadPool(4);
        var batDau = new java.util.concurrent.CyclicBarrier(4);
        try {
            var ketQua = new ArrayList<java.util.concurrent.Future<Boolean>>();
            for (int i = 0; i < 4; i++) ketQua.add(
                luong.submit(() -> {
                    batDau.await(10, java.util.concurrent.TimeUnit.SECONDS);
                    return thuThaoTac(() -> dichVuDonHang.taoDonKhach(mucToiDa, "phien-kiem-thu-" + java.util.UUID.randomUUID()));
                })
            );
            int thanhCong = 0;
            for (var lan : ketQua)
                if (lan.get(30, java.util.concurrent.TimeUnit.SECONDS)) thanhCong++;
            assertEquals(1, thanhCong);
            assertEquals(
                2,
                truyVan.queryForObject(
                    "SELECT COUNT(*) FROM VE WHERE suat_chieu_id=? AND trang_thai='CHO_THANH_TOAN'",
                    Integer.class,
                    gio.maSuatChieu()
                )
            );
            assertEquals(
                1,
                truyVan.queryForObject(
                    "SELECT COUNT(DISTINCT don_hang_id) FROM VE WHERE suat_chieu_id=?",
                    Integer.class,
                    gio.maSuatChieu()
                )
            );
        } finally {
            luong.shutdownNow();
        }
    }

    private boolean thuThaoTac(Runnable thaoTac) {
        try {
            thaoTac.run();
            return true;
        } catch (org.springframework.web.server.ResponseStatusException loi) {
            assertEquals(409, loi.getStatusCode().value());
            return false;
        }
    }

    @Test
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    void haiWebhookKhacMaCungDonChiMotThanhToanVaGiuGiaoDichDu() throws Exception {
        var don = dichVuDonHang.taoDonKhach(taoGioGheKiemThu(), "phien-kiem-thu-" + java.util.UUID.randomUUID());
        long ma = java.util.concurrent.ThreadLocalRandom.current().nextLong(1, Long.MAX_VALUE - 5);
        var lan = new java.util.concurrent.atomic.AtomicInteger();
        var ketQua = chayDongThoi(() -> {
            long maLan = ma + lan.getAndIncrement();
            return tiepNhanSePay.nhan(
                new com.cinesnack.payment.repository.KhoGiaoDichNganHang.BangChungSePay(
                    maLan,
                    don.ma(),
                    "RACE-" + maLan,
                    "0000000001",
                    don.tongTien(),
                    don.taoLuc(),
                    "{}",
                    "a".repeat(64),
                    null
                ),
                null
            );
        });
        assertNotEquals(ketQua.get(0), ketQua.get(1));
        kiemTraChiMotLanPhatHanh(don.maSo());
        assertEquals(
            2,
            truyVan.queryForObject(
                "SELECT COUNT(*) FROM SEPAY_GIAO_DICH WHERE ma_don_hang=?",
                Integer.class,
                don.ma()
            )
        );
        assertEquals(
            1,
            truyVan.queryForObject(
                "SELECT COUNT(*) FROM SEPAY_DOI_SOAT WHERE ma_don_hang=?",
                Integer.class,
                don.ma()
            )
        );
    }

    @Test
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    void huyDonDongThoiWebhookKhongCoTrangThaiThanhToanDangDo() throws Exception {
        var don = dichVuDonHang.taoDonKhach(taoGioGheKiemThu(), "phien-kiem-thu-" + java.util.UUID.randomUUID());
        var lan = new java.util.concurrent.atomic.AtomicInteger();
        long ma = java.util.concurrent.ThreadLocalRandom.current().nextLong(1, Long.MAX_VALUE);
        chayDongThoi(() ->
            lan.getAndIncrement() == 0
                ? thuThaoTac(() -> dichVuDonHang.huyDonKhach(don.ma(), Set.of(don.ma())))
                : dichVuThanhToan.xacNhanSePay(don.ma(), ma, don.tongTien())
        );
        String trangThai = truyVan.queryForObject(
            "SELECT trang_thai FROM DON_HANG WHERE don_hang_id=?",
            String.class,
            don.maSo()
        );
        if ("DA_THANH_TOAN".equals(trangThai)) kiemTraChiMotLanPhatHanh(don.maSo());
        else {
            assertEquals("HUY", trangThai);
            assertEquals(
                0,
                truyVan.queryForObject(
                    "SELECT COUNT(*) FROM THANH_TOAN WHERE don_hang_id=?",
                    Integer.class,
                    don.maSo()
                )
            );
            assertEquals(
                "HUY",
                truyVan.queryForObject(
                    "SELECT trang_thai FROM VE WHERE don_hang_id=?",
                    String.class,
                    don.maSo()
                )
            );
        }
    }

    @Test
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    void huySuatDongThoiTaoDonKhongGiuGheTrenSuatDaHuy() throws Exception {
        var gio = taoGioGheKiemThu();
        String quanTri = "cancel-create-" + UUID.randomUUID() + "@example.test";
        taoNguoiDung(quanTri, "QUAN_TRI");
        var lan = new java.util.concurrent.atomic.AtomicInteger();
        chayDongThoi(() ->
            lan.getAndIncrement() == 0
                ? thuThaoTac(() ->
                      huySuat.huy(gio.maSuatChieu(), "Sự cố kiểm thử đồng thời", true, quanTri)
                  )
                : thuThaoTac(() -> dichVuDonHang.taoDonKhach(gio, "phien-kiem-thu-" + java.util.UUID.randomUUID()))
        );
        String trangThai = truyVan.queryForObject(
            "SELECT trang_thai FROM SUAT_CHIEU WHERE suat_chieu_id=?",
            String.class,
            gio.maSuatChieu()
        );
        if ("HUY".equals(trangThai)) assertEquals(
            0,
            truyVan.queryForObject(
                "SELECT COUNT(*) FROM VE WHERE suat_chieu_id=? AND trang_thai<>'HUY'",
                Integer.class,
                gio.maSuatChieu()
            )
        );
        else assertEquals("SAP_CHIEU", trangThai);
    }

    @Test
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    void huySuatDongThoiThanhToanChiHoanSoTienDaThu() throws Exception {
        var gio = taoGioGheKiemThu();
        var don = dichVuDonHang.taoDonKhach(gio, "phien-kiem-thu-" + java.util.UUID.randomUUID());
        String quanTri = "cancel-pay-" + UUID.randomUUID() + "@example.test";
        taoNguoiDung(quanTri, "QUAN_TRI");
        var lan = new java.util.concurrent.atomic.AtomicInteger();
        long ma = java.util.concurrent.ThreadLocalRandom.current().nextLong(1, Long.MAX_VALUE);
        chayDongThoi(() ->
            lan.getAndIncrement() == 0
                ? thuThaoTac(() ->
                      huySuat.huy(gio.maSuatChieu(), "Sự cố kiểm thử khi thanh toán", true, quanTri)
                  )
                : dichVuThanhToan.xacNhanSePay(don.ma(), ma, don.tongTien())
        );
        assertEquals(
            "HUY",
            truyVan.queryForObject(
                "SELECT trang_thai FROM SUAT_CHIEU WHERE suat_chieu_id=?",
                String.class,
                gio.maSuatChieu()
            )
        );
        assertEquals(
            "HUY",
            truyVan.queryForObject(
                "SELECT trang_thai FROM VE WHERE don_hang_id=?",
                String.class,
                don.maSo()
            )
        );
        int daThu = truyVan.queryForObject(
            "SELECT COUNT(*) FROM THANH_TOAN WHERE don_hang_id=?",
            Integer.class,
            don.maSo()
        );
        assertEquals(
            daThu,
            truyVan.queryForObject(
                "SELECT COUNT(*) FROM YEU_CAU_HOAN_TIEN WHERE don_hang_id=?",
                Integer.class,
                don.maSo()
            )
        );
        assertEquals(
            daThu,
            truyVan.queryForObject(
                "SELECT COUNT(*) FROM HOA_DON_VE WHERE don_hang_id=?",
                Integer.class,
                don.maSo()
            )
        );
    }

    @Test
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    void haiNhanVienSoatCungVeChiMotNguoiDuocGhiNhan() throws Exception {
        var gio = taoGioGheKiemThu();
        var don = dichVuDonHang.taoDonKhach(gio, "phien-kiem-thu-" + java.util.UUID.randomUUID());
        dichVuThanhToan.xacNhanSePay(
            don.ma(),
            java.util.concurrent.ThreadLocalRandom.current().nextLong(1, Long.MAX_VALUE),
            don.tongTien()
        );
        var batDau = LocalDateTime.now(dongHo).plusMinutes(5).withNano(0);
        truyVan.update(
            "UPDATE SUAT_CHIEU SET bat_dau=?,ket_thuc=? WHERE suat_chieu_id=?",
            batDau,
            batDau.plusMinutes(90),
            gio.maSuatChieu()
        );
        String ve = truyVan.queryForObject(
            "SELECT ma_ve FROM VE WHERE don_hang_id=?",
            String.class,
            don.maSo()
        );
        String dau = "scan-" + UUID.randomUUID() + "@example.test",
            sau = "scan-" + UUID.randomUUID() + "@example.test";
        taoNguoiDung(dau, "NHAN_VIEN");
        taoNguoiDung(sau, "NHAN_VIEN");
        var lan = new java.util.concurrent.atomic.AtomicInteger();
        var ketQua = chayDongThoi(() ->
            thuThaoTac(() -> inVe.kiemVe(ve, lan.getAndIncrement() == 0 ? dau : sau))
        );
        assertNotEquals(ketQua.get(0), ketQua.get(1));
        assertEquals(
            "DA_SOAT",
            truyVan.queryForObject("SELECT trang_thai FROM VE WHERE ma_ve=?", String.class, ve)
        );
        assertNotNull(
            truyVan.queryForObject("SELECT nhan_vien_soat_id FROM VE WHERE ma_ve=?", Long.class, ve)
        );
    }

    @Test
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    void suaGheDongThoiDatVeKhongBanGheDaDoiTrangThai() throws Exception {
        var gio=taoGioGheKiemThu();
        long ghe=gio.dsMaGhe().get(0);
        long phong=truyVan.queryForObject("SELECT phong_id FROM GHE WHERE ghe_id=?",Long.class,ghe);
        String quanTri="seat-edit-"+UUID.randomUUID()+"@example.test";taoNguoiDung(quanTri,"QUAN_TRI");
        var lan=new java.util.concurrent.atomic.AtomicInteger();
        var ketQua=chayDongThoi(()->lan.getAndIncrement()==0
            ?thuThaoTac(()->quanLyPhong.luuGhe(phong,ghe,new com.cinesnack.catalog.dto.QuanLyPhong.YeuCauGhe("A1","VIP","HOAT_DONG"),quanTri))
            :thuThaoTac(()->dichVuDonHang.taoDonKhach(gio, "phien-kiem-thu-" + java.util.UUID.randomUUID())));
        assertNotEquals(ketQua.get(0),ketQua.get(1));
        assertEquals("THUONG",truyVan.queryForObject("SELECT loai_ghe FROM GHE WHERE ghe_id=?",String.class,ghe));
        assertEquals(1,truyVan.queryForObject("SELECT COUNT(*) FROM VE WHERE suat_chieu_id=? AND ghe_id=? AND trang_thai='CHO_THANH_TOAN'",Integer.class,gio.maSuatChieu(),ghe));
    }

    @Test
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    void donDaThanhToanKhongBiWorkerGiaiPhongGheDongThoi() throws Exception {
        var don=dichVuDonHang.taoDonKhach(taoGioGheKiemThu(), "phien-kiem-thu-" + java.util.UUID.randomUUID());
        // Cutoff nằm sau hạn đơn để kiểm chứng cả nhánh worker tìm thấy đơn đang giữ
        // và nhánh worker đọc lại đơn đã thanh toán sau khi chờ khóa.
        var dongHoWorker=Clock.fixed(don.hetHanLuc().plusSeconds(1).atZone(dongHo.getZone()).toInstant(),dongHo.getZone());
        var hetHan=new com.cinesnack.booking.service.DichVuHetHanDon(khoDonHang,
            new org.springframework.transaction.support.TransactionTemplate(boQuanLyGiaoDich),dongHoWorker);
        var lan=new java.util.concurrent.atomic.AtomicInteger();
        long ma=java.util.concurrent.ThreadLocalRandom.current().nextLong(1,Long.MAX_VALUE);
        chayDongThoi(()->{
            if(lan.getAndIncrement()==0){hetHan.xuLyHetHan();return true;}
            return dichVuThanhToan.xacNhanSePay(don.ma(),ma,don.tongTien());
        });
        String trangThai=truyVan.queryForObject("SELECT trang_thai FROM DON_HANG WHERE don_hang_id=?",String.class,don.maSo());
        if("DA_THANH_TOAN".equals(trangThai))kiemTraChiMotLanPhatHanh(don.maSo());
        else {
            assertEquals("HUY",trangThai);
            assertEquals(0,truyVan.queryForObject("SELECT COUNT(*) FROM THANH_TOAN WHERE don_hang_id=?",Integer.class,don.maSo()));
            assertEquals("HUY",truyVan.queryForObject("SELECT trang_thai FROM VE WHERE don_hang_id=?",String.class,don.maSo()));
        }
    }

    @org.junit.jupiter.params.ParameterizedTest
    @org.junit.jupiter.params.provider.ValueSource(booleans={false,true})
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    void hoanTienDongThoiSoatVeHoacGiaoMonKhongPhucVuDichVuDaHuy(boolean giaoMon) throws Exception {
        var gio=taoGioGheKiemThu();
        String quanTri="refund-race-"+UUID.randomUUID()+"@example.test",nhanVien="refund-race-staff-"+UUID.randomUUID()+"@example.test";
        taoNguoiDung(quanTri,"QUAN_TRI");taoNguoiDung(nhanVien,"NHAN_VIEN");
        long bap=TienIchSql.themVaLayMa(truyVan,"INSERT INTO SAN_PHAM(ten_san_pham,loai_san_pham,gia_ban,trang_thai) OUTPUT INSERTED.san_pham_id VALUES(?,'BAP',20000,'HOAT_DONG')","Bắp tranh chấp "+UUID.randomUUID());
        var don=dichVuDonHang.taoDonKhach(new YeuCauTaoDon(gio.thuDienTu(),gio.maSuatChieu(),gio.dsMaGhe(),List.of(new YeuCauTaoDon.LuaChonSanPham(bap,1)),List.of(), null, java.util.UUID.randomUUID().toString()), "phien-kiem-thu-" + java.util.UUID.randomUUID());
        assertTrue(dichVuThanhToan.xacNhanSePay(don.ma(),java.util.concurrent.ThreadLocalRandom.current().nextLong(1,Long.MAX_VALUE),don.tongTien()));
        String ve=truyVan.queryForObject("SELECT ma_ve FROM VE WHERE don_hang_id=?",String.class,don.maSo());
        long chiTiet=truyVan.queryForObject("SELECT chi_tiet_id FROM CHI_TIET_HOA_DON_BONG_NUOC WHERE don_hang_id=?",Long.class,don.maSo());
        huySuat.huy(gio.maSuatChieu(),"Sự cố thiết bị để kiểm thử tranh chấp hoàn",true,quanTri);
        long maHoan=truyVan.queryForObject("SELECT yeu_cau_id FROM YEU_CAU_HOAN_TIEN WHERE don_hang_id=?",Long.class,don.maSo());
        hoanTien.chuanBi(maHoan,quanTri);
        var xacNhan=new com.cinesnack.payment.service.DichVuHoanTien.XacNhan(taiChungTuKiemThu(quanTri),"RACE-"+UUID.randomUUID(),don.tongTien(),"Đã đối chiếu chứng từ hoàn toàn bộ dịch vụ",true,true);
        var lan=new java.util.concurrent.atomic.AtomicInteger();
        var ketQua=chayDongThoi(()->{
            if(lan.getAndIncrement()==0){hoanTien.xacNhan(maHoan,xacNhan,quanTri);return true;}
            return thuThaoTac(()->{
                if(giaoMon)dichVuDonHang.giaoBapNuoc(don.ma(),chiTiet,nhanVien);
                else inVe.kiemVe(ve,nhanVien);
            });
        });
        assertNotEquals(ketQua.get(0),ketQua.get(1));
        assertEquals("HUY",truyVan.queryForObject("SELECT trang_thai FROM VE WHERE don_hang_id=?",String.class,don.maSo()));
        assertEquals("HUY",truyVan.queryForObject("SELECT trang_thai_phuc_vu FROM CHI_TIET_HOA_DON_BONG_NUOC WHERE chi_tiet_id=?",String.class,chiTiet));
        assertEquals("DA_HOAN_TIEN",truyVan.queryForObject("SELECT trang_thai FROM YEU_CAU_HOAN_TIEN WHERE yeu_cau_id=?",String.class,maHoan));
        assertEquals(1,truyVan.queryForObject("SELECT COUNT(*) FROM THANH_TOAN WHERE don_hang_id=?",Integer.class,don.maSo()));
    }

    @Test
    void docTatCaThongBaoVuotTrangHienThiKhongAnhHuongKhachKhac() {
        String khach="notify-"+UUID.randomUUID()+"@example.test",khachKhac="notify-other-"+UUID.randomUUID()+"@example.test";
        taoNguoiDung(khach,"KHACH_HANG");taoNguoiDung(khachKhac,"KHACH_HANG");
        var don=dichVuDonHang.taoDonHang(taoGioGheKiemThu(),khach);
        var donKhac=dichVuDonHang.taoDonHang(taoGioGheKiemThu(),khachKhac);
        long maKhach=truyVan.queryForObject("SELECT nguoi_dung_id FROM NGUOI_DUNG WHERE email=?",Long.class,khach);
        var luc=LocalDateTime.now(dongHo).withNano(0);
        for(int i=0;i<102;i++)truyVan.update("INSERT INTO THONG_BAO_DON_HANG(don_hang_id,ma_su_kien,loai,tieu_de,noi_dung,tao_luc,cap_nhat_luc,trang_thai_thu) VALUES(?,?,'HUY_SUAT',N'Thông báo test',N'Dữ liệu test riêng',?,?,'FAILED')",
            i<101?don.maSo():donKhac.maSo(),UUID.randomUUID().toString(),luc,luc);
        var kho=new com.cinesnack.notification.KhoThongBao(truyVan);
        kho.danhDauTatCa(maKhach,BigDecimal.ZERO,luc);
        assertEquals(101,truyVan.queryForObject("SELECT COUNT(*) FROM THONG_BAO_DON_HANG WHERE don_hang_id=? AND doc_luc IS NOT NULL",Integer.class,don.maSo()));
        assertEquals(0,truyVan.queryForObject("SELECT COUNT(*) FROM THONG_BAO_DON_HANG WHERE don_hang_id=? AND doc_luc IS NOT NULL",Integer.class,donKhac.maSo()));
    }

    @Test
    void taoTaiKhoanVanHanhVaUuDaiGhiChungNhatKyKhongChuaMatKhau() {
        String quanTri="audit-admin-"+UUID.randomUUID()+"@example.test",nhanVien="audit-staff-"+UUID.randomUUID()+"@example.test";
        taoNguoiDung(quanTri,"QUAN_TRI");
        var taiKhoan=quanLyNhanVien.tao("Nhân viên kiểm thử",nhanVien,"MatKhauTest123","NHAN_VIEN",quanTri);
        assertEquals("NHAN_VIEN",taiKhoan.vaiTro());
        String hash=truyVan.queryForObject("SELECT mat_khau_hash FROM NGUOI_DUNG WHERE email=?",String.class,nhanVien);
        assertTrue(new org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder().matches("MatKhauTest123",hash));
        String noiDung=truyVan.queryForObject("SELECT noi_dung FROM NHAT_KY_QUAN_TRI WHERE hanh_dong='TAO_TAI_KHOAN_VAN_HANH' AND ma_doi_tuong=?",String.class,Long.toString(taiKhoan.maSo()));
        assertFalse(noiDung.contains("MatKhauTest123"));assertFalse(noiDung.contains(hash));
        String ma=UUID.randomUUID().toString().replace("-","");var luc=LocalDateTime.now(dongHo);
        quanLyUuDai.tao(new com.cinesnack.discount.KhoUuDai.CauHinh(ma,"SO_TIEN",BigDecimal.TEN,BigDecimal.ZERO,null,luc.minusMinutes(1),luc.plusHours(1),10),quanTri);
        quanLyUuDai.tamDung(ma,quanTri);
        assertEquals(2,truyVan.queryForObject("SELECT COUNT(*) FROM NHAT_KY_QUAN_TRI WHERE loai_doi_tuong='MA_GIAM_GIA' AND ma_doi_tuong=?",Integer.class,ma));
    }

    @Test
    @Transactional(propagation=Propagation.NOT_SUPPORTED)
    void loiAuditTaoTaiKhoanRollbackCaQuyenTruyCapMoi() {
        String quanTri="audit-rollback-"+UUID.randomUUID()+"@example.test",nhanVien="audit-new-"+UUID.randomUUID()+"@example.test";
        taoNguoiDung(quanTri,"QUAN_TRI");
        long actor=truyVan.queryForObject("SELECT nguoi_dung_id FROM NGUOI_DUNG WHERE email=?",Long.class,quanTri);
        String rangBuoc="CK_TEST_TAO_"+UUID.randomUUID().toString().replace("-","");
        truyVan.execute("ALTER TABLE NHAT_KY_QUAN_TRI ADD CONSTRAINT "+rangBuoc+" CHECK(NOT(nguoi_thuc_hien_id="+actor+" AND hanh_dong='TAO_TAI_KHOAN_VAN_HANH'))");
        try {
            assertThrows(org.springframework.dao.DataIntegrityViolationException.class,()->quanLyNhanVien.tao("Nhân viên",nhanVien,"MatKhauTest123","NHAN_VIEN",quanTri));
            assertEquals(0,truyVan.queryForObject("SELECT COUNT(*) FROM NGUOI_DUNG WHERE email=?",Integer.class,nhanVien));
        } finally { truyVan.execute("ALTER TABLE NHAT_KY_QUAN_TRI DROP CONSTRAINT "+rangBuoc); }
    }

    private <T> List<T> chayDongThoi(java.util.concurrent.Callable<T> thaoTac) throws Exception {
        var luong = java.util.concurrent.Executors.newFixedThreadPool(2);
        var batDau = new java.util.concurrent.CyclicBarrier(2);
        java.util.concurrent.Callable<T> yeuCau = () -> {
            batDau.await(10, java.util.concurrent.TimeUnit.SECONDS);
            return thaoTac.call();
        };
        try {
            var dau = luong.submit(yeuCau);
            var sau = luong.submit(yeuCau);
            return Arrays.asList(
                dau.get(30, java.util.concurrent.TimeUnit.SECONDS),
                sau.get(30, java.util.concurrent.TimeUnit.SECONDS)
            );
        } finally {
            luong.shutdownNow();
        }
    }

    @Test
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    void haiWebhookCungMaChiPhatHanhMotLan() throws Exception {
        var don = dichVuDonHang.taoDonKhach(taoGioGheKiemThu(), "phien-kiem-thu-" + java.util.UUID.randomUUID());
        long maSePay = java.util.concurrent.ThreadLocalRandom.current().nextLong(1, Long.MAX_VALUE);
        var ketQua = chayDongThoi(() ->
            dichVuThanhToan.xacNhanSePay(don.ma(), maSePay, don.tongTien())
        );
        assertEquals(List.of(true, true), ketQua);
        kiemTraChiMotLanPhatHanh(don.maSo());
    }

    @Test
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    void haiNhanVienThuTienCungDonChiGhiNhanMotLan() throws Exception {
        var gio = taoGioGheKiemThu();
        String nhanVien = "cash-race-" + UUID.randomUUID() + "@example.test";
        taoNguoiDung(nhanVien, "NHAN_VIEN");
        String nhanVienSau = "cash-race-" + UUID.randomUUID() + "@example.test";
        taoNguoiDung(nhanVienSau, "NHAN_VIEN");
        var lan = new java.util.concurrent.atomic.AtomicInteger();
        var don = dichVuDonHang.taoDonTaiQuay(gio, nhanVien);
        var ketQua = chayDongThoi(() ->
            dichVuThanhToan
                .thanhToanTaiQuay(
                    don.ma(),
                    new BigDecimal("100000"),
                    lan.getAndIncrement() == 0 ? nhanVien : nhanVienSau
                )
                .giaoDich()
                .maSo()
        );
        assertEquals(ketQua.get(0), ketQua.get(1));
        kiemTraChiMotLanPhatHanh(don.maSo());
        var nguon = truyVan.queryForMap(
            "SELECT kenh_ban,nhan_vien_tao_id FROM DON_HANG WHERE don_hang_id=?",
            don.maSo()
        );
        assertEquals("TAI_QUAY", nguon.get("kenh_ban"));
        assertNotNull(nguon.get("nhan_vien_tao_id"));
    }

    private void kiemTraChiMotLanPhatHanh(long maDon) {
        for (String bang : List.of("THANH_TOAN", "VE", "HOA_DON_VE", "LICH_SU_GUI_HOA_DON")) {
            assertEquals(
                1,
                truyVan.queryForObject(
                    "SELECT COUNT(*) FROM " + bang + " WHERE don_hang_id=?",
                    Integer.class,
                    maDon
                ),
                bang
            );
        }
        assertEquals(
            "DA_THANH_TOAN",
            truyVan.queryForObject(
                "SELECT trang_thai FROM DON_HANG WHERE don_hang_id=?",
                String.class,
                maDon
            )
        );
    }

    @Test
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    void tienMatDongThoiWebhookKhongThuHaiLan() throws Exception {
        String nhanVien = "cash-qr-" + UUID.randomUUID() + "@example.test";
        taoNguoiDung(nhanVien, "NHAN_VIEN");
        var don = dichVuDonHang.taoDonTaiQuay(taoGioGheKiemThu(), nhanVien);
        var lan = new java.util.concurrent.atomic.AtomicInteger();
        long maSePay = java.util.concurrent.ThreadLocalRandom.current().nextLong(1, Long.MAX_VALUE);
        var ketQua = chayDongThoi(() -> {
            if (lan.getAndIncrement() == 0) {
                try {
                    dichVuThanhToan.thanhToanTaiQuay(don.ma(), new BigDecimal("100000"), nhanVien);
                    return true;
                } catch (org.springframework.web.server.ResponseStatusException loi) {
                    assertEquals(409, loi.getStatusCode().value());
                    return false;
                }
            }
            return dichVuThanhToan.xacNhanSePay(don.ma(), maSePay, don.tongTien());
        });
        assertTrue(ketQua.contains(true));
        kiemTraChiMotLanPhatHanh(don.maSo());
    }

    @Test
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    void haiNhanVienGiaoCungMonChiMotLanThanhCong() throws Exception {
        String hauTo = UUID.randomUUID().toString();
        String nhanVien = "pickup-" + hauTo + "@example.test";
        taoNguoiDung(nhanVien, "NHAN_VIEN");
        String nhanVienSau="pickup-sau-"+hauTo+"@example.test";taoNguoiDung(nhanVienSau,"NHAN_VIEN");
        var lan=new java.util.concurrent.atomic.AtomicInteger();
        long sanPham = TienIchSql.themVaLayMa(
            truyVan,
            "INSERT INTO SAN_PHAM(ten_san_pham,loai_san_pham,gia_ban,trang_thai) OUTPUT INSERTED.san_pham_id VALUES(?,'BAP',10000,'HOAT_DONG')",
            "Race " + hauTo
        );
        var don = dichVuDonHang.taoDonTaiQuay(
            new YeuCauTaoDon(
                "pickup@example.test",
                null,
                List.of(),
                List.of(new YeuCauTaoDon.LuaChonSanPham(sanPham, 1)),
                List.of()
            , null, java.util.UUID.randomUUID().toString()),
            nhanVien
        );
        dichVuThanhToan.thanhToanTaiQuay(don.ma(), new BigDecimal("10000"), nhanVien);
        long chiTiet = truyVan.queryForObject(
            "SELECT chi_tiet_id FROM CHI_TIET_HOA_DON_BONG_NUOC WHERE don_hang_id=?",
            Long.class,
            don.maSo()
        );
        var ketQua = chayDongThoi(() -> {
            try {
                dichVuDonHang.giaoBapNuoc(don.ma(), chiTiet, lan.getAndIncrement()==0?nhanVien:nhanVienSau);
                return true;
            } catch (org.springframework.web.server.ResponseStatusException loi) {
                assertEquals(409, loi.getStatusCode().value());
                return false;
            }
        });
        assertNotEquals(ketQua.get(0), ketQua.get(1));
        assertEquals(
            "DA_NHAN",
            truyVan.queryForObject(
                "SELECT trang_thai_phuc_vu FROM CHI_TIET_HOA_DON_BONG_NUOC WHERE chi_tiet_id=?",
                String.class,
                chiTiet
            )
        );
    }

    @Test
    void doiSoatSaiNoiDungGiuNguyenBangChungKhiGuiLai() {
        long maSePay = java.util.concurrent.ThreadLocalRandom.current().nextLong(1, Long.MAX_VALUE);
        dichVuThanhToan.ghiNhanSePayBatThuong(
            "KHONG_XAC_DINH",
            maSePay,
            new BigDecimal("100000"),
            "SAI_NOI_DUNG"
        );
        dichVuThanhToan.ghiNhanSePayBatThuong(
            "KHONG_XAC_DINH",
            maSePay,
            new BigDecimal("200000"),
            "SAI_TAI_KHOAN"
        );
        assertEquals(
            1,
            truyVan.queryForObject(
                "SELECT COUNT(*) FROM SEPAY_DOI_SOAT WHERE sepay_id=?",
                Integer.class,
                maSePay
            )
        );
        assertEquals(
            "SAI_NOI_DUNG",
            truyVan.queryForObject(
                "SELECT ly_do FROM SEPAY_DOI_SOAT WHERE sepay_id=?",
                String.class,
                maSePay
            )
        );
        assertEquals(
            0,
            new BigDecimal("100000").compareTo(
                truyVan.queryForObject(
                    "SELECT so_tien_nhan FROM SEPAY_DOI_SOAT WHERE sepay_id=?",
                    BigDecimal.class,
                    maSePay
                )
            )
        );
    }

    @Test
    void hangDoiChiLayQuyenGuiMotLanVaKhongTuGuiLaiKhiKhongRoKetQua() {
        var don = dichVuDonHang.taoDonKhach(taoGioGheKiemThu(), "phien-kiem-thu-" + java.util.UUID.randomUUID());
        long maSePay = java.util.concurrent.ThreadLocalRandom.current().nextLong(1, Long.MAX_VALUE);
        assertTrue(dichVuThanhToan.xacNhanSePay(don.ma(), maSePay, don.tongTien()));
        var kho = new KhoThanhToan(truyVan);
        var hienTai = LocalDateTime.now(dongHo).withNano(0);
        assertNotNull(kho.batDauGuiHoaDon(don.ma(), hienTai));
        assertNull(kho.batDauGuiHoaDon(don.ma(), hienTai));
        kho.danhDauGuiChuaXacDinh(hienTai.plusMinutes(1), hienTai.plusMinutes(6));
        assertEquals(
            List.of("UNKNOWN"),
            truyVan.queryForList(
                "SELECT trang_thai FROM LICH_SU_GUI_HOA_DON WHERE don_hang_id=?",
                String.class,
                don.maSo()
            )
        );
        assertNull(kho.batDauGuiHoaDon(don.ma(), hienTai.plusMinutes(7)));
    }

    @Test
    void phongConSuatSaiTrangThaiVanDuocBaoVeVaLuuTruSauKhiHuy() {
        var gio = taoGioGheKiemThu();
        String admin = "archive-" + UUID.randomUUID() + "@example.test";
        taoNguoiDung(admin, "QUAN_TRI");
        long phong = truyVan.queryForObject(
            "SELECT phong_id FROM SUAT_CHIEU WHERE suat_chieu_id=?", Long.class, gio.maSuatChieu()
        );
        truyVan.update("UPDATE SUAT_CHIEU SET trang_thai='DA_CHIEU' WHERE suat_chieu_id=?", gio.maSuatChieu());
        assertEquals(409, assertThrows(org.springframework.web.server.ResponseStatusException.class,
            () -> quanLyPhong.xoaPhong(phong, admin)).getStatusCode().value());

        huySuat.huy(gio.maSuatChieu(), "Hủy suất thử", true, admin);
        quanLyPhong.xoaPhong(phong, admin);
        String sql = "SELECT trang_thai FROM PHONG_CHIEU WHERE phong_id=?";
        assertEquals("DA_XOA", truyVan.queryForObject(sql, String.class, phong));
        quanLyPhong.khoiPhucPhong(phong, admin);
        assertEquals("NGUNG_HOAT_DONG", truyVan.queryForObject(sql, String.class, phong));
        assertEquals("HUY", truyVan.queryForObject(
            "SELECT trang_thai FROM SUAT_CHIEU WHERE phong_id=?", String.class, phong
        ));
        assertEquals(1, quanLyPhong.dsGhe(phong, admin).size());
    }

    @Test
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    void suCoPhongKhongLamMatLichSuVaChanThanhToanMuon() {
        String quanTri = "suco-" + UUID.randomUUID() + "@example.test";
        taoNguoiDung(quanTri, "QUAN_TRI");
        var gio = taoGioGheKiemThu();
        var phongKhac = taoGioGheKiemThu();
        var don = dichVuDonHang.taoDonKhach(gio, "phien-" + UUID.randomUUID());
        long ma = gio.maSuatChieu();
        long phong = truyVan.queryForObject("SELECT phong_id FROM SUAT_CHIEU WHERE suat_chieu_id=?", Long.class, ma);
        long phim = truyVan.queryForObject("SELECT phim_id FROM SUAT_CHIEU WHERE suat_chieu_id=?", Long.class, ma);
        var yeuCau = new DanhMucQuanTri.YeuCauSuatChieu(phim, phong,
            OffsetDateTime.now(dongHo).plusHours(6).withNano(0), new BigDecimal("80000"), "SAP_CHIEU");
        long sau = quanLy.luuSuatChieu(null, yeuCau, quanTri).maSo();
        quanLyPhong.tamNgung(phong, "Mất điện", true, quanTri);
        assertEquals(2, quanLyPhong.xemSuCo(phong, quanTri).cacSuat().size());
        assertThrows(org.springframework.web.server.ResponseStatusException.class,
            () -> quanLyPhong.moLai(phong, true, java.util.List.of(),  quanTri));
        assertThrows(org.springframework.web.server.ResponseStatusException.class,
            () -> quanLy.luuSuatChieu(null, yeuCau, quanTri));
        var ketQua = quanLyPhong.dungCacSuat(phong, List.of(ma, phongKhac.maSuatChieu(), sau), "Mất điện", quanTri);
        assertEquals(List.of(true,false,true), ketQua.stream().map(k -> k.thanhCong()).toList());
        assertTrue(quanLyPhong.xemSuCo(phong, quanTri).tamNgung());
        assertFalse(huySuat.xemTruoc(phongKhac.maSuatChieu(), quanTri).daGhiNhanHuy());
        long giaoDich = java.util.concurrent.ThreadLocalRandom.current().nextLong(1, Long.MAX_VALUE);
        for (int i = 0; i < 2; i++) assertFalse(dichVuThanhToan.xacNhanSePay(don.ma(), giaoDich, don.tongTien()));
        assertEquals(1, truyVan.queryForObject("SELECT COUNT(*) FROM SEPAY_DOI_SOAT WHERE sepay_id=?", Integer.class, giaoDich));
        assertEquals(0, truyVan.queryForObject("SELECT COUNT(*) FROM YEU_CAU_HOAN_TIEN WHERE don_hang_id=?", Integer.class, don.maSo()));
        quanLyPhong.moLai(phong, true, java.util.List.of(),  quanTri);
        assertFalse(quanLyPhong.xemSuCo(phong, quanTri).tamNgung());
        assertTrue(quanLy.luuSuatChieu(null, yeuCau, quanTri).maSo() != sau);
        assertTrue(huySuat.xemTruoc(ma, quanTri).daGhiNhanHuy());
    }

    @Test
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    void haiQuanTriCungDungSuat() throws Exception {
        String dau = "dau-" + UUID.randomUUID() + "@example.test", sau = "sau-" + UUID.randomUUID() + "@example.test";
        taoNguoiDung(dau, "QUAN_TRI");
        taoNguoiDung(sau, "QUAN_TRI");
        var gio = taoGioGheKiemThu();
        var don = dichVuDonHang.taoDonKhach(gio, "phien-" + UUID.randomUUID());
        assertTrue(dichVuThanhToan.xacNhanSePay(don.ma(),
            java.util.concurrent.ThreadLocalRandom.current().nextLong(1, Long.MAX_VALUE), don.tongTien()));
        var lan = new java.util.concurrent.atomic.AtomicInteger();
        chayDongThoi(() -> huySuat.dungKhanCap(gio.maSuatChieu(), "Sự cố loa", true, lan.getAndIncrement() == 0 ? dau : sau));
        assertEquals(1, truyVan.queryForObject("SELECT COUNT(*) FROM YEU_CAU_HOAN_TIEN WHERE don_hang_id=?", Integer.class, don.maSo()));
        assertEquals(1, truyVan.queryForObject("SELECT COUNT(*) FROM THONG_BAO_DON_HANG WHERE don_hang_id=? AND loai='HUY_SUAT'", Integer.class, don.maSo()));
    }

    @org.junit.jupiter.params.ParameterizedTest
    @org.junit.jupiter.params.provider.ValueSource(booleans = {false,true})
    void donNhieuSuatChiXuLyPhanBiDung(boolean daTra) {
        String quanTri = "honhop-" + UUID.randomUUID() + "@example.test";
        taoNguoiDung(quanTri, "QUAN_TRI");
        var dau = taoGioGheKiemThu();
        var sau = taoGioGheKiemThu();
        var don = dichVuDonHang.taoDonKhach(dau, "phien-" + UUID.randomUUID());
        // Mô phỏng đơn cũ có hai suất bằng hai ghế thực trong giao dịch kiểm thử.
        truyVan.update("""
            INSERT INTO VE(don_hang_id,suat_chieu_id,ghe_id,phong_id,ma_ve,don_gia,trang_thai)
            SELECT ?,?,ghe_id,phong_id,?,80000,'CHO_THANH_TOAN' FROM GHE WHERE ghe_id=?
            """, don.maSo(), sau.maSuatChieu(), "VE" + UUID.randomUUID().toString().substring(0,20), sau.dsMaGhe().get(0));
        truyVan.update("UPDATE DON_HANG SET tong_tien=160000 WHERE don_hang_id=?",don.maSo());
        if (daTra) assertTrue(dichVuThanhToan.xacNhanSePay(don.ma(),
            java.util.concurrent.ThreadLocalRandom.current().nextLong(1, Long.MAX_VALUE), new BigDecimal("160000")));
        var huy = huySuat.dungKhanCap(dau.maSuatChieu(),"Sự cố",true,quanTri);
        assertEquals(daTra ? 1 : 0, huy.yeuCauHoan().size());
        assertEquals(daTra ? "DA_THANH_TOAN" : "CHO_THANH_TOAN",truyVan.queryForObject(
            "SELECT trang_thai FROM VE WHERE suat_chieu_id=?",String.class,sau.maSuatChieu()));
        if (!daTra) {
            assertFalse(new KhoDonHang(truyVan).coTheThanhToan(don.maSo(),LocalDateTime.now(dongHo)));
            return;
        }
        huySuat.dungKhanCap(sau.maSuatChieu(),"Sự cố",true,quanTri);
        for (var ma : List.of(dau.maSuatChieu(),sau.maSuatChieu())) {
            long maHoan = truyVan.queryForObject("SELECT yeu_cau_id FROM YEU_CAU_HOAN_TIEN WHERE suat_chieu_id=?",Long.class,ma);
            var chiTiet = hoanTien.chuanBi(maHoan,quanTri);
            assertEquals(1,chiTiet.dichVu().size());
            assertEquals(0,new BigDecimal("80000").compareTo(chiTiet.yeuCau().canHoan()));
        }
    }

    @Test
    void luuVaDocLaiSoDoGheHonHop() {
        String quanTri = "ghe-" + UUID.randomUUID() + "@example.test";
        taoNguoiDung(quanTri,"QUAN_TRI");
        long phong = quanLyPhong.luuPhong(null, new com.cinesnack.catalog.dto.QuanLyPhong.YeuCauPhong(
            "P-" + UUID.randomUUID(),"2D","HOAT_DONG"), quanTri);
        var soDo = new com.cinesnack.catalog.dto.QuanLyPhong.YeuCauSoDo(1,6,null,
            List.of(List.of("THUONG","VIP","LOI_DI","THUONG","COUPLE","COUPLE")));
        quanLyPhong.taoSoDoGhe(phong,soDo,quanTri);
        var ghe = quanLyPhong.dsGhe(phong,quanTri);
        assertEquals(List.of("A1","A2","A4","A5","A6"),ghe.stream().map(o -> o.ma()).toList());
        assertEquals(List.of("THUONG","VIP","THUONG","COUPLE","COUPLE"),ghe.stream().map(o -> o.loai()).toList());
        assertThrows(org.springframework.web.server.ResponseStatusException.class,
            () -> quanLyPhong.taoSoDoGhe(phong,soDo,quanTri));
    }

    private YeuCauTaoDon taoGioGheKiemThu() {
        String hauTo = UUID.randomUUID().toString();
        String quanTri = "race-" + hauTo + "@example.test";
        taoNguoiDung(quanTri, "QUAN_TRI");
        long phong = TienIchSql.themVaLayMa(
            truyVan,
            "INSERT INTO PHONG_CHIEU(ten_phong,loai_phong,trang_thai) OUTPUT INSERTED.phong_id VALUES(?,'2D','HOAT_DONG')",
            "Race-" + hauTo
        );
        long ghe = TienIchSql.themVaLayMa(
            truyVan,
            "INSERT INTO GHE(phong_id,ma_ghe,loai_ghe,trang_thai) OUTPUT INSERTED.ghe_id VALUES(?,'A1','THUONG','HOAT_DONG')",
            phong
        );
        var phim = quanLy.luuPhim(
            null,
            new DanhMucQuanTri.YeuCauPhim(
                "Race " + hauTo,
                "Hành động",
                "Kiểm thử",
                "Kiểm thử",
                90,
                "T13",
                "",
                "DANG_CHIEU",
                null,
                null,
                "2D"
            ),
            quanTri
        );
        var suat = quanLy.luuSuatChieu(
            null,
            new DanhMucQuanTri.YeuCauSuatChieu(
                phim.maSo(),
                phong,
                OffsetDateTime.now(dongHo).plusHours(3).withNano(0),
                new BigDecimal("80000"),
                "SAP_CHIEU"
            ),
            quanTri
        );
        return new YeuCauTaoDon(
            "race@example.test",
            suat.maSo(),
            List.of(ghe),
            List.of(),
            List.of()
        , null, java.util.UUID.randomUUID().toString());
    }

    @Test
    void thanhVienTaiQuayTichLuySauThuTienVaKhongCongTrung() {
        String hauTo = UUID.randomUUID().toString();
        String nhanVien = "quay-" + hauTo + "@example.test";
        String email = "member-" + hauTo + "@example.test";
        taoNguoiDung(nhanVien, "NHAN_VIEN");
        taoNguoiDung(email, "KHACH_HANG");
        long khach = truyVan.queryForObject(
            "SELECT nguoi_dung_id FROM NGUOI_DUNG WHERE email=?", Long.class, email);
        long sanPham = TienIchSql.themVaLayMa(truyVan,
            "INSERT INTO SAN_PHAM(ten_san_pham,loai_san_pham,gia_ban,trang_thai) OUTPUT INSERTED.san_pham_id VALUES(?,'BAP',100000,'HOAT_DONG')",
            "Thành viên " + hauTo);
        var yeuCau = new YeuCauTaoDon(email, null, List.of(),
            List.of(new YeuCauTaoDon.LuaChonSanPham(sanPham, 1)), List.of(),
            null, UUID.randomUUID().toString(), khach);
        var kho = new KhoDonHang(truyVan);
        var don = dichVuDonHang.taoDonTaiQuay(yeuCau, nhanVien);
        assertEquals(khach, don.maNguoiDung());
        assertTrue(kho.laDonTaiQuay(don.maSo()));
        assertEquals(0, kho.layHangThanhVien(khach).tongChiTieu().signum());
        assertEquals(don.ma(), dichVuDonHang.taoDonTaiQuay(yeuCau, nhanVien).ma());
        var thu = dichVuThanhToan.thanhToanTaiQuay(don.ma(), don.tongTien().add(BigDecimal.TEN), nhanVien);
        var lap = dichVuThanhToan.thanhToanTaiQuay(don.ma(), don.tongTien(), nhanVien);
        assertEquals(thu.giaoDich().maSo(), lap.giaoDich().maSo());
        assertEquals(0, don.tongTien().compareTo(kho.layHangThanhVien(khach).tongChiTieu()));
        assertTrue(dichVuDonHang.layDanhSach(email, 0, 20).stream().anyMatch(d -> d.ma().equals(don.ma())));
        // Nhập email nhận vé nhưng không chọn thành viên không được tự nhận chủ đơn.
        var vangLai = new YeuCauTaoDon(email, null, List.of(), yeuCau.dsBapNuoc(),
            List.of(), null, UUID.randomUUID().toString());
        var donVangLai = dichVuDonHang.taoDonTaiQuay(vangLai, nhanVien);
        assertNull(donVangLai.maNguoiDung());
        dichVuThanhToan.thanhToanTaiQuay(donVangLai.ma(), donVangLai.tongTien(), nhanVien);
        assertEquals(0, don.tongTien().compareTo(kho.layHangThanhVien(khach).tongChiTieu()));
    }

    private void taoNguoiDung(String thuDienTu, String vaiTro) {
        truyVan.update(
            """
            INSERT INTO NGUOI_DUNG(ho_ten, email, mat_khau_hash, vai_tro, trang_thai)
            VALUES (N'Tài khoản kiểm thử', ?, 'unused-test-hash', ?, 'HOAT_DONG')
            """,
            thuDienTu,
            vaiTro
        );
    }
}
