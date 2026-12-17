package com.cinesnack.booking.service;

import com.cinesnack.account.entity.NguoiDung;
import com.cinesnack.account.service.DichVuNguoiDung;
import com.cinesnack.booking.entity.*;
import com.cinesnack.booking.repository.KhoDonHang;
import java.time.*;
import java.util.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class DichVuTraCuuDon {

    private final KhoDonHang khoDonHang;
    private final DichVuNguoiDung dichVuNguoiDung;

    public DichVuTraCuuDon(KhoDonHang khoDonHang, DichVuNguoiDung dichVuNguoiDung) {
        this.khoDonHang = khoDonHang;
        this.dichVuNguoiDung = dichVuNguoiDung;
    }

    public DichVuDonHang.ChiTiet layChiTiet(String maDonHang, String thuDienTu) {
        DonHang donHang = layDonDuocPhepTruyCap(maDonHang, thuDienTu);
        var chiTiet = chiTiet(donHang);
        if (!dichVuNguoiDung.layTaiKhoanHoatDong(thuDienTu).laNhanVien()) return chiTiet;
        return new DichVuDonHang.ChiTiet(
            donHang,
            chiTiet.dsVe(),
            chiTiet.dsBapNuoc(),
            chiTiet.trangThaiDoiSoat(),
            khoDonHang.layNguonTaoDon(donHang.maSo()),
            chiTiet.dsThongBao()
        );
    }

    DichVuDonHang.ChiTiet chiTiet(DonHang donHang) {
        return new DichVuDonHang.ChiTiet(
            donHang,
            khoDonHang.layVe(donHang.maSo()),
            khoDonHang.layBapNuoc(donHang.maSo()),
            khoDonHang.layTrangThaiDoiSoat(donHang.ma()),
            null,
            khoDonHang.layThongBaoDon(donHang.maSo())
        );
    }

    public DonHang layDonDuocPhepTruyCap(String maDonHang, String thuDienTu) {
        NguoiDung nguoiDung = dichVuNguoiDung.layTaiKhoanHoatDong(thuDienTu);
        DonHang donHang = khoDonHang.timTheoMa(maDonHang);
        dichVuNguoiDung.kiemTraQuyenTruyCapDon(nguoiDung, donHang);
        return donHang;
    }

    public DichVuDonHang.ChiTiet layChiTietKhach(String ma, Set<String> maDonTrongPhien) {
        return chiTiet(layDonKhachDuocPhepTruyCap(ma, maDonTrongPhien));
    }

    public DonHang layDonKhachDuocPhepTruyCap(String ma, Set<String> maDonTrongPhien) {
        kiemTraMaDonKhach(ma, maDonTrongPhien);
        return kiemTraDonKhach(khoDonHang.timTheoMa(ma));
    }

    public List<DonHang> layDanhSachKhach(Set<String> maDonTrongPhien, int trang, int kichThuoc) {
        return khoDonHang.layDanhSachKhach(maDonTrongPhien, trang, kichThuoc);
    }

    void kiemTraMaDonKhach(String ma, Set<String> maDonTrongPhien) {
        if (!maDonTrongPhien.contains(ma)) throw new ResponseStatusException(
            HttpStatus.FORBIDDEN,
            "Đơn không thuộc phiên này"
        );
    }

    DonHang kiemTraDonKhach(DonHang donHang) {
        if (donHang == null) throw new ResponseStatusException(
            HttpStatus.NOT_FOUND,
            "Không tìm thấy đơn hàng"
        );
        if (donHang.maNguoiDung() != null) throw new ResponseStatusException(
            HttpStatus.FORBIDDEN,
            "Không có quyền truy cập đơn hàng này"
        );
        return donHang;
    }

    public List<DonHang> layDanhSach(String thuDienTu, int trang, int kichThuoc) {
        return khoDonHang.layDanhSach(
            dichVuNguoiDung.layTaiKhoanHoatDong(thuDienTu).maSo(),
            trang,
            kichThuoc
        );
    }

    public List<DonHang> layDanhSachQuanTri(String thuDienTu, int trang, int kichThuoc) {
        return layDanhSachQuanTri(thuDienTu, "", "", trang, kichThuoc);
    }

    public List<DonHang> layDanhSachQuanTri(
        String thuDienTu,
        String tuTim,
        String trangThai,
        int trang,
        int kichThuoc
    ) {
        if (
            !dichVuNguoiDung.layTaiKhoanHoatDong(thuDienTu).laNhanVien()
        ) throw new ResponseStatusException(
            HttpStatus.FORBIDDEN,
            "Chỉ nhân viên được tra cứu toàn rạp"
        );
        return khoDonHang.layTatCa(tuTim, trangThai, trang, kichThuoc);
    }
}
