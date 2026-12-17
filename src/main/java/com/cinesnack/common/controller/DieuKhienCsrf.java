package com.cinesnack.common.controller;

import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.*;

@RestController
public class DieuKhienCsrf {

    @GetMapping("/api/csrf")
    public java.util.Map<String,String> maCsrf(CsrfToken maCsrf,jakarta.servlet.http.HttpSession phien) {
        return java.util.Map.of("token",maCsrf.getToken(),"headerName",maCsrf.getHeaderName(),"parameterName",maCsrf.getParameterName(),
            "checkoutScope",com.cinesnack.booking.security.QuyenTruyCapDonKhach.layPhamViCheckout(phien));
    }
}
