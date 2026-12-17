package com.cinesnack.payment.service;

import com.cinesnack.account.service.DichVuNguoiDung;
import com.cinesnack.common.repository.KhoNhatKyQuanTri;
import com.cinesnack.payment.repository.KhoChungTuGiaoDich;
import java.io.IOException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.HexFormat;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

@Service
public class DichVuChungTuGiaoDich {

    public record PhanHoi(
        @com.fasterxml.jackson.annotation.JsonProperty("id") String maSo,
        @com.fasterxml.jackson.annotation.JsonProperty("name") String ten,
        String sha256
    ) {}

    private final KhoChungTuGiaoDich kho;
    private final DichVuNguoiDung nguoiDung;
    private final KhoNhatKyQuanTri nhatKy;
    private final Clock dongHo;

    public DichVuChungTuGiaoDich(
        KhoChungTuGiaoDich kho,
        DichVuNguoiDung nguoiDung,
        KhoNhatKyQuanTri nhatKy,
        Clock dongHo
    ) {
        this.kho = kho;
        this.nguoiDung = nguoiDung;
        this.nhatKy = nhatKy;
        this.dongHo = dongHo;
    }

    public long yeuCauQuanTri(String thuDienTu) {
        var taiKhoan = nguoiDung.layTaiKhoanHoatDong(thuDienTu);
        if (!"QUAN_TRI".equals(taiKhoan.vaiTro())) throw new ResponseStatusException(
            HttpStatus.FORBIDDEN,
            "Chỉ Admin được xác minh chứng từ giao dịch."
        );
        return taiKhoan.maSo();
    }

    @Transactional
    public PhanHoi taiLen(MultipartFile tep, String thuDienTu) {
        long quanTri = yeuCauQuanTri(thuDienTu);
        if (
            tep == null || tep.isEmpty() || tep.getSize() > 5L * 1024 * 1024
        ) throw new ResponseStatusException(
            HttpStatus.BAD_REQUEST,
            "Chứng từ phải từ 1 byte đến 5 MB."
        );
        byte[] noiDung;
        try {
            noiDung = tep.getBytes();
        } catch (IOException loi) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Không đọc được chứng từ.");
        }
        String loai;
        if (
            noiDung.length >= 8 &&
            noiDung[0] == (byte) 137 &&
            noiDung[1] == 80 &&
            noiDung[2] == 78 &&
            noiDung[3] == 71 &&
            noiDung[4] == 13 &&
            noiDung[5] == 10 &&
            noiDung[6] == 26 &&
            noiDung[7] == 10
        ) loai = "image/png";
        else if (
            noiDung.length >= 3 &&
            noiDung[0] == (byte) 255 &&
            noiDung[1] == (byte) 216 &&
            noiDung[2] == (byte) 255
        ) loai = "image/jpeg";
        else if (
            noiDung.length >= 5 &&
            new String(noiDung, 0, 5, java.nio.charset.StandardCharsets.US_ASCII).equals("%PDF-")
        ) loai = "application/pdf";
        else throw new ResponseStatusException(
            HttpStatus.BAD_REQUEST,
            "Chỉ nhận chứng từ PNG, JPEG hoặc PDF."
        );
        String bam;
        try {
            bam = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(noiDung));
        } catch (NoSuchAlgorithmException loi) {
            throw new IllegalStateException("Thiếu SHA-256", loi);
        }
        String ma = UUID.randomUUID().toString();
        String ten =
            "chung-tu-" +
            ma +
            (loai.equals("application/pdf") ? ".pdf" : loai.equals("image/png") ? ".png" : ".jpg");
        var hienTai = LocalDateTime.now(dongHo).withNano(0);
        kho.luu(new KhoChungTuGiaoDich.ChungTu(ma, ten, loai, noiDung, bam, quanTri), hienTai);
        nhatKy.ghi(
            quanTri,
            hienTai,
            "TAI_CHUNG_TU",
            "CHUNG_TU",
            ma,
            "Đã lưu chứng từ giao dịch; SHA-256: " + bam
        );
        return new PhanHoi(ma, ten, bam);
    }

    @Transactional(readOnly = true)
    public KhoChungTuGiaoDich.ChungTu doc(String ma, String thuDienTu) {
        yeuCauQuanTri(thuDienTu);
        var chungTu = kho.tim(ma, false);
        if (chungTu == null) throw new ResponseStatusException(
            HttpStatus.NOT_FOUND,
            "Không tìm thấy chứng từ."
        );
        return chungTu;
    }
}
