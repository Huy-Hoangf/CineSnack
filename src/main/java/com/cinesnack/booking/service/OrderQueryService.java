package com.cinesnack.booking.service;

import com.cinesnack.account.entity.User;
import com.cinesnack.account.service.UserService;
import com.cinesnack.booking.entity.*;
import com.cinesnack.booking.repository.OrderRepository;
import java.time.*;
import java.util.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class OrderQueryService {
    private final OrderRepository khoDonHang;
    private final UserService dichVuNguoiDung;

    public OrderQueryService(OrderRepository khoDonHang, UserService dichVuNguoiDung) {
        this.khoDonHang = khoDonHang;
        this.dichVuNguoiDung = dichVuNguoiDung;
    }

    public OrderService.Details layChiTiet(String maDonHang, String thuDienTu) {
        Order donHang = layDonDuocPhepTruyCap(maDonHang, thuDienTu);
        var chiTiet = chiTiet(donHang);
        if (!dichVuNguoiDung.layTaiKhoanHoatDong(thuDienTu).laNhanVien()) return chiTiet;
        return new OrderService.Details(donHang, chiTiet.dsVe(), chiTiet.dsBapNuoc(),
            chiTiet.trangThaiDoiSoat(), khoDonHang.layNguonTaoDon(donHang.maSo()),chiTiet.dsThongBao());
    }

    OrderService.Details chiTiet(Order donHang) {
        return new OrderService.Details(
            donHang,
            khoDonHang.layVe(donHang.maSo()),
            khoDonHang.layBapNuoc(donHang.maSo()),
            khoDonHang.layTrangThaiDoiSoat(donHang.ma()),null,khoDonHang.layThongBaoDon(donHang.maSo())
        );
    }

    public Order layDonDuocPhepTruyCap(String maDonHang, String thuDienTu) {
        User nguoiDung = dichVuNguoiDung.layTaiKhoanHoatDong(thuDienTu);
        Order donHang = khoDonHang.timTheoMa(maDonHang);
        dichVuNguoiDung.kiemTraQuyenTruyCapDon(nguoiDung, donHang);
        return donHang;
    }

    public OrderService.Details layChiTietKhach(String ma, Set<String> maDonTrongPhien) {
        return chiTiet(layDonKhachDuocPhepTruyCap(ma, maDonTrongPhien));
    }

    public Order layDonKhachDuocPhepTruyCap(
        String ma,
        Set<String> maDonTrongPhien
    ) {
        kiemTraMaDonKhach(ma, maDonTrongPhien);
        return kiemTraDonKhach(khoDonHang.timTheoMa(ma));
    }

    public List<Order> layDanhSachKhach(
        Set<String> maDonTrongPhien,
        int trang,
        int kichThuoc
    ) {
        return khoDonHang.layDanhSachKhach(maDonTrongPhien, trang, kichThuoc);
    }

    void kiemTraMaDonKhach(String ma, Set<String> maDonTrongPhien) {
        if (!maDonTrongPhien.contains(ma)) throw new ResponseStatusException(
            HttpStatus.FORBIDDEN,
            "Đơn không thuộc phiên này"
        );
    }

    Order kiemTraDonKhach(Order donHang) {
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

    public List<Order> layDanhSach(String thuDienTu, int trang, int kichThuoc) {
        return khoDonHang.layDanhSach(
            dichVuNguoiDung.layTaiKhoanHoatDong(thuDienTu).maSo(),
            trang,
            kichThuoc
        );
    }

    public List<Order> layDanhSachQuanTri(
        String email,
        int trang,
        int kichThuoc
    ) {
        return layDanhSachQuanTri(email, "", "", trang, kichThuoc);
    }

    public List<Order> layDanhSachQuanTri(
        String email,
        String tuTim,
        String trangThai,
        int trang,
        int kichThuoc
    ) {
        if (
            !dichVuNguoiDung.layTaiKhoanHoatDong(email).laNhanVien()
        ) throw new ResponseStatusException(
            HttpStatus.FORBIDDEN,
            "Chỉ nhân viên được tra cứu toàn rạp"
        );
        return khoDonHang.layTatCa(tuTim, trangThai, trang, kichThuoc);
    }
}
