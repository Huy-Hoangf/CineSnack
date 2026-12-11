package com.cinesnack.discount;

import com.cinesnack.booking.dto.CreateOrderRequest;
import com.cinesnack.booking.service.OrderService;
import com.cinesnack.account.service.UserService;
import jakarta.validation.Valid;
import java.security.Principal;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api")
public class DiscountController {
    private final DiscountRepository khoGiamGia;
    private final OrderService orders;
    private final UserService dichVuNguoiDung;
    private final Clock dongHo;

    public DiscountController(DiscountRepository khoGiamGia, OrderService orders, UserService dichVuNguoiDung, Clock dongHo) {
        this.khoGiamGia = khoGiamGia;
        this.orders = orders;
        this.dichVuNguoiDung = dichVuNguoiDung;
        this.dongHo = dongHo;
    }

    private void yeuCauQuanTri(Principal principal) {
        if (!"QUAN_TRI".equals(dichVuNguoiDung.layTaiKhoanHoatDong(principal.getName()).vaiTro()))
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Chỉ quản trị được quản lý mã giảm giá.");
    }

    @PostMapping("/discounts/preview")
    public OrderService.Quote xemTruocUuDai(@RequestBody @Valid CreateOrderRequest yeuCau, Principal nguoiDung) {
        return orders.xemTruocUuDai(yeuCau, nguoiDung == null ? null : nguoiDung.getName());
    }

    @GetMapping("/admin/discounts")
    public List<DiscountRepository.Entry> danhSach(Principal principal) {
        yeuCauQuanTri(principal);
        return khoGiamGia.danhSach(LocalDateTime.now(dongHo));
    }

    @PostMapping("/admin/discounts")
    @ResponseStatus(HttpStatus.CREATED)
    public void taoMaGiamGia(@RequestBody @Valid DiscountRepository.Settings settings, Principal principal) {
        yeuCauQuanTri(principal);
        khoGiamGia.taoMaGiamGia(settings);
    }

    @PostMapping("/admin/discounts/{code}/pause")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void tamDungMaGiamGia(@PathVariable("code") String code, Principal principal) {
        yeuCauQuanTri(principal);
        khoGiamGia.tamDungMaGiamGia(code);
    }
}
