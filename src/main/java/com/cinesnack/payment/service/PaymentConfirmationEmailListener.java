package com.cinesnack.payment.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
public class PaymentConfirmationEmailListener {

    private static final Logger LOG = LoggerFactory.getLogger(PaymentConfirmationEmailListener.class);
    private final InvoiceEmailDelivery delivery;

    public PaymentConfirmationEmailListener(InvoiceEmailDelivery delivery) {
        this.delivery = delivery;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void khiThanhToanXacNhan(PaymentConfirmed payment) {
        try {
            delivery.guiSauThanhToan(payment);
        } catch (RuntimeException e) {
            LOG.error("Không xử lý được lần gửi hóa đơn cho đơn {}", payment.orderCode(), e);
        }
    }
}
