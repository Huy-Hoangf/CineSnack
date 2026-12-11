package com.cinesnack.catalog.controller;

import com.cinesnack.catalog.dto.RoomManagement.*;
import com.cinesnack.catalog.service.RoomManagementService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.security.Principal;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

@RestController
@Validated
@RequestMapping("/api/admin/rooms")
public class RoomManagementController {

    private final RoomManagementService dichVu;

    public RoomManagementController(RoomManagementService dichVu) {
        this.dichVu = dichVu;
    }

    @GetMapping("/management")
    public List<Room> dsPhong(
        @RequestParam(defaultValue = "0") @Min(0) @Max(1000000) int page,
        @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size,
        Principal user
    ) {
        return dichVu.dsPhong(page, size, user.getName());
    }

    @GetMapping("/archived")
    public List<Room> phongDaLuuTru(
        @RequestParam(defaultValue = "0") @Min(0) @Max(1000000) int page,
        @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size,
        Principal user
    ) {
        return dichVu.phongDaLuuTru(page, size, user.getName());
    }

    @PostMapping("/{id}/restore")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void khoiPhucPhong(@PathVariable @Positive long id, Principal user) {
        dichVu.khoiPhucPhong(id, user.getName());
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, Long> taoPhong(
        @Valid @RequestBody RoomRequest yeuCau,
        Principal user
    ) {
        return Map.of("id", dichVu.luuPhong(null, yeuCau, user.getName()));
    }

    @PutMapping("/{id}")
    public Map<String, Long> capNhatPhong(
        @PathVariable @Positive long id,
        @Valid @RequestBody RoomRequest yeuCau,
        Principal user
    ) {
        return Map.of("id", dichVu.luuPhong(id, yeuCau, user.getName()));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void xoaPhong(@PathVariable @Positive long id, Principal user) {
        dichVu.xoaPhong(id, user.getName());
    }

    @GetMapping("/{id}/seats")
    public List<Seat> dsGhe(@PathVariable @Positive long id, Principal user) {
        return dichVu.dsGhe(id, user.getName());
    }

    @PostMapping("/{id}/seats/setup")
    @ResponseStatus(HttpStatus.CREATED)
    public List<Seat> taoSoDoGhe(
        @PathVariable @Positive long id,
        @Valid @RequestBody SetupRequest yeuCau,
        Principal user
    ) {
        return dichVu.taoSoDoGhe(id, yeuCau, user.getName());
    }

    @PutMapping("/{room}/seats/{seat}")
    public Seat capNhatGhe(
        @PathVariable @Positive long room,
        @PathVariable @Positive long seat,
        @Valid @RequestBody SeatRequest yeuCau,
        Principal user
    ) {
        return dichVu.luuGhe(room, seat, yeuCau, user.getName());
    }
}
