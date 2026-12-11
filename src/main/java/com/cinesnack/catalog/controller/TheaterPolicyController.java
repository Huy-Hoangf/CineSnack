package com.cinesnack.catalog.controller;

import com.cinesnack.catalog.dto.TheaterPolicy;
import com.cinesnack.catalog.service.TheaterPolicyService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import java.security.Principal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

@RestController
@Validated
@RequestMapping("/api/admin")
public class TheaterPolicyController {
    private final TheaterPolicyService dichVu;
    public TheaterPolicyController(TheaterPolicyService dichVu) { this.dichVu=dichVu; }
    @GetMapping("/rooms/{id}/pricing")
    public TheaterPolicy.RoomPricing pricing(@PathVariable @Positive long id, Principal user) { return dichVu.pricing(id,user.getName()); }
    @PutMapping("/rooms/{id}/pricing")
    public TheaterPolicy.RoomPricing luuBangGia(@PathVariable @Positive long id, @Valid @RequestBody TheaterPolicy.RoomPricing yeuCau, Principal user) {
        return dichVu.luuBangGia(id,yeuCau,user.getName());
    }
    @GetMapping("/theater-policy")
    public TheaterPolicy.Settings chinhSach(Principal user) { return dichVu.chinhSach(user.getName()); }
    @PutMapping("/theater-policy")
    public TheaterPolicy.Settings luuChinhSach(@Valid @RequestBody TheaterPolicy.Settings yeuCau, Principal user) { return dichVu.luuChinhSach(yeuCau,user.getName()); }
}
