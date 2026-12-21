package com.cinesnack.catalog.service;

import com.cinesnack.catalog.dto.MatHangQuanTri;
import com.cinesnack.catalog.repository.KhoQuanLyBapNuoc;
import java.math.BigDecimal;
import java.util.List;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class DichVuQuanLyBapNuoc {

    private final KhoQuanLyBapNuoc khoDuLieu;
    private final com.cinesnack.catalog.repository.KhoThanhPhanCombo thanhPhan;

    public DichVuQuanLyBapNuoc(KhoQuanLyBapNuoc khoDuLieu) {
        this(khoDuLieu, null);
    }

    @org.springframework.beans.factory.annotation.Autowired
    public DichVuQuanLyBapNuoc(
        KhoQuanLyBapNuoc khoDuLieu,
        com.cinesnack.catalog.repository.KhoThanhPhanCombo thanhPhan
    ) {
        this.khoDuLieu = khoDuLieu;
        this.thanhPhan = thanhPhan;
    }

    private void kiemTraGiaBan(BigDecimal gia) {
        if (
            gia == null ||
            gia.signum() <= 0 ||
            gia.stripTrailingZeros().scale() > 0 ||
            gia.compareTo(new BigDecimal("9999999999")) > 0
        ) throw new ResponseStatusException(
            HttpStatus.BAD_REQUEST,
            "Giá bán phải là số nguyên từ 1 đến 9.999.999.999 đồng."
        );
    }

    public List<MatHangQuanTri> danhSach() {
        return khoDuLieu.danhSach();
    }

    @Transactional
    public MatHangQuanTri taoMatHang(
        boolean laSanPham,
        String ten,
        String loaiSanPham,
        BigDecimal gia,
        String trangThai
    ) {
        kiemTraGiaBan(gia);
        if (!laSanPham && "HOAT_DONG".equals(trangThai)) throw new ResponseStatusException(
            HttpStatus.CONFLICT,
            "Hãy tạo combo ở trạng thái ngừng bán, thêm thành phần rồi kích hoạt."
        );
        return khoDuLieu.taoMatHang(
            laSanPham,
            chuanHoaTen(ten),
            chuanHoaLoai(laSanPham, loaiSanPham),
            gia,
            trangThai
        );
    }

    @Transactional
    public MatHangQuanTri capNhatMatHang(
        boolean laSanPham,
        long maSo,
        String ten,
        String loaiSanPham,
        BigDecimal gia,
        String trangThai
    ) {
        kiemTraGiaBan(gia);
        if (!laSanPham && thanhPhan != null) {
            if (!thanhPhan.khoaCombo(maSo)) throw new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Không tìm thấy combo."
            );
            if ("HOAT_DONG".equals(trangThai)) {
                var cacPhan = thanhPhan.danhSach(maSo);
                if (cacPhan.isEmpty()) throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Combo cần ít nhất một thành phần trước khi kích hoạt."
                );
                for (var phan : cacPhan)
                    if (
                        !thanhPhan.khoaSanPhamHoatDong(phan.maSanPham())
                    ) throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Combo có sản phẩm đã ngừng hoạt động."
                    );
            }
        }
        MatHangQuanTri ketQuaCapNhat = khoDuLieu.capNhatMatHang(
            laSanPham,
            maSo,
            ten == null ? null : chuanHoaTen(ten),
            loaiSanPham == null ? null : chuanHoaLoai(laSanPham, loaiSanPham),
            gia,
            trangThai
        );
        if (ketQuaCapNhat == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy món");
        }
        return ketQuaCapNhat;
    }

    @Transactional
    public void xoaMatHang(boolean laSanPham, long maSo) {
        if (
            khoDuLieu.daDuocDatTrongDon(laSanPham, maSo) ||
            (laSanPham && khoDuLieu.daDungTrongCombo(maSo))
        ) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Món đã có trong đơn hoặc combo; hãy ngừng bán."
            );
        }
        try {
            if (!laSanPham) khoDuLieu.xoaChiTietCombo(maSo);
            if (khoDuLieu.xoaMatHang(laSanPham, maSo) != 1) {
                throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy món");
            }
        } catch (DataIntegrityViolationException ex) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Món đã được sử dụng; hãy ngừng bán."
            );
        }
    }

    private String chuanHoaTen(String ten) {
        if (ten == null || ten.isBlank() || ten.trim().length() > 100) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Tên món phải có từ 1 đến 100 ký tự."
            );
        }
        return ten.trim();
    }

    @Transactional(readOnly = true)
    public List<com.cinesnack.catalog.repository.KhoThanhPhanCombo.ThanhPhan> thanhPhan(long ma) {
        return thanhPhan.danhSach(ma);
    }

    @Transactional
    public List<com.cinesnack.catalog.repository.KhoThanhPhanCombo.ThanhPhan> luuThanhPhan(
        long ma,
        List<com.cinesnack.catalog.repository.KhoThanhPhanCombo.ThanhPhan> cacPhan
    ) {
        if (
            cacPhan == null ||
            cacPhan.isEmpty() ||
            cacPhan.size() > 100 ||
            cacPhan
                .stream()
                .anyMatch(
                    p -> p == null || p.maSanPham() <= 0 || p.soLuong() < 1 || p.soLuong() > 100
                ) ||
            cacPhan
                .stream()
                .map(p -> p.maSanPham())
                .distinct()
                .count() != cacPhan.size()
        ) throw new ResponseStatusException(
            HttpStatus.BAD_REQUEST,
            "Thành phần cần sản phẩm không trùng và số lượng từ 1 đến 100."
        );
        if (!thanhPhan.khoaCombo(ma)) throw new ResponseStatusException(
            HttpStatus.NOT_FOUND,
            "Không tìm thấy combo."
        );
        if (khoDuLieu.daDuocDatTrongDon(false, ma)) throw new ResponseStatusException(
            HttpStatus.CONFLICT,
            "Combo đã phát sinh đơn; hãy tạo combo mới để bảo toàn thành phần đã bán."
        );
        for (var phan : cacPhan
            .stream()
            .sorted(java.util.Comparator.comparingLong(p -> p.maSanPham()))
            .toList())
            if (!thanhPhan.khoaSanPhamHoatDong(phan.maSanPham())) throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Sản phẩm không tồn tại hoặc đã ngừng hoạt động."
            );
        thanhPhan.thayThe(ma, cacPhan);
        return thanhPhan.danhSach(ma);
    }

    private String chuanHoaLoai(boolean laSanPham, String loai) {
        if (!laSanPham) return null;
        if (!"BAP".equals(loai) && !"NUOC".equals(loai) && !"KHAC".equals(loai)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Loại món không hợp lệ.");
        }
        return loai;
    }
}
