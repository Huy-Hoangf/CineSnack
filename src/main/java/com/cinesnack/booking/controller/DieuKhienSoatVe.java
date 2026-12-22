package com.cinesnack.booking.controller;

import com.cinesnack.booking.service.DichVuSoatVe;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.security.Principal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/staff/tickets")
public class DieuKhienSoatVe {

    private final DichVuSoatVe dichVu;

    public DieuKhienSoatVe(DichVuSoatVe dichVu) {
        this.dichVu = dichVu;
    }

    public record YeuCau(
        @com.fasterxml.jackson.annotation.JsonProperty("code")
        @NotBlank
        @Pattern(regexp = "[A-Za-z0-9]{1,30}")
        String ma
    ) {}

    @PostMapping("/scan")
    public DichVuSoatVe.KetQua kiemVe(@Valid @RequestBody YeuCau yeuCau, Principal nguoiDung) {
        return dichVu.kiemVe(yeuCau.ma(), nguoiDung.getName());
    }

    public record YeuCauLoat(
        @NotEmpty
        @Size(max = 100)
        java.util.List<@NotBlank @Pattern(regexp = "[A-Za-z0-9]{1,30}") String> codes,
        @com.fasterxml.jackson.annotation.JsonProperty("reason") @Size(max = 500) String lyDo,
        @com.fasterxml.jackson.annotation.JsonProperty("requestId")
        @Pattern(regexp = "[0-9a-fA-F-]{36}")
        String maYeuCau
    ) {}

    @PostMapping("/issue-batch")
    public java.util.List<DichVuSoatVe.KetQuaIn> phatHanhLoat(
        @Valid @RequestBody YeuCauLoat yeuCau,
        Principal nguoiDung
    ) {
        return dichVu.phatHanhLoat(
            yeuCau.codes(),
            nguoiDung.getName(),
            yeuCau.lyDo(),
            yeuCau.maYeuCau()
        );
    }

    public record YeuCauIn(
        @com.fasterxml.jackson.annotation.JsonProperty("code")
        @NotBlank
        @Pattern(regexp = "[A-Za-z0-9]{1,30}")
        String ma,
        @com.fasterxml.jackson.annotation.JsonProperty("reason") @Size(max = 500) String lyDo,
        @com.fasterxml.jackson.annotation.JsonProperty("requestId")
        @Pattern(regexp = "[0-9a-fA-F-]{36}")
        String maYeuCau
    ) {}

    @PostMapping("/reprint-request")
    public com.cinesnack.booking.repository.KhoSoatVe.YeuCauInLai yeuCauInLai(
        @Valid @RequestBody YeuCauIn yeuCau, Principal nguoiDung) {
        return dichVu.yeuCauInLai(yeuCau.ma(), yeuCau.lyDo(), nguoiDung.getName());
    }

    @GetMapping("/reprint-requests")
    public java.util.List<com.cinesnack.booking.repository.KhoSoatVe.YeuCauInLai> dsYeuCauInLai(Principal nguoiDung) {
        return dichVu.dsYeuCauInLai(nguoiDung.getName());
    }

    public record QuyetDinh(@NotNull Boolean approved, @NotBlank @Size(max=500) String note) {}

    @PostMapping("/reprint-requests/{id}/decision")
    @ResponseStatus(org.springframework.http.HttpStatus.NO_CONTENT)
    public void quyetDinhInLai(@PathVariable long id, @Valid @RequestBody QuyetDinh yeuCau, Principal nguoiDung) {
        dichVu.quyetDinhInLai(id, yeuCau.approved(), yeuCau.note(), nguoiDung.getName());
    }

    @PostMapping("/issue")
    public DichVuSoatVe.KetQuaIn phatHanhVe(
        @Valid @RequestBody YeuCauIn yeuCau,
        Principal nguoiDung
    ) {
        return dichVu.phatHanhVe(
            yeuCau.ma(),
            nguoiDung.getName(),
            yeuCau.lyDo(),
            yeuCau.maYeuCau()
        );
    }
}
