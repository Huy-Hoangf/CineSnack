package com.cinesnack.payment.service;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;

@Component
public class DichVuGuiThuGmail {

    public enum KetQua {
        SENT,
        FAILED,
        UNKNOWN,
    }

    private static final Logger boGhiLog = LoggerFactory.getLogger(DichVuGuiThuGmail.class);
    private static final URI API_GUI_THU = URI.create(
        "https://gmail.googleapis.com/gmail/v1/users/me/messages/send"
    );

    private final DichVuOAuthGmail dichVuOAuth;
    private final BoTaoThuGmail boTaoThu;
    private final HttpClient http;

    @Autowired
    public DichVuGuiThuGmail(DichVuOAuthGmail dichVuOAuth, BoTaoThuGmail boTaoThu) {
        this(
            dichVuOAuth,
            boTaoThu,
            HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(3)).build()
        );
    }

    DichVuGuiThuGmail(DichVuOAuthGmail dichVuOAuth, BoTaoThuGmail boTaoThu, HttpClient http) {
        this.dichVuOAuth = dichVuOAuth;
        this.boTaoThu = boTaoThu;
        this.http = http;
    }

    public KetQua guiThu(ThanhToanDaXacNhan thanhToan, ChiTietThuThanhToan chiTiet, byte[] pdf) {
        return guiJson(() -> boTaoThu.taoJsonThu(thanhToan, chiTiet, pdf), thanhToan.maDonHang());
    }

    public KetQua guiThongBao(String nguoiNhan, String tieuDe, String noiDung) {
        return guiJson(
            () -> boTaoThu.taoJsonThuDonGian(nguoiNhan, tieuDe, noiDung),
            "thong-bao-nghiep-vu"
        );
    }

    private KetQua guiJson(java.util.function.Supplier<String> taoJson, String maDoiTuong) {
        String maTruyCap = dichVuOAuth.maTruyCap();
        if (maTruyCap == null) return KetQua.FAILED;

        HttpRequest yeuCau;
        try {
            yeuCau = HttpRequest.newBuilder(API_GUI_THU)
                .timeout(Duration.ofSeconds(8))
                .header("Authorization", "Bearer " + maTruyCap)
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(taoJson.get()))
                .build();
        } catch (JacksonException | IllegalArgumentException e) {
            boGhiLog.error("Không chuẩn bị được yêu cầu Gmail cho đơn {}", maDoiTuong);
            return KetQua.FAILED;
        }
        try {
            HttpResponse<String> phanHoi = http.send(yeuCau, HttpResponse.BodyHandlers.ofString());
            int trangThai = phanHoi.statusCode();
            if (trangThai == 200) {
                boGhiLog.info("Gmail đã nhận email xác nhận đơn {}", maDoiTuong);
                return KetQua.SENT;
            }
            boGhiLog.warn("Gmail trả HTTP {} cho đơn {}", trangThai, maDoiTuong);
            return trangThai >= 400 && trangThai < 500 && trangThai != 408
                ? KetQua.FAILED
                : KetQua.UNKNOWN;
        } catch (IOException e) {
            boGhiLog.warn("Chưa xác định được Gmail đã nhận email cho đơn {}", maDoiTuong);
            return KetQua.UNKNOWN;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return KetQua.UNKNOWN;
        }
    }
}
