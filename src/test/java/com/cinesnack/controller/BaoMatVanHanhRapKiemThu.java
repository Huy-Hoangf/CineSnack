package com.cinesnack.controller;

import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.springframework.test.web.servlet.setup.MockMvcBuilders.*;

import com.cinesnack.account.config.CauHinhBaoMatApi;
import com.cinesnack.account.repository.KhoNguoiDung;
import com.cinesnack.booking.controller.DieuKhienSoatVe;
import com.cinesnack.booking.service.DichVuSoatVe;
import com.cinesnack.catalog.controller.DieuKhienQuanLyPhong;
import com.cinesnack.catalog.service.DichVuQuanLyPhong;
import com.cinesnack.common.controller.XuLyNgoaiLeApi;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.*;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;
import org.springframework.test.context.web.WebAppConfiguration;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.context.WebApplicationContext;
import org.springframework.web.servlet.config.annotation.EnableWebMvc;

@SpringJUnitConfig(BaoMatVanHanhRapKiemThu.CauHinh.class)
@WebAppConfiguration
class BaoMatVanHanhRapKiemThu {

    @Configuration
    @EnableWebMvc
    @EnableWebSecurity
    @Import({
        CauHinhBaoMatApi.class,
        DieuKhienQuanLyPhong.class,
        DieuKhienSoatVe.class,
        XuLyNgoaiLeApi.class,
    })
    static class CauHinh {

        @Bean
        KhoNguoiDung dichVuNguoiDung() {
            return mock(KhoNguoiDung.class);
        }

        @Bean
        DichVuQuanLyPhong dsPhong() {
            return mock(DichVuQuanLyPhong.class);
        }

        @Bean
        DichVuSoatVe kiemVe() {
            return mock(DichVuSoatVe.class);
        }
    }

    @Autowired
    WebApplicationContext context;

    MockMvc mvc;

    @BeforeEach
    void chuanBi() {
        mvc = webAppContextSetup(context).apply(springSecurity()).build();
    }

    @Test
    void chiQuanTriDuocQuanLyPhongKeCaDuongDanCon() throws Exception {
        mvc.perform(get("/api/admin/rooms/management")).andExpect(status().isUnauthorized());
        mvc.perform(
            get("/api/admin/rooms/1/seats").with(user("staff").roles("NHAN_VIEN"))
        ).andExpect(status().isForbidden());
        mvc.perform(
            get("/api/admin/rooms/management").with(user("admin").roles("QUAN_TRI"))
        ).andExpect(status().isOk());
    }

    @Test
    void taoSoDoTuChoiKichThuocQuaLonVaCanCsrf() throws Exception {
        mvc.perform(
            post("/api/admin/rooms/1/seats/setup")
                .with(user("admin").roles("QUAN_TRI"))
                .contentType("application/json")
                .content("{\"rows\":27,\"columns\":30,\"type\":\"THUONG\"}")
        ).andExpect(status().isForbidden());
        mvc.perform(
            post("/api/admin/rooms/1/seats/setup")
                .with(user("admin").roles("QUAN_TRI"))
                .with(csrf())
                .contentType("application/json")
                .content("{\"rows\":27,\"columns\":30,\"type\":\"THUONG\"}")
        ).andExpect(status().isBadRequest());
    }

    @Test
    void xoaPhongCanQuanTriVaCsrf() throws Exception {
        mvc.perform(
            delete("/api/admin/rooms/1").with(user("staff").roles("NHAN_VIEN")).with(csrf())
        ).andExpect(status().isForbidden());
        mvc.perform(delete("/api/admin/rooms/1").with(user("admin").roles("QUAN_TRI"))).andExpect(
            status().isForbidden()
        );
        mvc.perform(
            delete("/api/admin/rooms/1").with(user("admin").roles("QUAN_TRI")).with(csrf())
        ).andExpect(status().isNoContent());
    }

    @Test
    void kiemVeChiDanhChoNhanVienVaCanCsrfCungMaHopLe() throws Exception {
        mvc.perform(
            post("/api/staff/tickets/scan")
                .with(user("customer").roles("KHACH_HANG"))
                .with(csrf())
                .contentType("application/json")
                .content("{\"code\":\"VE123\"}")
        ).andExpect(status().isForbidden());
        mvc.perform(
            post("/api/staff/tickets/scan")
                .with(user("staff").roles("NHAN_VIEN"))
                .contentType("application/json")
                .content("{\"code\":\"VE123\"}")
        ).andExpect(status().isForbidden());
        mvc.perform(
            post("/api/staff/tickets/scan")
                .with(user("staff").roles("NHAN_VIEN"))
                .with(csrf())
                .contentType("application/json")
                .content("{\"code\":\"VE123\"}")
        ).andExpect(status().isOk());
        mvc.perform(
            post("/api/staff/tickets/scan")
                .with(user("admin").roles("QUAN_TRI"))
                .with(csrf())
                .contentType("application/json")
                .content("{\"code\":\"<script>\"}")
        ).andExpect(status().isBadRequest());
    }

    @Test
    void phatHanhVeCanPhienNhanVienVaCsrf() throws Exception {
        mvc.perform(
            post("/api/staff/tickets/issue")
                .with(user("customer").roles("KHACH_HANG"))
                .with(csrf())
                .contentType("application/json")
                .content("{\"code\":\"VE123\"}")
        ).andExpect(status().isForbidden());
        mvc.perform(
            post("/api/staff/tickets/issue")
                .with(user("staff").roles("NHAN_VIEN"))
                .contentType("application/json")
                .content("{\"code\":\"VE123\"}")
        ).andExpect(status().isForbidden());
        mvc.perform(
            post("/api/staff/tickets/issue")
                .with(user("staff").roles("NHAN_VIEN"))
                .with(csrf())
                .contentType("application/json")
                .content("{\"code\":\"VE123\"}")
        ).andExpect(status().isOk());
    }
}
