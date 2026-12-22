package com.cinesnack.controller;

import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.cinesnack.account.config.CauHinhBaoMatApi;
import com.cinesnack.account.entity.NguoiDung;
import com.cinesnack.account.repository.KhoNguoiDung;
import com.cinesnack.booking.controller.DieuKhienDonHang;
import com.cinesnack.booking.controller.DieuKhienDonKhach;
import com.cinesnack.booking.controller.DieuKhienDonTaiQuay;
import com.cinesnack.booking.service.DichVuDonHang;
import com.cinesnack.booking.service.DichVuHetHanDon;
import com.cinesnack.catalog.controller.DieuKhienAnhPhim;
import com.cinesnack.catalog.controller.DieuKhienDanhMuc;
import com.cinesnack.catalog.controller.DieuKhienQuanLyDanhMuc;
import com.cinesnack.catalog.service.DichVuAnhPhim;
import com.cinesnack.catalog.service.DichVuDanhMuc;
import com.cinesnack.catalog.service.DichVuQuanLyDanhMuc;
import com.cinesnack.common.controller.DieuKhienCsrf;
import com.cinesnack.common.controller.XuLyNgoaiLeApi;
import com.cinesnack.invoice.controller.DieuKhienHoaDon;
import com.cinesnack.invoice.service.DichVuHoaDon;
import com.cinesnack.payment.controller.DieuKhienThanhToan;
import com.cinesnack.payment.controller.DieuKhienWebhookSePay;
import com.cinesnack.payment.service.DichVuThanhToan;
import com.cinesnack.payment.service.DichVuWebhookSePay;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.HexFormat;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.*;
import org.springframework.http.MediaType;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;
import org.springframework.test.context.web.WebAppConfiguration;
import org.springframework.test.web.servlet.*;
import org.springframework.web.context.WebApplicationContext;
import org.springframework.web.servlet.config.annotation.EnableWebMvc;
import tools.jackson.databind.ObjectMapper;

@SpringJUnitConfig(ApiSecurityKiemThu.CauHinh.class)
@WebAppConfiguration
class ApiSecurityKiemThu {

    private static final String SEPAY_TEST_SECRET = "CineSnack-test-only";
    private static final Instant SEPAY_TEST_TIME = Instant.parse("2026-11-26T09:00:00Z");

    @Configuration
    @EnableWebMvc
    @EnableWebSecurity
    @Import({
        com.cinesnack.membership.DieuKhienQuanLyHangThanhVien.class,
        com.cinesnack.common.controller.DieuKhienNhatKyQuanTri.class,
        com.cinesnack.account.controller.DieuKhienKhoiPhuc.class,
        com.cinesnack.payment.controller.DieuKhienHoanTien.class,
        CauHinhBaoMatApi.class,
        com.cinesnack.payment.controller.DieuKhienDoiSoatSePay.class,
        com.cinesnack.discount.DieuKhienUuDai.class,
        DieuKhienDonHang.class,
        DieuKhienThanhToan.class,
        com.cinesnack.payment.controller.DieuKhienChungTuGiaoDich.class,
        DieuKhienWebhookSePay.class,
        DieuKhienHoaDon.class,
        DieuKhienCsrf.class,
        DieuKhienDanhMuc.class,
        DieuKhienQuanLyDanhMuc.class,
        DieuKhienAnhPhim.class,
        DieuKhienDonTaiQuay.class,
        DieuKhienDonKhach.class,
        XuLyNgoaiLeApi.class,
        com.cinesnack.catalog.controller.DieuKhienChinhSachRap.class,
    })
    static class CauHinh {
        @Bean com.cinesnack.membership.DichVuQuanLyHangThanhVien quanLyHang() {return mock(com.cinesnack.membership.DichVuQuanLyHangThanhVien.class);}
        @Bean com.cinesnack.discount.DichVuQuanLyUuDai quanLyUuDai() { return mock(com.cinesnack.discount.DichVuQuanLyUuDai.class); }
        @Bean com.cinesnack.common.service.DichVuTraCuuNhatKy traCuuNhatKy() {
            return mock(com.cinesnack.common.service.DichVuTraCuuNhatKy.class);
        }

        @Bean
        com.cinesnack.account.service.DichVuKhoiPhuc khoiPhuc() {
            return mock(com.cinesnack.account.service.DichVuKhoiPhuc.class);
        }

        @Bean
        com.cinesnack.payment.service.DichVuHoanTien hoanTien() {
            return mock(com.cinesnack.payment.service.DichVuHoanTien.class);
        }

        @Bean
        com.cinesnack.payment.service.DichVuChungTuGiaoDich dichVuChungTu() {
            return mock(com.cinesnack.payment.service.DichVuChungTuGiaoDich.class);
        }

        @Bean
        com.cinesnack.payment.service.DichVuXacMinhChuyenKhoan dichVuXacMinh() {
            return mock(com.cinesnack.payment.service.DichVuXacMinhChuyenKhoan.class);
        }

        @Bean
        com.cinesnack.payment.service.DichVuDoiSoatSePay doiSoat() {
            return mock(com.cinesnack.payment.service.DichVuDoiSoatSePay.class);
        }

        @Bean
        com.cinesnack.catalog.service.DichVuChinhSachRap theaterPolicyService() {
            return mock(com.cinesnack.catalog.service.DichVuChinhSachRap.class);
        }

        @Bean
        DichVuAnhPhim moviePosterService() {
            return mock(DichVuAnhPhim.class);
        }

        @Bean
        KhoNguoiDung khoNguoiDung() {
            return mock(KhoNguoiDung.class);
        }

        @Bean
        DichVuDonHang dichVuDonHang() {
            return mock(DichVuDonHang.class);
        }

        @Bean
        DichVuThanhToan dichVuThanhToan() {
            return mock(DichVuThanhToan.class);
        }

        @Bean
        DichVuWebhookSePay sepayWebhook(DichVuThanhToan cacThanhToan) {
            return new DichVuWebhookSePay(
                cacThanhToan,
                new ObjectMapper(),
                Clock.fixed(SEPAY_TEST_TIME, ZoneOffset.UTC),
                SEPAY_TEST_SECRET,
                "0000000001"
            );
        }

        @Bean
        DichVuHoaDon dichVuHoaDon() {
            return mock(DichVuHoaDon.class);
        }

        @Bean
        DichVuQuanLyDanhMuc quanLyDanhMuc() {
            return mock(DichVuQuanLyDanhMuc.class);
        }

        @Bean
        com.cinesnack.booking.security.QuyenTruyCapDonKhach quyenKhach() {
            return new com.cinesnack.booking.security.QuyenTruyCapDonKhach();
        }

        @Bean
        com.cinesnack.booking.security.DichVuTokenDonKhach guestOrderTokens() {
            return mock(com.cinesnack.booking.security.DichVuTokenDonKhach.class);
        }

        @Bean
        DichVuDanhMuc danhMuc() {
            return mock(DichVuDanhMuc.class);
        }

        @Bean
        DichVuHetHanDon dichVuDonHetHan() {
            return mock(DichVuHetHanDon.class);
        }

        @Bean
        static org.springframework.validation.beanvalidation.MethodValidationPostProcessor kiemTraThamSoHam() {
            return new org.springframework.validation.beanvalidation.MethodValidationPostProcessor();
        }
    }

    @Test
    void doiSoatChiQuanTriVaCanCsrf() throws Exception {
        kiemThuHttp.perform(get("/api/admin/sepay-review")).andExpect(status().isUnauthorized());
        kiemThuHttp
            .perform(get("/api/admin/sepay-review").with(user("customer").roles("KHACH_HANG")))
            .andExpect(status().isForbidden());
        kiemThuHttp
            .perform(get("/api/admin/sepay-review").with(user("staff").roles("NHAN_VIEN")))
            .andExpect(status().isForbidden());
        kiemThuHttp
            .perform(get("/api/admin/sepay-review").with(user("admin").roles("QUAN_TRI")))
            .andExpect(status().isOk());
        kiemThuHttp
            .perform(
                post("/api/admin/sepay-review/1")
                    .with(user("admin").roles("QUAN_TRI"))
                    .contentType("application/json")
                    .content("{}")
            )
            .andExpect(status().isForbidden());
    }

    @Autowired
    WebApplicationContext nguCanh;

    @Autowired
    DichVuThanhToan dichVuThanhToan;

    @Autowired
    DichVuDonHang dichVuDonHang;

    @Autowired
    KhoNguoiDung khoNguoiDung;

    @Autowired
    PasswordEncoder boMaHoa;

    private MockMvc kiemThuHttp;

    @Test
    void sePayChapNhanKiemTraKetNoiCoChuKyMaKhongXacNhanThanhToan() throws Exception {
        long mocThoiGian = SEPAY_TEST_TIME.getEpochSecond();
        byte[] noiDung = new String(
            sepayBody("DH" + "a".repeat(28), "0000000001", "in"),
            StandardCharsets.UTF_8
        )
            .replace("\"id\":42", "\"id\":0")
            .getBytes(StandardCharsets.UTF_8);
        kiemThuHttp
            .perform(
                post("/api/webhooks/sepay")
                    .contentType(MediaType.APPLICATION_JSON)
                    .header("X-SePay-Timestamp", mocThoiGian)
                    .header("X-SePay-Signature", kySePay(mocThoiGian, noiDung))
                    .content(noiDung)
            )
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.success").value(true));
        kiemThuHttp
            .perform(
                post("/api/webhooks/sepay").contentType(MediaType.APPLICATION_JSON).content(noiDung)
            )
            .andExpect(status().isUnauthorized());
        verifyNoInteractions(dichVuThanhToan);
    }

    @Test
    void sePayChapNhanWebhookCoChuKyKhongCanPhienHayCsrf() throws Exception {
        String ma = "DH" + "a".repeat(28);
        byte[] noiDung = sepayBody(ma.toUpperCase(java.util.Locale.ROOT), "0000000001", "in");
        long mocThoiGian = SEPAY_TEST_TIME.getEpochSecond();
        kiemThuHttp
            .perform(
                post("/api/webhooks/sepay")
                    .contentType(MediaType.APPLICATION_JSON)
                    .header("X-SePay-Timestamp", mocThoiGian)
                    .header("X-SePay-Signature", kySePay(mocThoiGian, noiDung))
                    .content(noiDung)
            )
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.success").value(true));
        verify(dichVuThanhToan).xacNhanSePay(ma, 42L, new BigDecimal("150000"));
    }

    @Test
    void sePayTuChoiChuKySaiVaChuKyHetHan() throws Exception {
        long mocThoiGian = SEPAY_TEST_TIME.getEpochSecond();
        String ma = "DH" + "a".repeat(28);
        byte[] noiDung = sepayBody(ma, "0000000001", "in");
        kiemThuHttp
            .perform(
                post("/api/webhooks/sepay")
                    .contentType(MediaType.APPLICATION_JSON)
                    .header("X-SePay-Timestamp", mocThoiGian)
                    .header(
                        "X-SePay-Signature",
                        kySePay(mocThoiGian, sepayBody(ma, "0000000002", "in"))
                    )
                    .content(noiDung)
            )
            .andExpect(status().isUnauthorized());
        long stale = mocThoiGian - 301;
        kiemThuHttp
            .perform(
                post("/api/webhooks/sepay")
                    .contentType(MediaType.APPLICATION_JSON)
                    .header("X-SePay-Timestamp", stale)
                    .header("X-SePay-Signature", kySePay(stale, noiDung))
                    .content(noiDung)
            )
            .andExpect(status().isUnauthorized());
        verifyNoInteractions(dichVuThanhToan);
    }

    @Test
    void sePayBoQuaTienRaVaGhiNhanSaiTaiKhoan() throws Exception {
        String ma = "DH" + "a".repeat(28);
        long mocThoiGian = SEPAY_TEST_TIME.getEpochSecond();
        for (byte[] noiDung : new byte[][] {
            sepayBody(ma, "0000000002", "in"),
            sepayBody(ma, "0000000001", "out"),
        }) {
            kiemThuHttp
                .perform(
                    post("/api/webhooks/sepay")
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("X-SePay-Timestamp", mocThoiGian)
                        .header("X-SePay-Signature", kySePay(mocThoiGian, noiDung))
                        .content(noiDung)
                )
                .andExpect(status().isOk());
        }
        verify(dichVuThanhToan).ghiNhanSePayBatThuong(
            ma,
            42L,
            new BigDecimal("150000"),
            "SAI_TAI_KHOAN"
        );
        verify(dichVuThanhToan, never()).xacNhanSePay(anyString(), anyLong(), any());
    }

    private byte[] sepayBody(String ma, String taiKhoan, String loai) {
        return """
        {"id":42,"code":"%s","accountNumber":"%s","transferType":"%s","transferAmount":150000}
        """
            .formatted(ma, taiKhoan, loai)
            .getBytes(StandardCharsets.UTF_8);
    }

    @Test
    void chiAdminDuocXacMinhVaDocChungTu() throws Exception {
        String ma = "123e4567-e89b-12d3-a456-426614174000";
        for (String vaiTro : java.util.List.of("KHACH_HANG", "NHAN_VIEN")) {
            kiemThuHttp
                .perform(get("/api/admin/payment-evidence/" + ma).with(user("test").roles(vaiTro)))
                .andExpect(status().isForbidden());
            kiemThuHttp
                .perform(
                    post("/api/orders/DH01/payments/transfer")
                        .with(user("test").roles(vaiTro))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"transactionCode\":\"BANK123\",\"amountReceived\":100000}")
                )
                .andExpect(status().isForbidden());
        }
        kiemThuHttp
            .perform(
                post("/api/orders/DH01/payments/transfer")
                    .with(user("admin").roles("QUAN_TRI"))
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{}")
            )
            .andExpect(status().isForbidden());
        kiemThuHttp
            .perform(
                post("/api/orders/DH01/payments/transfer")
                    .with(user("admin").roles("QUAN_TRI"))
                    .with(csrf())
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{\"transactionCode\":\"BANK123\",\"amountReceived\":100000}")
            )
            .andExpect(status().isBadRequest());
        kiemThuHttp
            .perform(get("/api/admin/sepay-review/123").with(user("staff").roles("NHAN_VIEN")))
            .andExpect(status().isForbidden());
        kiemThuHttp
            .perform(get("/api/admin/sepay-review/123").with(user("admin").roles("QUAN_TRI")))
            .andExpect(status().isOk());
    }

    @Test
    void sePayNhanDienMaDayDuTuNoiDungKhiMaRong() throws Exception {
        String ma = "DH" + "a".repeat(28);
        long mocThoiGian = SEPAY_TEST_TIME.getEpochSecond();
        byte[] noiDung = """
        {"id":43,"code":null,"content":"MB %s chuyen tien","accountNumber":"0000000001","transferType":"in","transferAmount":150000}
        """
            .formatted(ma)
            .getBytes(StandardCharsets.UTF_8);
        kiemThuHttp
            .perform(
                post("/api/webhooks/sepay")
                    .contentType(MediaType.APPLICATION_JSON)
                    .header("X-SePay-Timestamp", mocThoiGian)
                    .header("X-SePay-Signature", kySePay(mocThoiGian, noiDung))
                    .content(noiDung)
            )
            .andExpect(status().isOk());
        verify(dichVuThanhToan).xacNhanSePay(ma, 43L, new BigDecimal("150000"));
    }

    private String kySePay(long mocThoiGian, byte[] noiDung) throws Exception {
        Mac hmac = Mac.getInstance("HmacSHA256");
        hmac.init(
            new SecretKeySpec(SEPAY_TEST_SECRET.getBytes(StandardCharsets.UTF_8), "HmacSHA256")
        );
        hmac.update((mocThoiGian + ".").getBytes(StandardCharsets.US_ASCII));
        return "sha256=" + HexFormat.of().formatHex(hmac.doFinal(noiDung));
    }

    @Test
    void nhanVienBiChuyenKhoiTrangChuCongKhaiConKhachDuocVao() throws Exception {
        for (String path : new String[] { "/", "/index.html", "/html/index.html" }) {
            for (String vaiTro : new String[] { "QUAN_TRI", "NHAN_VIEN" }) {
                kiemThuHttp
                    .perform(get(path).with(user("worker").roles(vaiTro)))
                    .andExpect(status().isFound())
                    .andExpect(redirectedUrl("/html/admin.html"));
            }
            // This test context has no static homepage; 404 means security passed it through.
            kiemThuHttp.perform(get(path)).andExpect(status().isNotFound());
            for (String vaiTro : new String[] { "KHACH_HANG" }) {
                kiemThuHttp
                    .perform(get(path).with(user("other").roles(vaiTro)))
                    .andExpect(status().isNotFound());
            }
        }
    }

    @Test
    void nhanVienKhongDuocTaoDonOnlineHoacDonKhach() throws Exception {
        String noiDung =
            "{\"requestId\":\"checkout-test\",\"email\":\"buyer@example.com\",\"seatIds\":[],\"snacks\":[],\"combos\":[{\"comboId\":1,\"quantity\":1}]}";
        for (String vaiTro : new String[] { "NHAN_VIEN", "QUAN_TRI" }) {
            for (String path : new String[] { "/api/orders", "/api/guest/orders" }) {
                kiemThuHttp
                    .perform(
                        post(path)
                            .with(user("worker").roles(vaiTro))
                            .with(csrf())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(noiDung)
                    )
                    .andExpect(status().isForbidden());
            }
        }
        verifyNoInteractions(dichVuDonHang);
    }

    @Test
    void duongDanChinhSachKiemTraDuLieuQuyenQuanTriVaCsrf() throws Exception {
        var policyService = nguCanh.getBean(com.cinesnack.catalog.service.DichVuChinhSachRap.class);
        reset(policyService);
        String valid =
            "{\"weekdayRegular\":70000,\"weekdayVip\":90000,\"weekendRegular\":100000,\"weekendVip\":130000,\"weekdayCouple\":150000,\"weekendCouple\":220000}";
        for (String vaiTro : new String[] { "NHAN_VIEN", "KHACH_HANG" }) {
            kiemThuHttp
                .perform(get("/api/admin/theater-policy").with(user("user").roles(vaiTro)))
                .andExpect(status().isForbidden());
            kiemThuHttp
                .perform(
                    put("/api/admin/rooms/1/pricing")
                        .with(user("user").roles(vaiTro))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(valid)
                )
                .andExpect(status().isForbidden());
        }
        kiemThuHttp
            .perform(
                put("/api/admin/theater-policy")
                    .with(user("admin").roles("QUAN_TRI"))
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{\"lateCheckInMinutes\":15}")
            )
            .andExpect(status().isForbidden());
        for (String invalid : new String[] {
            valid.replace("70000", "0.5"),
            valid.replace("90000", "1"),
            valid.replace("70000", "-1"),
            valid.replace("70000", "10000000000"),
        }) {
            kiemThuHttp
                .perform(
                    put("/api/admin/rooms/1/pricing")
                        .with(user("admin").roles("QUAN_TRI"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalid)
                )
                .andExpect(status().isBadRequest());
        }
        for (String invalid : new String[] { "-1", "601", "0.5", "600.5" }) {
            kiemThuHttp
                .perform(
                    put("/api/admin/theater-policy")
                        .with(user("admin").roles("QUAN_TRI"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"lateCheckInMinutes\":" + invalid + "}")
                )
                .andExpect(status().isBadRequest());
        }
        verifyNoInteractions(policyService);
        kiemThuHttp
            .perform(
                put("/api/admin/rooms/1/pricing")
                    .with(user("admin").roles("QUAN_TRI"))
                    .with(csrf())
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(valid)
            )
            .andExpect(status().isOk());
        verify(policyService).luuBangGia(eq(1L), any(), eq("admin"));
        kiemThuHttp
            .perform(
                put("/api/admin/theater-policy")
                    .with(user("admin").roles("QUAN_TRI"))
                    .with(csrf())
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{\"lateCheckInMinutes\":null}")
            )
            .andExpect(status().isOk());
        verify(policyService).luuChinhSach(
            new com.cinesnack.catalog.dto.ChinhSachRap.CauHinh(null),
            "admin"
        );
    }

    @Test
    void taiPhimNhieuPhanCanQuanTriVaCsrf() throws Exception {
        var phim = new org.springframework.mock.web.MockMultipartFile(
            "movie",
            "",
            "application/json",
            "{\"name\":\"Phim\",\"genre\":\"Drama\",\"duration\":120,\"ageRating\":\"P\",\"status\":\"SAP_CHIEU\"}".getBytes(
                java.nio.charset.StandardCharsets.UTF_8
            )
        );
        kiemThuHttp
            .perform(
                multipart("/api/admin/movies")
                    .file(phim)
                    .with(user("staff").roles("NHAN_VIEN"))
                    .with(csrf())
            )
            .andExpect(status().isForbidden());
        kiemThuHttp
            .perform(
                multipart("/api/admin/movies").file(phim).with(user("admin").roles("QUAN_TRI"))
            )
            .andExpect(status().isForbidden());
        kiemThuHttp
            .perform(
                multipart("/api/admin/movies")
                    .file(phim)
                    .with(user("admin").roles("QUAN_TRI"))
                    .with(csrf())
            )
            .andExpect(status().isCreated());
    }

    @Test
    void baoVeThaoTacSuCo() throws Exception {
        for (String duongDan : java.util.List.of("/api/admin/showtimes/1/cancellation/emergency",
                "/api/admin/rooms/1/incident", "/api/admin/rooms/1/incident/restore")) {
            for (String vaiTro : java.util.List.of("NHAN_VIEN", "KHACH_HANG")) {
                kiemThuHttp.perform(post(duongDan).with(user("test").roles(vaiTro)).with(csrf()))
                    .andExpect(status().isForbidden());
            }
            kiemThuHttp.perform(post(duongDan).with(user("test").roles("QUAN_TRI")))
                .andExpect(status().isForbidden());
        }
    }

    @BeforeEach
    void chuanBi() {
        reset(dichVuThanhToan, dichVuDonHang, khoNguoiDung);
        kiemThuHttp = org.springframework.test.web.servlet.setup.MockMvcBuilders.webAppContextSetup(
            nguCanh
        )
            .apply(springSecurity())
            .build();
    }

    @Test
    void khachLayDonTheoPhienVaCanCsrfKhiTao() throws Exception {
        kiemThuHttp.perform(get("/api/guest/orders")).andExpect(status().isOk());
        String noiDung =
            "{\"requestId\":\"checkout-test\",\"email\":\"guest@example.com\",\"seatIds\":[],\"snacks\":[],\"combos\":[{\"comboId\":1,\"quantity\":1}]}";
        kiemThuHttp
            .perform(
                post("/api/guest/orders").contentType(MediaType.APPLICATION_JSON).content(noiDung)
            )
            .andExpect(status().isForbidden());
        when(dichVuDonHang.taoDonKhach(any(), anyString(),anySet())).thenReturn(
            new com.cinesnack.booking.entity.DonHang(
                7L,
                null,
                "DHGUEST",
                "guest@example.com",
                java.math.BigDecimal.TEN,
                "CHO_THANH_TOAN",
                null,
                java.time.LocalDateTime.of(2026, 10, 15, 10, 0)
            )
        );
        kiemThuHttp
            .perform(
                post("/api/guest/orders")
                    .with(csrf())
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(noiDung)
            )
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.email").value("guest@example.com"));
    }

    @Test
    void chiQuanTriDuocQuanLyPhimVaSuatChieu() throws Exception {
        for (String path : new String[] {
            "/api/admin/movies",
            "/api/admin/showtimes",
            "/api/admin/showtimes/timeline?date=2026-11-09",
            "/api/admin/rooms",
        }) {
            kiemThuHttp
                .perform(get(path).with(user("staff").roles("NHAN_VIEN")))
                .andExpect(status().isForbidden());
            kiemThuHttp
                .perform(get(path).with(user("admin").roles("QUAN_TRI")))
                .andExpect(status().isOk());
        }
        for (String path : new String[] { "/api/admin/movies/1", "/api/admin/showtimes/1" }) {
            kiemThuHttp
                .perform(delete(path).with(user("staff").roles("NHAN_VIEN")).with(csrf()))
                .andExpect(status().isForbidden());
            kiemThuHttp
                .perform(delete(path).with(user("admin").roles("QUAN_TRI")).with(csrf()))
                .andExpect(status().isNoContent());
        }
    }

    @Test
    void chiNhanVienDuocTaoDonTaiQuay() throws Exception {
        String noiDung =
            "{\"requestId\":\"checkout-test\",\"email\":\"guest@example.com\",\"seatIds\":[],\"snacks\":[],\"combos\":[{\"comboId\":1,\"quantity\":1}]}";
        kiemThuHttp
            .perform(
                post("/api/admin/orders")
                    .with(user("admin").roles("QUAN_TRI"))
                    .with(csrf())
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(noiDung)
            )
            .andExpect(status().isForbidden());
        kiemThuHttp
            .perform(
                post("/api/admin/orders")
                    .with(user("staff").roles("NHAN_VIEN"))
                    .with(csrf())
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(noiDung)
            )
            .andExpect(status().isCreated());
        verify(dichVuDonHang).taoDonTaiQuay(any(), eq("staff"));
    }

    @Test
    void chiNhanVienDuocTraCuuThanhVienTaiQuay() throws Exception {
        String noiDung = """
            {"email":"member@example.test","seatIds":[],"snacks":[],"combos":[{"comboId":1,"quantity":1}]}
            """;
        for (String vaiTro : new String[]{"KHACH_HANG", "QUAN_TRI"}) {
            kiemThuHttp.perform(post("/api/admin/orders/member-preview")
                .with(user("other").roles(vaiTro)).with(csrf())
                .contentType(MediaType.APPLICATION_JSON).content(noiDung))
                .andExpect(status().isForbidden());
        }
        kiemThuHttp.perform(post("/api/admin/orders/member-preview")
            .with(user("staff").roles("NHAN_VIEN")).with(csrf())
            .contentType(MediaType.APPLICATION_JSON).content(noiDung))
            .andExpect(status().isOk());
        verify(dichVuDonHang).xemTruocThanhVienTaiQuay(any(), eq("staff"));
    }

    @Test
    void khachDuocXemDanhMucNhungThamSoSaiBiChan() throws Exception {
        kiemThuHttp
            .perform(get("/api/movies"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$").isArray());
        kiemThuHttp.perform(get("/api/movies?size=101")).andExpect(status().isBadRequest());
        kiemThuHttp.perform(get("/api/showtimes?movieId=0")).andExpect(status().isBadRequest());
        kiemThuHttp
            .perform(get("/api/admin/orders").with(user("customer").roles("KHACH_HANG")))
            .andExpect(status().isForbidden());
    }

    @Test
    void khachDuocLayPhimTheoMa() throws Exception {
        kiemThuHttp.perform(get("/api/movies/1")).andExpect(status().isOk());
        kiemThuHttp.perform(get("/api/movies/0")).andExpect(status().isBadRequest());
    }

    @Test
    void chuaDangNhapKhongDuocXemDon() throws Exception {
        kiemThuHttp.perform(get("/api/orders/DH01")).andExpect(status().isUnauthorized());
        verifyNoInteractions(dichVuDonHang);
    }

    @Test
    void khachKhongThuTienDuCoCsrf() throws Exception {
        kiemThuHttp
            .perform(
                post("/api/orders/DH01/payments/cash")
                    .with(user("customer").roles("KHACH_HANG"))
                    .with(csrf())
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{\"amountReceived\":250000}")
            )
            .andExpect(status().isForbidden());
        verifyNoInteractions(dichVuThanhToan);
    }

    @Test
    void thuTienCanMaCsrf() throws Exception {
        kiemThuHttp
            .perform(
                post("/api/orders/DH01/payments/cash")
                    .with(user("staff").roles("NHAN_VIEN"))
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{\"amountReceived\":250000}")
            )
            .andExpect(status().isForbidden());
        verifyNoInteractions(dichVuThanhToan);
    }

    @Test
    void nhanVienDuocThuTien() throws Exception {
        var thanhToan = new com.cinesnack.payment.entity.ThanhToan(
            1L,
            1L,
            "TM01",
            "TIEN_MAT",
            new java.math.BigDecimal("229000"),
            "THANH_CONG",
            java.time.LocalDateTime.of(2026, 10, 14, 10, 0)
        );
        when(
            dichVuThanhToan.thanhToanTaiQuay("DH01", new java.math.BigDecimal("250000"), "staff")
        ).thenReturn(new DichVuThanhToan.BienLai(thanhToan, new java.math.BigDecimal("21000")));
        kiemThuHttp
            .perform(
                post("/api/orders/DH01/payments/cash")
                    .with(user("staff").roles("NHAN_VIEN"))
                    .with(csrf())
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{\"amountReceived\":250000}")
            )
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.payment.amount").value(229000))
            .andExpect(jsonPath("$.change").value(21000));
        verify(dichVuThanhToan).thanhToanTaiQuay(
            "DH01",
            new java.math.BigDecimal("250000"),
            "staff"
        );
    }

    @Test
    void doiTenTiengVietVanGiuHopDongJson() throws Exception {
        var donHang = new com.cinesnack.booking.entity.DonHang(
            1L,
            1L,
            "DH01",
            "customer@example.com",
            java.math.BigDecimal.TEN,
            "CHO_THANH_TOAN",
            null,
            java.time.LocalDateTime.of(2026, 10, 14, 10, 0)
        );
        when(dichVuDonHang.layChiTiet("DH01", "customer")).thenReturn(
            new DichVuDonHang.ChiTiet(donHang, java.util.List.of(), java.util.List.of())
        );
        kiemThuHttp
            .perform(get("/api/orders/DH01").with(user("customer").roles("KHACH_HANG")))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.order.code").value("DH01"))
            .andExpect(jsonPath("$.order.total").value(10))
            .andExpect(jsonPath("$.tickets").isArray())
            .andExpect(jsonPath("$.snacks").isArray())
            .andExpect(jsonPath("$.donHang").doesNotExist());
    }

    @Test
    void tuChoiTienLeVaJsonSaiTruocXuLy() throws Exception {
        for (String noiDung : new String[] { "{\"amountReceived\":0.5}", "{}", "not json" }) {
            kiemThuHttp
                .perform(
                    post("/api/orders/DH01/payments/cash")
                        .with(user("staff").roles("NHAN_VIEN"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(noiDung)
                )
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").exists());
        }
        verifyNoInteractions(dichVuThanhToan);
    }

    @Test
    void tuChoiSoLuongVaThuDienTuSai() throws Exception {
        kiemThuHttp
            .perform(
                post("/api/guest/orders")
                    .with(csrf())
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(
                        "{\"requestId\":\"checkout-test\",\"email\":\"invalid\",\"seatIds\":[],\"snacks\":[],\"combos\":[]}"
                    )
            )
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.errors.email").value("Địa chỉ email không hợp lệ."));
        for (String noiDung : new String[] {
            "{\"requestId\":\"checkout-test\",\"email\":\"invalid\",\"seatIds\":[],\"snacks\":[],\"combos\":[{\"comboId\":1,\"quantity\":1}]}",
            "{\"requestId\":\"checkout-test\",\"email\":\"user@example.com\",\"seatIds\":[],\"snacks\":[],\"combos\":[{\"comboId\":1,\"quantity\":11}]}",
        }) {
            kiemThuHttp
                .perform(
                    post("/api/orders")
                        .with(user("customer").roles("KHACH_HANG"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(noiDung)
                )
                .andExpect(status().isBadRequest());
        }
        verifyNoInteractions(dichVuDonHang);
    }

    @Test
    void tuChoiKichThuocTrangVaMaDonSai() throws Exception {
        kiemThuHttp
            .perform(get("/api/orders?size=101").with(user("customer").roles("KHACH_HANG")))
            .andExpect(status().isBadRequest());
        kiemThuHttp
            .perform(get("/api/orders/bad-code").with(user("customer").roles("KHACH_HANG")))
            .andExpect(status().isBadRequest());
        verifyNoInteractions(dichVuDonHang);
    }

    @Test
    void xacThucKiemTraMatKhauBcrypt() throws Exception {
        String matKhau = "test-only-password";
        when(khoNguoiDung.timTheoThuDienTu("staff@example.com")).thenReturn(
            new NguoiDung(2, "staff@example.com", boMaHoa.encode(matKhau), "NHAN_VIEN", "HOAT_DONG")
        );
        kiemThuHttp
            .perform(get("/api/csrf").with(httpBasic("staff@example.com", matKhau)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.token").isNotEmpty());
        kiemThuHttp
            .perform(get("/api/csrf").with(httpBasic("staff@example.com", "wrong")))
            .andExpect(status().isUnauthorized());
    }

    @Test
    void khoiPhucCongKhaiVanCanCsrfVaHoanTienChiAdmin() throws Exception {
        String yeuCau = "{\"email\":\"khach@example.test\",\"orderCode\":\"DH001\"}";
        kiemThuHttp
            .perform(
                post("/api/recovery/guest").contentType(MediaType.APPLICATION_JSON).content(yeuCau)
            )
            .andExpect(status().isForbidden());
        kiemThuHttp
            .perform(
                post("/api/recovery/guest")
                    .with(csrf())
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(yeuCau)
            )
            .andExpect(status().isAccepted())
            .andExpect(
                jsonPath("$.message").value(
                    org.hamcrest.Matchers.startsWith("Nếu thông tin phù hợp")
                )
            );
        kiemThuHttp
            .perform(
                post("/api/recovery/password")
                    .with(csrf())
                    .with(user("staff@example.com").roles("NHAN_VIEN"))
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(yeuCau)
            )
            .andExpect(status().isForbidden());
        kiemThuHttp
            .perform(
                post("/api/recovery/password/confirm")
                    .with(csrf())
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{\"token\":\"khong-hop-le\",\"password\":\"MatKhauMoi123\"}")
            )
            .andExpect(status().isBadRequest());
        for (String vaiTro : java.util.List.of("NHAN_VIEN", "KHACH_HANG")) {
            kiemThuHttp
                .perform(get("/api/admin/refunds/1").with(user("a@example.test").roles(vaiTro)))
                .andExpect(status().isForbidden());
            kiemThuHttp
                .perform(
                    post("/api/admin/refunds/1/prepare")
                        .with(csrf())
                        .with(user("a@example.test").roles(vaiTro))
                )
                .andExpect(status().isForbidden());
        }
        kiemThuHttp
            .perform(
                post("/api/admin/refunds/1/prepare").with(user("a@example.test").roles("QUAN_TRI"))
            )
            .andExpect(status().isForbidden());
        kiemThuHttp
            .perform(get("/api/admin/refunds/1").with(user("a@example.test").roles("QUAN_TRI")))
            .andExpect(status().isOk());
    }
    @Test
    void nhatKyChiAdminDuocXemVaKhongCoApiXoa() throws Exception {
        kiemThuHttp.perform(get("/api/admin/audit-log")).andExpect(status().isUnauthorized());
        for(String vaiTro:java.util.List.of("NHAN_VIEN","KHACH_HANG"))
            kiemThuHttp.perform(get("/api/admin/audit-log").with(user("a@example.test").roles(vaiTro))).andExpect(status().isForbidden());
        kiemThuHttp.perform(get("/api/admin/audit-log").with(user("a@example.test").roles("QUAN_TRI"))).andExpect(status().isOk());
        kiemThuHttp.perform(delete("/api/admin/audit-log").with(csrf()).with(user("a@example.test").roles("QUAN_TRI"))).andExpect(status().isMethodNotAllowed());
    }

    @Test
    void trangVanHanhChanKhachTruyCapTrucTiepVaAdminMacDinhKhongMoChoStaff() throws Exception {
        kiemThuHttp.perform(get("/html/admin.html")).andExpect(status().is3xxRedirection());
        kiemThuHttp.perform(get("/html/theater.html")).andExpect(status().is3xxRedirection());
        kiemThuHttp.perform(get("/html/admin.html").with(user("buyer@example.test").roles("KHACH_HANG")))
            .andExpect(status().is3xxRedirection()).andExpect(redirectedUrl("/html/index.html"));
        kiemThuHttp.perform(get("/api/admin/chuc-nang-moi").with(user("staff@example.test").roles("NHAN_VIEN")))
            .andExpect(status().isForbidden());
    }

    @Test
    void baApiTaoDonBatBuocMaYeuCauNhungBaoGiaKhongBatBuoc() throws Exception {
        String noiDung="{\"email\":\"khach@example.test\",\"seatIds\":[],\"snacks\":[],\"combos\":[]}";
        String[] duongDan={"/api/guest/orders","/api/orders","/api/admin/orders"};
        String[] vaiTro={null,"KHACH_HANG","NHAN_VIEN"};
        for(int i=0;i<duongDan.length;i++) {
            var lenh=post(duongDan[i]).with(csrf()).contentType(MediaType.APPLICATION_JSON).content(noiDung);
            if(vaiTro[i]!=null)lenh.with(user("kiemthu@example.test").roles(vaiTro[i]));
            kiemThuHttp.perform(lenh).andExpect(status().isBadRequest()).andExpect(jsonPath("$.errors.requestId").exists());
        }
        kiemThuHttp.perform(post("/api/discounts/preview").with(csrf()).contentType(MediaType.APPLICATION_JSON).content(noiDung)).andExpect(status().isOk());
    }
    @Test
    void loiTrongDanhSachDungTenJsonCongKhai() throws Exception {
        kiemThuHttp.perform(post("/api/guest/orders").with(csrf()).contentType(MediaType.APPLICATION_JSON)
            .content("{\"requestId\":\"kt-field\",\"email\":\"khach@example.test\",\"seatIds\":[],\"snacks\":[],\"combos\":[{\"comboId\":1,\"quantity\":11}]}"))
            .andExpect(status().isBadRequest()).andExpect(jsonPath("$.errors['combos[0].quantity']").exists());
    }
    @Test
    void quanLyHangThanhVienChiAdminVaCanCsrf() throws Exception {
        for(String vaiTro:java.util.List.of("NHAN_VIEN","KHACH_HANG"))kiemThuHttp.perform(get("/api/admin/membership-tiers").with(user("a@example.test").roles(vaiTro))).andExpect(status().isForbidden());
        kiemThuHttp.perform(get("/api/admin/membership-tiers").with(user("a@example.test").roles("QUAN_TRI"))).andExpect(status().isOk());
        kiemThuHttp.perform(put("/api/admin/membership-tiers/SILVER").with(user("a@example.test").roles("QUAN_TRI")).contentType(MediaType.APPLICATION_JSON).content("{}"))
            .andExpect(status().isForbidden());
    }
}
