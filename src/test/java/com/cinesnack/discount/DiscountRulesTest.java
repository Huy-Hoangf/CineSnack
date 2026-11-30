package com.cinesnack.discount;

import static org.junit.jupiter.api.Assertions.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

class DiscountRulesTest {
    @Test
    void enforcesValidityMinimumAndOneDongPayable() {
        var start = LocalDateTime.of(2026, 1, 1, 0, 0);
        var end = start.plusDays(1);
        var fixed = new DiscountRepository.Entry("TEST", "SO_TIEN", BigDecimal.TEN,
            BigDecimal.TEN, null, start, end, 1, true, 0);
        var subtotal = new BigDecimal("11");
        assertEquals(BigDecimal.TEN, fixed.discount(subtotal, start));
        assertThrows(ResponseStatusException.class, () -> fixed.discount(subtotal, start.minusSeconds(1)));
        assertThrows(ResponseStatusException.class, () -> fixed.discount(subtotal, end));
        assertThrows(ResponseStatusException.class, () -> fixed.discount(BigDecimal.ONE, start));
        assertThrows(ResponseStatusException.class, () -> fixed.discount(BigDecimal.TEN, start));
    }
}
