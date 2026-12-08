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

        var client = client(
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

        String mime = mime(new GmailMessageBuilder("sender@gmail.com", "http://localhost:8080", new ObjectMapper()).messageJson(payment, details, PDF));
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
        var client = client("", "", "", "", new ObjectMapper(), http);
        assertEquals(GmailEmailClient.Result.FAILED, client.send(payment, details, PDF));
        verifyNoInteractions(http);
    }

    @Test
    void guestEmailIncludesRecoveryLink() {
        String json = new GmailMessageBuilder("sender@gmail.com", "https://cinema.example", new ObjectMapper()).messageJson(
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
    void invalidGrantLogsReauthorizationAndDoesNotRetryOrSend(CapturedOutput output) throws Exception {
        HttpClient http = mock(HttpClient.class);
        HttpResponse<String> tokenResponse = mock(HttpResponse.class);
        when(tokenResponse.statusCode()).thenReturn(400);
        when(tokenResponse.body()).thenReturn(
            "{\"error\":\"invalid_grant\",\"error_description\":\"private-details\"}"
        );
        when(
            http.send(
                any(HttpRequest.class),
                any(HttpResponse.BodyHandler.class)
            )
        ).thenReturn(tokenResponse);

        var client = client(
            "client-id",
            "client-secret",
            "refresh-token",
            "sender@gmail.com",
            new ObjectMapper(),
            http
        );
        assertEquals(GmailEmailClient.Result.FAILED, client.send(payment, details, PDF));
        assertTrue(output.getAll().contains("invalid_grant"));
        assertFalse(output.getAll().contains("private-details"));

        verify(http, times(1)).send(
            any(HttpRequest.class),
            any(HttpResponse.BodyHandler.class)
        );
    }

    @Test
    @SuppressWarnings("unchecked")
    void retriesTransientTokenFailureBeforeMakingOneSendRequest() throws Exception {
        HttpClient http = mock(HttpClient.class);
        var unavailable = response(503, "");
        var token = response(200, "{\"access_token\":\"token\"}");
        var success = response(200, "");
        when(http.send(any(HttpRequest.class), any(HttpResponse.BodyHandler.class)))
            .thenReturn(unavailable, token, success);

        assertEquals(GmailEmailClient.Result.SENT, client(http).send(payment, details, PDF));
        verify(http, times(2)).send(argThat(request -> request.uri().getHost().equals("oauth2.googleapis.com")),
            any(HttpResponse.BodyHandler.class));
        verify(http).send(argThat(request -> request.uri().getHost().equals("gmail.googleapis.com")),
            any(HttpResponse.BodyHandler.class));
    }

    @Test
    @SuppressWarnings("unchecked")
    void stopsAfterTwoTokenTimeoutsWithoutSending() throws Exception {
        HttpClient http = mock(HttpClient.class);
        when(http.send(any(HttpRequest.class), any(HttpResponse.BodyHandler.class)))
            .thenThrow(new HttpTimeoutException("timeout"));

        assertEquals(GmailEmailClient.Result.FAILED, client(http).send(payment, details, PDF));
        verify(http, times(2)).send(argThat(request -> request.uri().getHost().equals("oauth2.googleapis.com")),
            any(HttpResponse.BodyHandler.class));
        verifyNoMoreInteractions(http);
    }

    @Test
    @SuppressWarnings("unchecked")
    void doesNotRetryServerErrorDuringSend() throws Exception {
        HttpClient http = mock(HttpClient.class);
        var token = response(200, "{\"access_token\":\"token\"}");
        var unavailable = response(503, "");
        when(http.send(any(HttpRequest.class), any(HttpResponse.BodyHandler.class)))
            .thenReturn(token, unavailable);

        assertEquals(GmailEmailClient.Result.UNKNOWN, client(http).send(payment, details, PDF));
        verify(http, times(2)).send(any(HttpRequest.class), any(HttpResponse.BodyHandler.class));
    }

    @Test
    @SuppressWarnings("unchecked")
    void startupPreflightIsOptInAndCallsOnlyOAuth(CapturedOutput output) throws Exception {
        HttpClient http = mock(HttpClient.class);
        var token = response(200, "{\"access_token\":\"private-token\"}");
        when(http.send(any(HttpRequest.class), any(HttpResponse.BodyHandler.class))).thenReturn(token);
        var context = new ApplicationContextRunner().withBean(GmailOAuthClient.class, () ->
            new GmailOAuthClient("id", "secret", "refresh", "sender@gmail.com", new ObjectMapper(), http));

        context.run(application -> assertFalse(application.containsBean("gmailOAuthPreflight")));
        verifyNoInteractions(http);
        context.withPropertyValues("mail.gmail.preflight-on-startup=true").run(application -> {
            application.getBean("gmailOAuthPreflight", ApplicationRunner.class).run(new DefaultApplicationArguments());
            assertTrue(output.getAll().contains("access token"));
            assertFalse(output.getAll().contains("private-token"));
        });

        verify(http).send(argThat(request -> request.uri().getHost().equals("oauth2.googleapis.com")),
            any(HttpResponse.BodyHandler.class));
        verifyNoMoreInteractions(http);
    }

    @Test
    @SuppressWarnings("unchecked")
    void timeoutDuringSendLeavesDeliveryUnknown() throws Exception {
        HttpClient http = mock(HttpClient.class);
        HttpResponse<String> tokenResponse = mock(HttpResponse.class);
        when(tokenResponse.statusCode()).thenReturn(200);
        when(tokenResponse.body()).thenReturn("{\"access_token\":\"token\"}");
        when(http.send(any(HttpRequest.class), any(HttpResponse.BodyHandler.class)))
            .thenReturn(tokenResponse).thenThrow(new HttpTimeoutException("timeout"));
        var client = client("id", "secret", "refresh", "sender@gmail.com",
            new ObjectMapper(), http);
        assertEquals(GmailEmailClient.Result.UNKNOWN, client.send(payment, details, PDF));
        verify(http, times(2)).send(any(HttpRequest.class), any(HttpResponse.BodyHandler.class));
    }

    private static GmailEmailClient client(HttpClient http) {
        return client("id", "secret", "refresh", "sender@gmail.com", new ObjectMapper(), http);
    }

    private static GmailEmailClient client(String clientId, String clientSecret, String refreshToken,
        String senderEmail, ObjectMapper mapper, HttpClient http) {
        return client(clientId, clientSecret, refreshToken, senderEmail, "http://localhost:8080", mapper, http);
    }

    private static GmailEmailClient client(String clientId, String clientSecret, String refreshToken,
        String senderEmail, String publicBaseUrl, ObjectMapper mapper, HttpClient http) {
        return new GmailEmailClient(
            new GmailOAuthClient(clientId, clientSecret, refreshToken, senderEmail, mapper, http),
            new GmailMessageBuilder(senderEmail, publicBaseUrl, mapper), http);
    }

    @SuppressWarnings("unchecked")
    private static HttpResponse<String> response(int status, String body) {
        HttpResponse<String> response = mock(HttpResponse.class);
        when(response.statusCode()).thenReturn(status);
        when(response.body()).thenReturn(body);
        return response;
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
