package com.cinesnack.catalog.service;

import com.cinesnack.catalog.dto.AdminSnack;
import com.cinesnack.catalog.repository.AdminSnackRepository;
import java.math.BigDecimal;
import java.util.List;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class AdminSnackService {

    private final AdminSnackRepository khoDuLieu;

    public AdminSnackService(AdminSnackRepository khoDuLieu) {
        this.khoDuLieu = khoDuLieu;
    }

    public List<AdminSnack> danhSach() {
        return khoDuLieu.danhSach();
    }

    public AdminSnack taoMatHang(
        boolean product,
        String name,
        String productType,
        BigDecimal price,
        String status
    ) {
        return khoDuLieu.taoMatHang(
            product,
            chuanHoaTen(name),
            chuanHoaLoai(product, productType),
            price,
            status
        );
    }

    public AdminSnack capNhatMatHang(
        boolean product,
        long id,
        String name,
        String productType,
        BigDecimal price,
        String status
    ) {
        AdminSnack changed = khoDuLieu.capNhatMatHang(
            product,
            id,
            name == null ? null : chuanHoaTen(name),
            productType == null ? null : chuanHoaLoai(product, productType),
            price,
            status
        );
        if (changed == null) {
            throw new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Không tìm thấy món"
            );
        }
        return changed;
    }

    @Transactional
    public void xoaMatHang(boolean product, long id) {
        if (
            khoDuLieu.daDuocDatTrongDon(product, id) || (product && khoDuLieu.daDungTrongCombo(id))
        ) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Món đã có trong đơn hoặc combo; hãy ngừng bán."
            );
        }
        try {
            if (!product) khoDuLieu.xoaChiTietCombo(id);
            if (khoDuLieu.xoaMatHang(product, id) != 1) {
                throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Không tìm thấy món"
                );
            }
        } catch (DataIntegrityViolationException ex) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Món đã được sử dụng; hãy ngừng bán."
            );
        }
    }

    private String chuanHoaTen(String name) {
        if (name == null || name.isBlank() || name.trim().length() > 100) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Tên món phải có từ 1 đến 100 ký tự."
            );
        }
        return name.trim();
    }

    private String chuanHoaLoai(boolean product, String type) {
        if (!product) return null;
        if (
            !"BAP".equals(type) && !"NUOC".equals(type) && !"KHAC".equals(type)
        ) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Loại món không hợp lệ."
            );
        }
        return type;
    }
}
