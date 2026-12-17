package com.cinesnack.account.service;

import com.cinesnack.account.dto.YeuCauDangKy;
import com.cinesnack.account.repository.KhoNguoiDung;
import java.nio.charset.StandardCharsets;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class DichVuDangKy {

    private final KhoNguoiDung repository;
    private final PasswordEncoder boMaHoa;

    public DichVuDangKy(KhoNguoiDung repository, PasswordEncoder boMaHoa) {
        this.repository = repository;
        this.boMaHoa = boMaHoa;
    }

    public void dangKy(YeuCauDangKy yeuCau) {
        String hoTen = yeuCau.hoTen().trim();
        String thuDienTu = yeuCau.thuDienTu().trim();
        if (hoTen.isEmpty() || yeuCau.matKhau().getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Họ tên hoặc mật khẩu không hợp lệ"
            );
        }
        try {
            repository.taoKhachHang(hoTen, thuDienTu, boMaHoa.encode(yeuCau.matKhau()));
        } catch (DuplicateKeyException e) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Email đã được sử dụng");
        }
    }
}
