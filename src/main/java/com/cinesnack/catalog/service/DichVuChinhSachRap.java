package com.cinesnack.catalog.service;

import com.cinesnack.account.service.DichVuNguoiDung;
import com.cinesnack.catalog.dto.ChinhSachRap;
import com.cinesnack.catalog.repository.KhoChinhSachRap;
import java.time.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class DichVuChinhSachRap {

    private final KhoChinhSachRap khoDuLieu;
    private final DichVuNguoiDung dichVuNguoiDung;
    private final com.cinesnack.common.repository.KhoNhatKyQuanTri nhatKy;
    private final Clock dongHo;

    public DichVuChinhSachRap(KhoChinhSachRap khoDuLieu, DichVuNguoiDung dichVuNguoiDung) {
        this(khoDuLieu, dichVuNguoiDung, null, Clock.system(ZoneId.of("Asia/Ho_Chi_Minh")));
    }

    @org.springframework.beans.factory.annotation.Autowired
    public DichVuChinhSachRap(
        KhoChinhSachRap khoDuLieu,
        DichVuNguoiDung dichVuNguoiDung,
        com.cinesnack.common.repository.KhoNhatKyQuanTri nhatKy,
        Clock dongHo
    ) {
        this.khoDuLieu = khoDuLieu;
        this.dichVuNguoiDung = dichVuNguoiDung;
        this.nhatKy = nhatKy;
        this.dongHo = dongHo;
    }

    private void ghi(String thuDienTu, String hanhDong, String ma, String noiDung) {
        if (nhatKy != null) nhatKy.ghi(
            dichVuNguoiDung.layTaiKhoanHoatDong(thuDienTu).maSo(),
            LocalDateTime.now(dongHo).withNano(0),
            hanhDong,
            "CAU_HINH_RAP",
            ma,
            noiDung
        );
    }

    @Transactional(readOnly = true)
    public ChinhSachRap.BangGiaPhong bangGia(long maPhong, String thuDienTu) {
        yeuCauQuanTri(thuDienTu);
        if (!khoDuLieu.phongTonTai(maPhong)) throw new ResponseStatusException(
            HttpStatus.NOT_FOUND,
            "Không tìm thấy phòng."
        );
        return yeuCauBangGia(maPhong);
    }

    @Transactional
    public ChinhSachRap.BangGiaPhong luuBangGia(
        long maPhong,
        ChinhSachRap.BangGiaPhong bangGia,
        String thuDienTu
    ) {
        yeuCauQuanTri(thuDienTu);
        if (!khoDuLieu.khoaPhong(maPhong)) throw new ResponseStatusException(
            HttpStatus.NOT_FOUND,
            "Không tìm thấy phòng."
        );
        khoDuLieu.luuBangGia(maPhong, bangGia);
        ghi(thuDienTu, "DOI_GIA_VE", Long.toString(maPhong), "Cập nhật bảng giá phòng: " + bangGia);
        return bangGia;
    }

    @Transactional(readOnly = true)
    public ChinhSachRap.CauHinh chinhSach(String thuDienTu) {
        yeuCauQuanTri(thuDienTu);
        return chinhSachHienTai();
    }

    @Transactional
    public ChinhSachRap.CauHinh luuChinhSach(ChinhSachRap.CauHinh chinhSach, String thuDienTu) {
        yeuCauQuanTri(thuDienTu);
        khoDuLieu.luuChinhSach(chinhSach);
        ghi(thuDienTu, "DOI_CHINH_SACH", "RAP", "Cập nhật chính sách: " + chinhSach);
        return chinhSach;
    }

    @Transactional(readOnly = true)
    public ChinhSachRap.CauHinh chinhSachHienTai() {
        return khoDuLieu.chinhSach();
    }

    // Called only when an administrator explicitly saves a POLICY show; the show snapshots these values.
    public ChinhSachRap.GiaSuatChieu giaChoSuatChieu(long maPhong, OffsetDateTime batDau) {
        var p = yeuCauBangGia(maPhong);
        var thuTrongTuan = batDau.atZoneSameInstant(ZoneId.of("Asia/Ho_Chi_Minh")).getDayOfWeek();
        boolean cuoiTuan = thuTrongTuan == DayOfWeek.SATURDAY || thuTrongTuan == DayOfWeek.SUNDAY;
        var vip = cuoiTuan ? p.giaVipCuoiTuan() : p.giaVipTrongTuan();
        var cap = cuoiTuan ? p.giaCoupleCuoiTuan() : p.giaCoupleTrongTuan();
        return new ChinhSachRap.GiaSuatChieu(
            cuoiTuan ? p.giaThuongCuoiTuan() : p.giaThuongTrongTuan(),
            vip,
            cap == null ? vip.add(vip) : cap
        );
    }

    private ChinhSachRap.BangGiaPhong yeuCauBangGia(long maPhong) {
        var p = khoDuLieu.bangGia(maPhong);
        if (p == null) throw new ResponseStatusException(
            HttpStatus.CONFLICT,
            "Phòng chưa có bảng giá. Hãy cấu hình trước khi lấy giá theo chính sách."
        );
        return p;
    }

    private void yeuCauQuanTri(String thuDienTu) {
        if (
            !"QUAN_TRI".equals(dichVuNguoiDung.layTaiKhoanHoatDong(thuDienTu).vaiTro())
        ) throw new ResponseStatusException(
            HttpStatus.FORBIDDEN,
            "Chỉ quản trị được cấu hình giá và chính sách rạp."
        );
    }
}
