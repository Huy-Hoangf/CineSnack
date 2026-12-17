package com.cinesnack.discount;

import com.cinesnack.account.service.DichVuNguoiDung;
import com.cinesnack.booking.dto.YeuCauTaoDon;
import com.cinesnack.booking.service.DichVuDonHang;
import jakarta.validation.Valid;
import java.security.Principal;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api")
public class DieuKhienUuDai {

    private final DichVuQuanLyUuDai dichVu;
    private final DichVuDonHang cacDonHang;

    public DieuKhienUuDai(DichVuQuanLyUuDai dichVu, DichVuDonHang cacDonHang) {
        this.dichVu = dichVu;
        this.cacDonHang = cacDonHang;
    }

    @PostMapping("/discounts/preview")
    public DichVuDonHang.BaoGia xemTruocUuDai(
        @RequestBody @Valid YeuCauTaoDon yeuCau,
        Principal nguoiDung
    ) {
        return cacDonHang.xemTruocUuDai(yeuCau, nguoiDung == null ? null : nguoiDung.getName());
    }

    @GetMapping("/admin/discounts")
    public List<KhoUuDai.MucUuDai> danhSach(Principal principal) {
        return dichVu.danhSach(principal.getName());
    }

    @PostMapping("/admin/discounts")
    @ResponseStatus(HttpStatus.CREATED)
    public void taoMaGiamGia(@RequestBody @Valid KhoUuDai.CauHinh cauHinh, Principal principal) {
        dichVu.tao(cauHinh, principal.getName());
    }

    @PostMapping("/admin/discounts/{code}/pause")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void tamDungMaGiamGia(@PathVariable("code") String ma, Principal principal) {
        dichVu.tamDung(ma, principal.getName());
    }
}
