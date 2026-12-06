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
import java.util.Base64;
import java.util.Map;
import java.util.UUID;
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
public class GmailEmailClient {

    public enum Result { SENT, FAILED, UNKNOWN }

    private static final Logger log = LoggerFactory.getLogger(
        GmailEmailClient.class
    );
    private static final URI TOKEN_API = URI.create(
        "https://oauth2.googleapis.com/token"
    );
    private static final URI SEND_API = URI.create(
        "https://gmail.googleapis.com/gmail/v1/users/me/messages/send"
    );

    private final String clientId;
    private final String clientSecret;
    private final String refreshToken;
    private final String senderEmail;
    private final String publicBaseUrl;
    private final ObjectMapper mapper;
    private final HttpClient http;

    @Autowired
    public GmailEmailClient(
        @Value("${mail.gmail.client-id:}") String clientId,
        @Value("${mail.gmail.client-secret:}") String clientSecret,
        @Value("${mail.gmail.refresh-token:}") String refreshToken,
        @Value("${mail.gmail.sender-email:}") String senderEmail,
        @Value(
            "${app.public-base-url:http://localhost:8080}"
        ) String publicBaseUrl,
        ObjectMapper mapper
    ) {
        this(
            clientId,
            clientSecret,
            refreshToken,
            senderEmail,
            publicBaseUrl,
            mapper,
            HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(3))
                .build()
        );
    }

    GmailEmailClient(
        String clientId,
        String clientSecret,
        String refreshToken,
        String senderEmail,
        ObjectMapper mapper,
        HttpClient http
    ) {
        this(
            clientId,
            clientSecret,
            refreshToken,
            senderEmail,
            "http://localhost:8080",
            mapper,
            http
        );
    }

    GmailEmailClient(
        String clientId,
        String clientSecret,
        String refreshToken,
        String senderEmail,
        String publicBaseUrl,
        ObjectMapper mapper,
        HttpClient http
    ) {
        this.clientId = clientId;
        this.clientSecret = clientSecret;
        this.refreshToken = refreshToken;
        this.senderEmail = senderEmail;
        this.publicBaseUrl = publicBaseUrl.replaceAll("/+$", "");
        this.mapper = mapper;
        this.http = http;
    }

    @Bean
    @ConditionalOnProperty(name = "mail.gmail.preflight-on-startup", havingValue = "true")
    ApplicationRunner gmailOAuthPreflight() {
        return args -> {
            if (accessToken() != null) {
                log.info("Kiểm tra Gmail: Google OAuth đã cấp access token");
            }
        };
    }

    public Result send(PaymentConfirmed payment, PaymentEmailDetails details, byte[] pdf) {
        String accessToken = accessToken();
        if (accessToken == null) return Result.FAILED;

        HttpRequest request;
        try {
            request = HttpRequest.newBuilder(SEND_API)
                .timeout(Duration.ofSeconds(8))
                .header("Authorization", "Bearer " + accessToken)
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(messageJson(payment, details, pdf)))
                .build();
        } catch (JacksonException | IllegalArgumentException e) {
            log.error("Không chuẩn bị được yêu cầu Gmail cho đơn {}", payment.orderCode());
            return Result.FAILED;
        }
        try {
            HttpResponse<String> response = http.send(
                request,
                HttpResponse.BodyHandlers.ofString()
            );
            int status = response.statusCode();
            if (status == 200) {
                log.info(
                    "Gmail đã nhận email xác nhận đơn {}",
                    payment.orderCode()
                );
                return Result.SENT;
            }
            log.warn("Gmail trả HTTP {} cho đơn {}", status, payment.orderCode());
            return status >= 400 && status < 500 && status != 408 ? Result.FAILED : Result.UNKNOWN;
        } catch (IOException e) {
            log.warn("Chưa xác định được Gmail đã nhận email cho đơn {}", payment.orderCode());
            return Result.UNKNOWN;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return Result.UNKNOWN;
        }
    }

    private String accessToken() {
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
        HttpRequest request = HttpRequest.newBuilder(TOKEN_API)
            .timeout(Duration.ofSeconds(8))
            .header("Content-Type", "application/x-www-form-urlencoded")
            .POST(HttpRequest.BodyPublishers.ofString(form))
            .build();
        try {
            HttpResponse<String> response = refreshWithOneRetry(request);
            int status = response.statusCode();
            if (status == 400 && invalidGrant(response.body())) {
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

    private HttpResponse<String> refreshWithOneRetry(HttpRequest request) throws IOException, InterruptedException {
        var body = HttpResponse.BodyHandlers.ofString();
        HttpResponse<String> response;
        try {
            response = http.send(request, body);
        } catch (HttpTimeoutException | SocketException e) {
            return http.send(request, body);
        }
        return switch (response.statusCode()) {
            case 500, 502, 503, 504 -> http.send(request, body);
            default -> response;
        };
    }

    private boolean invalidGrant(String body) {
        if (body == null || body.isBlank()) return false;
        try {
            return "invalid_grant".equals(mapper.readTree(body).path("error").asString(""));
        } catch (JacksonException e) {
            return false;
        }
    }

    String messageJson(PaymentConfirmed payment, PaymentEmailDetails details, byte[] pdf) {
        String recipient = safeAddress(payment.recipient());
        String sender = safeAddress(senderEmail);
        String subject = "Xác nhận thanh toán đơn " + payment.orderCode();
        var content = new StringBuilder(
            "CineSnack xác nhận đơn " +
            payment.orderCode() +
            " đã thanh toán thành công. Tổng tiền: " +
            payment.total().toPlainString() +
            " VND.\nHóa đơn đã thanh toán được đính kèm dưới dạng PDF.\n"
        );
        for (var ticket : details.tickets()) {
            content.append("\nMã in vé ghế ").append(ticket.nhanGhe()).append(" — ").append(ticket.ma());
        }
        for (var invoice : details.invoices()) {
            if ("BONG_NUOC".equals(invoice.loai())) {
                content.append("\nMã nhận bắp nước — ").append(invoice.ma());
            }
        }
        String orderUrl = publicBaseUrl + "/html/orders.html?code=" + encode(payment.orderCode());
        if (payment.guestAccessToken() != null) {
            content.append("\n\nXem lại vé và hóa đơn: " + orderUrl +
                "&guest=1#access=" +
                payment.guestAccessToken() +
                "\nKhông chia sẻ liên kết này; liên kết có hiệu lực 90 ngày.");
        } else if (details.accountOrder()) {
            content.append("\n\nXem lại vé và hóa đơn: ").append(orderUrl)
                .append("\nNếu được yêu cầu, hãy đăng nhập bằng tài khoản đã đặt đơn.");
        }
        String boundary = "CineSnack-" + UUID.randomUUID();
        String filename = "CineSnack-HoaDon-" + payment.orderCode().replaceAll("[^A-Za-z0-9_-]", "") + ".pdf";
        var base64 = Base64.getMimeEncoder(76, "\r\n".getBytes(StandardCharsets.US_ASCII));
        String mime =
            "From: CineSnack <" +
            sender +
            ">\r\n" +
            "To: " +
            recipient +
            "\r\n" +
            "Subject: =?UTF-8?B?" +
            Base64.getEncoder().encodeToString(
                subject.getBytes(StandardCharsets.UTF_8)
            ) +
            "?=\r\n" +
            "MIME-Version: 1.0\r\n" +
            "Content-Type: multipart/mixed; boundary=\"" + boundary + "\"\r\n\r\n" +
            "--" + boundary + "\r\n" +
            "Content-Type: text/plain; charset=UTF-8\r\n" +
            "Content-Transfer-Encoding: base64\r\n\r\n" +
            base64.encodeToString(content.toString().getBytes(StandardCharsets.UTF_8)) + "\r\n" +
            "--" + boundary + "\r\n" +
            "Content-Type: application/pdf; name=\"" + filename + "\"\r\n" +
            "Content-Disposition: attachment; filename=\"" + filename + "\"\r\n" +
            "Content-Transfer-Encoding: base64\r\n\r\n" +
            base64.encodeToString(pdf) + "\r\n" +
            "--" + boundary + "--\r\n";
        String raw = Base64.getUrlEncoder()
            .withoutPadding()
            .encodeToString(mime.getBytes(StandardCharsets.UTF_8));
        return mapper.writeValueAsString(Map.of("raw", raw));
    }

    private static String safeAddress(String value) {
        if (
            value == null ||
            !value.matches("[^\\s@<>]+@[^\\s@<>]+\\.[^\\s@<>]+")
        ) {
            throw new IllegalArgumentException("Địa chỉ email không hợp lệ");
        }
        return value;
    }

    private static String encode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8);
    }
}
