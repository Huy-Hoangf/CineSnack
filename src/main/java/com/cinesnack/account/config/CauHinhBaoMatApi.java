package com.cinesnack.account.config;

import com.cinesnack.account.repository.KhoNguoiDung;
import java.util.Set;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.userdetails.*;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.servlet.util.matcher.PathPatternRequestMatcher;

@Configuration
public class CauHinhBaoMatApi {

    @Bean
    public PasswordEncoder boMaHoaMatKhau() {
        return new BCryptPasswordEncoder(12);
    }

    @Bean
    public UserDetailsService dichVuChiTietNguoiDung(KhoNguoiDung khoNguoiDung) {
        return thuDienTu -> {
            var taiKhoan = khoNguoiDung.timTheoThuDienTu(thuDienTu);
            if (
                taiKhoan == null ||
                !Set.of("KHACH_HANG", "NHAN_VIEN", "QUAN_TRI").contains(taiKhoan.vaiTro())
            ) {
                throw new UsernameNotFoundException("Tài khoản không hợp lệ");
            }
            return User.withUsername(taiKhoan.thuDienTu())
                .password(taiKhoan.matKhauHash())
                .roles(taiKhoan.vaiTro())
                .disabled(!"HOAT_DONG".equals(taiKhoan.trangThai()))
                .build();
        };
    }

    @Bean
    public SecurityFilterChain baoMatTrangChu(HttpSecurity http) throws Exception {
        return http
            .securityMatcher("/", "/index.html", "/html/index.html")
            .authorizeHttpRequests(rules ->
                rules
                    .anyRequest()
                    .access(
                        new org.springframework.security.web.access.expression.WebExpressionAuthorizationManager(
                            "!hasAnyRole('QUAN_TRI','NHAN_VIEN')"
                        )
                    )
            )
            .exceptionHandling(errors ->
                errors.accessDeniedHandler((yeuCau, phanHoi, exception) ->
                    phanHoi.sendRedirect(yeuCau.getContextPath() + "/html/admin.html")
                )
            )
            .build();
    }

    @Bean
    public SecurityFilterChain baoMatTrangVanHanh(HttpSecurity http,
            org.springframework.beans.factory.ObjectProvider<BoLocTaiKhoanTrongPhien> cacBoLoc) throws Exception {
        var boLoc=cacBoLoc.getIfAvailable();
        if(boLoc!=null)http.addFilterBefore(boLoc,org.springframework.security.web.access.intercept.AuthorizationFilter.class);
        return http.securityMatcher("/html/admin.html","/html/theater.html")
            .authorizeHttpRequests(quyTac->quyTac.anyRequest().hasAnyRole("NHAN_VIEN","QUAN_TRI"))
            .exceptionHandling(loi->loi.authenticationEntryPoint((yeuCau,phanHoi,ngoaiLe)->phanHoi.sendRedirect(
                yeuCau.getContextPath()+"/html/authentication.html?next="+java.net.URLEncoder.encode(yeuCau.getRequestURI(),java.nio.charset.StandardCharsets.UTF_8)))
                .accessDeniedHandler((yeuCau,phanHoi,ngoaiLe)->phanHoi.sendRedirect(yeuCau.getContextPath()+"/html/index.html")))
            .build();
    }

    @Bean
    public SecurityFilterChain baoMatApi(
        HttpSecurity baoMatHttp,
        org.springframework.beans.factory.ObjectProvider<BoLocTaiKhoanTrongPhien> cacBoLoc
    ) throws Exception {
        var boLocPhien = cacBoLoc.getIfAvailable();
        if (boLocPhien != null) baoMatHttp.addFilterBefore(
            boLocPhien,
            org.springframework.security.web.access.intercept.AuthorizationFilter.class
        );
        var webhookSePay = PathPatternRequestMatcher.withDefaults().matcher(
            HttpMethod.POST,
            "/api/webhooks/sepay"
        );
        return baoMatHttp
            .securityMatcher("/api/**")
            .csrf(csrf -> csrf.ignoringRequestMatchers(webhookSePay))
            .authorizeHttpRequests(quyTac ->
                quyTac
                    .requestMatchers(webhookSePay)
                    .permitAll()
                    .requestMatchers(HttpMethod.POST, "/api/orders")
                    .hasRole("KHACH_HANG")
                    .requestMatchers(HttpMethod.POST, "/api/guest/orders", "/api/discounts/preview")
                    .access(
                        new org.springframework.security.web.access.expression.WebExpressionAuthorizationManager(
                            "!hasAnyRole('NHAN_VIEN','QUAN_TRI')"
                        )
                    )
                    .requestMatchers(HttpMethod.POST, "/api/auth/register")
                    .permitAll()
                    .requestMatchers(
                        HttpMethod.POST,
                        "/api/recovery/password",
                        "/api/recovery/guest",
                        "/api/recovery/password/confirm",
                        "/api/recovery/guest/confirm"
                    )
                    .access(
                        new org.springframework.security.web.access.expression.WebExpressionAuthorizationManager(
                            "!hasAnyRole('NHAN_VIEN','QUAN_TRI')"
                        )
                    )
                    .requestMatchers("/api/csrf", "/api/auth/login")
                    .permitAll()
                    .requestMatchers(
                        HttpMethod.GET,
                        "/api/movies",
                        "/api/movies/*",
                        "/api/showtimes",
                        "/api/showtimes/*/seats",
                        "/api/snacks"
                    )
                    .permitAll()
                    .requestMatchers(
                        "/api/admin/refunds",
                        "/api/admin/audit-log",
                        "/api/admin/audit-log/**",
                        "/api/admin/refunds/**",
                        "/api/admin/payment-evidence/**",
                        "/api/admin/payment-evidence",
                        "/api/admin/theater-policy",
                        "/api/admin/movies",
                        "/api/admin/movies/**",
                        "/api/admin/showtimes",
                        "/api/admin/showtimes/**",
                        "/api/admin/rooms",
                        "/api/admin/rooms/**",
                        "/api/admin/snacks",
                        "/api/admin/snacks/**",
                        "/api/admin/reports/**",
                        "/api/admin/discounts",
                        "/api/admin/discounts/**",
                        "/api/admin/staff",
                        "/api/admin/staff/**"
                    )
                    .hasRole("QUAN_TRI")
                    .requestMatchers(
                        "/api/membership/me",
                        "/api/notifications",
                        "/api/notifications/**"
                    )
                    .hasRole("KHACH_HANG")
                    .requestMatchers("/api/staff/**")
                    .hasAnyRole("NHAN_VIEN", "QUAN_TRI")
                    .requestMatchers("/api/guest/orders", "/api/guest/orders/**")
                    .permitAll()
                    .requestMatchers(HttpMethod.POST, "/api/admin/orders", "/api/admin/orders/member-preview")
                    .hasRole("NHAN_VIEN")
                    .requestMatchers("/api/admin/sepay-review", "/api/admin/sepay-review/**")
                    .hasRole("QUAN_TRI")
                    .requestMatchers("/api/admin/orders", "/api/admin/orders/**")
                    .hasAnyRole("NHAN_VIEN", "QUAN_TRI")
                    .requestMatchers("/api/admin/**")
                    .hasRole("QUAN_TRI")
                    .requestMatchers(HttpMethod.POST, "/api/orders/*/payments/cash")
                    .hasAnyRole("NHAN_VIEN", "QUAN_TRI")
                    .requestMatchers(HttpMethod.POST, "/api/orders/*/payments/transfer")
                    .hasRole("QUAN_TRI")
                    .anyRequest()
                    .authenticated()
            )
            .formLogin(dangNhap ->
                dangNhap
                    .loginProcessingUrl("/api/auth/login")
                    .successHandler((req, res, auth) -> {
                        if (boLocPhien != null) boLocPhien.ghiNhanDangNhap(req, auth.getName());
                        res.setStatus(204);
                    })
                    .failureHandler((req, res, error) -> res.sendError(401))
            )
            .logout(dangXuat ->
                dangXuat
                    .logoutUrl("/api/auth/logout")
                    .logoutSuccessHandler((req, res, auth) -> res.setStatus(204))
            )
            .exceptionHandling(loi ->
                loi.authenticationEntryPoint((req, res, error) -> res.sendError(401))
            )
            .httpBasic(Customizer.withDefaults())
            // Giữ CSRF: client lấy token tại /api/csrf và gửi lại khi POST.
            .build();
    }
}
