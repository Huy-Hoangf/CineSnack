package com.cinesnack.account.service;

import com.cinesnack.account.repository.KhoKhoiPhuc;
import com.cinesnack.payment.service.DichVuGuiThuGmail;
import java.net.URI;
import java.time.Clock;
import java.time.LocalDateTime;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

@Component
public class BoXuLyThuKhoiPhuc {

    private final KhoKhoiPhuc kho;
    private final DichVuGuiThuGmail gmail;
    private final TransactionTemplate giaoDich;
    private final Clock dongHo;
    private final String diaChi;

    public BoXuLyThuKhoiPhuc(
        KhoKhoiPhuc kho,
        DichVuGuiThuGmail gmail,
        TransactionTemplate giaoDich,
        Clock dongHo,
        @Value("${app.public-base-url:http://localhost:8080}") String diaChi
    ) {
        this.kho = kho;
        this.gmail = gmail;
        this.giaoDich = giaoDich;
        this.dongHo = dongHo;
        var uri = URI.create(diaChi);
        if (
            uri.getHost() == null ||
            !java.util.Set.of("http", "https").contains(uri.getScheme()) ||
            uri.getUserInfo() != null ||
            uri.getQuery() != null ||
            uri.getFragment() != null
        ) throw new IllegalArgumentException("Địa chỉ công khai của ứng dụng không hợp lệ.");
        this.diaChi = diaChi.replaceAll("/+$", "");
    }

    @Scheduled(fixedDelay = 10000, initialDelay = 25000)
    public void guiDangCho() {
        for (String ma : kho.choGui(LocalDateTime.now(dongHo).withNano(0))) {
            String token = DichVuKhoiPhuc.taoToken();
            var yeuCau = giaoDich.execute(trangThai ->
                kho.nhanQuyenGui(
                    ma,
                    DichVuKhoiPhuc.bam(token),
                    LocalDateTime.now(dongHo).withNano(0)
                )
            );
            if (yeuCau == null) continue;
            var ketQua = DichVuGuiThuGmail.KetQua.FAILED;
            if (yeuCau.nguoiDung() != null || yeuCau.donHang() != null) {
                String mucDich = "MAT_KHAU".equals(yeuCau.loai())
                    ? "đặt lại mật khẩu"
                    : "khôi phục đơn khách";
                String lienKet =
                    diaChi + "/html/khoi-phuc.html#loai=" + yeuCau.loai() + "&token=" + token;
                try {
                    ketQua = gmail.guiThongBao(
                        yeuCau.thuDienTu(),
                        "CineSnack — Xác minh " + mucDich,
                        "Mở liên kết sau để " +
                            mucDich +
                            ":\n" +
                            lienKet +
                            "\nLiên kết có hiệu lực 15 phút, chỉ dùng một lần. Nếu bạn không yêu cầu, hãy bỏ qua thư này."
                    );
                } catch (RuntimeException loi) {
                    ketQua = DichVuGuiThuGmail.KetQua.UNKNOWN;
                }
            }
            kho.ketThucGui(ma, ketQua.name());
        }
    }
}
