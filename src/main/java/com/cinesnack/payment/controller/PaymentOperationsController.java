package com.cinesnack.payment.controller;

import com.cinesnack.payment.repository.PaymentRepository.EmailAttempt;
import com.cinesnack.payment.repository.PaymentRepository.SepayReview;
import com.cinesnack.payment.service.InvoiceEmailDelivery;
import com.cinesnack.payment.service.PaymentService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.security.Principal;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin/orders")
@Validated
public class PaymentOperationsController {

    private final PaymentService payments;
    private final InvoiceEmailDelivery delivery;

    public PaymentOperationsController(PaymentService payments, InvoiceEmailDelivery delivery) {
        this.payments = payments;
        this.delivery = delivery;
    }

    @GetMapping("/sepay-review")
    public List<SepayReview> doiSoat(@RequestParam(defaultValue = "0") @Min(0) @Max(1000000) int page,
        @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size,
        @RequestParam(defaultValue = "") @Size(max = 100) String q, Principal user) {
        return payments.layDoiSoat(page, size, q, user.getName());
    }

    @GetMapping("/{code}/invoice-email")
    public List<EmailAttempt> lichSu(@PathVariable @Pattern(regexp = "[A-Za-z0-9]{1,30}") String code,
        Principal user) {
        return delivery.lichSu(code, user.getName());
    }

    public record Retry(@Positive long attemptId) {}

    @PostMapping("/{code}/invoice-email/retry")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void guiLai(@PathVariable @Pattern(regexp = "[A-Za-z0-9]{1,30}") String code,
        @Valid @RequestBody Retry request, Principal user) {
        delivery.guiLai(code, request.attemptId(), user.getName());
    }
}
