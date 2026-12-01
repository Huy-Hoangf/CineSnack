package com.cinesnack.payment.service;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.time.Clock;
import java.util.HexFormat;
import java.util.Locale;
import java.util.regex.Pattern;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

@Service
public class SepayWebhookService {

    private static final Logger LOG = LoggerFactory.getLogger(SepayWebhookService.class);
    private static final Pattern MA_DON =
            Pattern.compile("DH[0-9a-f]{28}", Pattern.CASE_INSENSITIVE);
    private static final Pattern MA_TRONG_NOI_DUNG =
            Pattern.compile(
                    "(?<![a-z0-9])" + MA_DON.pattern() + "(?![a-z0-9])", Pattern.CASE_INSENSITIVE);
    private final PaymentService thanhToan;
    private final ObjectMapper mapper;
    private final Clock dongHo;
    private final String khoa;
    private final String soTaiKhoan;

    public SepayWebhookService(
            PaymentService thanhToan,
            ObjectMapper mapper,
            Clock dongHo,
            @Value("${payment.sepay.webhook-secret:}") String khoa,
            @Value("${payment.qr.account-no:}") String soTaiKhoan) {
        this.thanhToan = thanhToan;
        this.mapper = mapper;
        this.dongHo = dongHo;
        this.khoa = khoa;
        this.soTaiKhoan = soTaiKhoan;
    }

    public void nhan(String timestamp, String signature, byte[] body) {
        if (khoa.isBlank() || soTaiKhoan.isBlank()) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE);
        }
        xacThuc(timestamp, signature, body);

        JsonNode giaoDich;
        try {
            giaoDich = mapper.readTree(body);
        } catch (JacksonException e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        }
        JsonNode id = giaoDich.path("id");
        // SePay's signed "Gửi thử" payload uses id=0 and must never confirm an order.
        if (id.isIntegralNumber() && id.canConvertToLong() && id.asLong() == 0) {
            return;
        }
        JsonNode tien = giaoDich.path("transferAmount");
        if (!id.isIntegralNumber()
                || !id.canConvertToLong()
                || id.asLong() <= 0
                || !tien.isIntegralNumber()
                || !tien.canConvertToLong()
                || tien.asLong() <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        }

        if (!"in".equals(giaoDich.path("transferType").asString(""))
                || !soTaiKhoan.equals(giaoDich.path("accountNumber").asString(""))) {
            return;
        }

        String ma = giaoDich.path("code").asString("");
        if (!MA_DON.matcher(ma).matches()) {
            var maTrongNoiDung = MA_TRONG_NOI_DUNG.matcher(giaoDich.path("content").asString(""));
            if (!maTrongNoiDung.find()) return;
            ma = maTrongNoiDung.group();
            if (maTrongNoiDung.find()) return;
        }
        // Codes.taoMa tạo tiền tố viết hoa và hậu tố UUID viết thường.
        String maDon = "DH" + ma.substring(2).toLowerCase(Locale.ROOT);
        if (!thanhToan.xacNhanSePay(maDon, id.asLong(), tien.decimalValue())) {
            LOG.info("Giao dịch SePay {} của đơn {} cần đối soát", id.asLong(), maDon);
        }
    }

    private void xacThuc(String timestamp, String signature, byte[] body) {
        if (timestamp == null
                || !timestamp.matches("[0-9]{1,12}")
                || signature == null
                || !signature.matches("sha256=[0-9a-fA-F]{64}")) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        }
        long gioKy = Long.parseLong(timestamp);
        long hienTai = dongHo.instant().getEpochSecond();
        if (gioKy < hienTai - 300 || gioKy > hienTai + 300) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        }
        try {
            Mac hmac = Mac.getInstance("HmacSHA256");
            hmac.init(new SecretKeySpec(khoa.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            hmac.update((timestamp + ".").getBytes(StandardCharsets.US_ASCII));
            byte[] chuKy = HexFormat.of().parseHex(signature.substring(7));
            if (!MessageDigest.isEqual(hmac.doFinal(body), chuKy)) {
                throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
            }
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("Không thể kiểm tra chữ ký SePay", e);
        }
    }
}
