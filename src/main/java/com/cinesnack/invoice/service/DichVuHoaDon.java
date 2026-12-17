package com.cinesnack.invoice.service;

import com.cinesnack.booking.entity.DonHang;
import com.cinesnack.booking.service.DichVuDonHang;
import com.cinesnack.invoice.entity.HoaDon;
import com.cinesnack.invoice.repository.KhoHoaDon;
import java.time.LocalDateTime;
import java.util.Set;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class DichVuHoaDon {

    private final KhoHoaDon khoHoaDon;
    private final DichVuDonHang dichVuDonHang;

    public DichVuHoaDon(KhoHoaDon khoHoaDon, DichVuDonHang dichVuDonHang) {
        this.khoHoaDon = khoHoaDon;
        this.dichVuDonHang = dichVuDonHang;
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void phatHanh(DonHang donHang, LocalDateTime hienTai) {
        khoHoaDon.taoHoaDon(donHang, hienTai);
    }

    @Transactional(readOnly = true)
    public java.util.List<HoaDon> layHoaDon(String ma, String thuDienTu) {
        DonHang donHang = dichVuDonHang.layDonDuocPhepTruyCap(ma, thuDienTu);
        return layHoaDon(donHang);
    }

    @Transactional(readOnly = true)
    public java.util.List<HoaDon> layHoaDonKhach(String ma, Set<String> maDonTrongPhien) {
        return layHoaDon(dichVuDonHang.layDonKhachDuocPhepTruyCap(ma, maDonTrongPhien));
    }

    private java.util.List<HoaDon> layHoaDon(DonHang donHang) {
        var hoaDon = khoHoaDon.timTheoDonHang(donHang.maSo());
        if (hoaDon.isEmpty()) throw new ResponseStatusException(
            HttpStatus.NOT_FOUND,
            "Đơn chưa có hóa đơn"
        );
        return hoaDon;
    }
}
