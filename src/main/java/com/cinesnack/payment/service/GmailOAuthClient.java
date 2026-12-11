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
public class GmailOAuthClient {

    private static final Logger log = LoggerFactory.getLogger(GmailOAuthClient.class);
    private static final URI TOKEN_API = URI.create("https://oauth2.googleapis.com/token");

    private final String clientId;
    private final String clientSecret;
    private final String refreshToken;
    private final String senderEmail;
    private final ObjectMapper mapper;
    private final HttpClient http;

    @Autowired
    public GmailOAuthClient(
        @Value("${mail.gmail.client-id:}") String clientId,
        @Value("${mail.gmail.client-secret:}") String clientSecret,
        @Value("${mail.gmail.refresh-token:}") String refreshToken,
        @Value("${mail.gmail.sender-email:}") String senderEmail,
        ObjectMapper mapper
    ) {
        this(clientId, clientSecret, refreshToken, senderEmail, mapper,
            HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(3)).build());
    }

    GmailOAuthClient(String clientId, String clientSecret, String refreshToken,
        String senderEmail, ObjectMapper mapper, HttpClient http) {
        this.clientId = clientId;
        this.clientSecret = clientSecret;
        this.refreshToken = refreshToken;
        this.senderEmail = senderEmail;
        this.mapper = mapper;
        this.http = http;
    }

    @Bean("gmailOAuthPreflight")
    @ConditionalOnProperty(name = "mail.gmail.preflight-on-startup", havingValue = "true")
    ApplicationRunner kiemTraOAuthGmail() {
        return args -> {
            if (maTruyCap() != null) {
                log.info("Kiểm tra Gmail: Google OAuth đã cấp access token");
            }
        };
    }

    String maTruyCap() {
        if (clientId.isBlank() || clientSecret.isBlank() || refreshToken.isBlank() || senderEmail.isBlank()) {
            log.warn("Gmail chưa được cấu hình đầy đủ");
            return null;
        }
        String form =
            "client_id=" +
            encode(clientId) +
            "&client_secret=" +
            encode(clientSecret) +
            "&refresh_token=" +
            encode(refreshToken) +
            "&grant_type=refresh_token";
        HttpRequest yeuCau = HttpRequest.newBuilder(TOKEN_API)
            .timeout(Duration.ofSeconds(8))
            .header("Content-Type", "application/x-www-form-urlencoded")
            .POST(HttpRequest.BodyPublishers.ofString(form))
            .build();
        try {
            HttpResponse<String> response = lamMoiThuLaiMotLan(yeuCau);
            int status = response.statusCode();
            if (status == 400 && loiUyQuyen(response.body())) {
                log.warn("Google OAuth từ chối refresh token (invalid_grant). Hãy cấp quyền lại cho Gmail và cập nhật refresh token.");
                return null;
            }
            if (status != 200) {
                log.warn("Google OAuth trả về HTTP {} khi làm mới token Gmail", status);
                return null;
            }
            String token = mapper.readTree(response.body()).path("access_token").asString("");
            if (!token.isBlank()) return token;
            log.warn("Google OAuth không trả về access token Gmail");
        } catch (JacksonException e) {
            log.warn("Google OAuth trả về dữ liệu không hợp lệ");
        } catch (IOException e) {
            log.warn("Không kết nối được Google OAuth để làm mới token Gmail");
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        return null;
    }

    private HttpResponse<String> lamMoiThuLaiMotLan(HttpRequest yeuCau) throws IOException, InterruptedException {
        var body = HttpResponse.BodyHandlers.ofString();
        HttpResponse<String> response;
        try {
            response = http.send(yeuCau, body);
        } catch (HttpTimeoutException | SocketException e) {
            return http.send(yeuCau, body);
        }
        return switch (response.statusCode()) {
            case 500, 502, 503, 504 -> http.send(yeuCau, body);
            default -> response;
        };
    }

    private boolean loiUyQuyen(String body) {
        if (body == null || body.isBlank()) return false;
        try {
            return "invalid_grant".equals(mapper.readTree(body).path("error").asString(""));
        } catch (JacksonException e) {
            return false;
        }
    }

    private static String encode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8);
    }
}
