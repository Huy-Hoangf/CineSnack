package com.cinesnack.catalog.controller;

import com.cinesnack.catalog.repository.KhoHuySuat.XemTruoc;
import com.cinesnack.catalog.service.DichVuHuySuat;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.security.Principal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin/showtimes/{id}/cancellation")
@Validated
public class DieuKhienHuySuat {

    private final DichVuHuySuat dichVu;

    public DieuKhienHuySuat(DichVuHuySuat dichVu) {
        this.dichVu = dichVu;
    }

    public record YeuCau(
        @com.fasterxml.jackson.annotation.JsonProperty("reason")
        @NotBlank
        @Size(max = 500)
        String lyDo,
        @com.fasterxml.jackson.annotation.JsonProperty("confirmed") boolean daXacNhan
    ) {}

    @GetMapping
    public XemTruoc xem(@PathVariable("id") @Positive long maSo, Principal nguoiDung) {
        return dichVu.xemTruoc(maSo, nguoiDung.getName());
    }

    @PostMapping("/emergency")
    public XemTruoc dung(@PathVariable("id") @Positive long maSo,
                         @Valid @RequestBody YeuCau yeuCau, Principal nguoiDung) {
        return dichVu.dungKhanCap(maSo, yeuCau.lyDo(), yeuCau.daXacNhan(), nguoiDung.getName());
    }

    @PostMapping
    public XemTruoc huy(
        @PathVariable("id") @Positive long maSo,
        @Valid @RequestBody YeuCau yeuCau,
        Principal nguoiDung
    ) {
        return dichVu.huy(maSo, yeuCau.lyDo(), yeuCau.daXacNhan(), nguoiDung.getName());
    }
}
