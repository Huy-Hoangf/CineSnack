package com.cinesnack.account.config;

import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class CauHinhBoLocPhien {

    @Bean
    FilterRegistrationBean<BoLocTaiKhoanTrongPhien> dangKyBoLocPhien(
        BoLocTaiKhoanTrongPhien boLoc
    ) {
        var dangKy = new FilterRegistrationBean<>(boLoc);
        // Chỉ chạy trong Spring Security sau khi xác thực, tránh đăng ký Servlet lần hai.
        dangKy.setEnabled(false);
        return dangKy;
    }
}
