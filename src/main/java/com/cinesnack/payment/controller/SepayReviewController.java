package com.cinesnack.payment.controller;

import com.cinesnack.payment.repository.SepayReviewRepository;
import com.cinesnack.payment.service.SepayReviewService;
import jakarta.validation.constraints.*;
import java.security.Principal;
import java.util.List;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.HttpStatus;

@RestController
@RequestMapping("/api/admin/sepay-review")
@Validated
public class SepayReviewController {
    private final SepayReviewService dichVu;
    public SepayReviewController(SepayReviewService dichVu) { this.dichVu=dichVu; }
    @GetMapping
    public List<SepayReviewRepository.DongDoiSoat> danhSach(@RequestParam(defaultValue="0") @Min(0) @Max(1000000) int page,
        @RequestParam(defaultValue="20") @Min(1) @Max(100) int size, @RequestParam(defaultValue="") @Size(max=100) String q,
        @RequestParam(defaultValue="") @Size(max=20) String status, @RequestParam(defaultValue="") @Size(max=30) String reason, Principal user) {
        return dichVu.danhSach(page,size,q,status,reason,user.getName());
    }
    @PostMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void xuLy(@PathVariable @Positive long id, @RequestBody SepayReviewService.KetQua ketQua, Principal user) {
        dichVu.xuLy(id,ketQua,user.getName());
    }

    @GetMapping("/{id}")
    public SepayReviewRepository.ChiTiet chiTiet(@PathVariable @Positive long id,Principal nguoiDung) {
        return dichVu.chiTiet(id,nguoiDung.getName());
    }
}
