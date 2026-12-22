package com.cinesnack.booking.service;

import com.cinesnack.account.entity.NguoiDung;
import com.cinesnack.account.service.DichVuNguoiDung;
import com.cinesnack.booking.dto.YeuCauTaoDon;
import com.cinesnack.booking.entity.*;
import com.cinesnack.booking.repository.KhoDonHang;
import com.cinesnack.catalog.repository.KhoDanhMucDatVe;
import com.cinesnack.common.support.MaNghiepVu;
import com.cinesnack.discount.KhoUuDai;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class DichVuDonHang {

    public record ChiTiet(
        @JsonProperty("order") DonHang donHang,
        @JsonProperty("tickets") List<Ve> dsVe,
        @JsonProperty("snacks") List<MatHangTrongDon> dsBapNuoc,
        @JsonProperty("paymentReview") String trangThaiDoiSoat,
        @JsonProperty("salesSource") KhoDonHang.NguonTaoDon nguonTaoDon,
        @JsonProperty("orderNotifications")
        List<com.cinesnack.notification.KhoThongBaoDonHang.ThongBao> dsThongBao
    ) {
        public ChiTiet(
            DonHang donHang,
            List<Ve> dsVe,
            List<MatHangTrongDon> dsBapNuoc,
            String trangThaiDoiSoat,
            KhoDonHang.NguonTaoDon nguonTaoDon
        ) {
            this(donHang, dsVe, dsBapNuoc, trangThaiDoiSoat, nguonTaoDon, List.of());
        }

        public ChiTiet(
            DonHang donHang,
            List<Ve> dsVe,
            List<MatHangTrongDon> dsBapNuoc,
            String trangThaiDoiSoat
        ) {
            this(donHang, dsVe, dsBapNuoc, trangThaiDoiSoat, null);
        }

        public ChiTiet(DonHang donHang, List<Ve> dsVe, List<MatHangTrongDon> dsBapNuoc) {
            this(donHang, dsVe, dsBapNuoc, null);
        }
    }

    private final KhoDonHang khoDonHang;
    private final DichVuNguoiDung dichVuNguoiDung;
    private final DichVuTinhGiaDonHang dichVuTinhGia;
    private final DichVuTraCuuDon dichVuTraCuu;
    private final DichVuGiaoBapNuoc giaoBapNuoc;

    public DichVuDonHang(
        KhoDonHang khoDonHang,
        KhoDanhMucDatVe danhMuc,
        DichVuNguoiDung dichVuNguoiDung,
        Clock dongHo,
        KhoUuDai khoGiamGia
    ) {
        this(
            khoDonHang,
            dichVuNguoiDung,
            new DichVuTinhGiaDonHang(khoDonHang, danhMuc, dongHo, khoGiamGia),
            new DichVuTraCuuDon(khoDonHang, dichVuNguoiDung),
            new DichVuGiaoBapNuoc(
                khoDonHang,
                dichVuNguoiDung,
                dongHo,
                new DichVuTraCuuDon(khoDonHang, dichVuNguoiDung)
            )
        );
    }

    @org.springframework.beans.factory.annotation.Autowired
    public DichVuDonHang(
        KhoDonHang khoDonHang,
        DichVuNguoiDung dichVuNguoiDung,
        DichVuTinhGiaDonHang dichVuTinhGia,
        DichVuTraCuuDon dichVuTraCuu,
        DichVuGiaoBapNuoc giaoBapNuoc
    ) {
        this.khoDonHang = khoDonHang;
        this.dichVuNguoiDung = dichVuNguoiDung;
        this.dichVuTinhGia = dichVuTinhGia;
        this.dichVuTraCuu = dichVuTraCuu;
        this.giaoBapNuoc = giaoBapNuoc;
    }

    @Transactional
    public DonHang taoDonHang(YeuCauTaoDon yeuCau, String thuDienTu) {
        kiemTraKhongChonThanhVienOnline(yeuCau);
        NguoiDung nguoiDung = dichVuNguoiDung.layTaiKhoanHoatDong(thuDienTu);
        if (!"KHACH_HANG".equals(nguoiDung.vaiTro())) {
            throw new ResponseStatusException(
                HttpStatus.FORBIDDEN,
                "Tài khoản quản trị và nhân viên không được đặt vé online"
            );
        }
        return taoDonCoMaYeuCau(
            yeuCau,
            nguoiDung.maSo(),
            emailBatBuoc(yeuCau),
            true,
            "KHACH:" + nguoiDung.maSo(),
            null
        );
    }

    @Transactional
    public DonHang taoDonKhach(YeuCauTaoDon yeuCau) {
        throw loiDuLieu("Yêu cầu tạo đơn khách cần phiên và mã yêu cầu hợp lệ.");
    }

    @Transactional
    public DonHang taoDonKhach(YeuCauTaoDon yeuCau, String maPhamViPhien) {
        return taoDonKhach(yeuCau,maPhamViPhien,Set.of());
    }

    @Transactional
    public DonHang taoDonKhach(YeuCauTaoDon yeuCau,String maPhamViPhien,Set<String> cacDonDaXacMinh) {
        kiemTraKhongChonThanhVienOnline(yeuCau);
        if (maPhamViPhien == null || maPhamViPhien.isBlank()) throw loiDuLieu(
            "Phiên khách không hợp lệ."
        );
        kiemTraMaYeuCau(yeuCau);
        emailBatBuoc(yeuCau);
        var daXacMinh=khoDonHang.timYeuCauDonKhachDaCapQuyen(yeuCau.maYeuCau(),cacDonDaXacMinh);
        if(daXacMinh.size()>1)throw loiXungDot("Có nhiều đơn đã xác minh dùng cùng mã yêu cầu. Vui lòng mở đơn cần xử lý.");
        if(!daXacMinh.isEmpty()) {
            var cu=daXacMinh.get(0);
            if(!dauVanTayYeuCau(yeuCau).equals(cu.dauVanTay()))throw loiXungDot("Mã yêu cầu đã dùng cho giỏ khác. Hãy xác nhận tạo giỏ mới.");
            var don=khoDonHang.timVaKhoa(cu.donHang().ma());
            if(don==null||don.maNguoiDung()!=null||!cacDonDaXacMinh.contains(don.ma()))throw new ResponseStatusException(HttpStatus.FORBIDDEN,"Không có quyền truy cập đơn.");
            return don;
        }
        return taoDonCoMaYeuCau(
            yeuCau,
            null,
            emailBatBuoc(yeuCau),
            true,
            "KHACH_VANG:" + maPhamViPhien,
            null
        );
    }

    @Transactional
    public DonHang taoDonTaiQuay(YeuCauTaoDon yeuCau, String thuDienTuNhanVien) {
        var nhanVien = kiemTraNhanVienTaiQuay(thuDienTuNhanVien);
        String thuDienTu = yeuCau.thuDienTu();
        return taoDonCoMaYeuCau(
            yeuCau,
            null,
            thuDienTu == null || thuDienTu.isBlank() ? null : thuDienTu,
            false,
            "QUAY:" + nhanVien.maSo(),
            nhanVien.maSo()
        );
    }

    private NguoiDung kiemTraNhanVienTaiQuay(String thuDienTu) {
        var nhanVien = dichVuNguoiDung.layTaiKhoanHoatDong(thuDienTu);
        if (!"NHAN_VIEN".equals(nhanVien.vaiTro())) throw new ResponseStatusException(
            HttpStatus.FORBIDDEN, "Chỉ nhân viên được thao tác bán hàng tại quầy");
        return nhanVien;
    }

    private void kiemTraKhongChonThanhVienOnline(YeuCauTaoDon yeuCau) {
        if (yeuCau.maThanhVien() != null) throw loiDuLieu("Không được chọn tài khoản khác khi mua online.");
    }

    public record BaoGiaThanhVienTaiQuay(
        @JsonProperty("memberId") String maThanhVien,
        @JsonProperty("email") String thuDienTu,
        String tenHang, BaoGia baoGia
    ) {}

    @Transactional
    public BaoGiaThanhVienTaiQuay xemTruocThanhVienTaiQuay(YeuCauTaoDon yeuCau, String emailNhanVien) {
        kiemTraNhanVienTaiQuay(emailNhanVien);
        if (yeuCau.maGiamGia() != null) throw loiDuLieu("Mã giảm giá chỉ áp dụng cho đơn online.");
        var khach = dichVuNguoiDung.timThanhVienTaiQuay(yeuCau.thuDienTu());
        if (yeuCau.maThanhVien() != null && !yeuCau.maThanhVien().equals(khach.maSo()))
            throw loiXungDot("Thông tin thành viên đã thay đổi. Vui lòng tra cứu lại.");
        var hang = khoDonHang.layHangThanhVien(khach.maSo());
        var baoGia = dichVuTinhGia.xemTruocUuDai(yeuCau, khach.maSo());
        return new BaoGiaThanhVienTaiQuay(Long.toString(khach.maSo()), khach.thuDienTu(),
            Objects.equals(hang.maHang(), baoGia.hangThanhVien()) ? hang.tenHang() : baoGia.hangThanhVien(), baoGia);
    }

    private DonHang taoDonCoMaYeuCau(
        YeuCauTaoDon yeuCau,
        Long maNguoiDung,
        String emailNhanVe,
        boolean laDonOnline,
        String phamVi,
        Long nhanVienTaoId
    ) {
        kiemTraMaYeuCau(yeuCau);
        String dauVanTay = dauVanTayYeuCau(yeuCau);
        var daTao = khoDonHang.timYeuCauDaKhoa(phamVi, yeuCau.maYeuCau());
        if (daTao != null) {
            if (!dauVanTay.equals(daTao.dauVanTay())) throw loiXungDot(
                "Mã yêu cầu đã dùng cho giỏ khác. Hãy xác nhận tạo giỏ mới."
            );
            return daTao.donHang();
        }
        if (!laDonOnline && yeuCau.maThanhVien() != null) {
            var khach = dichVuNguoiDung.timThanhVienTaiQuay(emailNhanVe);
            if (!yeuCau.maThanhVien().equals(khach.maSo())) throw loiXungDot(
                "Thông tin thành viên đã thay đổi. Vui lòng tra cứu lại.");
            maNguoiDung = khach.maSo();
            emailNhanVe = khach.thuDienTu();
        }
        var donHang = taoDonHang(yeuCau, maNguoiDung, emailNhanVe, laDonOnline, nhanVienTaoId);
        khoDonHang.luuMaYeuCau(donHang.maSo(), phamVi, yeuCau.maYeuCau(), dauVanTay);
        return donHang;
    }

    private void kiemTraMaYeuCau(YeuCauTaoDon yeuCau) {
        if (yeuCau.maYeuCau() == null || !yeuCau.maYeuCau().matches("[A-Za-z0-9_-]{1,64}"))
            throw loiDuLieu("Mã yêu cầu tạo đơn là bắt buộc và cần đúng định dạng.");
    }

    public static String dauVanTayYeuCau(YeuCauTaoDon yeuCau) {
        String noiDung = String.join(
            "|",
            Base64.getEncoder().encodeToString(
                Objects.toString(yeuCau.thuDienTu(), "")
                    .trim()
                    .getBytes(java.nio.charset.StandardCharsets.UTF_8)
            ),
            Objects.toString(yeuCau.maSuatChieu(), ""),
            yeuCau.dsMaGhe().stream().sorted().toList().toString(),
            yeuCau
                .dsBapNuoc()
                .stream()
                .map(muc -> muc.maSanPham() + ":" + muc.soLuong())
                .sorted()
                .toList()
                .toString(),
            yeuCau
                .dsCombo()
                .stream()
                .map(muc -> muc.maCombo() + ":" + muc.soLuong())
                .sorted()
                .toList()
                .toString(),
            Objects.toString(yeuCau.maGiamGia(), "").toUpperCase(Locale.ROOT)
        );
        // Giữ dấu vân tay cũ cho yêu cầu không chọn thành viên; ID đã chọn là một phần của yêu cầu mới.
        if (yeuCau.maThanhVien() != null) noiDung += "|THANH_VIEN:" + yeuCau.maThanhVien();
        return bamSha256(noiDung);
    }

    public static String bamSha256(String noiDung) {
        try {
            return HexFormat.of().formatHex(
                java.security.MessageDigest.getInstance("SHA-256").digest(
                    noiDung.getBytes(java.nio.charset.StandardCharsets.UTF_8)
                )
            );
        } catch (java.security.NoSuchAlgorithmException loi) {
            throw new IllegalStateException("Thiếu SHA-256", loi);
        }
    }

    private String emailBatBuoc(YeuCauTaoDon yeuCau) {
        if (yeuCau.thuDienTu() == null || yeuCau.thuDienTu().isBlank()) {
            throw loiDuLieu("Vui lòng nhập email nhận vé");
        }
        return yeuCau.thuDienTu();
    }

    private DonHang taoDonHang(
        YeuCauTaoDon yeuCau,
        Long maNguoiDung,
        String emailNhanVe,
        boolean laDonOnline,
        Long nhanVienTaoId
    ) {
        if (!laDonOnline && yeuCau.maGiamGia() != null) throw loiDuLieu(
            "Mã giảm giá chỉ áp dụng cho đơn online."
        );
        var gioHang = dichVuTinhGia.tinhGiaGioHang(yeuCau);
        if (laDonOnline && gioHang.tamTinh().compareTo(BigDecimal.ONE) < 0) throw loiDuLieu(
            "Tổng tiền đơn online phải lớn hơn 0 đồng."
        );
        var baoGiaDon = dichVuTinhGia.tinhUuDai(yeuCau, gioHang, true, maNguoiDung);
        var tongTien = baoGiaDon.tongTien();
        if (tongTien.stripTrailingZeros().scale() > 0) {
            throw loiDuLieu("Tổng thanh toán phải là số nguyên đồng.");
        }
        if (tongTien.compareTo(BigDecimal.ONE) < 0) {
            throw loiDuLieu("Tổng thanh toán phải lớn hơn 0 đồng.");
        }
        var giaTheoGhe = gioHang.dsGhe();
        var dsMatHang = gioHang.food();
        var hienTai = gioHang.hienTai();
        var hetHan = gioHang.hetHanLuc();
        String maDonHang = MaNghiepVu.taoMa("DH");
        long maSo = khoDonHang.taoDonHang(
            maNguoiDung,
            maDonHang,
            emailNhanVe,
            tongTien,
            hetHan,
            hienTai
        );
        khoDonHang.luuNguonTaoDon(maSo, laDonOnline ? "ONLINE" : "TAI_QUAY", nhanVienTaoId);
        if (baoGiaDon.hangThanhVien() != null || baoGiaDon.tienGiam().signum() > 0) khoDonHang.luuUuDai(
            maSo,
            baoGiaDon.maGiamGiaApDung(),
            baoGiaDon.tienGiam(),
            baoGiaDon.hangThanhVien()
        );
        for (long maGhe : yeuCau.dsMaGhe())
            khoDonHang.themVe(maSo, yeuCau.maSuatChieu(), maGhe, giaTheoGhe.get(maGhe));
        for (var dongChiTiet : dsMatHang)
            khoDonHang.themBapNuoc(
                maSo,
                dongChiTiet.maSanPham(),
                dongChiTiet.maCombo(),
                dongChiTiet.matHang().ten(),
                dongChiTiet.soLuong(),
                dongChiTiet.matHang().gia()
            );
        return new DonHang(
            maSo,
            maNguoiDung,
            maDonHang,
            emailNhanVe,
            tongTien,
            "CHO_THANH_TOAN",
            hetHan,
            hienTai,
            baoGiaDon.maGiamGiaApDung(),
            baoGiaDon.tienGiam()
        );
    }

    public record BaoGia(
        @com.fasterxml.jackson.annotation.JsonProperty("subtotal") BigDecimal tamTinh,
        @com.fasterxml.jackson.annotation.JsonProperty("discount") BigDecimal tienGiam,
        @com.fasterxml.jackson.annotation.JsonProperty("total") BigDecimal tongTien,
        String maGiamGiaApDung,
        String hangThanhVien,
        String nguonUuDai
    ) {
        public BaoGia(BigDecimal tamTinh, BigDecimal tienGiam, BigDecimal tongTien) {
            this(tamTinh, tienGiam, tongTien, null, null, "KHONG");
        }
    }

    @Transactional
    public DonHang huyDonHang(String maDonHang, String thuDienTu) {
        NguoiDung nguoiDung = dichVuNguoiDung.layTaiKhoanHoatDong(thuDienTu);
        DonHang donHang = khoDonHang.timVaKhoa(maDonHang);
        dichVuNguoiDung.kiemTraQuyenTruyCapDon(nguoiDung, donHang);
        return huyDonDaKhoa(donHang);
    }

    @Transactional
    public DonHang huyDonKhach(String ma, Set<String> maDonTrongPhien) {
        dichVuTraCuu.kiemTraMaDonKhach(ma, maDonTrongPhien);
        return huyDonDaKhoa(dichVuTraCuu.kiemTraDonKhach(khoDonHang.timVaKhoa(ma)));
    }

    private DonHang huyDonDaKhoa(DonHang donHang) {
        if ("HUY".equals(donHang.trangThai())) return donHang;
        if (!"CHO_THANH_TOAN".equals(donHang.trangThai())) throw loiXungDot(
            "Chỉ được hủy đơn chưa thanh toán"
        );
        if (khoDonHang.doiTrangThai(donHang.maSo(), "CHO_THANH_TOAN", "HUY") != 1) throw loiXungDot(
            "Đơn hàng đã thay đổi"
        );
        khoDonHang.dongChiTiet(donHang.maSo(), "HUY");
        return new DonHang(
            donHang.maSo(),
            donHang.maNguoiDung(),
            donHang.ma(),
            donHang.thuDienTu(),
            donHang.tongTien(),
            "HUY",
            donHang.hetHanLuc(),
            donHang.taoLuc(),
            donHang.maGiamGia(),
            donHang.tienGiam()
        );
    }

    @Transactional
    public BaoGia xemTruoc(YeuCauTaoDon yeuCau) {
        return dichVuTinhGia.xemTruoc(yeuCau);
    }

    @Transactional
    public BaoGia xemTruocUuDai(YeuCauTaoDon yeuCau, String thuDienTu) {
        kiemTraKhongChonThanhVienOnline(yeuCau);
        Long maNguoiDung = null;
        if (thuDienTu != null) {
            NguoiDung nguoiDung = dichVuNguoiDung.layTaiKhoanHoatDong(thuDienTu);
            if (!"KHACH_HANG".equals(nguoiDung.vaiTro())) throw new ResponseStatusException(
                HttpStatus.FORBIDDEN,
                "Chỉ khách hàng được nhận ưu đãi online."
            );
            maNguoiDung = nguoiDung.maSo();
        }
        return dichVuTinhGia.xemTruocUuDai(yeuCau, maNguoiDung);
    }

    @Transactional(readOnly = true)
    public ChiTiet layChiTiet(String maDonHang, String thuDienTu) {
        return dichVuTraCuu.layChiTiet(maDonHang, thuDienTu);
    }

    public DonHang layDonDuocPhepTruyCap(String maDonHang, String thuDienTu) {
        return dichVuTraCuu.layDonDuocPhepTruyCap(maDonHang, thuDienTu);
    }

    @Transactional(readOnly = true)
    public ChiTiet layChiTietKhach(String ma, Set<String> maDonTrongPhien) {
        return dichVuTraCuu.layChiTietKhach(ma, maDonTrongPhien);
    }

    public DonHang layDonKhachDuocPhepTruyCap(String ma, Set<String> maDonTrongPhien) {
        return dichVuTraCuu.layDonKhachDuocPhepTruyCap(ma, maDonTrongPhien);
    }

    @Transactional(readOnly = true)
    public List<DonHang> layDanhSachKhach(Set<String> maDonTrongPhien, int trang, int kichThuoc) {
        return dichVuTraCuu.layDanhSachKhach(maDonTrongPhien, trang, kichThuoc);
    }

    public List<DonHang> layDanhSach(String thuDienTu, int trang, int kichThuoc) {
        return dichVuTraCuu.layDanhSach(thuDienTu, trang, kichThuoc);
    }

    public List<DonHang> layDanhSachQuanTri(String thuDienTu, int trang, int kichThuoc) {
        return dichVuTraCuu.layDanhSachQuanTri(thuDienTu, trang, kichThuoc);
    }

    public List<DonHang> layDanhSachQuanTri(
        String thuDienTu,
        String tuTim,
        String trangThai,
        int trang,
        int kichThuoc
    ) {
        return dichVuTraCuu.layDanhSachQuanTri(thuDienTu, tuTim, trangThai, trang, kichThuoc);
    }

    @Transactional
    public ChiTiet giaoBapNuoc(String maDon, long chiTietId, String emailNhanVien) {
        return giaoBapNuoc.giaoBapNuoc(maDon, chiTietId, emailNhanVien);
    }

    @Transactional(readOnly = true)
    public List<KhoDonHang.MonChoNhan> choNhanBapNuoc(String emailNhanVien) {
        return giaoBapNuoc.choNhanBapNuoc(emailNhanVien);
    }

    @Transactional
    public int giaoTheoHoaDon(String ma, String thuDienTu) {
        return giaoBapNuoc.giaoTheoHoaDon(ma, thuDienTu);
    }

    private ResponseStatusException loiDuLieu(String thongBao) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, thongBao);
    }

    private ResponseStatusException loiXungDot(String thongBao) {
        return new ResponseStatusException(HttpStatus.CONFLICT, thongBao);
    }
}
