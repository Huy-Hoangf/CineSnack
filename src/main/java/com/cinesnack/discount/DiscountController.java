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
    private final DiscountRepository discounts;
    private final OrderService orders;
    private final UserService users;
    private final Clock clock;

    public DiscountController(DiscountRepository discounts, OrderService orders, UserService users, Clock clock) {
        this.discounts = discounts;
        this.orders = orders;
        this.users = users;
        this.clock = clock;
    }

    private void requireAdmin(Principal principal) {
        if (!"QUAN_TRI".equals(users.layTaiKhoanHoatDong(principal.getName()).vaiTro()))
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Chỉ quản trị được quản lý mã giảm giá.");
    }

    @PostMapping("/discounts/preview")
    public OrderService.Quote preview(@RequestBody @Valid CreateOrderRequest request) {
        return orders.preview(request);
    }

    @GetMapping("/admin/discounts")
    public List<DiscountRepository.Entry> list(Principal principal) {
        requireAdmin(principal);
        return discounts.list(LocalDateTime.now(clock));
    }

    @PostMapping("/admin/discounts")
    @ResponseStatus(HttpStatus.CREATED)
    public void create(@RequestBody @Valid DiscountRepository.Settings settings, Principal principal) {
        requireAdmin(principal);
        discounts.create(settings);
    }

    @PostMapping("/admin/discounts/{code}/pause")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void pause(@PathVariable("code") String code, Principal principal) {
        requireAdmin(principal);
        discounts.pause(code);
    }
}
