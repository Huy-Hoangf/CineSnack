package com.cinesnack.payment.service;

import java.io.IOException;
import java.net.SocketException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpTimeoutException;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

@Component
public class DichVuOAuthGmail {

    private static final Logger boGhiLog = LoggerFactory.getLogger(DichVuOAuthGmail.class);
    private static final URI DIA_CHI_CAP_TOKEN = URI.create("https://oauth2.googleapis.com/token");

    private final String maUngDung;
    private final String khoaBiMatUngDung;
    private final String tokenLamMoi;
    private final String diaChiGui;
    private final ObjectMapper mapper;
    private final HttpClient http;

    @Autowired
    public DichVuOAuthGmail(
        @Value("${mail.gmail.client-id:}") String maUngDung,
        @Value("${mail.gmail.client-secret:}") String khoaBiMatUngDung,
        @Value("${mail.gmail.refresh-token:}") String tokenLamMoi,
        @Value("${mail.gmail.sender-email:}") String diaChiGui,
        ObjectMapper mapper
    ) {
        this(
            maUngDung,
            khoaBiMatUngDung,
            tokenLamMoi,
            diaChiGui,
            mapper,
            HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(3)).build()
        );
    }

    DichVuOAuthGmail(
        String maUngDung,
        String khoaBiMatUngDung,
        String tokenLamMoi,
        String diaChiGui,
        ObjectMapper mapper,
        HttpClient http
    ) {
        this.maUngDung = maUngDung;
        this.khoaBiMatUngDung = khoaBiMatUngDung;
        this.tokenLamMoi = tokenLamMoi;
        this.diaChiGui = diaChiGui;
        this.mapper = mapper;
        this.http = http;
    }

    @Bean("gmailOAuthPreflight")
    @ConditionalOnProperty(name = "mail.gmail.preflight-on-startup", havingValue = "true")
    ApplicationRunner kiemTraOAuthGmail() {
        return args -> {
            if (maTruyCap() != null) {
                boGhiLog.info("Kiểm tra Gmail: Google OAuth đã cấp access token");
            }
        };
    }

    String maTruyCap() {
        if (
            maUngDung.isBlank() ||
            khoaBiMatUngDung.isBlank() ||
            tokenLamMoi.isBlank() ||
            diaChiGui.isBlank()
        ) {
            boGhiLog.warn("Gmail chưa được cấu hình đầy đủ");
            return null;
        }
        String bieuMau =
            "client_id=" +
            encode(maUngDung) +
            "&client_secret=" +
            encode(khoaBiMatUngDung) +
            "&refresh_token=" +
            encode(tokenLamMoi) +
            "&grant_type=refresh_token";
        HttpRequest yeuCau = HttpRequest.newBuilder(DIA_CHI_CAP_TOKEN)
            .timeout(Duration.ofSeconds(8))
            .header("Content-Type", "application/x-www-form-urlencoded")
            .POST(HttpRequest.BodyPublishers.ofString(bieuMau))
            .build();
        try {
            HttpResponse<String> phanHoi = lamMoiThuLaiMotLan(yeuCau);
            int trangThai = phanHoi.statusCode();
            if (trangThai == 400 && loiUyQuyen(phanHoi.body())) {
                boGhiLog.warn(
                    "Google OAuth từ chối refresh token (invalid_grant). Hãy cấp quyền lại cho Gmail và cập nhật refresh token."
                );
                return null;
            }
            if (trangThai != 200) {
                boGhiLog.warn("Google OAuth trả về HTTP {} khi làm mới token Gmail", trangThai);
                return null;
            }
            String token = mapper.readTree(phanHoi.body()).path("access_token").asString("");
            if (!token.isBlank()) return token;
            boGhiLog.warn("Google OAuth không trả về access token Gmail");
        } catch (JacksonException e) {
            boGhiLog.warn("Google OAuth trả về dữ liệu không hợp lệ");
        } catch (IOException e) {
            boGhiLog.warn("Không kết nối được Google OAuth để làm mới token Gmail");
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        return null;
    }

    private HttpResponse<String> lamMoiThuLaiMotLan(HttpRequest yeuCau)
        throws IOException, InterruptedException
    {
        var noiDung = HttpResponse.BodyHandlers.ofString();
        HttpResponse<String> phanHoi;
        try {
            phanHoi = http.send(yeuCau, noiDung);
        } catch (HttpTimeoutException | SocketException e) {
            return http.send(yeuCau, noiDung);
        }
        return switch (phanHoi.statusCode()) {
            case 500, 502, 503, 504 -> http.send(yeuCau, noiDung);
            default -> phanHoi;
        };
    }

    private boolean loiUyQuyen(String noiDung) {
        if (noiDung == null || noiDung.isBlank()) return false;
        try {
            return "invalid_grant".equals(mapper.readTree(noiDung).path("error").asString(""));
        } catch (JacksonException e) {
            return false;
        }
    }

    private static String encode(String giaTri) {
        return URLEncoder.encode(giaTri, StandardCharsets.UTF_8);
    }
}
