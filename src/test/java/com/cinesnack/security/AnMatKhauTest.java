package com.cinesnack.security;

import static org.junit.jupiter.api.Assertions.*;
import com.cinesnack.account.entity.User;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.ObjectMapper;

class AnMatKhauTest {
    @Test
    void khongSerializeMatKhauHash() {
        var taiKhoan = new User(1, "khach@example.test", "HASH_KHONG_DUOC_LO", "KHACH_HANG", "HOAT_DONG");
        String json = new ObjectMapper().writeValueAsString(taiKhoan);
        assertFalse(json.contains("HASH_KHONG_DUOC_LO"));
        assertFalse(json.contains("passwordHash"));
        assertTrue(json.contains("khach@example.test"));
    }
}
