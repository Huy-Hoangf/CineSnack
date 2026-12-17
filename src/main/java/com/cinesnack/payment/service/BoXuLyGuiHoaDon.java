package com.cinesnack.payment.service;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Đọc tối đa năm yêu cầu mỗi lượt; bản ghi trong database tồn tại qua lần khởi động. */
@Component
public class BoXuLyGuiHoaDon {
    private final InvoiceEmailDelivery dichVuGuiHoaDon;

    public BoXuLyGuiHoaDon(InvoiceEmailDelivery dichVuGuiHoaDon) {
        this.dichVuGuiHoaDon = dichVuGuiHoaDon;
    }

    @Scheduled(fixedDelay = 10000, initialDelay = 15000)
    public void guiHoaDonDangCho() {
        dichVuGuiHoaDon.xuLyHangDoi();
    }
}
