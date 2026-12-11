package com.cinesnack.catalog.controller;

import com.cinesnack.catalog.dto.AdminCatalog;
import com.cinesnack.catalog.dto.Catalog;
import com.cinesnack.catalog.service.AdminCatalogService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.security.Principal;
import java.time.LocalDate;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

@RestController
@Validated
@RequestMapping("/api/admin")
public class AdminCatalogController {

    private final AdminCatalogService dichVu;

    public AdminCatalogController(AdminCatalogService dichVu) {
        this.dichVu = dichVu;
    }

    @GetMapping("/movies")
    public List<Catalog.Movie> dsPhim(
        @RequestParam(defaultValue = "0") @Min(0) @Max(1000000) int page,
        @RequestParam(defaultValue = "100") @Min(1) @Max(100) int size,
        Principal principal
    ) {
        return dichVu.dsPhim(principal.getName(), page, size);
    }

    @PostMapping("/movies")
    @ResponseStatus(HttpStatus.CREATED)
    public Catalog.Movie taoPhim(
        @Valid @RequestBody AdminCatalog.MovieRequest yeuCau,
        Principal principal
    ) {
        return dichVu.luuPhim(null, yeuCau, principal.getName());
    }

    @PutMapping("/movies/{id}")
    public Catalog.Movie capNhatPhim(
        @PathVariable @Positive long id,
        @Valid @RequestBody AdminCatalog.MovieRequest yeuCau,
        Principal principal
    ) {
        return dichVu.luuPhim(id, yeuCau, principal.getName());
    }

    @DeleteMapping("/movies/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void xoaPhim(
        @PathVariable @Positive long id,
        Principal principal
    ) {
        dichVu.xoaPhim(id, principal.getName());
    }

    @GetMapping("/showtimes")
    public List<Catalog.Show> dsSuatChieu(
        @RequestParam(defaultValue = "0") @Min(0) @Max(1000000) int page,
        @RequestParam(defaultValue = "100") @Min(1) @Max(100) int size,
        Principal principal
    ) {
        return dichVu.dsSuatChieu(principal.getName(), page, size);
    }

    @GetMapping("/showtimes/timeline")
    public List<Catalog.Show> lichChieu(
        @RequestParam LocalDate date,
        @RequestParam(required = false) @Positive Long roomId,
        @RequestParam(defaultValue = "") @Pattern(regexp = "|SAP_CHIEU|DANG_CHIEU|DA_CHIEU|HUY") String status,
        Principal principal
    ) {
        return dichVu.lichChieu(principal.getName(), date, roomId, status);
    }

    @GetMapping("/showtimes/availability")
    public List<AdminCatalog.KhungGioTrong> gioTrong(
        @RequestParam @Positive long movieId, @RequestParam @Positive long roomId,
        @RequestParam LocalDate date, Principal principal
    ) {
        return dichVu.gioTrong(movieId, roomId, date, principal.getName());
    }

    @PostMapping("/showtimes/batch")
    @ResponseStatus(HttpStatus.CREATED)
    public List<Catalog.Show> taoNhieuSuat(
        @Valid @RequestBody AdminCatalog.ShowBatchRequest yeuCau, Principal principal
    ) {
        return dichVu.taoNhieuSuat(yeuCau.dsSuat(), principal.getName());
    }

    @PostMapping("/showtimes")
    @ResponseStatus(HttpStatus.CREATED)
    public Catalog.Show taoSuatChieu(
        @Valid @RequestBody AdminCatalog.ShowRequest yeuCau,
        Principal principal
    ) {
        return dichVu.luuSuatChieu(null, yeuCau, principal.getName());
    }

    @PutMapping("/showtimes/{id}")
    public Catalog.Show capNhatSuatChieu(
        @PathVariable @Positive long id,
        @Valid @RequestBody AdminCatalog.ShowRequest yeuCau,
        Principal principal
    ) {
        return dichVu.luuSuatChieu(id, yeuCau, principal.getName());
    }

    @DeleteMapping("/showtimes/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void xoaSuatChieu(
        @PathVariable @Positive long id,
        Principal principal
    ) {
        dichVu.xoaSuatChieu(id, principal.getName());
    }

    @GetMapping("/rooms")
    public List<AdminCatalog.Room> dsPhong(Principal principal) {
        return dichVu.dsPhong(principal.getName());
    }
}
