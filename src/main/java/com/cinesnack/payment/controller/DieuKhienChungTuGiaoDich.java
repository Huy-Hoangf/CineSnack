package com.cinesnack.payment.controller;

import com.cinesnack.payment.service.DichVuChungTuGiaoDich;
import jakarta.validation.constraints.Pattern;
import java.security.Principal;
import org.springframework.http.*;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/admin/payment-evidence")
@Validated
public class DieuKhienChungTuGiaoDich {

    private final DichVuChungTuGiaoDich dichVu;
    private final com.cinesnack.payment.service.DichVuXacMinhChuyenKhoan xacMinh;

    public DieuKhienChungTuGiaoDich(
        DichVuChungTuGiaoDich dichVu,
        com.cinesnack.payment.service.DichVuXacMinhChuyenKhoan xacMinh
    ) {
        this.dichVu = dichVu;
        this.xacMinh = xacMinh;
    }

    @GetMapping("/order/{code}")
    public java.util.List<com.cinesnack.payment.repository.KhoGiaoDichNganHang.GiaoDich> lichSu(
        @PathVariable("code") @Pattern(regexp = "[A-Za-z0-9]{1,30}") String ma,
        Principal nguoiDung
    ) {
        return xacMinh.lichSu(ma, nguoiDung.getName());
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public DichVuChungTuGiaoDich.PhanHoi taiLen(
        @RequestPart("file") MultipartFile tep,
        Principal nguoiDung
    ) {
        return dichVu.taiLen(tep, nguoiDung.getName());
    }

    @GetMapping("/{id}")
    public ResponseEntity<byte[]> taiVe(
        @PathVariable("id") @Pattern(regexp = "[a-f0-9-]{36}") String ma,
        Principal nguoiDung
    ) {
        var chungTu = dichVu.doc(ma, nguoiDung.getName());
        return ResponseEntity.ok()
            .contentType(MediaType.parseMediaType(chungTu.loaiNoiDung()))
            .header(
                HttpHeaders.CONTENT_DISPOSITION,
                ContentDisposition.attachment().filename(chungTu.tenTep()).build().toString()
            )
            .header("X-Content-Type-Options", "nosniff")
            .header(HttpHeaders.CACHE_CONTROL, "no-store")
            .body(chungTu.noiDung());
    }
}
