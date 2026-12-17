package com.cinesnack.account.controller;

import com.cinesnack.account.service.DichVuKhoiPhuc;
import com.cinesnack.booking.security.QuyenTruyCapDonKhach;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/recovery")
public class DieuKhienKhoiPhuc {

    private final DichVuKhoiPhuc dichVu;
    private final QuyenTruyCapDonKhach quyenKhach;

    public DieuKhienKhoiPhuc(DichVuKhoiPhuc dichVu, QuyenTruyCapDonKhach quyenKhach) {
        this.dichVu = dichVu;
        this.quyenKhach = quyenKhach;
    }

    public record YeuCau(
        @JsonProperty("email") @NotBlank @Email @Size(max = 254) String thuDienTu,
        @JsonProperty("orderCode") @Pattern(regexp = "[A-Za-z0-9]{1,30}") String maDon
    ) {}

    public record XacMinh(
        @JsonProperty("token") @NotBlank @Pattern(regexp = "[A-Za-z0-9_-]{43}") String token,
        @JsonProperty("password") @Size(max = 72) String matKhau
    ) {}

    @PostMapping("/password")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public Map<String, String> yeuCauMatKhau(
        @Valid @RequestBody YeuCau yeuCau,
        HttpServletRequest http
    ) {
        dichVu.yeuCau("MAT_KHAU", yeuCau.thuDienTu(), null, http.getRemoteAddr());
        return thongBao();
    }

    @PostMapping("/guest")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public Map<String, String> yeuCauDon(
        @Valid @RequestBody YeuCau yeuCau,
        HttpServletRequest http
    ) {
        if (
            yeuCau.maDon() == null
        ) throw new org.springframework.web.server.ResponseStatusException(
            HttpStatus.BAD_REQUEST,
            "Vui lòng nhập mã đơn."
        );
        dichVu.yeuCau("DON_KHACH", yeuCau.thuDienTu(), yeuCau.maDon(), http.getRemoteAddr());
        return thongBao();
    }

    private Map<String, String> thongBao() {
        return Map.of(
            "message",
            "Nếu thông tin phù hợp, liên kết xác minh sẽ được gửi tới email của bạn. Vui lòng kiểm tra hộp thư và thử lại sau 15 phút nếu chưa nhận được."
        );
    }

    @PostMapping("/password/confirm")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void doiMatKhau(@Valid @RequestBody XacMinh yeuCau) {
        dichVu.datLaiMatKhau(yeuCau.token(), yeuCau.matKhau());
    }

    @PostMapping("/guest/confirm")
    public Map<String, String> xacMinhDon(
        @Valid @RequestBody XacMinh yeuCau,
        HttpServletRequest http
    ) {
        var daKhoiPhuc = dichVu.khoiPhucVaLayYeuCau(yeuCau.token());
        var don=daKhoiPhuc.donHang();
        quyenKhach.ghiNhanDonDaTao(http.getSession(), don);
        var ketQua=new java.util.LinkedHashMap<String,String>();
        ketQua.put("orderCode",don.ma());
        ketQua.put("checkoutScope",QuyenTruyCapDonKhach.layPhamViCheckout(http.getSession()));
        if(daKhoiPhuc.maYeuCau()!=null)ketQua.put("requestId",daKhoiPhuc.maYeuCau());
        return ketQua;
    }
}
