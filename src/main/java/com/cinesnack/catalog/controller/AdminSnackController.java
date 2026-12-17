package com.cinesnack.catalog.controller;

import com.cinesnack.account.service.UserService;
import com.cinesnack.catalog.dto.AdminSnack;
import com.cinesnack.catalog.repository.KhoThanhPhanCombo.ThanhPhan;
import com.cinesnack.catalog.service.AdminSnackService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.security.Principal;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@Validated
@RequestMapping("/api/admin/snacks")
public class AdminSnackController {

    private final AdminSnackService snacks;
    private final UserService dichVuNguoiDung;

    public AdminSnackController(AdminSnackService snacks, UserService dichVuNguoiDung) {
        this.snacks = snacks;
        this.dichVuNguoiDung = dichVuNguoiDung;
    }

    public record Change(
        @Size(max = 100) String name,
        @Pattern(regexp = "BAP|NUOC|KHAC") String productType,
        @NotNull
        @DecimalMin("0.00")
        @Digits(integer = 10, fraction = 0)
        BigDecimal price,
        @NotBlank @Pattern(regexp = "HOAT_DONG|NGUNG_HOAT_DONG") String status
    ) {}

    public record Create(
        @NotBlank @Size(max = 100) String name,
        @Pattern(regexp = "BAP|NUOC|KHAC") String productType,
        @NotNull
        @DecimalMin("0.00")
        @Digits(integer = 10, fraction = 0)
        BigDecimal price,
        @NotBlank @Pattern(regexp = "HOAT_DONG|NGUNG_HOAT_DONG") String status
    ) {}

    private void yeuCauQuanTri(Principal principal) {
        if (
            !"QUAN_TRI".equals(
                dichVuNguoiDung.layTaiKhoanHoatDong(principal.getName()).vaiTro()
            )
        ) throw new ResponseStatusException(
            HttpStatus.FORBIDDEN,
            "Chỉ quản trị được sửa danh mục bắp nước"
        );
    }

    @GetMapping
    public List<AdminSnack> danhSach(Principal principal) {
        yeuCauQuanTri(principal);
        return snacks.danhSach();
    }

    @GetMapping("/combos/{id}/components")
    public List<com.cinesnack.catalog.repository.KhoThanhPhanCombo.ThanhPhan> thanhPhan(@PathVariable @Positive long id,Principal principal) {
        yeuCauQuanTri(principal);return snacks.thanhPhan(id);
    }
    @PutMapping("/combos/{id}/components")
    public List<com.cinesnack.catalog.repository.KhoThanhPhanCombo.ThanhPhan> luuThanhPhan(@PathVariable @Positive long id,
            @RequestBody @NotEmpty @Size(max=100) List<@Valid ThanhPhan> cacPhan,Principal principal) {
        yeuCauQuanTri(principal);return snacks.luuThanhPhan(id,cacPhan);
    }

    @PostMapping("/{kind}")
    @ResponseStatus(HttpStatus.CREATED)
    public AdminSnack taoMatHang(
        @PathVariable @Pattern(regexp = "products|combos") String kind,
        @Valid @RequestBody Create yeuCau,
        Principal principal
    ) {
        yeuCauQuanTri(principal);
        return snacks.taoMatHang(
            "products".equals(kind),
            yeuCau.name(),
            yeuCau.productType(),
            yeuCau.price(),
            yeuCau.status()
        );
    }

    @PutMapping("/{kind}/{id}")
    public AdminSnack capNhatMatHang(
        @PathVariable @Pattern(regexp = "products|combos") String kind,
        @PathVariable @Positive long id,
        @Valid @RequestBody Change change,
        Principal principal
    ) {
        yeuCauQuanTri(principal);
        return snacks.capNhatMatHang(
            "products".equals(kind),
            id,
            change.name(),
            change.productType(),
            change.price(),
            change.status()
        );
    }

    @DeleteMapping("/{kind}/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void xoaMatHang(
        @PathVariable @Pattern(regexp = "products|combos") String kind,
        @PathVariable @Positive long id,
        Principal principal
    ) {
        yeuCauQuanTri(principal);
        snacks.xoaMatHang("products".equals(kind), id);
    }
}
