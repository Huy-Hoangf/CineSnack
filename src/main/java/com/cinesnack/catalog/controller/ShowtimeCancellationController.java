package com.cinesnack.catalog.controller;

import com.cinesnack.catalog.repository.ShowtimeCancellationRepository.Preview;
import com.cinesnack.catalog.service.ShowtimeCancellationService;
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
public class ShowtimeCancellationController {
    private final ShowtimeCancellationService dichVu;
    public ShowtimeCancellationController(ShowtimeCancellationService dichVu){this.dichVu=dichVu;}
    public record YeuCau(@NotBlank @Size(max=500) String reason, boolean confirmed) {}
    @GetMapping public Preview xem(@PathVariable @Positive long id,Principal user){return dichVu.xemTruoc(id,user.getName());}
    @PostMapping public Preview huy(@PathVariable @Positive long id,@Valid @RequestBody YeuCau yeuCau,Principal user){
        return dichVu.huy(id,yeuCau.reason(),yeuCau.confirmed(),user.getName());
    }
}
