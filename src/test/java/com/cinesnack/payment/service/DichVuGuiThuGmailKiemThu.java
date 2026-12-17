package com.cinesnack.payment.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import java.math.BigDecimal;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpTimeoutException;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.DefaultApplicationArguments;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import tools.jackson.databind.ObjectMapper;

@ExtendWith(OutputCaptureExtension.class)
class DichVuGuiThuGmailKiemThu {

    private final ThanhToanDaXacNhan thanhToan = new ThanhToanDaXacNhan(
        "DH01",
        "customer@example.com",
        new BigDecimal("229000")
    );
    private final ChiTietThuThanhToan chiTiet = BoTaoPdfHoaDonKiemThu.chiTiet();
    private static final byte[] PDF = "%PDF-sample".getBytes(StandardCharsets.US_ASCII);

    @Test
    @SuppressWarnings("unchecked")
    void lamMoiTokenRoiGuiThuDonHangDaMaHoa() throws Exception {
        HttpClient http = mock(HttpClient.class);
        HttpResponse<String> tokenResponse = mock(HttpResponse.class);
        HttpResponse<String> sendResponse = mock(HttpResponse.class);
        when(tokenResponse.statusCode()).thenReturn(200);
        when(tokenResponse.body()).thenReturn("{\"access_token\":\"access-token\"}");
        when(sendResponse.statusCode()).thenReturn(200);
        when(http.send(any(HttpRequest.class), any(HttpResponse.BodyHandler.class))).thenReturn(
            tokenResponse,
            sendResponse
        );

        var client = client(
            "client-id",
            "client-secret",
            "refresh-token",
            "sender@gmail.com",
            new ObjectMapper(),
            http
        );
        assertEquals(DichVuGuiThuGmail.KetQua.SENT, client.guiThu(thanhToan, chiTiet, PDF));

        ArgumentCaptor<HttpRequest> requests = ArgumentCaptor.forClass(HttpRequest.class);
        verify(http, times(2)).send(requests.capture(), any(HttpResponse.BodyHandler.class));
        assertEquals(
            "https://oauth2.googleapis.com/token",
            requests.getAllValues().get(0).uri().toString()
        );
        assertEquals(
            "https://gmail.googleapis.com/gmail/v1/users/me/messages/send",
            requests.getAllValues().get(1).uri().toString()
        );
        assertEquals(
            "Bearer access-token",
            requests.getAllValues().get(1).headers().firstValue("Authorization").orElseThrow()
        );

        String mime = mime(
            new BoTaoThuGmail(
                "sender@gmail.com",
                "http://localhost:8080",
                new ObjectMapper()
            ).taoJsonThu(thanhToan, chiTiet, PDF)
        );
        assertTrue(mime.contains("To: customer@example.com"));
        assertTrue(mime.contains("From: CineSnack <sender@gmail.com>"));
        assertTrue(
            mime.contains(
                Base64.getEncoder().encodeToString(
                    "Xác nhận thanh toán đơn DH01".getBytes(StandardCharsets.UTF_8)
                )
            )
        );
        String noiDung = new String(partBody(mime, 1), StandardCharsets.UTF_8);
        assertTrue(noiDung.contains("Tổng tiền: 229000 VND."));
        assertTrue(noiDung.contains("Mã in vé ghế A1 — VE123"));
        assertTrue(noiDung.contains("Mã nhận bắp nước — HDB123"));
        assertTrue(noiDung.contains("/html/orders.html?code=DH01"));
        assertTrue(
            mime.contains("Content-Disposition: attachment; filename=\"CineSnack-HoaDon-DH01.pdf\"")
        );
        assertArrayEquals(PDF, partBody(mime, 2));
    }

    @Test
    void thieuThongTinXacThucKhongGoiApi() {
        HttpClient http = mock(HttpClient.class);
        var client = client("", "", "", "", new ObjectMapper(), http);
        assertEquals(DichVuGuiThuGmail.KetQua.FAILED, client.guiThu(thanhToan, chiTiet, PDF));
        verifyNoInteractions(http);
    }

    @Test
    void thuChoKhachCoLienKetKhoiPhuc() {
        String json = new BoTaoThuGmail(
            "sender@gmail.com",
            "https://cinema.example",
            new ObjectMapper()
        ).taoJsonThu(
            new ThanhToanDaXacNhan("DH01", "guest@example.com", BigDecimal.TEN, "123.token"),
            chiTiet,
            PDF
        );
        String noiDung = new String(partBody(mime(json), 1), StandardCharsets.UTF_8);
        assertTrue(
            noiDung.contains(
                "https://cinema.example/html/orders.html?code=DH01&guest=1#access=123.token"
            )
        );
    }

    @Test
    @SuppressWarnings("unchecked")
    void loiUyQuyenGhiNhatKyCapQuyenLaiVaKhongThuLaiHayGui(CapturedOutput output) throws Exception {
        HttpClient http = mock(HttpClient.class);
        HttpResponse<String> tokenResponse = mock(HttpResponse.class);
        when(tokenResponse.statusCode()).thenReturn(400);
        when(tokenResponse.body()).thenReturn(
            "{\"error\":\"invalid_grant\",\"error_description\":\"private-details\"}"
        );
        when(http.send(any(HttpRequest.class), any(HttpResponse.BodyHandler.class))).thenReturn(
            tokenResponse
        );

        var client = client(
            "client-id",
            "client-secret",
            "refresh-token",
            "sender@gmail.com",
            new ObjectMapper(),
            http
        );
        assertEquals(DichVuGuiThuGmail.KetQua.FAILED, client.guiThu(thanhToan, chiTiet, PDF));
        assertTrue(output.getAll().contains("invalid_grant"));
        assertFalse(output.getAll().contains("private-details"));

        verify(http, times(1)).send(any(HttpRequest.class), any(HttpResponse.BodyHandler.class));
    }

    @Test
    @SuppressWarnings("unchecked")
    void thuLaiLoiTokenTamThoiTruocMotLanGui() throws Exception {
        HttpClient http = mock(HttpClient.class);
        var unavailable = phanHoi(503, "");
        var token = phanHoi(200, "{\"access_token\":\"token\"}");
        var thanhCong = phanHoi(200, "");
        when(http.send(any(HttpRequest.class), any(HttpResponse.BodyHandler.class))).thenReturn(
            unavailable,
            token,
            thanhCong
        );

        assertEquals(DichVuGuiThuGmail.KetQua.SENT, client(http).guiThu(thanhToan, chiTiet, PDF));
        verify(http, times(2)).send(
            argThat(yeuCau -> yeuCau.uri().getHost().equals("oauth2.googleapis.com")),
            any(HttpResponse.BodyHandler.class)
        );
        verify(http).send(
            argThat(yeuCau -> yeuCau.uri().getHost().equals("gmail.googleapis.com")),
            any(HttpResponse.BodyHandler.class)
        );
    }

    @Test
    @SuppressWarnings("unchecked")
    void dungSauHaiLanTokenQuaHanVaKhongGui() throws Exception {
        HttpClient http = mock(HttpClient.class);
        when(http.send(any(HttpRequest.class), any(HttpResponse.BodyHandler.class))).thenThrow(
            new HttpTimeoutException("timeout")
        );

        assertEquals(DichVuGuiThuGmail.KetQua.FAILED, client(http).guiThu(thanhToan, chiTiet, PDF));
        verify(http, times(2)).send(
            argThat(yeuCau -> yeuCau.uri().getHost().equals("oauth2.googleapis.com")),
            any(HttpResponse.BodyHandler.class)
        );
        verifyNoMoreInteractions(http);
    }

    @Test
    @SuppressWarnings("unchecked")
    void khongThuLaiLoiMayChuKhiGui() throws Exception {
        HttpClient http = mock(HttpClient.class);
        var token = phanHoi(200, "{\"access_token\":\"token\"}");
        var unavailable = phanHoi(503, "");
        when(http.send(any(HttpRequest.class), any(HttpResponse.BodyHandler.class))).thenReturn(
            token,
            unavailable
        );

        assertEquals(
            DichVuGuiThuGmail.KetQua.UNKNOWN,
            client(http).guiThu(thanhToan, chiTiet, PDF)
        );
        verify(http, times(2)).send(any(HttpRequest.class), any(HttpResponse.BodyHandler.class));
    }

    @Test
    @SuppressWarnings("unchecked")
    void kiemTraOAuthKhiKhoiDongCanBatRiengVaChiGoiOAuth(CapturedOutput output) throws Exception {
        HttpClient http = mock(HttpClient.class);
        var token = phanHoi(200, "{\"access_token\":\"private-token\"}");
        when(http.send(any(HttpRequest.class), any(HttpResponse.BodyHandler.class))).thenReturn(
            token
        );
        var context = new ApplicationContextRunner().withBean(DichVuOAuthGmail.class, () ->
            new DichVuOAuthGmail(
                "id",
                "secret",
                "refresh",
                "sender@gmail.com",
                new ObjectMapper(),
                http
            )
        );

        context.run(application -> assertFalse(application.containsBean("gmailOAuthPreflight")));
        verifyNoInteractions(http);
        context.withPropertyValues("mail.gmail.preflight-on-startup=true").run(application -> {
            application
                .getBean("gmailOAuthPreflight", ApplicationRunner.class)
                .run(new DefaultApplicationArguments());
            assertTrue(output.getAll().contains("access token"));
            assertFalse(output.getAll().contains("private-token"));
        });

        verify(http).send(
            argThat(yeuCau -> yeuCau.uri().getHost().equals("oauth2.googleapis.com")),
            any(HttpResponse.BodyHandler.class)
        );
        verifyNoMoreInteractions(http);
    }

    @Test
    @SuppressWarnings("unchecked")
    void quaHanKhiGuiDeTrangThaiChuaRo() throws Exception {
        HttpClient http = mock(HttpClient.class);
        HttpResponse<String> tokenResponse = mock(HttpResponse.class);
        when(tokenResponse.statusCode()).thenReturn(200);
        when(tokenResponse.body()).thenReturn("{\"access_token\":\"token\"}");
        when(http.send(any(HttpRequest.class), any(HttpResponse.BodyHandler.class)))
            .thenReturn(tokenResponse)
            .thenThrow(new HttpTimeoutException("timeout"));
        var client = client(
            "id",
            "secret",
            "refresh",
            "sender@gmail.com",
            new ObjectMapper(),
            http
        );
        assertEquals(DichVuGuiThuGmail.KetQua.UNKNOWN, client.guiThu(thanhToan, chiTiet, PDF));
        verify(http, times(2)).send(any(HttpRequest.class), any(HttpResponse.BodyHandler.class));
    }

    private static DichVuGuiThuGmail client(HttpClient http) {
        return client("id", "secret", "refresh", "sender@gmail.com", new ObjectMapper(), http);
    }

    private static DichVuGuiThuGmail client(
        String maUngDung,
        String khoaBiMatUngDung,
        String tokenLamMoi,
        String senderEmail,
        ObjectMapper mapper,
        HttpClient http
    ) {
        return client(
            maUngDung,
            khoaBiMatUngDung,
            tokenLamMoi,
            senderEmail,
            "http://localhost:8080",
            mapper,
            http
        );
    }

    private static DichVuGuiThuGmail client(
        String maUngDung,
        String khoaBiMatUngDung,
        String tokenLamMoi,
        String senderEmail,
        String publicBaseUrl,
        ObjectMapper mapper,
        HttpClient http
    ) {
        return new DichVuGuiThuGmail(
            new DichVuOAuthGmail(
                maUngDung,
                khoaBiMatUngDung,
                tokenLamMoi,
                senderEmail,
                mapper,
                http
            ),
            new BoTaoThuGmail(senderEmail, publicBaseUrl, mapper),
            http
        );
    }

    @SuppressWarnings("unchecked")
    private static HttpResponse<String> phanHoi(int trangThai, String noiDung) {
        HttpResponse<String> phanHoi = mock(HttpResponse.class);
        when(phanHoi.statusCode()).thenReturn(trangThai);
        when(phanHoi.body()).thenReturn(noiDung);
        return phanHoi;
    }

    private static String mime(String json) {
        String raw = new ObjectMapper().readTree(json).get("raw").asString();
        return new String(Base64.getUrlDecoder().decode(raw), StandardCharsets.UTF_8);
    }

    private static byte[] partBody(String mime, int partIndex) {
        String boundary = mime.split("boundary=\"", 2)[1].split("\"", 2)[0];
        String part = mime.split("--" + boundary)[partIndex];
        return Base64.getMimeDecoder().decode(part.substring(part.indexOf("\r\n\r\n") + 4));
    }
}
