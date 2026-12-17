package com.cinesnack.service;

import static org.junit.jupiter.api.Assertions.*;

import com.cinesnack.account.repository.UserRepository;
import com.cinesnack.account.service.UserService;
import com.cinesnack.booking.dto.CreateOrderRequest;
import com.cinesnack.booking.repository.OrderRepository;
import com.cinesnack.booking.service.OrderService;
import com.cinesnack.catalog.dto.AdminCatalog;
import com.cinesnack.catalog.repository.AdminMovieRepository;
import com.cinesnack.catalog.repository.AdminShowtimeRepository;
import com.cinesnack.catalog.repository.BookingCatalogRepository;
import com.cinesnack.catalog.service.AdminCatalogService;
import com.cinesnack.common.support.Sql;
import com.cinesnack.invoice.repository.InvoiceRepository;
import com.cinesnack.invoice.service.InvoiceService;
import com.cinesnack.payment.repository.PaymentRepository;
import com.cinesnack.payment.service.PaymentService;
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
@SpringJUnitConfig(SqlServerPaymentIT.Config.class)
@org.springframework.test.context.TestPropertySource(properties = "payment.qr.account-no=0000000001")
@EnabledIfEnvironmentVariable(named = "CINESNACK_TEST_DB_URL", matches = ".+")
@Transactional
class SqlServerPaymentIT {

    @Configuration
    @EnableTransactionManagement
    @Import({
            com.cinesnack.catalog.repository.KhoBaoCaoVanHanh.class,
            com.cinesnack.catalog.service.DichVuBaoCaoVanHanh.class,
            com.cinesnack.catalog.repository.AdminSnackRepository.class,
            com.cinesnack.catalog.repository.KhoThanhPhanCombo.class,
            com.cinesnack.catalog.service.AdminSnackService.class,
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
            OrderService.class,
            com.cinesnack.booking.security.GuestOrderTokenService.class,
            com.cinesnack.discount.DiscountRepository.class,
            PaymentService.class,
            InvoiceService.class,
            UserService.class,
            OrderRepository.class,
            com.cinesnack.booking.repository.OrderTicketRepository.class,
            com.cinesnack.booking.repository.OrderSnackRepository.class,
            com.cinesnack.booking.service.OrderPricingService.class,
            com.cinesnack.booking.service.OrderQueryService.class,
            com.cinesnack.booking.service.SnackPickupService.class,
            com.cinesnack.payment.service.PaymentCompletionService.class,
            com.cinesnack.payment.service.SepayPaymentService.class,
            BookingCatalogRepository.class,
            PaymentRepository.class,
            InvoiceRepository.class,
            UserRepository.class,
            AdminMovieRepository.class,
            AdminShowtimeRepository.class,
            AdminCatalogService.class,
            com.cinesnack.catalog.service.TheaterPolicyService.class,
            com.cinesnack.catalog.repository.TheaterPolicyRepository.class,
            com.cinesnack.booking.service.TicketCheckInService.class,
            com.cinesnack.booking.repository.TicketCheckInRepository.class,
            com.cinesnack.catalog.service.ShowtimeCancellationService.class,
            com.cinesnack.catalog.repository.ShowtimeCancellationRepository.class,
            com.cinesnack.payment.service.SepayReviewService.class,
            com.cinesnack.payment.repository.SepayReviewRepository.class,
    })
    static class Config {

        @Bean
        org.springframework.security.crypto.password.PasswordEncoder boMaHoa() {
            return new org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder(4);
        }

        @Bean
        DataSource nguonDuLieu() {
            return new DriverManagerDataSource(
                    System.getenv("CINESNACK_TEST_DB_URL"),
                    System.getenv("CINESNACK_TEST_DB_USER"),
                    System.getenv("CINESNACK_TEST_DB_PASSWORD"));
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

    @Autowired
    OrderService dichVuDonHang;

    @Autowired
    PaymentService dichVuThanhToan;

    @Autowired
    InvoiceService dichVuHoaDon;

    @Autowired
    Clock dongHo;

    @Autowired
    AdminCatalogService quanLy;

    @Autowired
    com.cinesnack.booking.service.TicketCheckInService inVe;
    @Autowired
    com.cinesnack.catalog.service.ShowtimeCancellationService huySuat;
    @Autowired
    com.cinesnack.payment.service.SepayReviewService doiSoat;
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
    com.cinesnack.catalog.service.AdminSnackService danhMucBap;

    @Test
    void khoiPhucMatKhauLuuHashDungMotLanVaChanTaiKhoanKhoa() {
        String email = "reset-" + UUID.randomUUID() + "@example.test";
        taoNguoiDung(email, "KHACH_HANG");
        khoiPhuc.yeuCau("MAT_KHAU", email, null, "ip-" + UUID.randomUUID());
        String ma = truyVan.queryForObject("SELECT yeu_cau_id FROM YEU_CAU_KHOI_PHUC WHERE email=?", String.class,
                email);
        String token = com.cinesnack.account.service.DichVuKhoiPhuc.taoToken();
        khoKhoiPhuc.nhanQuyenGui(ma, com.cinesnack.account.service.DichVuKhoiPhuc.bam(token),
                LocalDateTime.now(dongHo).withNano(0));
        assertNotEquals(token, truyVan.queryForObject("SELECT token_hash FROM YEU_CAU_KHOI_PHUC WHERE yeu_cau_id=?",
                String.class, ma));
        khoiPhuc.datLaiMatKhau(token, "MatKhauMoi123");
        String hash = truyVan.queryForObject("SELECT mat_khau_hash FROM NGUOI_DUNG WHERE email=?", String.class, email);
        assertTrue(
                new org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder().matches("MatKhauMoi123", hash));
        assertThrows(org.springframework.web.server.ResponseStatusException.class,
                () -> khoiPhuc.datLaiMatKhau(token, "KhongDuocLap123"));
    }

    @Test
    void khoiPhucDonKhachKhongGiaHanGheVaTokenHetHanKhongDuocDung() {
        var don = dichVuDonHang.taoDonKhach(taoGioGheKiemThu());
        khoiPhuc.yeuCau("DON_KHACH", don.thuDienTu(), don.ma(), "ip-" + UUID.randomUUID());
        String ma = truyVan.queryForObject("SELECT yeu_cau_id FROM YEU_CAU_KHOI_PHUC WHERE don_hang_id=?", String.class,
                don.maSo());
        String token = com.cinesnack.account.service.DichVuKhoiPhuc.taoToken();
        khoKhoiPhuc.nhanQuyenGui(ma, com.cinesnack.account.service.DichVuKhoiPhuc.bam(token),
                LocalDateTime.now(dongHo).withNano(0));
        var phucHoi = khoiPhuc.khoiPhucDon(token);
        assertEquals(don.maSo(), phucHoi.maSo());
        assertEquals(don.hetHanLuc(), phucHoi.hetHanLuc());
        assertThrows(org.springframework.web.server.ResponseStatusException.class, () -> khoiPhuc.khoiPhucDon(token));
    }

    @Test
    void comboDaMuaGiuSnapshotKeCaKhiDoiTenSanPham() {
        var bap = danhMucBap.taoMatHang(true, "Tên bắp lúc mua", "BAP", new BigDecimal("10000"), "HOAT_DONG");
        var combo = danhMucBap.taoMatHang(false, "Combo snapshot", null, new BigDecimal("18000"), "NGUNG_HOAT_DONG");
        var phan = new com.cinesnack.catalog.repository.KhoThanhPhanCombo.ThanhPhan(bap.id(), null, 2, null);
        danhMucBap.luuThanhPhan(combo.id(), List.of(phan));
        danhMucBap.capNhatMatHang(false, combo.id(), null, null, combo.price(), "HOAT_DONG");
        var don = dichVuDonHang.taoDonKhach(new CreateOrderRequest("snapshot@example.test", null, List.of(), List.of(),
                List.of(new CreateOrderRequest.ComboChoice(combo.id(), 1))));
        danhMucBap.capNhatMatHang(true, bap.id(), "Tên mới sau mua", null, bap.price(), "HOAT_DONG");
        String snapshot = truyVan.queryForObject(
                "SELECT thanh_phan_luc_mua FROM CHI_TIET_HOA_DON_BONG_NUOC WHERE don_hang_id=?", String.class,
                don.maSo());
        assertTrue(snapshot.contains("Tên bắp lúc mua"));
        assertFalse(snapshot.contains("Tên mới sau mua"));
        assertTrue(dichVuDonHang.layChiTietKhach(don.ma(), Set.of(don.ma())).snacks().get(0).thanhPhanLucMua()
                .contains("Tên bắp lúc mua"));
        assertThrows(org.springframework.web.server.ResponseStatusException.class,
                () -> danhMucBap.luuThanhPhan(combo.id(), List.of(phan)));
    }

    @Test
    void gioiHanTheoEmailVaKhongGanTaiKhoanKhongTonTai() {
        String email = "missing-" + UUID.randomUUID() + "@example.test", ip = "ip-" + UUID.randomUUID();
        for (int i = 0; i < 5; i++)
            khoiPhuc.yeuCau("MAT_KHAU", email, null, ip);
        assertEquals(3,
                truyVan.queryForObject("SELECT COUNT(*) FROM YEU_CAU_KHOI_PHUC WHERE email=?", Integer.class, email));
        assertEquals(0,
                truyVan.queryForObject(
                        "SELECT COUNT(*) FROM YEU_CAU_KHOI_PHUC WHERE email=? AND nguoi_dung_id IS NOT NULL",
                        Integer.class, email));
    }

    @Test
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    void haiSessionDungCungTokenKhachChiMotLanDuocCapQuyen() throws Exception {
        var don = dichVuDonHang.taoDonKhach(taoGioGheKiemThu());
        khoiPhuc.yeuCau("DON_KHACH", don.thuDienTu(), don.ma(), "ip-" + UUID.randomUUID());
        String ma = truyVan.queryForObject("SELECT yeu_cau_id FROM YEU_CAU_KHOI_PHUC WHERE don_hang_id=?", String.class,
                don.maSo());
        String token = com.cinesnack.account.service.DichVuKhoiPhuc.taoToken();
        khoKhoiPhuc.nhanQuyenGui(ma, com.cinesnack.account.service.DichVuKhoiPhuc.bam(token),
                LocalDateTime.now(dongHo).withNano(0));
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
        assertEquals(don.hetHanLuc(), truyVan.queryForObject("SELECT het_han_luc FROM DON_HANG WHERE don_hang_id=?",
                java.sql.Timestamp.class, don.maSo()).toLocalDateTime());
    }

    @Test
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    void adminXacMinhChungTuVaWebhookDenSauChiLienKetMotThanhToan() {
        String email = "manual-" + UUID.randomUUID() + "@example.test";
        taoNguoiDung(email, "QUAN_TRI");
        long quanTri = truyVan.queryForObject("SELECT nguoi_dung_id FROM NGUOI_DUNG WHERE email=?", Long.class, email);
        var don = dichVuDonHang.taoDonKhach(taoGioGheKiemThu());
        var gio = don.taoLuc();
        String maChungTu = UUID.randomUUID().toString();
        new com.cinesnack.payment.repository.KhoChungTuGiaoDich(truyVan).luu(
                new com.cinesnack.payment.repository.KhoChungTuGiaoDich.ChungTu(maChungTu, "chung-tu.pdf",
                        "application/pdf",
                        "%PDF-1.4\nKiem thu chung tu".getBytes(java.nio.charset.StandardCharsets.UTF_8), "a".repeat(64),
                        quanTri),
                gio);
        String thamChieu = "BANK-" + UUID.randomUUID();
        var yeuCau = new com.cinesnack.payment.dto.YeuCauXacMinhChuyenKhoan(thamChieu, don.tongTien(),
                "0000000001", gio, maChungTu, "Đã đối chiếu sao kê và mã đơn thực tế", true);
        var thanhToan = xacMinhChuyenKhoan.xacNhan(don.ma(), yeuCau, email);
        assertEquals(thanhToan.maSo(), xacMinhChuyenKhoan.xacNhan(don.ma(), yeuCau, email).maSo());
        long maSePay = java.util.concurrent.ThreadLocalRandom.current().nextLong(1, Long.MAX_VALUE - 5);
        var bangChung = new com.cinesnack.payment.repository.KhoGiaoDichNganHang.BangChungSePay(maSePay,
                don.ma(), thamChieu, "0000000001", don.tongTien(), gio, "{\"referenceCode\":\"" + thamChieu + "\"}",
                "b".repeat(64), null);
        assertTrue(tiepNhanSePay.nhan(bangChung, null));
        assertTrue(tiepNhanSePay.nhan(bangChung, null));
        kiemTraChiMotLanPhatHanh(don.maSo());
        assertEquals(thanhToan.maSo(), truyVan
                .queryForObject("SELECT thanh_toan_id FROM SEPAY_GIAO_DICH WHERE sepay_id=?", Long.class, maSePay));
        assertEquals(0,
                truyVan.queryForObject("SELECT COUNT(*) FROM SEPAY_DOI_SOAT WHERE sepay_id=?", Integer.class, maSePay));
        assertEquals(1, truyVan.queryForObject(
                "SELECT COUNT(*) FROM NHAT_KY_QUAN_TRI WHERE hanh_dong='XAC_MINH_CHUYEN_KHOAN' AND ma_doi_tuong=?",
                Integer.class, don.ma()));
        var donKhac = dichVuDonHang.taoDonKhach(taoGioGheKiemThu());
        var chungTuDaDung = new com.cinesnack.payment.dto.YeuCauXacMinhChuyenKhoan("OTHER-" + UUID.randomUUID(),
                donKhac.tongTien(),
                "0000000001", donKhac.taoLuc(), maChungTu, "Đã xác minh nhưng thử dùng lại chứng từ", true);
        assertEquals(409, assertThrows(org.springframework.web.server.ResponseStatusException.class,
                () -> xacMinhChuyenKhoan.xacNhan(donKhac.ma(), chungTuDaDung, email)).getStatusCode().value());
        assertEquals(0, truyVan.queryForObject("SELECT COUNT(*) FROM THANH_TOAN WHERE don_hang_id=?", Integer.class,
                donKhac.maSo()));
        assertEquals("CHO_THANH_TOAN", truyVan.queryForObject("SELECT trang_thai FROM DON_HANG WHERE don_hang_id=?",
                String.class, donKhac.maSo()));
    }

    @Test
    void huySuatGiuHoaDonVaTienThuChiTaoYeuCauHoan() {
        String hauTo = UUID.randomUUID().toString();
        String admin = "cancel-admin-" + hauTo + "@example.test";
        String staff = "cancel-staff-" + hauTo + "@example.test";
        taoNguoiDung(admin, "QUAN_TRI");
        taoNguoiDung(staff, "NHAN_VIEN");
        long phong = Sql.themVaLayMa(truyVan,
                "INSERT INTO PHONG_CHIEU(ten_phong,loai_phong,trang_thai) OUTPUT INSERTED.phong_id VALUES(?,'2D','HOAT_DONG')",
                "Cancel-" + hauTo);
        long gheTra = Sql.themVaLayMa(truyVan,
                "INSERT INTO GHE(phong_id,ma_ghe,loai_ghe,trang_thai) OUTPUT INSERTED.ghe_id VALUES(?,'A1','THUONG','HOAT_DONG')",
                phong);
        long gheGiu = Sql.themVaLayMa(truyVan,
                "INSERT INTO GHE(phong_id,ma_ghe,loai_ghe,trang_thai) OUTPUT INSERTED.ghe_id VALUES(?,'A2','THUONG','HOAT_DONG')",
                phong);
        var phim = quanLy.luuPhim(null, new AdminCatalog.MovieRequest("Cancel " + hauTo, "Hành động", "Nội dung",
                "Diễn viên", 90, "T13", "", "DANG_CHIEU", null, null, "2D"), admin);
        var suat = quanLy.luuSuatChieu(null, new AdminCatalog.ShowRequest(phim.maSo(), phong,
                OffsetDateTime.now(dongHo).plusHours(3).withNano(0), new BigDecimal("80000"), "SAP_CHIEU"), admin);
        var tra = dichVuDonHang.taoDonTaiQuay(
                new CreateOrderRequest("cancel-paid@example.test", suat.maSo(), List.of(gheTra), List.of(), List.of()),
                staff);
        var giu = dichVuDonHang.taoDonKhach(
                new CreateOrderRequest("cancel-held@example.test", suat.maSo(), List.of(gheGiu), List.of(), List.of()));
        var bienLai = dichVuThanhToan.thanhToanTaiQuay(tra.ma(), new BigDecimal("100000"), staff);
        assertNotNull(bienLai.giaoDich().nhanVienThanhToanId());
        assertEquals(0, bienLai.giaoDich().tienThua().compareTo(new BigDecimal("20000")));
        var xem = huySuat.xemTruoc(suat.maSo(), admin);
        assertEquals(1, xem.paidOrders());
        assertEquals(1, xem.heldTickets());
        var ketQua = huySuat.huy(suat.maSo(), "Mất điện", true, admin);
        assertTrue(ketQua.cancellationRecorded());
        assertEquals("HUY", ketQua.status());
        assertEquals(1, ketQua.refunds().size());
        assertEquals("CHO_XU_LY", ketQua.refunds().get(0).status());
        assertEquals(0, ketQua.refunds().get(0).maximumAmount().compareTo(tra.tongTien()));
        assertFalse(ketQua.refunds().get(0).manualReview());
        huySuat.huy(suat.maSo(), "Gửi lại", true, admin);
        assertEquals(1, truyVan.queryForObject("SELECT COUNT(*) FROM YEU_CAU_HOAN_TIEN WHERE suat_chieu_id=?",
                Integer.class, suat.maSo()));
        assertEquals("DA_THANH_TOAN", truyVan.queryForObject("SELECT trang_thai FROM DON_HANG WHERE don_hang_id=?",
                String.class, tra.maSo()));
        assertEquals("HUY", truyVan.queryForObject("SELECT trang_thai FROM DON_HANG WHERE don_hang_id=?", String.class,
                giu.maSo()));
        assertEquals(0, truyVan.queryForObject("SELECT COUNT(*) FROM VE WHERE suat_chieu_id=? AND trang_thai<>'HUY'",
                Integer.class, suat.maSo()));
        assertEquals(1,
                truyVan.queryForObject(
                        "SELECT COUNT(*) FROM HOA_DON_VE WHERE don_hang_id=? AND trang_thai='DA_THANH_TOAN'",
                        Integer.class, tra.maSo()));
        assertFalse(dichVuThanhToan.xacNhanSePay(giu.ma(), 991234567L, new BigDecimal("80000")));
        long maHoan = truyVan.queryForObject("SELECT yeu_cau_id FROM YEU_CAU_HOAN_TIEN WHERE don_hang_id=?", Long.class,
                tra.maSo());
        var chuanBi = hoanTien.chuanBi(maHoan, admin);
        assertEquals(0, tra.tongTien().compareTo(chuanBi.yeuCau().canHoan()));
        var chungTu = taiChungTuKiemThu(admin);
        var xacNhan = new com.cinesnack.payment.service.DichVuHoanTien.XacNhan(chungTu, "REF-" + UUID.randomUUID(),
                tra.tongTien(), "Đã đối chiếu hoàn đủ tiền do hủy suất", true, true);
        assertEquals("DA_HOAN_TIEN", hoanTien.xacNhan(maHoan, xacNhan, admin).yeuCau().trangThai());
        hoanTien.xacNhan(maHoan, xacNhan, admin);
        assertEquals(1,
                truyVan.queryForObject(
                        "SELECT COUNT(*) FROM NHAT_KY_QUAN_TRI WHERE hanh_dong='XAC_NHAN_HOAN_TIEN' AND ma_doi_tuong=?",
                        Integer.class, Long.toString(maHoan)));
        assertEquals(1, truyVan.queryForObject("SELECT COUNT(*) FROM THANH_TOAN WHERE don_hang_id=?", Integer.class,
                tra.maSo()));
        assertEquals(1,
                truyVan.queryForObject(
                        "SELECT COUNT(*) FROM THONG_BAO_DON_HANG WHERE don_hang_id=? AND loai='HOAN_TIEN'",
                        Integer.class, tra.maSo()));
    }

    private String taiChungTuKiemThu(String email) {
        long quanTri = truyVan.queryForObject("SELECT nguoi_dung_id FROM NGUOI_DUNG WHERE email=?", Long.class, email);
        String ma = UUID.randomUUID().toString();
        new com.cinesnack.payment.repository.KhoChungTuGiaoDich(truyVan).luu(
                new com.cinesnack.payment.repository.KhoChungTuGiaoDich.ChungTu(ma, "hoan.pdf", "application/pdf",
                        "%PDF-1.4\nChung tu kiem thu".getBytes(java.nio.charset.StandardCharsets.UTF_8), "c".repeat(64),
                        quanTri),
                LocalDateTime.now(dongHo).withNano(0));
        return ma;
    }

    @org.junit.jupiter.params.ParameterizedTest
    @org.junit.jupiter.params.provider.ValueSource(booleans = { false, true })
    void hoanTheoSnapshotVaDieuChinhChiTieuDoanhThuNhungGiuVoucher(boolean daNhanBap) {
        String hauTo = UUID.randomUUID().toString(), email = "refund-customer-" + hauTo + "@example.test";
        String admin = "refund-admin-" + hauTo + "@example.test", staff = "refund-staff-" + hauTo + "@example.test";
        taoNguoiDung(email, "KHACH_HANG");
        taoNguoiDung(admin, "QUAN_TRI");
        taoNguoiDung(staff, "NHAN_VIEN");
        var gio = taoGioGheKiemThu();
        long sanPham = Sql.themVaLayMa(truyVan,
                "INSERT INTO SAN_PHAM(ten_san_pham,loai_san_pham,gia_ban,trang_thai) OUTPUT INSERTED.san_pham_id VALUES(?,'BAP',20000,'HOAT_DONG')",
                "Refund " + hauTo);
        String voucher = hauTo.replace("-", "");
        var hienTai = LocalDateTime.now(dongHo);
        new com.cinesnack.discount.DiscountRepository(truyVan)
                .taoMaGiamGia(new com.cinesnack.discount.DiscountRepository.Settings(
                        voucher, "SO_TIEN", new BigDecimal("10000"), BigDecimal.ZERO, null, hienTai.minusHours(1),
                        hienTai.plusHours(1), 1));
        var don = dichVuDonHang.taoDonHang(new CreateOrderRequest(email, gio.maSuatChieu(), gio.dsMaGhe(),
                List.of(new CreateOrderRequest.SnackChoice(sanPham, 1)), List.of(), voucher,
                UUID.randomUUID().toString()), email);
        assertEquals(0, new BigDecimal("90000").compareTo(don.tongTien()));
        assertTrue(dichVuThanhToan.xacNhanSePay(don.ma(),
                java.util.concurrent.ThreadLocalRandom.current().nextLong(1, Long.MAX_VALUE), don.tongTien()));
        var ngayChieu = truyVan.queryForObject("SELECT CAST(bat_dau AS date) FROM SUAT_CHIEU WHERE suat_chieu_id=?",
                java.sql.Date.class, gio.maSuatChieu()).toLocalDate();
        long maPhim = truyVan.queryForObject("SELECT phim_id FROM SUAT_CHIEU WHERE suat_chieu_id=?", Long.class,
                gio.maSuatChieu());
        var baoCao = baoCaoVanHanh.xem(ngayChieu, ngayChieu, admin);
        var phimBaoCao = baoCao.phimBanChay().stream().filter(p -> p.ma() == maPhim).findFirst().orElseThrow();
        assertEquals(1, phimBaoCao.soVe());
        assertEquals(0, new BigDecimal("72000").compareTo(phimBaoCao.tienVeSauGiam()));
        var lapDay = baoCao.lapDay().stream().filter(p -> p.loai().equals("SUAT") && p.ma() == gio.maSuatChieu())
                .findFirst().orElseThrow();
        assertEquals(1L, lapDay.sucChua());
        assertEquals(0, new BigDecimal("100").compareTo(lapDay.tyLe()));
        long bap = truyVan.queryForObject("SELECT chi_tiet_id FROM CHI_TIET_HOA_DON_BONG_NUOC WHERE don_hang_id=?",
                Long.class, don.maSo());
        if (daNhanBap)
            dichVuDonHang.giaoBapNuoc(don.ma(), bap, staff);
        huySuat.huy(gio.maSuatChieu(), "Sự cố thiết bị chiếu", true, admin);
        long maHoan = truyVan.queryForObject("SELECT yeu_cau_id FROM YEU_CAU_HOAN_TIEN WHERE don_hang_id=?", Long.class,
                don.maSo());
        var chiTiet = hoanTien.chuanBi(maHoan, admin);
        var soTien = new BigDecimal(daNhanBap ? "72000" : "90000");
        assertEquals(daNhanBap, chiTiet.yeuCau().doiSoatRieng());
        assertEquals(0, soTien.compareTo(chiTiet.yeuCau().canHoan()));
        assertEquals(daNhanBap ? 1 : 2, chiTiet.dichVu().size());
        var khoBaoCao = new com.cinesnack.catalog.repository.AdminReportRepository(truyVan);
        var ngay = LocalDate.now(dongHo);
        var truoc = khoBaoCao.baoCaoNgay(ngay);
        var ketQua = hoanTien.xacNhan(maHoan,
                new com.cinesnack.payment.service.DichVuHoanTien.XacNhan(taiChungTuKiemThu(admin),
                        "REF-" + UUID.randomUUID(), soTien, "Đã xác minh tiền hoàn đúng phần dịch vụ bị hủy", true,
                        true),
                admin);
        assertEquals("DA_HOAN_TIEN", ketQua.yeuCau().trangThai());
        var sau = khoBaoCao.baoCaoNgay(ngay);
        assertEquals(0, truoc.totalRevenue().compareTo(sau.totalRevenue()));
        assertEquals(0, soTien.compareTo(sau.refundTotal().subtract(truoc.refundTotal())));
        assertEquals(0, soTien.compareTo(truoc.netRevenue().subtract(sau.netRevenue())));
        long khach = truyVan.queryForObject("SELECT nguoi_dung_id FROM NGUOI_DUNG WHERE email=?", Long.class, email);
        var hang = new OrderRepository(truyVan).layHangThanhVien(khach);
        assertEquals(0, new BigDecimal(daNhanBap ? "18000" : "0").compareTo(hang.tongChiTieu()));
        assertEquals(1,
                truyVan.queryForObject(
                        "SELECT COUNT(*) FROM DON_HANG WHERE ma_giam_gia=? AND trang_thai='DA_THANH_TOAN'",
                        Integer.class, voucher));
        assertEquals(daNhanBap ? "DA_NHAN" : "HUY", truyVan.queryForObject(
                "SELECT trang_thai_phuc_vu FROM CHI_TIET_HOA_DON_BONG_NUOC WHERE chi_tiet_id=?", String.class, bap));
    }

    @Test
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    void loiGhiAuditHoanTienRollbackTrangThaiVaThongBao() {
        String admin = "refund-rollback-" + UUID.randomUUID() + "@example.test";
        taoNguoiDung(admin, "QUAN_TRI");
        var gio = taoGioGheKiemThu();
        var don = dichVuDonHang.taoDonKhach(gio);
        dichVuThanhToan.xacNhanSePay(don.ma(),
                java.util.concurrent.ThreadLocalRandom.current().nextLong(1, Long.MAX_VALUE), don.tongTien());
        huySuat.huy(gio.maSuatChieu(), "Kiểm thử rollback hoàn", true, admin);
        long ma = truyVan.queryForObject("SELECT yeu_cau_id FROM YEU_CAU_HOAN_TIEN WHERE don_hang_id=?", Long.class,
                don.maSo());
        hoanTien.chuanBi(ma, admin);
        var xacNhan = new com.cinesnack.payment.service.DichVuHoanTien.XacNhan(taiChungTuKiemThu(admin),
                "REF-" + UUID.randomUUID(), don.tongTien(), "Đã xác minh giao dịch hoàn tiền kiểm thử", true, true);
        String rangBuoc = "CK_TEST_REFUND_" + UUID.randomUUID().toString().replace("-", "");
        truyVan.execute("ALTER TABLE NHAT_KY_QUAN_TRI ADD CONSTRAINT " + rangBuoc
                + " CHECK(NOT(hanh_dong='XAC_NHAN_HOAN_TIEN' AND ma_doi_tuong='" + ma + "'))");
        try {
            assertThrows(org.springframework.dao.DataIntegrityViolationException.class,
                    () -> hoanTien.xacNhan(ma, xacNhan, admin));
            assertEquals("CHO_XU_LY", truyVan
                    .queryForObject("SELECT trang_thai FROM YEU_CAU_HOAN_TIEN WHERE yeu_cau_id=?", String.class, ma));
            assertNull(truyVan.queryForObject("SELECT so_tien_da_hoan FROM YEU_CAU_HOAN_TIEN WHERE yeu_cau_id=?",
                    BigDecimal.class, ma));
            assertEquals(0,
                    truyVan.queryForObject(
                            "SELECT COUNT(*) FROM THONG_BAO_DON_HANG WHERE don_hang_id=? AND loai='HOAN_TIEN'",
                            Integer.class, don.maSo()));
        } finally {
            truyVan.execute("ALTER TABLE NHAT_KY_QUAN_TRI DROP CONSTRAINT " + rangBuoc);
        }
    }

    @BeforeEach
    void dungDatabaseVaTuyChonSqlServer() {
        String database = truyVan.queryForObject("SELECT DB_NAME()", String.class);
        assertTrue(
                database != null && database.matches("(?i)CineSnack_Test_[a-z0-9_]+"),
                "Chỉ chạy kiểm thử trên database có tiền tố CineSnack_Test_");
        truyVan.execute(
                "SET ANSI_NULLS ON; SET ANSI_PADDING ON; SET ANSI_WARNINGS ON; SET ARITHABORT ON; SET CONCAT_NULL_YIELDS_NULL ON; SET QUOTED_IDENTIFIER ON; SET NUMERIC_ROUNDABORT OFF;");
    }

    @Test
    void chuTrinhQuanTriKhachNhanVienGiuHoaDonVaLichSu() {
        String suffix = UUID.randomUUID().toString();
        String admin = "admin-" + suffix + "@example.com",
                staff = "staff-" + suffix + "@example.com";
        String guestEmail = "guest-" + suffix + "@example.com";
        taoNguoiDung(admin, "QUAN_TRI");
        taoNguoiDung(staff, "NHAN_VIEN");
        taoNguoiDung(guestEmail, "KHACH_HANG");
        long room = Sql.themVaLayMa(
                truyVan,
                "INSERT INTO PHONG_CHIEU(ten_phong,loai_phong,trang_thai) OUTPUT INSERTED.phong_id VALUES(?,'2D','HOAT_DONG')",
                "IT-" + suffix);
        long seat = Sql.themVaLayMa(
                truyVan,
                "INSERT INTO GHE(phong_id,ma_ghe,loai_ghe,trang_thai) OUTPUT INSERTED.ghe_id VALUES(?,'A1','THUONG','HOAT_DONG')",
                room);
        long product = Sql.themVaLayMa(
                truyVan,
                "INSERT INTO SAN_PHAM(ten_san_pham,loai_san_pham,gia_ban,trang_thai) OUTPUT INSERTED.san_pham_id VALUES(N'Bắp IT','BONG',59000,'HOAT_DONG')");
        var movieRequest = new AdminCatalog.MovieRequest(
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
                "2D");
        var movie = quanLy.luuPhim(null, movieRequest, admin);
        var startsAt = OffsetDateTime.now(dongHo).plusHours(3).withNano(0);
        var showRequest = new AdminCatalog.ShowRequest(
                movie.maSo(),
                room,
                startsAt,
                new BigDecimal("80000"),
                "SAP_CHIEU");
        var show = quanLy.luuSuatChieu(null, showRequest, admin);
        assertEquals(startsAt.plusMinutes(90), show.ketThuc());
        show = quanLy.luuSuatChieu(
                show.maSo(),
                new AdminCatalog.ShowRequest(
                        movie.maSo(),
                        room,
                        startsAt,
                        new BigDecimal("90000"),
                        "SAP_CHIEU"),
                admin);
        assertEquals(0, show.gia().compareTo(new BigDecimal("90000")));
        var discountCode = UUID.randomUUID().toString().replace("-", "");
        var now = LocalDateTime.now(dongHo);
        new com.cinesnack.discount.DiscountRepository(truyVan).taoMaGiamGia(
                new com.cinesnack.discount.DiscountRepository.Settings(discountCode, "PHAN_TRAM",
                        BigDecimal.TEN, BigDecimal.ZERO, null, now.minusHours(1), now.plusHours(1), 2));
        var order = dichVuDonHang.taoDonKhach(
                new CreateOrderRequest(
                        guestEmail,
                        show.maSo(),
                        List.of(seat),
                        List.of(new CreateOrderRequest.SnackChoice(product, 1)),
                        List.of(), discountCode));
        assertNull(order.maNguoiDung());
        assertEquals(0, order.tongTien().compareTo(new BigDecimal("134100")));
        var ownedCodes = Set.of(order.ma());
        var details = dichVuDonHang.layChiTietKhach(order.ma(), ownedCodes);
        assertEquals(movie.ten(), details.dsVe().get(0).tenPhim());
        assertEquals(
                0,
                truyVan.queryForObject(
                        "SELECT (SELECT COUNT(*) FROM HOA_DON_VE WHERE don_hang_id=?) + (SELECT COUNT(*) FROM HOA_DON_BONG_NUOC WHERE don_hang_id=?)",
                        Integer.class,
                        order.maSo(),
                        order.maSo()));
        assertTrue(
                dichVuDonHang
                        .layDanhSachQuanTri(staff, guestEmail, "", 0, 20)
                        .stream()
                        .anyMatch(o -> o.ma().equals(order.ma())));
        assertEquals(
                403,
                assertThrows(
                        org.springframework.web.server.ResponseStatusException.class,
                        () -> dichVuDonHang.layChiTiet(order.ma(), guestEmail))
                        .getStatusCode()
                        .value());
        assertEquals(
                403,
                assertThrows(
                        org.springframework.web.server.ResponseStatusException.class,
                        () -> dichVuDonHang.layChiTietKhach(order.ma(), Set.of()))
                        .getStatusCode()
                        .value());
        long showId = show.maSo();
        assertEquals(
                409,
                assertThrows(
                        org.springframework.web.server.ResponseStatusException.class,
                        () -> quanLy.xoaSuatChieu(showId, admin))
                        .getStatusCode()
                        .value());
        assertEquals(409, assertThrows(org.springframework.web.server.ResponseStatusException.class,
                () -> dichVuThanhToan.thanhToanTaiQuay(order.ma(), new BigDecimal("150000"), staff)).getStatusCode()
                .value());
        long maSePay = java.util.concurrent.ThreadLocalRandom.current().nextLong(1, Long.MAX_VALUE);
        assertTrue(dichVuThanhToan.xacNhanSePay(order.ma(), maSePay, order.tongTien()));
        assertTrue(dichVuThanhToan.xacNhanSePay(order.ma(), maSePay, order.tongTien()));
        assertEquals(1, truyVan.queryForObject("SELECT COUNT(*) FROM THANH_TOAN WHERE don_hang_id=?", Integer.class,
                order.maSo()));
        String maVe = dichVuDonHang.layChiTietKhach(order.ma(), ownedCodes).dsVe().get(0).ma();
        String maIn = UUID.randomUUID().toString();
        inVe.phatHanhVe(maVe, staff, null, maIn);
        inVe.phatHanhVe(maVe, staff, null, maIn);
        var lucInDau = truyVan.queryForObject("SELECT in_ve_luc FROM VE WHERE ma_ve=?", java.sql.Timestamp.class, maVe);
        inVe.phatHanhVe(maVe, staff, "Het giay", UUID.randomUUID().toString());
        assertEquals(2,
                truyVan.queryForObject(
                        "SELECT COUNT(*) FROM LICH_SU_IN_VE h JOIN VE v ON v.ve_id=h.ve_id WHERE v.ma_ve=?",
                        Integer.class, maVe));
        assertEquals(lucInDau,
                truyVan.queryForObject("SELECT in_ve_luc FROM VE WHERE ma_ve=?", java.sql.Timestamp.class, maVe));
        var invoices = dichVuHoaDon.layHoaDonKhach(order.ma(), ownedCodes);
        assertEquals(2, invoices.size());
        assertEquals(0, invoices.stream().map(com.cinesnack.invoice.entity.Invoice::tongTien)
                .reduce(BigDecimal.ZERO, BigDecimal::add).compareTo(order.tongTien()));
        for (var invoice : invoices) {
            var lineTotal = invoice.dsDong().stream().map(line -> line.donGia().multiply(
                    BigDecimal.valueOf(line.soLuong()))).reduce(BigDecimal.ZERO, BigDecimal::add);
            assertEquals(0, invoice.tongTien().compareTo(lineTotal));
        }
        assertEquals(409, assertThrows(org.springframework.web.server.ResponseStatusException.class,
                () -> quanLy.xoaPhim(movie.maSo(), admin)).getStatusCode().value());
        assertEquals("DANG_CHIEU", quanLy.dsPhim(admin, 0, 100).stream()
                .filter(m -> m.maSo() == movie.maSo()).findFirst().orElseThrow().trangThai());
        // Only archive after service obligations have ended; retain invoices and
        // history.
        truyVan.update(
                "UPDATE SUAT_CHIEU SET bat_dau=DATEADD(DAY,-1,bat_dau),ket_thuc=DATEADD(DAY,-1,ket_thuc) WHERE suat_chieu_id=?",
                showId);
        quanLy.xoaPhim(movie.maSo(), admin);
        assertEquals(
                "NGUNG_CHIEU",
                quanLy
                        .dsPhim(admin, 0, 100)
                        .stream()
                        .filter(m -> m.maSo() == movie.maSo())
                        .findFirst()
                        .orElseThrow()
                        .trangThai());
        assertEquals(
                invoices,
                dichVuHoaDon.layHoaDonKhach(order.ma(), ownedCodes));
        var unused = quanLy.luuPhim(null, movieRequest, admin);
        var unusedShow = quanLy.luuSuatChieu(
                null,
                new AdminCatalog.ShowRequest(
                        unused.maSo(),
                        room,
                        startsAt.plusHours(3),
                        new BigDecimal("75000"),
                        "SAP_CHIEU"),
                admin);
        quanLy.xoaSuatChieu(unusedShow.maSo(), admin);
        quanLy.xoaPhim(unused.maSo(), admin);
        assertTrue(
                quanLy
                        .dsPhim(admin, 0, 100)
                        .stream()
                        .noneMatch(m -> m.maSo() == unused.maSo()));
    }

    @Test
    void thuTienMotLanVaGiuNguyenHoaDon() {
        String hauTo = UUID.randomUUID().toString();
        String khachHang = "customer-" + hauTo + "@example.com";
        String nhanVien = "staff-" + hauTo + "@example.com";
        taoNguoiDung(khachHang, "KHACH_HANG");
        taoNguoiDung(nhanVien, "NHAN_VIEN");
        long phong = Sql.themVaLayMa(
                truyVan,
                """
                        INSERT INTO PHONG_CHIEU(ten_phong, loai_phong, trang_thai)
                        OUTPUT INSERTED.phong_id VALUES (?, '2D', 'HOAT_DONG')
                        """,
                "IT-" + hauTo);
        long phim = Sql.themVaLayMa(
                truyVan,
                """
                        INSERT INTO PHIM(ten_phim, the_loai, thoi_luong_phut, phan_loai_do_tuoi, trang_thai)
                        OUTPUT INSERTED.phim_id VALUES (N'Phim kiểm thử', N'Hành động', 90, 'T13', 'DANG_CHIEU')
                        """);
        LocalDateTime batDau = LocalDateTime.now(dongHo)
                .plusHours(1)
                .withNano(0);
        long suatChieu = Sql.themVaLayMa(
                truyVan,
                """
                        DECLARE @ids TABLE(id BIGINT);
                        INSERT INTO SUAT_CHIEU(phim_id, phong_id, bat_dau, ket_thuc, gia_co_ban, trang_thai)
                        OUTPUT INSERTED.suat_chieu_id INTO @ids VALUES (?, ?, ?, ?, 80000, 'SAP_CHIEU'); SELECT id FROM @ids
                        """,
                phim,
                phong,
                batDau,
                batDau.plusMinutes(90));
        long ghe = Sql.themVaLayMa(
                truyVan,
                """
                        INSERT INTO GHE(phong_id, ma_ghe, loai_ghe, trang_thai)
                        OUTPUT INSERTED.ghe_id VALUES (?, 'A1', 'THUONG', 'HOAT_DONG')
                        """,
                phong);
        long sanPham = Sql.themVaLayMa(
                truyVan,
                """
                        INSERT INTO SAN_PHAM(ten_san_pham, loai_san_pham, gia_ban, trang_thai)
                        OUTPUT INSERTED.san_pham_id VALUES (N'Bắp kiểm thử', 'BONG', 59000, 'HOAT_DONG')
                        """);
        var donHang = dichVuDonHang.taoDonTaiQuay(
                new CreateOrderRequest(
                        khachHang,
                        suatChieu,
                        List.of(ghe),
                        List.of(new CreateOrderRequest.SnackChoice(sanPham, 1)),
                        List.of()),
                nhanVien);
        var lanDau = dichVuThanhToan.thanhToanTaiQuay(
                donHang.ma(),
                new BigDecimal("150000"),
                nhanVien);
        var lapLai = dichVuThanhToan.thanhToanTaiQuay(donHang.ma(), new BigDecimal("900000"), nhanVien);
        assertEquals(lanDau.giaoDich().maSo(), lapLai.giaoDich().maSo());
        assertEquals(0, lanDau.tienThua().compareTo(lapLai.tienThua()));
        assertEquals(0, lanDau.giaoDich().tienKhachDua().compareTo(new BigDecimal("150000")));
        assertEquals(0, lanDau.tienThua().compareTo(new BigDecimal("11000")));
        var hoaDon = dichVuHoaDon.layHoaDon(donHang.ma(), nhanVien);
        assertEquals(2, hoaDon.size());
        truyVan.update(
                "UPDATE SAN_PHAM SET gia_ban = 99999, ten_san_pham = N'Đổi tên' WHERE san_pham_id = ?",
                sanPham);
        truyVan.update(
                "UPDATE PHIM SET ten_phim = N'Đổi tên phim' WHERE phim_id = ?",
                phim);
        assertEquals(hoaDon, dichVuHoaDon.layHoaDon(donHang.ma(), nhanVien));
        assertEquals(
                1,
                truyVan.queryForObject(
                        "SELECT COUNT(*) FROM THANH_TOAN WHERE don_hang_id = ?",
                        Integer.class,
                        donHang.maSo()));
        assertEquals(
                "CHO_NHAN",
                truyVan.queryForObject(
                        "SELECT c.trang_thai_phuc_vu FROM CHI_TIET_HOA_DON_BONG_NUOC c JOIN HOA_DON_BONG_NUOC h ON h.hoa_don_bong_nuoc_id=c.hoa_don_bong_nuoc_id WHERE h.don_hang_id = ?",
                        String.class,
                        donHang.maSo()));
        String quanTri = "cancel-" + hauTo + "@example.test";
        taoNguoiDung(quanTri, "QUAN_TRI");
        assertEquals(1, huySuat.xemTruoc(suatChieu, quanTri).paidOrders());
        var ketQuaHuy = huySuat.huy(suatChieu, "Su co ky thuat", true, quanTri);
        assertEquals("HUY", ketQuaHuy.status());
        assertEquals(1, ketQuaHuy.refunds().size());
        assertEquals("CHO_XU_LY", ketQuaHuy.refunds().get(0).status());
        assertEquals(0, ketQuaHuy.refunds().get(0).maximumAmount().compareTo(donHang.tongTien()));
        assertEquals(1, huySuat.huy(suatChieu, "Su co ky thuat", true, quanTri).refunds().size());
        assertEquals(List.of("HUY"),
                truyVan.queryForList("SELECT trang_thai FROM VE WHERE don_hang_id=?", String.class, donHang.maSo()));
        assertEquals(hoaDon, dichVuHoaDon.layHoaDon(donHang.ma(), nhanVien));
        String maVeHuy = truyVan.queryForObject("SELECT ma_ve FROM VE WHERE don_hang_id=?", String.class,
                donHang.maSo());
        assertEquals(409, assertThrows(org.springframework.web.server.ResponseStatusException.class,
                () -> inVe.phatHanhVe(maVeHuy, nhanVien, "In ve huy", UUID.randomUUID().toString())).getStatusCode()
                .value());
    }

    @org.junit.jupiter.params.ParameterizedTest
    @org.junit.jupiter.params.provider.CsvSource({ "SO_TIEN,12000,12000", "PHAN_TRAM,25,13000" })
    void giamGiaTuXemTruocDenThanhToan(String type, String value, String expected) {
        var khoGiamGia = new com.cinesnack.discount.DiscountRepository(truyVan);
        String code = UUID.randomUUID().toString().replace("-", "");
        var now = LocalDateTime.now(dongHo);
        String staff = code + "@example.test";
        taoNguoiDung(staff, "NHAN_VIEN");
        long product = Sql.themVaLayMa(truyVan, """
                INSERT INTO SAN_PHAM(ten_san_pham,loai_san_pham,gia_ban,trang_thai)
                OUTPUT INSERTED.san_pham_id VALUES(N'Bắp IT','BONG',59000,'HOAT_DONG')
                """);
        khoGiamGia.taoMaGiamGia(new com.cinesnack.discount.DiscountRepository.Settings(code, type,
                new BigDecimal(value), BigDecimal.ONE, type.equals("PHAN_TRAM") ? new BigDecimal("13000") : null,
                now.minusMinutes(1), now.plusHours(1), 1));
        var cart = new CreateOrderRequest("guest@example.test", null, List.of(),
                List.of(new CreateOrderRequest.SnackChoice(product, 1)), List.of(), code);
        var xemTruoc = dichVuDonHang.xemTruoc(cart);
        assertEquals(0, xemTruoc.discount().compareTo(new BigDecimal(expected)));
        var order = dichVuDonHang.taoDonKhach(cart);
        assertEquals(0, order.tongTien().compareTo(xemTruoc.total()));
        long maSePay = java.util.concurrent.ThreadLocalRandom.current().nextLong(1, Long.MAX_VALUE);
        assertTrue(dichVuThanhToan.xacNhanSePay(order.ma(), maSePay, order.tongTien()));
        var invoices = dichVuHoaDon.layHoaDonKhach(order.ma(), Set.of(order.ma()));
        assertEquals(0, invoices.get(0).tongTien().compareTo(xemTruoc.total()));
        var stored = dichVuDonHang.layChiTietKhach(order.ma(), Set.of(order.ma())).donHang();
        assertEquals(code.toUpperCase(Locale.ROOT), stored.maGiamGia());
        assertThrows(org.springframework.web.server.ResponseStatusException.class,
                () -> dichVuDonHang.taoDonKhach(cart));
    }

    @Test
    void sePayGhiMotGiaoDichVaPhatHanhHoaDon() {
        long product = Sql.themVaLayMa(truyVan, """
                INSERT INTO SAN_PHAM(ten_san_pham,loai_san_pham,gia_ban,trang_thai)
                OUTPUT INSERTED.san_pham_id VALUES(N'Bắp IT SePay','BONG',59000,'HOAT_DONG')
                """);
        var don = dichVuDonHang.taoDonKhach(new CreateOrderRequest(
                "sepay@example.test", null, List.of(),
                List.of(new CreateOrderRequest.SnackChoice(product, 1)), List.of(), null));
        long idSePay = java.util.concurrent.ThreadLocalRandom.current().nextLong(1, Long.MAX_VALUE);
        assertFalse(dichVuThanhToan.xacNhanSePay(don.ma(), idSePay, BigDecimal.ONE));
        assertFalse(dichVuThanhToan.xacNhanSePay(don.ma(), idSePay, BigDecimal.ONE));
        assertEquals(List.of("SAI_SO_TIEN"), truyVan.queryForList(
                "SELECT ly_do FROM SEPAY_DOI_SOAT WHERE sepay_id=?", String.class, idSePay));
        assertFalse(dichVuThanhToan.xacNhanSePay(don.ma(), idSePay, don.tongTien()));
        assertEquals(1, truyVan.queryForObject(
                "SELECT COUNT(*) FROM SEPAY_DOI_SOAT WHERE sepay_id=?", Integer.class, idSePay));
        assertEquals(0, BigDecimal.ONE.compareTo(truyVan.queryForObject(
                "SELECT so_tien_nhan FROM SEPAY_DOI_SOAT WHERE sepay_id=?", BigDecimal.class, idSePay)));
        assertEquals(0, truyVan.queryForObject("SELECT COUNT(*) FROM THANH_TOAN WHERE don_hang_id=?", Integer.class,
                don.maSo()));
        String quanTri = "review-" + UUID.randomUUID() + "@example.test";
        taoNguoiDung(quanTri, "QUAN_TRI");
        var hoanNgoaiLe = new com.cinesnack.payment.service.SepayReviewService.KetQua("DA_HOAN_TIEN",
                "Da doi chieu thu cong", "IT-REF-" + idSePay, BigDecimal.ONE, true, taiChungTuKiemThu(quanTri));
        doiSoat.xuLy(idSePay, hoanNgoaiLe, quanTri);
        doiSoat.xuLy(idSePay, hoanNgoaiLe, quanTri);
        assertEquals(List.of("DA_HOAN_TIEN"), truyVan
                .queryForList("SELECT trang_thai_xu_ly FROM SEPAY_DOI_SOAT WHERE sepay_id=?", String.class, idSePay));
        assertEquals(0, truyVan.queryForObject("SELECT COUNT(*) FROM THANH_TOAN WHERE don_hang_id=?", Integer.class,
                don.maSo()));
        long idHopLe = idSePay == Long.MAX_VALUE - 1 ? idSePay - 1 : idSePay + 1;
        assertTrue(dichVuThanhToan.xacNhanSePay(don.ma(), idHopLe, don.tongTien()));
        assertTrue(dichVuThanhToan.xacNhanSePay(don.ma(), idHopLe, don.tongTien()));
        assertEquals(List.of("PENDING"), truyVan.queryForList(
                "SELECT trang_thai FROM LICH_SU_GUI_HOA_DON WHERE don_hang_id=?", String.class, don.maSo()));
        assertEquals(1, truyVan.queryForObject(
                "SELECT COUNT(*) FROM THANH_TOAN WHERE don_hang_id=? AND nha_cung_cap='SEPAY' AND ma_giao_dich=?",
                Integer.class, don.maSo(), Long.toString(idHopLe)));
        assertEquals(1, dichVuHoaDon.layHoaDonKhach(don.ma(), Set.of(don.ma())).size());
    }

    @Test
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    void chiMotLanThanhToanLayDuocUuDaiCuoi() throws Exception {
        String code = UUID.randomUUID().toString().replace("-", "").toUpperCase(Locale.ROOT);
        long product = Sql.themVaLayMa(truyVan, """
                INSERT INTO SAN_PHAM(ten_san_pham,loai_san_pham,gia_ban,trang_thai)
                OUTPUT INSERTED.san_pham_id VALUES(?, 'BONG', 10000, 'HOAT_DONG')
                """, "IT-" + code);
        var pool = java.util.concurrent.Executors.newFixedThreadPool(2);
        try {
            var khoGiamGia = new com.cinesnack.discount.DiscountRepository(truyVan);
            var now = LocalDateTime.now(dongHo);
            khoGiamGia.taoMaGiamGia(new com.cinesnack.discount.DiscountRepository.Settings(code, "SO_TIEN",
                    BigDecimal.ONE, BigDecimal.ZERO, null, now.minusHours(1), now.plusHours(1), 1));
            var cart = new CreateOrderRequest("guest@example.test", null, List.of(),
                    List.of(new CreateOrderRequest.SnackChoice(product, 1)), List.of(), code);
            var start = new java.util.concurrent.CyclicBarrier(2);
            java.util.concurrent.Callable<Boolean> checkout = () -> {
                start.await(10, java.util.concurrent.TimeUnit.SECONDS);
                try {
                    dichVuDonHang.taoDonKhach(cart);
                    return true;
                } catch (org.springframework.web.server.ResponseStatusException ex) {
                    assertEquals("Mã giảm giá đã hết lượt.", ex.getReason());
                    return false;
                }
            };
            var first = pool.submit(checkout);
            var second = pool.submit(checkout);
            assertNotEquals(first.get(30, java.util.concurrent.TimeUnit.SECONDS),
                    second.get(30, java.util.concurrent.TimeUnit.SECONDS));
            truyVan.update("UPDATE DON_HANG SET trang_thai='HUY' WHERE ma_giam_gia=?", code);
            assertEquals(0, dichVuDonHang.xemTruoc(cart).discount().compareTo(BigDecimal.ONE));
        } finally {
            pool.shutdownNow();
            truyVan.update("DELETE FROM CHI_TIET_HOA_DON_BONG_NUOC WHERE san_pham_id=?", product);
            truyVan.update("DELETE FROM DON_HANG WHERE ma_giam_gia=?", code);
            truyVan.update("DELETE FROM MA_GIAM_GIA WHERE ma=?", code);
            truyVan.update("DELETE FROM SAN_PHAM WHERE san_pham_id=?", product);
        }
    }

    @Test
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    void haiKhachTranhCungGheChiMotDonDuocGiu() throws Exception {
        var yeuCau = taoGioGheKiemThu();
        var ketQua = chayDongThoi(() -> {
            try {
                return dichVuDonHang.taoDonKhach(yeuCau).maSo();
            } catch (org.springframework.web.server.ResponseStatusException loi) {
                assertEquals(409, loi.getStatusCode().value());
                return null;
            }
        });
        assertEquals(1, ketQua.stream().filter(Objects::nonNull).count());
        assertEquals(1, truyVan.queryForObject(
                "SELECT COUNT(*) FROM VE WHERE suat_chieu_id=? AND ghe_id=? AND trang_thai='CHO_THANH_TOAN'",
                Integer.class, yeuCau.maSuatChieu(), yeuCau.dsMaGhe().get(0)));
    }

    @Test
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    void haiYeuCauCungKhoaTraVeCungMotDon() throws Exception {
        var gio = taoGioGheKiemThu();
        String khoa = UUID.randomUUID().toString();
        var yeuCau = new CreateOrderRequest(gio.thuDienTu(), gio.maSuatChieu(), gio.dsMaGhe(),
                List.of(), List.of(), null, khoa);
        var ketQua = chayDongThoi(() -> dichVuDonHang.taoDonKhach(yeuCau, khoa).maSo());
        assertEquals(ketQua.get(0), ketQua.get(1));
        assertEquals(1, truyVan.queryForObject(
                "SELECT COUNT(*) FROM DON_HANG WHERE pham_vi_yeu_cau=? AND ma_yeu_cau=?",
                Integer.class, "KHACH_VANG:" + khoa, khoa));
        assertEquals(1, truyVan.queryForObject("SELECT COUNT(*) FROM VE WHERE don_hang_id=?",
                Integer.class, ketQua.get(0)));
    }

    @Test
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    void bonKhachTranhCungCapCoupleChiMotDonGiuDuHaiGhe() throws Exception {
        var gio = taoGioGheKiemThu();
        long phong = truyVan.queryForObject("SELECT phong_id FROM GHE WHERE ghe_id=?", Long.class,
                gio.dsMaGhe().get(0));
        truyVan.update("UPDATE GHE SET loai_ghe='COUPLE' WHERE ghe_id=?", gio.dsMaGhe().get(0));
        long gheHai = Sql.themVaLayMa(truyVan,
                "INSERT INTO GHE(phong_id,ma_ghe,loai_ghe,trang_thai) OUTPUT INSERTED.ghe_id VALUES(?,'A2','COUPLE','HOAT_DONG')",
                phong);
        var cap = new CreateOrderRequest(gio.thuDienTu(), gio.maSuatChieu(), List.of(gheHai, gio.dsMaGhe().get(0)),
                List.of(), List.of());
        var luong = java.util.concurrent.Executors.newFixedThreadPool(4);
        var batDau = new java.util.concurrent.CyclicBarrier(4);
        try {
            var ketQua = new ArrayList<java.util.concurrent.Future<Boolean>>();
            for (int i = 0; i < 4; i++)
                ketQua.add(luong.submit(() -> {
                    batDau.await(10, java.util.concurrent.TimeUnit.SECONDS);
                    return thuThaoTac(() -> dichVuDonHang.taoDonKhach(cap));
                }));
            int thanhCong = 0;
            for (var lan : ketQua)
                if (lan.get(30, java.util.concurrent.TimeUnit.SECONDS))
                    thanhCong++;
            assertEquals(1, thanhCong);
            assertEquals(2,
                    truyVan.queryForObject(
                            "SELECT COUNT(*) FROM VE WHERE suat_chieu_id=? AND trang_thai='CHO_THANH_TOAN'",
                            Integer.class, gio.maSuatChieu()));
            assertEquals(1, truyVan.queryForObject("SELECT COUNT(DISTINCT don_hang_id) FROM VE WHERE suat_chieu_id=?",
                    Integer.class, gio.maSuatChieu()));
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
        var don = dichVuDonHang.taoDonKhach(taoGioGheKiemThu());
        long ma = java.util.concurrent.ThreadLocalRandom.current().nextLong(1, Long.MAX_VALUE - 5);
        var lan = new java.util.concurrent.atomic.AtomicInteger();
        var ketQua = chayDongThoi(() -> {
            long maLan = ma + lan.getAndIncrement();
            return tiepNhanSePay.nhan(new com.cinesnack.payment.repository.KhoGiaoDichNganHang.BangChungSePay(
                    maLan, don.ma(), "RACE-" + maLan, "0000000001", don.tongTien(), don.taoLuc(), "{}", "a".repeat(64),
                    null), null);
        });
        assertNotEquals(ketQua.get(0), ketQua.get(1));
        kiemTraChiMotLanPhatHanh(don.maSo());
        assertEquals(2, truyVan.queryForObject("SELECT COUNT(*) FROM SEPAY_GIAO_DICH WHERE ma_don_hang=?",
                Integer.class, don.ma()));
        assertEquals(1, truyVan.queryForObject("SELECT COUNT(*) FROM SEPAY_DOI_SOAT WHERE ma_don_hang=?", Integer.class,
                don.ma()));
    }

    @Test
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    void huyDonDongThoiWebhookKhongCoTrangThaiThanhToanDangDo() throws Exception {
        var don = dichVuDonHang.taoDonKhach(taoGioGheKiemThu());
        var lan = new java.util.concurrent.atomic.AtomicInteger();
        long ma = java.util.concurrent.ThreadLocalRandom.current().nextLong(1, Long.MAX_VALUE);
        chayDongThoi(() -> lan.getAndIncrement() == 0
                ? thuThaoTac(() -> dichVuDonHang.huyDonKhach(don.ma(), Set.of(don.ma())))
                : dichVuThanhToan.xacNhanSePay(don.ma(), ma, don.tongTien()));
        String trangThai = truyVan.queryForObject("SELECT trang_thai FROM DON_HANG WHERE don_hang_id=?", String.class,
                don.maSo());
        if ("DA_THANH_TOAN".equals(trangThai))
            kiemTraChiMotLanPhatHanh(don.maSo());
        else {
            assertEquals("HUY", trangThai);
            assertEquals(0, truyVan.queryForObject("SELECT COUNT(*) FROM THANH_TOAN WHERE don_hang_id=?", Integer.class,
                    don.maSo()));
            assertEquals("HUY",
                    truyVan.queryForObject("SELECT trang_thai FROM VE WHERE don_hang_id=?", String.class, don.maSo()));
        }
    }

    @Test
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    void huySuatDongThoiTaoDonKhongGiuGheTrenSuatDaHuy() throws Exception {
        var gio = taoGioGheKiemThu();
        String admin = "cancel-create-" + UUID.randomUUID() + "@example.test";
        taoNguoiDung(admin, "QUAN_TRI");
        var lan = new java.util.concurrent.atomic.AtomicInteger();
        chayDongThoi(() -> lan.getAndIncrement() == 0
                ? thuThaoTac(() -> huySuat.huy(gio.maSuatChieu(), "Sự cố kiểm thử đồng thời", true, admin))
                : thuThaoTac(() -> dichVuDonHang.taoDonKhach(gio)));
        String trangThai = truyVan.queryForObject("SELECT trang_thai FROM SUAT_CHIEU WHERE suat_chieu_id=?",
                String.class, gio.maSuatChieu());
        if ("HUY".equals(trangThai))
            assertEquals(0,
                    truyVan.queryForObject("SELECT COUNT(*) FROM VE WHERE suat_chieu_id=? AND trang_thai<>'HUY'",
                            Integer.class, gio.maSuatChieu()));
        else
            assertEquals("SAP_CHIEU", trangThai);
    }

    @Test
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    void huySuatDongThoiThanhToanChiHoanSoTienDaThu() throws Exception {
        var gio = taoGioGheKiemThu();
        var don = dichVuDonHang.taoDonKhach(gio);
        String admin = "cancel-pay-" + UUID.randomUUID() + "@example.test";
        taoNguoiDung(admin, "QUAN_TRI");
        var lan = new java.util.concurrent.atomic.AtomicInteger();
        long ma = java.util.concurrent.ThreadLocalRandom.current().nextLong(1, Long.MAX_VALUE);
        chayDongThoi(() -> lan.getAndIncrement() == 0
                ? thuThaoTac(() -> huySuat.huy(gio.maSuatChieu(), "Sự cố kiểm thử khi thanh toán", true, admin))
                : dichVuThanhToan.xacNhanSePay(don.ma(), ma, don.tongTien()));
        assertEquals("HUY", truyVan.queryForObject("SELECT trang_thai FROM SUAT_CHIEU WHERE suat_chieu_id=?",
                String.class, gio.maSuatChieu()));
        assertEquals("HUY",
                truyVan.queryForObject("SELECT trang_thai FROM VE WHERE don_hang_id=?", String.class, don.maSo()));
        int daThu = truyVan.queryForObject("SELECT COUNT(*) FROM THANH_TOAN WHERE don_hang_id=?", Integer.class,
                don.maSo());
        assertEquals(daThu, truyVan.queryForObject("SELECT COUNT(*) FROM YEU_CAU_HOAN_TIEN WHERE don_hang_id=?",
                Integer.class, don.maSo()));
        assertEquals(daThu, truyVan.queryForObject("SELECT COUNT(*) FROM HOA_DON_VE WHERE don_hang_id=?", Integer.class,
                don.maSo()));
    }

    @Test
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    void haiNhanVienSoatCungVeChiMotNguoiDuocGhiNhan() throws Exception {
        var gio = taoGioGheKiemThu();
        var don = dichVuDonHang.taoDonKhach(gio);
        dichVuThanhToan.xacNhanSePay(don.ma(),
                java.util.concurrent.ThreadLocalRandom.current().nextLong(1, Long.MAX_VALUE), don.tongTien());
        var batDau = LocalDateTime.now(dongHo).plusMinutes(5).withNano(0);
        truyVan.update("UPDATE SUAT_CHIEU SET bat_dau=?,ket_thuc=? WHERE suat_chieu_id=?", batDau,
                batDau.plusMinutes(90), gio.maSuatChieu());
        String ve = truyVan.queryForObject("SELECT ma_ve FROM VE WHERE don_hang_id=?", String.class, don.maSo());
        String dau = "scan-" + UUID.randomUUID() + "@example.test", sau = "scan-" + UUID.randomUUID() + "@example.test";
        taoNguoiDung(dau, "NHAN_VIEN");
        taoNguoiDung(sau, "NHAN_VIEN");
        var lan = new java.util.concurrent.atomic.AtomicInteger();
        var ketQua = chayDongThoi(() -> thuThaoTac(() -> inVe.kiemVe(ve, lan.getAndIncrement() == 0 ? dau : sau)));
        assertNotEquals(ketQua.get(0), ketQua.get(1));
        assertEquals("DA_SOAT", truyVan.queryForObject("SELECT trang_thai FROM VE WHERE ma_ve=?", String.class, ve));
        assertNotNull(truyVan.queryForObject("SELECT nhan_vien_soat_id FROM VE WHERE ma_ve=?", Long.class, ve));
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
            return Arrays.asList(dau.get(30, java.util.concurrent.TimeUnit.SECONDS),
                    sau.get(30, java.util.concurrent.TimeUnit.SECONDS));
        } finally {
            luong.shutdownNow();
        }
    }

    @Test
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    void haiWebhookCungMaChiPhatHanhMotLan() throws Exception {
        var don = dichVuDonHang.taoDonKhach(taoGioGheKiemThu());
        long maSePay = java.util.concurrent.ThreadLocalRandom.current().nextLong(1, Long.MAX_VALUE);
        var ketQua = chayDongThoi(() -> dichVuThanhToan.xacNhanSePay(don.ma(), maSePay, don.tongTien()));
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
        var ketQua = chayDongThoi(() -> dichVuThanhToan.thanhToanTaiQuay(
                don.ma(), new BigDecimal("100000"), lan.getAndIncrement() == 0 ? nhanVien : nhanVienSau).giaoDich()
                .maSo());
        assertEquals(ketQua.get(0), ketQua.get(1));
        kiemTraChiMotLanPhatHanh(don.maSo());
        var nguon = truyVan.queryForMap("SELECT kenh_ban,nhan_vien_tao_id FROM DON_HANG WHERE don_hang_id=?",
                don.maSo());
        assertEquals("TAI_QUAY", nguon.get("kenh_ban"));
        assertNotNull(nguon.get("nhan_vien_tao_id"));
    }

    private void kiemTraChiMotLanPhatHanh(long maDon) {
        for (String bang : List.of("THANH_TOAN", "VE", "HOA_DON_VE", "LICH_SU_GUI_HOA_DON")) {
            assertEquals(1, truyVan.queryForObject("SELECT COUNT(*) FROM " + bang + " WHERE don_hang_id=?",
                    Integer.class, maDon), bang);
        }
        assertEquals("DA_THANH_TOAN", truyVan.queryForObject(
                "SELECT trang_thai FROM DON_HANG WHERE don_hang_id=?", String.class, maDon));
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
        long sanPham = Sql.themVaLayMa(truyVan,
                "INSERT INTO SAN_PHAM(ten_san_pham,loai_san_pham,gia_ban,trang_thai) OUTPUT INSERTED.san_pham_id VALUES(?,'BAP',10000,'HOAT_DONG')",
                "Race " + hauTo);
        var don = dichVuDonHang.taoDonTaiQuay(new CreateOrderRequest("pickup@example.test", null,
                List.of(), List.of(new CreateOrderRequest.SnackChoice(sanPham, 1)), List.of()), nhanVien);
        dichVuThanhToan.thanhToanTaiQuay(don.ma(), new BigDecimal("10000"), nhanVien);
        long chiTiet = truyVan.queryForObject("SELECT chi_tiet_id FROM CHI_TIET_HOA_DON_BONG_NUOC WHERE don_hang_id=?",
                Long.class, don.maSo());
        var ketQua = chayDongThoi(() -> {
            try {
                dichVuDonHang.giaoBapNuoc(don.ma(), chiTiet, nhanVien);
                return true;
            } catch (org.springframework.web.server.ResponseStatusException loi) {
                assertEquals(409, loi.getStatusCode().value());
                return false;
            }
        });
        assertNotEquals(ketQua.get(0), ketQua.get(1));
        assertEquals("DA_NHAN", truyVan.queryForObject(
                "SELECT trang_thai_phuc_vu FROM CHI_TIET_HOA_DON_BONG_NUOC WHERE chi_tiet_id=?", String.class,
                chiTiet));
    }

    @Test
    void doiSoatSaiNoiDungGiuNguyenBangChungKhiGuiLai() {
        long maSePay = java.util.concurrent.ThreadLocalRandom.current().nextLong(1, Long.MAX_VALUE);
        dichVuThanhToan.ghiNhanSePayBatThuong("KHONG_XAC_DINH", maSePay, new BigDecimal("100000"), "SAI_NOI_DUNG");
        dichVuThanhToan.ghiNhanSePayBatThuong("KHONG_XAC_DINH", maSePay, new BigDecimal("200000"), "SAI_TAI_KHOAN");
        assertEquals(1,
                truyVan.queryForObject("SELECT COUNT(*) FROM SEPAY_DOI_SOAT WHERE sepay_id=?", Integer.class, maSePay));
        assertEquals("SAI_NOI_DUNG",
                truyVan.queryForObject("SELECT ly_do FROM SEPAY_DOI_SOAT WHERE sepay_id=?", String.class, maSePay));
        assertEquals(0, new BigDecimal("100000").compareTo(truyVan.queryForObject(
                "SELECT so_tien_nhan FROM SEPAY_DOI_SOAT WHERE sepay_id=?", BigDecimal.class, maSePay)));
    }

    @Test
    void hangDoiChiLayQuyenGuiMotLanVaKhongTuGuiLaiKhiKhongRoKetQua() {
        var don = dichVuDonHang.taoDonKhach(taoGioGheKiemThu());
        long maSePay = java.util.concurrent.ThreadLocalRandom.current().nextLong(1, Long.MAX_VALUE);
        assertTrue(dichVuThanhToan.xacNhanSePay(don.ma(), maSePay, don.tongTien()));
        var kho = new PaymentRepository(truyVan);
        var hienTai = LocalDateTime.now(dongHo).withNano(0);
        assertNotNull(kho.batDauGuiHoaDon(don.ma(), hienTai));
        assertNull(kho.batDauGuiHoaDon(don.ma(), hienTai));
        kho.danhDauGuiChuaXacDinh(hienTai.plusMinutes(1), hienTai.plusMinutes(6));
        assertEquals(List.of("UNKNOWN"), truyVan.queryForList(
                "SELECT trang_thai FROM LICH_SU_GUI_HOA_DON WHERE don_hang_id=?", String.class, don.maSo()));
        assertNull(kho.batDauGuiHoaDon(don.ma(), hienTai.plusMinutes(7)));
    }

    private CreateOrderRequest taoGioGheKiemThu() {
        String hauTo = UUID.randomUUID().toString();
        String quanTri = "race-" + hauTo + "@example.test";
        taoNguoiDung(quanTri, "QUAN_TRI");
        long phong = Sql.themVaLayMa(truyVan,
                "INSERT INTO PHONG_CHIEU(ten_phong,loai_phong,trang_thai) OUTPUT INSERTED.phong_id VALUES(?,'2D','HOAT_DONG')",
                "Race-" + hauTo);
        long ghe = Sql.themVaLayMa(truyVan,
                "INSERT INTO GHE(phong_id,ma_ghe,loai_ghe,trang_thai) OUTPUT INSERTED.ghe_id VALUES(?,'A1','THUONG','HOAT_DONG')",
                phong);
        var phim = quanLy.luuPhim(null, new AdminCatalog.MovieRequest("Race " + hauTo,
                "Hành động", "Kiểm thử", "Kiểm thử", 90, "T13", "", "DANG_CHIEU", null, null, "2D"), quanTri);
        var suat = quanLy.luuSuatChieu(null, new AdminCatalog.ShowRequest(phim.maSo(), phong,
                OffsetDateTime.now(dongHo).plusHours(3).withNano(0), new BigDecimal("80000"), "SAP_CHIEU"), quanTri);
        return new CreateOrderRequest("race@example.test", suat.maSo(), List.of(ghe), List.of(), List.of());
    }

    private void taoNguoiDung(String thuDienTu, String vaiTro) {
        truyVan.update(
                """
                        INSERT INTO NGUOI_DUNG(ho_ten, email, mat_khau_hash, vai_tro, trang_thai)
                        VALUES (N'Tài khoản kiểm thử', ?, 'unused-test-hash', ?, 'HOAT_DONG')
                        """,
                thuDienTu,
                vaiTro);
    }
}
