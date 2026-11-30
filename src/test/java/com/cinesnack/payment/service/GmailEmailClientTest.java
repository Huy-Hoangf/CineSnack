package com.cinesnack.payment.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import java.math.BigDecimal;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import tools.jackson.databind.ObjectMapper;

class GmailEmailClientTest {

    private final PaymentConfirmed payment = new PaymentConfirmed(
        "DH01",
        "customer@example.com",
        new BigDecimal("229000")
    );
    private final PaymentEmailDetails details = PaymentInvoicePdfTest.details();
    private static final byte[] PDF = "%PDF-sample".getBytes(StandardCharsets.US_ASCII);

    @Test
    @SuppressWarnings("unchecked")
    void refreshesTokenThenSendsEncodedOrderEmail() throws Exception {
        HttpClient http = mock(HttpClient.class);
        HttpResponse<String> tokenResponse = mock(HttpResponse.class);
        HttpResponse<String> sendResponse = mock(HttpResponse.class);
        when(tokenResponse.statusCode()).thenReturn(200);
        when(tokenResponse.body()).thenReturn(
            "{\"access_token\":\"access-token\"}"
        );
        when(sendResponse.statusCode()).thenReturn(200);
        when(
            http.send(
                any(HttpRequest.class),
                any(HttpResponse.BodyHandler.class)
            )
        ).thenReturn(tokenResponse, sendResponse);

        var client = new GmailEmailClient(
            "client-id",
            "client-secret",
            "refresh-token",
            "sender@gmail.com",
            new ObjectMapper(),
            http
        );
        assertEquals(GmailEmailClient.Result.SENT, client.send(payment, details, PDF));

        ArgumentCaptor<HttpRequest> requests = ArgumentCaptor.forClass(
            HttpRequest.class
        );
        verify(http, times(2)).send(
            requests.capture(),
            any(HttpResponse.BodyHandler.class)
        );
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
            requests
                .getAllValues()
                .get(1)
                .headers()
                .firstValue("Authorization")
                .orElseThrow()
        );

        String mime = mime(client.messageJson(payment, details, PDF));
        assertTrue(mime.contains("To: customer@example.com"));
        assertTrue(mime.contains("From: CineSnack <sender@gmail.com>"));
        assertTrue(
            mime.contains(
                Base64.getEncoder().encodeToString(
                    "Xác nhận thanh toán đơn DH01".getBytes(
                        StandardCharsets.UTF_8
                    )
                )
            )
        );
        String body = new String(partBody(mime, 1), StandardCharsets.UTF_8);
        assertTrue(body.contains("Tổng tiền: 229000 VND."));
        assertTrue(body.contains("Mã in vé ghế A1 — VE123"));
        assertTrue(body.contains("Mã nhận bắp nước — HDB123"));
        assertTrue(body.contains("/html/orders.html?code=DH01"));
        assertTrue(mime.contains("Content-Disposition: attachment; filename=\"CineSnack-HoaDon-DH01.pdf\""));
        assertArrayEquals(PDF, partBody(mime, 2));
    }

    @Test
    void missingCredentialsDoesNotCallApi() {
        HttpClient http = mock(HttpClient.class);
        var client = new GmailEmailClient("", "", "", "", new ObjectMapper(), http);
        assertEquals(GmailEmailClient.Result.FAILED, client.send(payment, details, PDF));
        verifyNoInteractions(http);
    }

    @Test
    void guestEmailIncludesRecoveryLink() {
        var client = new GmailEmailClient(
            "id",
            "secret",
            "refresh",
            "sender@gmail.com",
            "https://cinema.example",
            new ObjectMapper(),
            mock(HttpClient.class)
        );
        String json = client.messageJson(
            new PaymentConfirmed(
                "DH01",
                "guest@example.com",
                BigDecimal.TEN,
                "123.token"
            ), details, PDF
        );
        String body = new String(
            partBody(mime(json), 1),
            StandardCharsets.UTF_8
        );
        assertTrue(
            body.contains(
                "https://cinema.example/html/orders.html?code=DH01&guest=1#access=123.token"
            )
        );
    }

    @Test
    @SuppressWarnings("unchecked")
    void tokenFailureDoesNotAttemptToSendEmail() throws Exception {
        HttpClient http = mock(HttpClient.class);
        HttpResponse<String> tokenResponse = mock(HttpResponse.class);
        when(tokenResponse.statusCode()).thenReturn(400);
        when(
            http.send(
                any(HttpRequest.class),
                any(HttpResponse.BodyHandler.class)
            )
        ).thenReturn(tokenResponse);

        var client = new GmailEmailClient(
            "client-id",
            "client-secret",
            "refresh-token",
            "sender@gmail.com",
            new ObjectMapper(),
            http
        );
        assertEquals(GmailEmailClient.Result.FAILED, client.send(payment, details, PDF));

        verify(http, times(1)).send(
            any(HttpRequest.class),
            any(HttpResponse.BodyHandler.class)
        );
    }

    @Test
    @SuppressWarnings("unchecked")
    void timeoutDuringSendLeavesDeliveryUnknown() throws Exception {
        HttpClient http = mock(HttpClient.class);
        HttpResponse<String> tokenResponse = mock(HttpResponse.class);
        when(tokenResponse.statusCode()).thenReturn(200);
        when(tokenResponse.body()).thenReturn("{\"access_token\":\"token\"}");
        when(http.send(any(HttpRequest.class), any(HttpResponse.BodyHandler.class)))
            .thenReturn(tokenResponse).thenThrow(new java.net.http.HttpTimeoutException("timeout"));
        var client = new GmailEmailClient("id", "secret", "refresh", "sender@gmail.com",
            new ObjectMapper(), http);
        assertEquals(GmailEmailClient.Result.UNKNOWN, client.send(payment, details, PDF));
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
