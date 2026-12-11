package com.cinesnack.booking.service;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;

class MembershipPricingTest {
    @Test
    void gioiHanGiamVaGiuMotDongThanhToan() {
        assertEquals(0, OrderPricingService.tinhGiamThanhVien(new BigDecimal("400000"),
            new BigDecimal("5"), new BigDecimal("50000")).compareTo(new BigDecimal("20000")));
        assertEquals(0, OrderPricingService.tinhGiamThanhVien(new BigDecimal("1000000"),
            new BigDecimal("10"), new BigDecimal("50000")).compareTo(new BigDecimal("50000")));
        assertEquals(0, OrderPricingService.tinhGiamThanhVien(BigDecimal.ONE,
            new BigDecimal("10"), new BigDecimal("50000")).signum());
    }
}
