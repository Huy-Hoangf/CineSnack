package com.cinesnack.payment.controller;

import com.cinesnack.payment.service.SepayWebhookService;
import java.util.Map;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class SepayWebhookController {

    private final SepayWebhookService webhook;

    public SepayWebhookController(SepayWebhookService webhook) {
        this.webhook = webhook;
    }

    @PostMapping(path = "/api/webhooks/sepay", consumes = MediaType.APPLICATION_JSON_VALUE)
    public Map<String, Boolean> nhanThongBao(
        @RequestHeader(value = "X-SePay-Timestamp", required = false) String timestamp,
        @RequestHeader(value = "X-SePay-Signature", required = false) String signature,
        @RequestBody byte[] body
    ) {
        webhook.nhan(timestamp, signature, body);
        return Map.of("success", true);
    }
}
