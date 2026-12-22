package com.cinesnack.catalog.service;

import com.cinesnack.account.service.DichVuNguoiDung;
import com.cinesnack.catalog.dto.DanhMuc;
import com.cinesnack.catalog.dto.DanhMucQuanTri;
import com.cinesnack.catalog.repository.KhoQuanLyPhim;
import com.cinesnack.catalog.repository.KhoQuanLySuatChieu;
import java.math.BigDecimal;
import java.time.*;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.stream.IntStream;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class DichVuQuanLyDanhMuc {

    private static final int SO_PHUT_DON_PHONG = 15;
    private static final LocalTime GIO_MO_LICH = LocalTime.of(9, 0);

    private final KhoQuanLyPhim dsPhim;
    private final KhoQuanLySuatChieu khoSuatChieu;
    private final DichVuNguoiDung dichVuNguoiDung;
    private final Clock dongHo;
    private final DichVuChinhSachRap chinhSach;
    private final com.cinesnack.common.repository.KhoNhatKyQuanTri nhatKy;

    public DichVuQuanLyDanhMuc(
        KhoQuanLyPhim dsPhim,
        KhoQuanLySuatChieu khoSuatChieu,
        DichVuNguoiDung dichVuNguoiDung,
        Clock dongHo,
        DichVuChinhSachRap chinhSach
    ) {
        this(dsPhim, khoSuatChieu, dichVuNguoiDung, dongHo, chinhSach, null);
    }

    @org.springframework.beans.factory.annotation.Autowired
    public DichVuQuanLyDanhMuc(
        KhoQuanLyPhim dsPhim,
        KhoQuanLySuatChieu khoSuatChieu,
        DichVuNguoiDung dichVuNguoiDung,
        Clock dongHo,
        DichVuChinhSachRap chinhSach,
        com.cinesnack.common.repository.KhoNhatKyQuanTri nhatKy
    ) {
        this.dsPhim = dsPhim;
        this.khoSuatChieu = khoSuatChieu;
        this.dichVuNguoiDung = dichVuNguoiDung;
        this.dongHo = dongHo;
        this.chinhSach = chinhSach;
        this.nhatKy = nhatKy;
    }

    @Transactional(readOnly = true)
    public List<DanhMuc.Phim> dsPhim(String thuDienTu, int trang, int kichThuoc) {
        kiemTraQuyenQuanTri(thuDienTu);
        return dsPhim.dsPhim(trang, kichThuoc);
    }

    @Transactional(readOnly = true)
    public List<DanhMuc.SuatChieu> dsSuatChieu(String thuDienTu, int trang, int kichThuoc) {
        kiemTraQuyenQuanTri(thuDienTu);
        return khoSuatChieu.dsSuatChieu(trang, kichThuoc);
    }

    @Transactional(readOnly = true)
    public List<DanhMuc.SuatChieu> lichChieu(
        String thuDienTu,
        LocalDate ngay,
        Long maPhong,
        String trangThai
    ) {
        kiemTraQuyenQuanTri(thuDienTu);
        String filter = trangThai == null ? "" : trangThai;
        if (
            ngay == null ||
            (maPhong != null && maPhong <= 0) ||
            !(
                filter.isEmpty() ||
                List.of("SAP_CHIEU", "DANG_CHIEU", "DA_CHIEU", "HUY").contains(filter)
            )
        ) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Ngày, phòng hoặc trạng thái không hợp lệ."
            );
        }
        // SQL stores theater-local datetime; each requested date is a Vietnam calendar day.
        return khoSuatChieu.lichChieu(
            ngay.atStartOfDay(),
            ngay.plusDays(1).atStartOfDay(),
            maPhong,
            filter
        );
    }

    @Transactional(readOnly = true)
    public List<DanhMucQuanTri.Phong> dsPhong(String thuDienTu) {
        kiemTraQuyenQuanTri(thuDienTu);
        return khoSuatChieu.dsPhong();
    }

    @Transactional
    public DanhMuc.Phim luuPhim(Long maSo, DanhMucQuanTri.YeuCauPhim yeuCau, String thuDienTu) {
        kiemTraQuyenQuanTri(thuDienTu);
        if (maSo == null) {
            if (yeuCau.dinhDang() == null) throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Hãy chọn định dạng phim 2D hoặc 3D."
            );
            return dsPhim.timPhim(dsPhim.themPhim(yeuCau));
        }
        DanhMuc.Phim cu = yeuCauPhim(maSo);
        boolean doiDinhDang =
            yeuCau.dinhDang() != null && !yeuCau.dinhDang().equals(cu.dinhDang());
        if (
            dsPhim.phimCoVe(maSo) &&
            (!Objects.equals(cu.ten(), yeuCau.ten().trim()) ||
                !Objects.equals(cu.theLoai(), yeuCau.theLoai().trim()) ||
                cu.soPhut() != yeuCau.thoiLuong() ||
                !Objects.equals(cu.doTuoi(), yeuCau.phanLoaiDoTuoi()) ||
                !Objects.equals(cu.trangThai(), yeuCau.trangThai()) ||
                (cu.dinhDang() != null && doiDinhDang))
        ) throw loiXungDot(
            "Phim đã có vé; chỉ được sửa mô tả, diễn viên, poster, đạo diễn và trailer."
        );
        if (cu.soPhut() != yeuCau.thoiLuong() && dsPhim.phimCoSuatChieu(maSo)) throw loiXungDot(
            "Phim đã có suất chiếu; không thể đổi thời lượng."
        );
        if (
            doiDinhDang &&
            dsPhim.phimCoSuatToiKhacDinhDangPhong(
                maSo,
                yeuCau.dinhDang(),
                LocalDateTime.now(dongHo)
            )
        ) throw loiXungDot("Phim còn suất chiếu trong phòng khác định dạng đã chọn.");
        dsPhim.capNhatPhim(maSo, yeuCau);
        return dsPhim.timPhim(maSo);
    }

    @Transactional
    public void xoaPhim(long maSo, String thuDienTu) {
        kiemTraQuyenQuanTri(thuDienTu);
        yeuCauPhim(maSo);
        if (dsPhim.phimCoVeChoThanhToan(maSo)) throw loiXungDot(
            "Phim còn vé chờ thanh toán; chưa thể ngừng chiếu."
        );
        var anhHuong = dsPhim.demVeChuaPhucVu(maSo, LocalDateTime.now(dongHo));
        if (anhHuong != null && anhHuong.soVe() > 0) throw loiXungDot(
            "Phim còn " +
                anhHuong.soSuat() +
                " suất với " +
                anhHuong.soVe() +
                " vé chưa phục vụ xong; chưa thể ngừng chiếu."
        );
        if (dsPhim.phimCoSuatChieu(maSo)) dsPhim.luuTruPhim(maSo);
        else dsPhim.xoaPhim(maSo);
    }

    @Transactional(readOnly = true)
    public List<DanhMucQuanTri.KhungGioTrong> gioTrong(
        long maPhim,
        long maPhong,
        LocalDate ngay,
        String thuDienTu
    ) {
        kiemTraQuyenQuanTri(thuDienTu);
        var phim = dsPhim.timPhim(maPhim);
        if (phim == null || "NGUNG_CHIEU".equals(phim.trangThai())) {
            throw loiXungDot("Phim không còn nhận lịch chiếu.");
        }
        var phong = khoSuatChieu
            .dsPhong()
            .stream()
            .filter(muc -> muc.maSo() == maPhong)
            .findFirst();
        if (
            phong.isEmpty() ||
            !phong.get().loai().equals(phim.dinhDang()) ||
            !khoSuatChieu.coGheHoatDong(maPhong)
        ) {
            throw loiXungDot("Phòng cần hoạt động, đúng định dạng phim và có ghế hoạt động.");
        }
        var hienTai = LocalDateTime.now(dongHo);
        if (ngay.isBefore(hienTai.toLocalDate())) return List.of();
        if (ngay.getYear() > 9998) throw new ResponseStatusException(
            HttpStatus.BAD_REQUEST,
            "Ngày chiếu không hợp lệ."
        );
        var moLich = ngay.atTime(GIO_MO_LICH);
        var hetNgay = ngay.plusDays(1).atStartOfDay();
        var somNhat = moLich.isAfter(hienTai)
            ? moLich
            : hienTai.truncatedTo(ChronoUnit.MINUTES).plusMinutes(1);
        var ketQua = new ArrayList<DanhMucQuanTri.KhungGioTrong>();
        for (var suat : khoSuatChieu.lichChieu(
            moLich.minusMinutes(SO_PHUT_DON_PHONG),
            hetNgay.plusMinutes(SO_PHUT_DON_PHONG),
            maPhong,
            ""
        )) {
            if ("HUY".equals(suat.trangThai())) continue;
            themKhungGio(
                ketQua,
                somNhat,
                suat
                    .batDau()
                    .toLocalDateTime()
                    .minusMinutes(SO_PHUT_DON_PHONG + phim.soPhut())
            );
            var sauDonPhong = suat.ketThuc().toLocalDateTime().plusMinutes(SO_PHUT_DON_PHONG);
            if (sauDonPhong.isAfter(somNhat)) somNhat = sauDonPhong;
        }
        themKhungGio(ketQua, somNhat, hetNgay.minusMinutes(phim.soPhut()));
        return ketQua;
    }

    private void themKhungGio(
        List<DanhMucQuanTri.KhungGioTrong> dsKhung,
        LocalDateTime somNhat,
        LocalDateTime muonNhat
    ) {
        if (!somNhat.isAfter(muonNhat)) {
            dsKhung.add(new DanhMucQuanTri.KhungGioTrong(somNhat.toString(), muonNhat.toString()));
        }
    }

    @Transactional
    public List<DanhMuc.SuatChieu> taoNhieuSuat(
        List<DanhMucQuanTri.YeuCauSuatChieu> dsYeuCau,
        String thuDienTu
    ) {
        kiemTraQuyenQuanTri(thuDienTu);
        long maPhim = dsYeuCau.get(0).maPhim();
        if (
            dsYeuCau
                .stream()
                .anyMatch(
                    yeuCau -> yeuCau.maPhim() != maPhim || !"SAP_CHIEU".equals(yeuCau.trangThai())
                )
        ) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Các dòng phải cùng phim và ở trạng thái sắp chiếu."
            );
        }
        var dsSuat = new DanhMuc.SuatChieu[dsYeuCau.size()];
        var thuTuLuu = IntStream.range(0, dsYeuCau.size())
            .boxed()
            .sorted(Comparator.comparingLong(viTri -> dsYeuCau.get(viTri).maPhong()))
            .toList();
        for (int viTri : thuTuLuu) {
            try {
                dsSuat[viTri] = luuSuatChieu(null, dsYeuCau.get(viTri), thuDienTu);
            } catch (ResponseStatusException loi) {
                throw new ResponseStatusException(
                    loi.getStatusCode(),
                    "Dòng " + (viTri + 1) + ": " + loi.getReason(),
                    loi
                );
            }
        }
        return List.of(dsSuat);
    }

    @Transactional
    public DanhMuc.SuatChieu luuSuatChieu(
        Long maSo,
        DanhMucQuanTri.YeuCauSuatChieu yeuCau,
        String thuDienTu
    ) {
        kiemTraQuyenQuanTri(thuDienTu);
        if (!"SAP_CHIEU".equals(yeuCau.trangThai())) throw new ResponseStatusException(
            HttpStatus.BAD_REQUEST,
            "Trạng thái được tính theo giờ chiếu. Để hủy, hãy dùng chức năng hủy suất."
        );
        DanhMuc.Phim phim = yeuCauPhim(yeuCau.maPhim());
        if ("NGUNG_CHIEU".equals(phim.trangThai())) throw loiXungDot("Phim đã ngừng chiếu.");
        // Khóa phòng trước suất, cùng chiều với đặt ghế và chỉnh sửa sơ đồ phòng.
        String loaiPhong = khoSuatChieu.khoaLoaiPhongHoatDong(yeuCau.maPhong());
        if (loaiPhong == null) throw loiXungDot("Phòng chiếu không hoạt động hoặc không tồn tại.");
        DanhMuc.SuatChieu cu = null;
        if (maSo != null) {
            cu = yeuCauSuatChieu(maSo);
            if (!"SAP_CHIEU".equals(cu.trangThai())) throw loiXungDot(
                "Chỉ được sửa suất sắp chiếu chưa bị hủy."
            );
            if (khoSuatChieu.suatChieuCoLichSuHuy(maSo)) throw loiXungDot(
                "Suất chiếu đã ghi nhận hủy; giữ nguyên lịch sử, không thể sửa hoặc mở bán lại."
            );
            if (khoSuatChieu.suatChieuCoVe(maSo)) throw loiXungDot(
                "Suất chiếu đã có lịch sử vé; không thể sửa."
            );
        }
        if (!khoSuatChieu.coGheHoatDong(yeuCau.maPhong())) {
            throw loiXungDot(
                "Phòng chưa có ghế hoạt động. Hãy thiết lập ghế trước khi mở bán suất chiếu."
            );
        }
        LocalDateTime batDau = yeuCau
            .batDau()
            .withOffsetSameInstant(ZoneOffset.ofHours(7))
            .toLocalDateTime()
            .truncatedTo(ChronoUnit.SECONDS);
        boolean daHenLai =
            cu == null ||
            cu.maPhim() != yeuCau.maPhim() ||
            cu.maPhong() != yeuCau.maPhong() ||
            !batDau.equals(cu.batDau().toLocalDateTime());
        LocalDateTime ketThuc = daHenLai
            ? batDau.plusMinutes(phim.soPhut())
            : cu.ketThuc().toLocalDateTime();
        if (!batDau.isAfter(LocalDateTime.now(dongHo))) throw new ResponseStatusException(
            HttpStatus.BAD_REQUEST,
            "Giờ bắt đầu phải ở tương lai."
        );
        if (daHenLai) {
            if (phim.dinhDang() == null) throw loiXungDot(
                "Hãy cập nhật định dạng 2D hoặc 3D cho phim trước khi xếp lịch."
            );
            if (!loaiPhong.equals(phim.dinhDang())) throw loiXungDot(
                "Phim định dạng " +
                    phim.dinhDang() +
                    " phải được xếp vào phòng " +
                    phim.dinhDang() +
                    "."
            );
            if (
                khoSuatChieu.trungLichChieu(
                    yeuCau.maPhong(),
                    batDau.minusMinutes(SO_PHUT_DON_PHONG),
                    ketThuc.plusMinutes(SO_PHUT_DON_PHONG),
                    maSo == null ? 0 : maSo
                )
            ) throw loiXungDot(
                "Cần ít nhất 15 phút dọn phòng giữa hai suất chiếu trong cùng phòng."
            );
        }
        if ("POLICY".equals(yeuCau.cheDoGia())) {
            var bangGiaSuat = chinhSach.giaChoSuatChieu(yeuCau.maPhong(), yeuCau.batDau());
            yeuCau = new DanhMucQuanTri.YeuCauSuatChieu(
                yeuCau.maPhim(),
                yeuCau.maPhong(),
                yeuCau.batDau(),
                bangGiaSuat.giaThuong(),
                bangGiaSuat.giaVip().subtract(bangGiaSuat.giaThuong()),
                yeuCau.trangThai(),
                "POLICY",
                bangGiaSuat.giaCouple()
            );
        }
        BigDecimal gia = yeuCau.gia();
        BigDecimal phuThu = yeuCau.phuThuVip();
        if (
            gia == null ||
            gia.signum() <= 0 ||
            phuThu.signum() < 0 ||
            gia.stripTrailingZeros().scale() > 0 ||
            phuThu.stripTrailingZeros().scale() > 0 ||
            gia.add(phuThu).compareTo(new BigDecimal("9999999999")) > 0
        ) throw new ResponseStatusException(
            HttpStatus.BAD_REQUEST,
            "Giá vé phải là số nguyên từ 1 đến 9.999.999.999 đồng, kể cả phụ thu VIP."
        );
        if (maSo == null) maSo = khoSuatChieu.themSuatChieu(yeuCau, batDau, ketThuc);
        else khoSuatChieu.capNhatSuatChieu(maSo, yeuCau, batDau, ketThuc);
        if (nhatKy != null) nhatKy.ghi(
            dichVuNguoiDung.layTaiKhoanHoatDong(thuDienTu).maSo(),
            LocalDateTime.now(dongHo).withNano(0),
            "LUU_SUAT_CHIEU",
            "SUAT_CHIEU",
            Long.toString(maSo),
            "Lưu lịch và giá vé: thường " +
                yeuCau.gia() +
                ", phụ thu VIP " +
                yeuCau.phuThuVip() +
                ", giá cặp " + (yeuCau.giaCouple() == null ? "2 × VIP" : yeuCau.giaCouple()) +
                ", chế độ " +
                yeuCau.cheDoGia() +
                "."
        );
        return khoSuatChieu.timSuatChieu(maSo);
    }

    @Transactional
    public void xoaSuatChieu(long maSo, String thuDienTu) {
        kiemTraQuyenQuanTri(thuDienTu);
        yeuCauSuatChieu(maSo);
        if (khoSuatChieu.suatChieuCoLichSuHuy(maSo)) throw loiXungDot(
            "Suất chiếu đã ghi nhận hủy; không thể xóa lịch sử."
        );
        if (khoSuatChieu.suatChieuCoVe(maSo)) throw loiXungDot(
            "Suất chiếu đã có lịch sử vé; không thể xóa."
        );
        khoSuatChieu.xoaSuatChieu(maSo);
    }

    public void kiemTraQuyenQuanTri(String thuDienTu) {
        if (
            !"QUAN_TRI".equals(dichVuNguoiDung.layTaiKhoanHoatDong(thuDienTu).vaiTro())
        ) throw new ResponseStatusException(
            HttpStatus.FORBIDDEN,
            "Chỉ quản trị được quản lý phim và suất chiếu."
        );
    }

    private DanhMuc.Phim yeuCauPhim(long maSo) {
        DanhMuc.Phim phim = dsPhim.khoaPhim(maSo);
        if (phim == null) throw new ResponseStatusException(
            HttpStatus.NOT_FOUND,
            "Không tìm thấy phim."
        );
        return phim;
    }

    private DanhMuc.SuatChieu yeuCauSuatChieu(long maSo) {
        DanhMuc.SuatChieu suatChieu = khoSuatChieu.khoaSuatChieu(maSo);
        if (suatChieu == null) throw new ResponseStatusException(
            HttpStatus.NOT_FOUND,
            "Không tìm thấy suất chiếu."
        );
        return suatChieu;
    }

    private ResponseStatusException loiXungDot(String thongDiep) {
        return new ResponseStatusException(HttpStatus.CONFLICT, thongDiep);
    }
}
