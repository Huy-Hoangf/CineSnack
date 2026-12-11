package com.cinesnack.booking.controller;

import com.cinesnack.booking.service.TicketCheckInService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.security.Principal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/staff/tickets")
public class TicketCheckInController {

    private final TicketCheckInService dichVu;

    public TicketCheckInController(TicketCheckInService dichVu) {
        this.dichVu = dichVu;
    }

    public record Request(
        @NotBlank @Pattern(regexp = "[A-Za-z0-9]{1,30}") String code
    ) {}

    @PostMapping("/scan")
    public TicketCheckInService.Result kiemVe(
        @Valid @RequestBody Request yeuCau,
        Principal user
    ) {
        return dichVu.kiemVe(yeuCau.code(), user.getName());
    }

    public record BatchRequest(
        @NotEmpty @Size(max = 100)
        java.util.List<@NotBlank @Pattern(regexp = "[A-Za-z0-9]{1,30}") String> codes
    ) {}

    @PostMapping("/issue-batch")
    public java.util.List<TicketCheckInService.PrintResult> phatHanhLoat(
        @Valid @RequestBody BatchRequest yeuCau, Principal user
    ) {
        return dichVu.phatHanhLoat(yeuCau.codes(), user.getName());
    }

    @PostMapping("/issue")
    public TicketCheckInService.PrintResult phatHanhVe(
        @Valid @RequestBody Request yeuCau,
        Principal user
    ) {
        return dichVu.phatHanhVe(yeuCau.code(), user.getName());
    }
}
