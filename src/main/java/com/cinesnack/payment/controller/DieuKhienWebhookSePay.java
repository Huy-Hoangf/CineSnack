package com.cinesnack.payment.controller;

import com.cinesnack.payment.service.DichVuWebhookSePay;
import java.util.Map;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class DieuKhienWebhookSePay {

    private final DichVuWebhookSePay webhook;

    public DieuKhienWebhookSePay(DichVuWebhookSePay webhook) {
        this.webhook = webhook;
    }

    @PostMapping(path = "/api/webhooks/sepay", consumes = MediaType.APPLICATION_JSON_VALUE)
    public Map<String, Boolean> nhanThongBao(
        @RequestHeader(value = "X-SePay-Timestamp", required = false) String mocThoiGian,
        @RequestHeader(value = "X-SePay-Signature", required = false) String signature,
        @RequestBody byte[] noiDung
    ) {
        webhook.nhan(mocThoiGian, signature, noiDung);
        return Map.of("success", true);
    }
}
