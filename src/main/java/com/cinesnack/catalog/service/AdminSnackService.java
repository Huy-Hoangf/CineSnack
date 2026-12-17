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
    private final com.cinesnack.catalog.repository.KhoThanhPhanCombo thanhPhan;

    public AdminSnackService(AdminSnackRepository khoDuLieu) {
        this(khoDuLieu,null);
    }
    @org.springframework.beans.factory.annotation.Autowired
    public AdminSnackService(AdminSnackRepository khoDuLieu,com.cinesnack.catalog.repository.KhoThanhPhanCombo thanhPhan) {
        this.khoDuLieu=khoDuLieu;this.thanhPhan=thanhPhan;
    }

    public List<AdminSnack> danhSach() {
        return khoDuLieu.danhSach();
    }

    @Transactional
    public AdminSnack taoMatHang(
        boolean product,
        String name,
        String productType,
        BigDecimal price,
        String status
    ) {
        if(!product && "HOAT_DONG".equals(status))throw new ResponseStatusException(HttpStatus.CONFLICT,
            "Hãy tạo combo ở trạng thái ngừng bán, thêm thành phần rồi kích hoạt.");
        return khoDuLieu.taoMatHang(
            product,
            chuanHoaTen(name),
            chuanHoaLoai(product, productType),
            price,
            status
        );
    }

    @Transactional
    public AdminSnack capNhatMatHang(
        boolean product,
        long id,
        String name,
        String productType,
        BigDecimal price,
        String status
    ) {
        if(!product && thanhPhan!=null) {
            if(!thanhPhan.khoaCombo(id))throw new ResponseStatusException(HttpStatus.NOT_FOUND,"Không tìm thấy combo.");
            if("HOAT_DONG".equals(status)) {
                var cacPhan=thanhPhan.danhSach(id);
                if(cacPhan.isEmpty())throw new ResponseStatusException(HttpStatus.CONFLICT,"Combo cần ít nhất một thành phần trước khi kích hoạt.");
                for(var phan:cacPhan)if(!thanhPhan.khoaSanPhamHoatDong(phan.maSanPham()))
                    throw new ResponseStatusException(HttpStatus.CONFLICT,"Combo có sản phẩm đã ngừng hoạt động.");
            }
        }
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

    @Transactional(readOnly=true)
    public List<com.cinesnack.catalog.repository.KhoThanhPhanCombo.ThanhPhan> thanhPhan(long ma) {
        return thanhPhan.danhSach(ma);
    }
    @Transactional
    public List<com.cinesnack.catalog.repository.KhoThanhPhanCombo.ThanhPhan> luuThanhPhan(long ma,
            List<com.cinesnack.catalog.repository.KhoThanhPhanCombo.ThanhPhan> cacPhan) {
        if(cacPhan==null || cacPhan.isEmpty() || cacPhan.size()>100 || cacPhan.stream().anyMatch(p->p==null || p.maSanPham()<=0 || p.soLuong()<1 || p.soLuong()>100)
            || cacPhan.stream().map(p->p.maSanPham()).distinct().count()!=cacPhan.size())
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Thành phần cần sản phẩm không trùng và số lượng từ 1 đến 100.");
        if(!thanhPhan.khoaCombo(ma))throw new ResponseStatusException(HttpStatus.NOT_FOUND,"Không tìm thấy combo.");
        if(khoDuLieu.daDuocDatTrongDon(false,ma))throw new ResponseStatusException(HttpStatus.CONFLICT,"Combo đã phát sinh đơn; hãy tạo combo mới để bảo toàn thành phần đã bán.");
        for(var phan:cacPhan.stream().sorted(java.util.Comparator.comparingLong(p->p.maSanPham())).toList())
            if(!thanhPhan.khoaSanPhamHoatDong(phan.maSanPham()))throw new ResponseStatusException(HttpStatus.CONFLICT,"Sản phẩm không tồn tại hoặc đã ngừng hoạt động.");
        thanhPhan.thayThe(ma,cacPhan);
        return thanhPhan.danhSach(ma);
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
