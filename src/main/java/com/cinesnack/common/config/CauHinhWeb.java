package com.cinesnack.common.config;

import java.nio.file.Path;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.ViewControllerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class CauHinhWeb implements WebMvcConfigurer {

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry boDangKy) {
        String viTriTep = Path.of("uploads", "posters")
            .toAbsolutePath()
            .normalize()
            .toUri()
            .toString();
        boDangKy
            .addResourceHandler("/posters/**")
            .addResourceLocations(viTriTep.endsWith("/") ? viTriTep : viTriTep + "/");
    }

    @Override
    public void addViewControllers(ViewControllerRegistry boDinhTuyen) {
        boDinhTuyen.addRedirectViewController("/", "/html/index.html");
    }
}
