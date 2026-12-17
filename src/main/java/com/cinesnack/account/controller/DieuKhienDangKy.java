package com.cinesnack.account.controller;

import com.cinesnack.account.dto.YeuCauDangKy;
import com.cinesnack.account.service.DichVuDangKy;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
public class DieuKhienDangKy {

    private final DichVuDangKy dangKy;

    public DieuKhienDangKy(DichVuDangKy dangKy) {
        this.dangKy = dangKy;
    }

    @PostMapping("/api/auth/register")
    @ResponseStatus(HttpStatus.CREATED)
    public void dangKy(@Valid @RequestBody YeuCauDangKy yeuCau) {
        dangKy.dangKy(yeuCau);
    }
}
