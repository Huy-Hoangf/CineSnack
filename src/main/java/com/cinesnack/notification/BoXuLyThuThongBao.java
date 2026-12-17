package com.cinesnack.notification;

import com.cinesnack.payment.service.DichVuGuiThuGmail;
import java.time.Clock;
import java.time.LocalDateTime;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class BoXuLyThuThongBao {

    private final KhoThongBaoDonHang kho;
    private final DichVuGuiThuGmail gmail;
    private final Clock dongHo;

    public BoXuLyThuThongBao(KhoThongBaoDonHang kho, DichVuGuiThuGmail gmail, Clock dongHo) {
        this.kho = kho;
        this.gmail = gmail;
        this.dongHo = dongHo;
    }

    @Scheduled(fixedDelay = 10000, initialDelay = 20000)
    public void guiDangCho() {
        for (var thu : kho.choGui(LocalDateTime.now(dongHo).withNano(0))) {
            if (!kho.nhanQuyenGui(thu.ma(), LocalDateTime.now(dongHo).withNano(0))) continue;
            var ketQua = DichVuGuiThuGmail.KetQua.UNKNOWN;
            try {
                ketQua = gmail.guiThongBao(thu.thuDienTu(), thu.tieuDe(), thu.noiDung());
            } catch (RuntimeException loi) {
                /* Không tự gửi lại khi chưa xác định được Gmail đã nhận. */
            }
            kho.ketThucGui(thu.ma(), ketQua.name(), LocalDateTime.now(dongHo).withNano(0));
        }
    }
}
