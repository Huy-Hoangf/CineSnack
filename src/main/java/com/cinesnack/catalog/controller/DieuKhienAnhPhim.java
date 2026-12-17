package com.cinesnack.catalog.controller;

import com.cinesnack.catalog.dto.DanhMuc;
import com.cinesnack.catalog.dto.DanhMucQuanTri;
import com.cinesnack.catalog.service.DichVuAnhPhim;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import java.security.Principal;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@Validated
@RequestMapping("/api/admin/movies")
public class DieuKhienAnhPhim {

    private final DichVuAnhPhim dichVu;

    public DieuKhienAnhPhim(DichVuAnhPhim dichVu) {
        this.dichVu = dichVu;
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public DanhMuc.Phim taoAnhPhim(
        @Valid @RequestPart("movie") DanhMucQuanTri.YeuCauPhim phim,
        @RequestPart(value = "poster", required = false) MultipartFile poster,
        Principal principal
    ) {
        return dichVu.luuAnhPhim(null, phim, poster, principal.getName());
    }

    @PutMapping(value = "/{id}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public DanhMuc.Phim capNhatAnhPhim(
        @PathVariable("id") @Positive long maSo,
        @Valid @RequestPart("movie") DanhMucQuanTri.YeuCauPhim phim,
        @RequestPart(value = "poster", required = false) MultipartFile poster,
        Principal principal
    ) {
        return dichVu.luuAnhPhim(maSo, phim, poster, principal.getName());
    }
}
