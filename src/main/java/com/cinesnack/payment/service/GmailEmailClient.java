package com.cinesnack.payment.service;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;

@Component
public class GmailEmailClient {

    public enum Result {
        SENT, FAILED, UNKNOWN
    }

    private static final Logger log = LoggerFactory.getLogger(GmailEmailClient.class);
    private static final URI SEND_API = URI.create(
            "https://gmail.googleapis.com/gmail/v1/users/me/messages/send");

    private final GmailOAuthClient oauth;
    private final GmailMessageBuilder messages;
    private final HttpClient http;

    @Autowired
    public GmailEmailClient(GmailOAuthClient oauth, GmailMessageBuilder messages) {
        this(oauth, messages,
                HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(3)).build());
    }

    GmailEmailClient(GmailOAuthClient oauth, GmailMessageBuilder messages, HttpClient http) {
        this.oauth = oauth;
        this.messages = messages;
        this.http = http;
    }

    public Result guiThu(PaymentConfirmed payment, PaymentEmailDetails details, byte[] pdf) {
        return guiJson(() -> messages.taoJsonThu(payment, details, pdf), payment.orderCode());
    }

    public Result guiThongBao(String nguoiNhan, String tieuDe, String noiDung) {
        return guiJson(() -> messages.taoJsonThuDonGian(nguoiNhan, tieuDe, noiDung), "thong-bao-nghiep-vu");
    }

    private Result guiJson(java.util.function.Supplier<String> taoJson, String maDoiTuong) {
        String maTruyCap = oauth.maTruyCap();
        if (maTruyCap == null)
            return Result.FAILED;

        HttpRequest yeuCau;
        try {
            yeuCau = HttpRequest.newBuilder(SEND_API)
                    .timeout(Duration.ofSeconds(8))
                    .header("Authorization", "Bearer " + maTruyCap)
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(taoJson.get()))
                    .build();
        } catch (JacksonException | IllegalArgumentException e) {
            log.error("Không chuẩn bị được yêu cầu Gmail cho đơn {}", maDoiTuong);
            return Result.FAILED;
        }
        try {
            HttpResponse<String> response = http.send(
                    yeuCau,
                    HttpResponse.BodyHandlers.ofString());
            int status = response.statusCode();
            if (status == 200) {
                log.info(
                        "Gmail đã nhận email xác nhận đơn {}",
                        maDoiTuong);
                return Result.SENT;
            }
            log.warn("Gmail trả HTTP {} cho đơn {}", status, maDoiTuong);
            return status >= 400 && status < 500 && status != 408 ? Result.FAILED : Result.UNKNOWN;
        } catch (IOException e) {
            log.warn("Chưa xác định được Gmail đã nhận email cho đơn {}", maDoiTuong);
            return Result.UNKNOWN;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return Result.UNKNOWN;
        }
    }

}
