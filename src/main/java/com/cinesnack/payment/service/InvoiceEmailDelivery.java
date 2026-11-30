package com.cinesnack.payment.service;

import com.cinesnack.account.service.UserService;
import com.cinesnack.booking.entity.Order;
import com.cinesnack.booking.repository.OrderRepository;
import com.cinesnack.booking.security.GuestOrderTokenService;
import com.cinesnack.payment.repository.PaymentRepository;
import com.cinesnack.payment.repository.PaymentRepository.EmailAttempt;
import java.io.IOException;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.server.ResponseStatusException;

@Service
public class InvoiceEmailDelivery {

    private static final Logger LOG = LoggerFactory.getLogger(InvoiceEmailDelivery.class);
    private final PaymentRepository payments;
    private final OrderRepository orders;
    private final UserService users;
    private final GuestOrderTokenService guestTokens;
    private final GmailEmailClient gmail;
    private final PaymentEmailDetailsService details;
    private final PaymentInvoicePdf pdf;
    private final TransactionTemplate transaction;
    private final Clock clock;

    public InvoiceEmailDelivery(PaymentRepository payments, OrderRepository orders, UserService users,
        GuestOrderTokenService guestTokens, GmailEmailClient gmail, PaymentEmailDetailsService details,
        PaymentInvoicePdf pdf, PlatformTransactionManager manager, Clock clock) {
        this.payments = payments;
        this.orders = orders;
        this.users = users;
        this.guestTokens = guestTokens;
        this.gmail = gmail;
        this.details = details;
        this.pdf = pdf;
        this.transaction = new TransactionTemplate(manager);
        this.clock = clock;
    }

    private record SendClaim(long attemptId, PaymentConfirmed payment) {}

    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    public void guiSauThanhToan(PaymentConfirmed payment) {
        Long attemptId = payments.batDauGuiHoaDon(payment.orderCode(), now());
        if (attemptId != null) send(attemptId, payment);
    }

    @Transactional(readOnly = true)
    public List<EmailAttempt> lichSu(String code, String staffEmail) {
        staffId(staffEmail);
        Order order = requirePaid(orders.timTheoMa(code));
        LocalDateTime cutoff = now().minusMinutes(2);
        return payments.lichSuGuiHoaDon(order.maSo(), 25).stream()
            .map(attempt -> statusForDisplay(attempt, cutoff))
            .toList();
    }

    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    public void guiLai(String code, long expectedAttemptId, String staffEmail) {
        SendClaim claim = transaction.execute(status -> {
            long staffId = staffId(staffEmail);
            Order order = requirePaid(orders.timVaKhoa(code));
            if (order.thuDienTu() == null || order.thuDienTu().isBlank()) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Đơn chưa có email nhận hóa đơn");
            }
            LocalDateTime now = now();
            var last = payments.lichSuGuiHoaDon(order.maSo(), 1).stream().findFirst().orElse(null);
            if (last == null || last.id() != expectedAttemptId) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Trạng thái gửi đã thay đổi hoặc chưa thể gửi lại");
            }
            boolean failed = "FAILED".equals(last.status());
            if ("PENDING".equals(last.status())) {
                failed = payments.danhDauQuaHanChoGui(expectedAttemptId, now.minusMinutes(2), now);
            }
            if (!failed) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Trạng thái gửi đã thay đổi hoặc chưa thể gửi lại");
            }
            var payment = new PaymentConfirmed(order.ma(), order.thuDienTu(), order.tongTien(), guestTokens.tao(order));
            return new SendClaim(payments.taoLanGuiLai(order.maSo(), staffId, now), payment);
        });
        if (claim != null) send(claim.attemptId(), claim.payment());
    }

    private void send(long attemptId, PaymentConfirmed payment) {
        PaymentEmailDetails emailDetails;
        byte[] attachment;
        try {
            emailDetails = details.loadPaidOrder(payment.orderCode());
            attachment = pdf.render(payment, emailDetails);
        } catch (IOException | RuntimeException e) {
            LOG.error("Không chuẩn bị được hóa đơn cho đơn {}", payment.orderCode(), e);
            payments.ketThucGuiHoaDon(attemptId, "FAILED", now());
            return;
        }
        GmailEmailClient.Result result;
        try {
            result = java.util.Objects.requireNonNull(gmail.send(payment, emailDetails, attachment));
        } catch (RuntimeException e) {
            LOG.warn("Chưa xác định được kết quả gửi cho đơn {}", payment.orderCode(), e);
            result = GmailEmailClient.Result.UNKNOWN;
        }
        payments.ketThucGuiHoaDon(attemptId, result.name(), now());
    }

    private EmailAttempt statusForDisplay(EmailAttempt attempt, LocalDateTime cutoff) {
        if (attempt.updatedAt().toLocalDateTime().isAfter(cutoff)) return attempt;
        String status = switch (attempt.status()) {
            case "PENDING" -> "FAILED";
            case "SENDING" -> "UNKNOWN";
            default -> attempt.status();
        };
        return new EmailAttempt(attempt.id(), attempt.staffId(), status, attempt.updatedAt());
    }

    private Order requirePaid(Order order) {
        if (order == null) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy đơn hàng");
        if (!"DA_THANH_TOAN".equals(order.trangThai())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Đơn chưa thanh toán");
        }
        return order;
    }

    private long staffId(String email) {
        var staff = users.layTaiKhoanHoatDong(email);
        if (!staff.laNhanVien()) throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        return staff.maSo();
    }

    private LocalDateTime now() {
        return LocalDateTime.now(clock).truncatedTo(ChronoUnit.SECONDS);
    }
}
