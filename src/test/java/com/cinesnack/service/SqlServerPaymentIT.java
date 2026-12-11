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
@EnabledIfEnvironmentVariable(named = "CINESNACK_TEST_DB_URL", matches = ".+")
@Transactional
class SqlServerPaymentIT {

    @Configuration
    @EnableTransactionManagement
    @Import({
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
    })
    static class Config {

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

    @BeforeEach
    void dungDatabaseVaTuyChonSqlServer() {
        String database = truyVan.queryForObject("SELECT DB_NAME()", String.class);
        assertTrue(
            database != null && database.matches("(?i)CineSnack_Test_[a-z0-9_]+"),
            "Chỉ chạy kiểm thử trên database có tiền tố CineSnack_Test_"
        );
        truyVan.execute(
            "SET ANSI_NULLS ON; SET ANSI_PADDING ON; SET ANSI_WARNINGS ON; SET ARITHABORT ON; SET CONCAT_NULL_YIELDS_NULL ON; SET QUOTED_IDENTIFIER ON; SET NUMERIC_ROUNDABORT OFF;"
        );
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
            "IT-" + suffix
        );
        long seat = Sql.themVaLayMa(
            truyVan,
            "INSERT INTO GHE(phong_id,ma_ghe,loai_ghe,trang_thai) OUTPUT INSERTED.ghe_id VALUES(?,'A1','THUONG','HOAT_DONG')",
            room
        );
        long product = Sql.themVaLayMa(
            truyVan,
            "INSERT INTO SAN_PHAM(ten_san_pham,loai_san_pham,gia_ban,trang_thai) OUTPUT INSERTED.san_pham_id VALUES(N'Bắp IT','BONG',59000,'HOAT_DONG')"
        );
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
            "2D"
        );
        var movie = quanLy.luuPhim(null, movieRequest, admin);
        var startsAt = OffsetDateTime.now(dongHo).plusHours(3).withNano(0);
        var showRequest = new AdminCatalog.ShowRequest(
            movie.maSo(),
            room,
            startsAt,
            new BigDecimal("80000"),
            "SAP_CHIEU"
        );
        var show = quanLy.luuSuatChieu(null, showRequest, admin);
        assertEquals(startsAt.plusMinutes(90), show.ketThuc());
        show = quanLy.luuSuatChieu(
            show.maSo(),
            new AdminCatalog.ShowRequest(
                movie.maSo(),
                room,
                startsAt,
                new BigDecimal("90000"),
                "SAP_CHIEU"
            ),
            admin
        );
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
                List.of(), discountCode
            )
        );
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
                order.maSo()
            )
        );
        assertTrue(
            dichVuDonHang
                .layDanhSachQuanTri(staff, guestEmail, "", 0, 20)
                .stream()
                .anyMatch(o -> o.ma().equals(order.ma()))
        );
        assertEquals(
            403,
            assertThrows(
                org.springframework.web.server.ResponseStatusException.class,
                () -> dichVuDonHang.layChiTiet(order.ma(), guestEmail)
            )
                .getStatusCode()
                .value()
        );
        assertEquals(
            403,
            assertThrows(
                org.springframework.web.server.ResponseStatusException.class,
                () -> dichVuDonHang.layChiTietKhach(order.ma(), Set.of())
            )
                .getStatusCode()
                .value()
        );
        long showId = show.maSo();
        assertEquals(
            409,
            assertThrows(
                org.springframework.web.server.ResponseStatusException.class,
                () -> quanLy.xoaSuatChieu(showId, admin)
            )
                .getStatusCode()
                .value()
        );
        var receipt = dichVuThanhToan.thanhToanTaiQuay(
            order.ma(),
            new BigDecimal("150000"),
            staff
        );
        assertEquals(0, receipt.tienThua().compareTo(new BigDecimal("15900")));
        assertEquals(409, assertThrows(org.springframework.web.server.ResponseStatusException.class,
            () -> dichVuThanhToan.thanhToanTaiQuay(order.ma(), new BigDecimal("150000"), staff))
            .getStatusCode().value());
        var invoices = dichVuHoaDon.layHoaDonKhach(order.ma(), ownedCodes);
        assertEquals(2, invoices.size());
        assertEquals(0, invoices.stream().map(com.cinesnack.invoice.entity.Invoice::tongTien)
            .reduce(BigDecimal.ZERO, BigDecimal::add).compareTo(order.tongTien()));
        for (var invoice : invoices) {
            var lineTotal = invoice.dsDong().stream().map(line -> line.donGia().multiply(
                BigDecimal.valueOf(line.soLuong()))).reduce(BigDecimal.ZERO, BigDecimal::add);
            assertEquals(0, invoice.tongTien().compareTo(lineTotal));
        }
        quanLy.xoaPhim(movie.maSo(), admin);
        assertEquals(
            "NGUNG_CHIEU",
            quanLy
                .dsPhim(admin, 0, 100)
                .stream()
                .filter(m -> m.maSo() == movie.maSo())
                .findFirst()
                .orElseThrow()
                .trangThai()
        );
        assertEquals(
            invoices,
            dichVuHoaDon.layHoaDonKhach(order.ma(), ownedCodes)
        );
        var unused = quanLy.luuPhim(null, movieRequest, admin);
        var unusedShow = quanLy.luuSuatChieu(
            null,
            new AdminCatalog.ShowRequest(
                unused.maSo(),
                room,
                startsAt.plusHours(3),
                new BigDecimal("75000"),
                "SAP_CHIEU"
            ),
            admin
        );
        quanLy.xoaSuatChieu(unusedShow.maSo(), admin);
        quanLy.xoaPhim(unused.maSo(), admin);
        assertTrue(
            quanLy
                .dsPhim(admin, 0, 100)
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
        long phong = Sql.themVaLayMa(
            truyVan,
            """
            INSERT INTO PHONG_CHIEU(ten_phong, loai_phong, trang_thai)
            OUTPUT INSERTED.phong_id VALUES (?, '2D', 'HOAT_DONG')
            """,
            "IT-" + hauTo
        );
        long phim = Sql.themVaLayMa(
            truyVan,
            """
            INSERT INTO PHIM(ten_phim, the_loai, thoi_luong_phut, phan_loai_do_tuoi, trang_thai)
            OUTPUT INSERTED.phim_id VALUES (N'Phim kiểm thử', N'Hành động', 90, 'T13', 'DANG_CHIEU')
            """
        );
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
            batDau.plusMinutes(90)
        );
        long ghe = Sql.themVaLayMa(
            truyVan,
            """
            INSERT INTO GHE(phong_id, ma_ghe, loai_ghe, trang_thai)
            OUTPUT INSERTED.ghe_id VALUES (?, 'A1', 'THUONG', 'HOAT_DONG')
            """,
            phong
        );
        long sanPham = Sql.themVaLayMa(
            truyVan,
            """
            INSERT INTO SAN_PHAM(ten_san_pham, loai_san_pham, gia_ban, trang_thai)
            OUTPUT INSERTED.san_pham_id VALUES (N'Bắp kiểm thử', 'BONG', 59000, 'HOAT_DONG')
            """
        );
        var donHang = dichVuDonHang.taoDonHang(
            new CreateOrderRequest(
                khachHang,
                suatChieu,
                List.of(ghe),
                List.of(new CreateOrderRequest.SnackChoice(sanPham, 1)),
                List.of()
            ),
            khachHang
        );
        var lanDau = dichVuThanhToan.thanhToanTaiQuay(
            donHang.ma(),
            new BigDecimal("150000"),
            nhanVien
        );
        assertEquals(409, assertThrows(org.springframework.web.server.ResponseStatusException.class,
            () -> dichVuThanhToan.thanhToanTaiQuay(donHang.ma(), new BigDecimal("150000"), nhanVien))
            .getStatusCode().value());
        assertEquals(0, lanDau.tienThua().compareTo(new BigDecimal("11000")));
        var hoaDon = dichVuHoaDon.layHoaDon(donHang.ma(), khachHang);
        assertEquals(2, hoaDon.size());
        truyVan.update(
            "UPDATE SAN_PHAM SET gia_ban = 99999, ten_san_pham = N'Đổi tên' WHERE san_pham_id = ?",
            sanPham
        );
        truyVan.update(
            "UPDATE PHIM SET ten_phim = N'Đổi tên phim' WHERE phim_id = ?",
            phim
        );
        assertEquals(hoaDon, dichVuHoaDon.layHoaDon(donHang.ma(), khachHang));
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
    }

    @org.junit.jupiter.params.ParameterizedTest
    @org.junit.jupiter.params.provider.CsvSource({"SO_TIEN,12000,12000", "PHAN_TRAM,25,13000"})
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
        var receipt = dichVuThanhToan.thanhToanTaiQuay(order.ma(), order.tongTien(), staff);
        assertEquals(0, receipt.tienThua().signum());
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
            List.of(new CreateOrderRequest.SnackChoice(product, 1)), List.of(), null
        ));
        long idSePay = java.util.concurrent.ThreadLocalRandom.current().nextLong(1, Long.MAX_VALUE);
        assertFalse(dichVuThanhToan.xacNhanSePay(don.ma(), idSePay, BigDecimal.ONE));
        assertFalse(dichVuThanhToan.xacNhanSePay(don.ma(), idSePay, BigDecimal.ONE));
        assertEquals(List.of("SAI_SO_TIEN"), truyVan.queryForList(
            "SELECT ly_do FROM SEPAY_DOI_SOAT WHERE sepay_id=?", String.class, idSePay));
        assertTrue(dichVuThanhToan.xacNhanSePay(don.ma(), idSePay, don.tongTien()));
        assertTrue(dichVuThanhToan.xacNhanSePay(don.ma(), idSePay, don.tongTien()));
        assertEquals(0, truyVan.queryForObject(
            "SELECT COUNT(*) FROM SEPAY_DOI_SOAT WHERE sepay_id=?", Integer.class, idSePay));
        assertEquals(List.of("PENDING"), truyVan.queryForList(
            "SELECT trang_thai FROM LICH_SU_GUI_HOA_DON WHERE don_hang_id=?", String.class, don.maSo()));
        assertEquals(1, truyVan.queryForObject(
            "SELECT COUNT(*) FROM THANH_TOAN WHERE don_hang_id=? AND nha_cung_cap='SEPAY' AND ma_giao_dich=?",
            Integer.class, don.maSo(), Long.toString(idSePay)));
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
