package com.cinesnack.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;

import com.cinesnack.account.config.CauHinhBaoMatApi;
import com.cinesnack.account.config.BoLocTaiKhoanTrongPhien;
import com.cinesnack.account.controller.*;
import com.cinesnack.account.service.*;
import com.cinesnack.booking.controller.DieuKhienDonKhach;
import com.cinesnack.booking.security.QuyenTruyCapDonKhach;
import com.cinesnack.booking.service.DichVuHetHanDon;
import com.cinesnack.common.controller.*;
import com.cinesnack.payment.controller.DieuKhienThanhToanQr;
import com.cinesnack.payment.service.*;
import java.time.*;
import java.util.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;
import org.springframework.test.context.web.WebAppConfiguration;
import org.springframework.test.web.servlet.*;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.context.WebApplicationContext;
import org.springframework.web.servlet.config.annotation.EnableWebMvc;
import tools.jackson.databind.ObjectMapper;

/** Toàn luồng HTTP/session/SQL thật; chỉ thay cổng gửi Gmail bằng bộ thu trong bộ nhớ. */
@SpringJUnitConfig(KhoiPhucHttpSqlServerTichHop.CauHinh.class)
@WebAppConfiguration
@EnabledIfEnvironmentVariable(named="CINESNACK_TEST_DB_URL",matches=".+")
@TestPropertySource(properties={"payment.qr.account-no=0000000001","payment.qr.bank-id=970407"})
class KhoiPhucHttpSqlServerTichHop {
    @Configuration @EnableWebMvc @EnableWebSecurity
    @Import({ThanhToanSqlServerTichHop.CauHinh.class,CauHinhBaoMatApi.class,BoLocTaiKhoanTrongPhien.class,
        DieuKhienKhoiPhuc.class,DieuKhienDangKy.class,DieuKhienNguoiDung.class,DieuKhienDonKhach.class,
        DieuKhienThanhToanQr.class,DichVuThanhToanQr.class,DieuKhienCsrf.class,XuLyNgoaiLeApi.class,
        QuyenTruyCapDonKhach.class,DichVuDangKy.class,DichVuHetHanDon.class,BoXuLyThuKhoiPhuc.class})
    static class CauHinh {
        @Bean TransactionTemplate giaoDich(PlatformTransactionManager quanLy) { return new TransactionTemplate(quanLy); }
        @Bean DichVuGuiThuGmail gmailGia() { return mock(DichVuGuiThuGmail.class); }
    }
    @Autowired WebApplicationContext nguCanh;
    @Autowired JdbcTemplate truyVan;
    @Autowired BoXuLyThuKhoiPhuc guiThu;
    @Autowired DichVuGuiThuGmail gmail;
    @Autowired Clock dongHo;
    MockMvc http;
    final ObjectMapper json=new ObjectMapper();
    record Thu(String email,String noiDung) {}
    final List<Thu> cacThu=new java.util.concurrent.CopyOnWriteArrayList<>();

    @BeforeEach void chuanBi() {
        assertTrue(truyVan.queryForObject("SELECT DB_NAME()",String.class).matches("(?i)CineSnack_Test_[a-z0-9_]+"));
        http=org.springframework.test.web.servlet.setup.MockMvcBuilders.webAppContextSetup(nguCanh).apply(springSecurity()).build();
        reset(gmail);cacThu.clear();
        when(gmail.guiThongBao(anyString(),anyString(),anyString())).thenAnswer(lan->{
            cacThu.add(new Thu(lan.getArgument(0),lan.getArgument(2)));return DichVuGuiThuGmail.KetQua.SENT;
        });
    }
    private org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder postJson(String duongDan,Object noiDung,MockHttpSession phien) throws Exception {
        var csrf=json.readTree(http.perform(get("/api/csrf").session(phien)).andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
        return post(duongDan).session(phien).header(csrf.get("headerName").asString(),csrf.get("token").asString())
            .contentType("application/json").content(json.writeValueAsString(noiDung));
    }
    private MockHttpSession dangNhap(String email,String matKhau) throws Exception {
        var phien=new MockHttpSession();
        var csrf=json.readTree(http.perform(get("/api/csrf").session(phien)).andReturn().getResponse().getContentAsString());
        var ketQua=http.perform(post("/api/auth/login").session(phien).header(csrf.get("headerName").asString(),csrf.get("token").asString())
            .param("username",email).param("password",matKhau).contentType("application/x-www-form-urlencoded"))
            .andExpect(status().isNoContent()).andReturn();
        return (MockHttpSession)ketQua.getRequest().getSession(false);
    }
    private String tokenTrongThu(String email) {
        for(int lan=0;lan<3&&cacThu.stream().noneMatch(t->t.email().equals(email));lan++)guiThu.guiDangCho();
        var thu=cacThu.stream().filter(t->t.email().equals(email)).reduce((a,b)->b).orElseThrow();
        var tim=java.util.regex.Pattern.compile("token=([A-Za-z0-9_-]{43})").matcher(thu.noiDung());assertTrue(tim.find());
        String token=tim.group(1);
        assertEquals(0,truyVan.queryForObject("SELECT COUNT(*) FROM YEU_CAU_KHOI_PHUC WHERE token_hash=?",Integer.class,token));
        assertEquals(1,truyVan.queryForObject("SELECT COUNT(*) FROM YEU_CAU_KHOI_PHUC WHERE token_hash=?",Integer.class,DichVuKhoiPhuc.bam(token)));
        return token;
    }

    @Test void datLaiMatKhauQuaHttpThuHoiHaiPhienCuVaTokenKhongDuocDungLai() throws Exception {
        String email="http-reset-"+UUID.randomUUID()+"@example.test";
        http.perform(postJson("/api/auth/register",Map.of("hoTen","Khách kiểm thử","email",email,"matKhau","MatKhauCu123"),new MockHttpSession())).andExpect(status().isCreated());
        var phienDau=dangNhap(email,"MatKhauCu123");var phienSau=dangNhap(email,"MatKhauCu123");
        http.perform(get("/api/auth/me").session(phienDau)).andExpect(status().isOk());
        http.perform(get("/api/auth/me").session(phienSau)).andExpect(status().isOk());
        var phienKhoiPhuc=new MockHttpSession();
        String daCo=http.perform(postJson("/api/recovery/password",Map.of("email",email),phienKhoiPhuc)).andExpect(status().isAccepted()).andReturn().getResponse().getContentAsString();
        String khongCo=http.perform(postJson("/api/recovery/password",Map.of("email","missing-"+UUID.randomUUID()+"@example.test"),phienKhoiPhuc)).andExpect(status().isAccepted()).andReturn().getResponse().getContentAsString();
        assertEquals(daCo,khongCo);
        String token=tokenTrongThu(email);
        http.perform(postJson("/api/recovery/password/confirm",Map.of("token",token,"password","MatKhauMoi123"),phienKhoiPhuc)).andExpect(status().isNoContent());
        http.perform(get("/api/auth/me").session(phienDau)).andExpect(status().isUnauthorized());
        http.perform(get("/api/auth/me").session(phienSau)).andExpect(status().isUnauthorized());
        http.perform(postJson("/api/recovery/password/confirm",Map.of("token",token,"password","KhongDuocLap123"),phienKhoiPhuc)).andExpect(status().isBadRequest());
        http.perform(get("/api/auth/me").session(dangNhap(email,"MatKhauMoi123"))).andExpect(status().isOk());
    }

    @Test void khoiPhucGuestChiCapQuyenSauTokenVaRetryTraDonCuKhongGiaHanGhe() throws Exception {
        String email="http-guest-"+UUID.randomUUID()+"@example.test";
        long sanPham=com.cinesnack.common.support.TienIchSql.themVaLayMa(truyVan,
            "INSERT INTO SAN_PHAM(ten_san_pham,loai_san_pham,gia_ban,trang_thai) OUTPUT INSERTED.san_pham_id VALUES(?,'BAP',10000,'HOAT_DONG')","Bắp HTTP "+UUID.randomUUID());
        var gio=Map.of("email",email,"seatIds",List.of(),"snacks",List.of(Map.of("productId",sanPham,"quantity",1)),"combos",List.of(),"requestId",UUID.randomUUID().toString());
        var cu=new MockHttpSession();
        var don=json.readTree(http.perform(postJson("/api/guest/orders",gio,cu)).andExpect(status().isCreated()).andReturn().getResponse().getContentAsString());
        String ma=don.get("code").asString();long id=don.get("id").asLong();String hetHan=don.get("expiresAt").asString();
        var moi=new MockHttpSession();
        http.perform(get("/api/guest/orders/"+ma).session(moi)).andExpect(status().isForbidden());
        http.perform(postJson("/api/recovery/guest",Map.of("email",email,"orderCode",ma),moi)).andExpect(status().isAccepted());
        String token=tokenTrongThu(email);
        http.perform(postJson("/api/recovery/guest/confirm",Map.of("token",token),moi)).andExpect(status().isOk()).andExpect(jsonPath("$.orderCode").value(ma));
        http.perform(get("/api/guest/orders/"+ma).session(moi)).andExpect(status().isOk()).andExpect(jsonPath("$.order.expiresAt").value(hetHan));
        http.perform(postJson("/api/guest/orders",gio,moi)).andExpect(status().isCreated()).andExpect(jsonPath("$.id").value(id));
        assertEquals(1,truyVan.queryForObject("SELECT COUNT(*) FROM DON_HANG WHERE email_nhan_ve=?",Integer.class,email));
        var khac=new MockHttpSession();
        http.perform(postJson("/api/recovery/guest/confirm",Map.of("token",token),khac)).andExpect(status().isBadRequest());
        http.perform(get("/api/guest/orders/"+ma).session(khac)).andExpect(status().isForbidden());
        var luc=LocalDateTime.now(dongHo).withNano(0);
        truyVan.update("UPDATE DON_HANG SET tao_luc=?,het_han_luc=? WHERE don_hang_id=?",luc.minusMinutes(30),luc.minusMinutes(15),id);
        http.perform(get("/api/guest/orders/"+ma+"/payment-qr").session(moi)).andExpect(status().isConflict());
    }
}
