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

    public enum Result { SENT, FAILED, UNKNOWN }

    private static final Logger log = LoggerFactory.getLogger(GmailEmailClient.class);
    private static final URI SEND_API = URI.create(
        "https://gmail.googleapis.com/gmail/v1/users/me/messages/send"
    );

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

    public Result send(PaymentConfirmed payment, PaymentEmailDetails details, byte[] pdf) {
        String accessToken = oauth.accessToken();
        if (accessToken == null) return Result.FAILED;

        HttpRequest request;
        try {
            request = HttpRequest.newBuilder(SEND_API)
                .timeout(Duration.ofSeconds(8))
                .header("Authorization", "Bearer " + accessToken)
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(messages.messageJson(payment, details, pdf)))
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

}
