package com.cinesnack.catalog.service;

import com.cinesnack.account.service.DichVuNguoiDung;
import com.cinesnack.catalog.dto.QuanLyPhong;
import com.cinesnack.catalog.dto.QuanLyPhong.*;
import com.cinesnack.catalog.repository.KhoQuanLyPhong;
import java.time.*;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class DichVuQuanLyPhong {

    private final KhoQuanLyPhong khoDuLieu;
    private final DichVuNguoiDung dichVuNguoiDung;
    private final Clock dongHo;
    private final DichVuHuySuat huySuat;

    public DichVuQuanLyPhong(
        KhoQuanLyPhong khoDuLieu,
        DichVuNguoiDung dichVuNguoiDung,
        DichVuHuySuat huySuat, Clock dongHo
    ) {
        this.khoDuLieu = khoDuLieu;
        this.dichVuNguoiDung = dichVuNguoiDung;
        this.dongHo = dongHo;
        this.huySuat = huySuat;
    }

    @Transactional(readOnly = true)
    public List<Phong> dsPhong(int trang, int kichThuoc, String thuDienTu) {
        yeuCauQuanTri(thuDienTu);
        return khoDuLieu.dsPhong(trang, kichThuoc);
    }

    @Transactional(readOnly = true)
    public List<Phong> phongDaLuuTru(int trang, int kichThuoc, String thuDienTu) {
        yeuCauQuanTri(thuDienTu);
        return khoDuLieu.phongDaLuuTru(trang, kichThuoc);
    }

    @Transactional
    public void khoiPhucPhong(long maSo, String thuDienTu) {
        yeuCauQuanTri(thuDienTu);
        if (khoDuLieu.khoiPhucPhong(maSo) != 1) throw new ResponseStatusException(
            HttpStatus.NOT_FOUND,
            "Không tìm thấy phòng đã lưu trữ."
        );
    }

    @Transactional
    public long luuPhong(Long maSo, YeuCauPhong yeuCau, String thuDienTu) {
        yeuCauQuanTri(thuDienTu);
        if (maSo == null) return khoDuLieu.themPhong(yeuCau);
        Phong cu = yeuCauPhong(maSo);
        if (khoDuLieu.dangSuCo(maSo)) throw loiXungDot("Hãy khôi phục phòng sau sự cố trước khi sửa.");
        if (
            !cu.loai().equalsIgnoreCase(yeuCau.loai().trim()) &&
            khoDuLieu.coSuatChieuSapToi(maSo, hienTai())
        ) {
            throw loiXungDot("Phòng còn lịch chiếu chưa kết thúc; chưa thể đổi định dạng phòng.");
        }
        if (
            !"HOAT_DONG".equals(yeuCau.trangThai()) && khoDuLieu.coSuatChieuSapToi(maSo, hienTai())
        ) throw loiXungDot("Phòng còn lịch chiếu chưa kết thúc; chưa thể ngừng hoạt động.");
        if (
            (!cu.ten().equals(yeuCau.ten().trim()) || !cu.loai().equals(yeuCau.loai().trim())) &&
            khoDuLieu.phongCoVe(maSo)
        ) throw loiXungDot("Phòng đã có lịch sử vé; không thể đổi tên hoặc loại phòng.");
        khoDuLieu.capNhatPhong(maSo, yeuCau);
        return maSo;
    }

    @Transactional
    public void xoaPhong(long maSo, String thuDienTu) {
        yeuCauQuanTri(thuDienTu);
        yeuCauPhong(maSo);
        if (khoDuLieu.dangSuCo(maSo)) throw loiXungDot("Phòng đang xử lý sự cố.");
        if (khoDuLieu.coSuatChieuSapToi(maSo, hienTai())) throw loiXungDot(
            "Phòng còn lịch chiếu chưa kết thúc; chưa thể xóa."
        );
        if (khoDuLieu.phongCoSuatChieu(maSo)) khoDuLieu.luuTruPhong(maSo);
        else {
            khoDuLieu.xoaGhe(maSo);
            khoDuLieu.xoaPhong(maSo);
        }
    }

    @Transactional(readOnly = true)
    public List<Ghe> dsGhe(long phong, String thuDienTu) {
        yeuCauQuanTri(thuDienTu);
        return khoDuLieu.dsGhe(phong);
    }

    @Transactional
    public List<Ghe> taoSoDoGhe(long phong, YeuCauSoDo yeuCau, String thuDienTu) {
        yeuCauQuanTri(thuDienTu);
        Phong hienTai = yeuCauPhong(phong);
        if (!"HOAT_DONG".equals(hienTai.trangThai())) throw loiXungDot(
            "Hãy bật hoạt động phòng trước khi thiết lập ghế."
        );
        if (khoDuLieu.demGhe(phong) > 0) throw loiXungDot(
            "Phòng đã có sơ đồ ghế; hãy sửa từng ghế để giữ nguyên dữ liệu."
        );
        if (khoDuLieu.phongCoVe(phong) || khoDuLieu.coSuatChieuSapToi(phong, hienTai())) throw loiXungDot(
            "Phòng có lịch sử vé hoặc còn lịch chiếu, chưa thể thiết lập lại ghế."
        );
        var soDo = yeuCau.soDo();
        if (soDo == null) {
            soDo = java.util.Collections.nCopies(yeuCau.cacDong(),
                java.util.Collections.nCopies(yeuCau.soCot(), yeuCau.loai()));
        }
        if (soDo.size() != yeuCau.cacDong()) throw loiXungDot("Số hàng không khớp với sơ đồ.");
        for (var hang : soDo) {
            if (hang == null || hang.size() != yeuCau.soCot()) throw loiXungDot("Số cột không khớp với sơ đồ.");
            boolean coGhe = false;
            for (int cot = 0; cot < hang.size(); cot++) {
                String loai = hang.get(cot);
                if ("LOI_DI".equals(loai)) continue;
                if ("COUPLE".equals(loai)) {
                    int keBen = cot + 1;
                    if (keBen >= hang.size() || !"COUPLE".equals(hang.get(keBen))) {
                        throw loiXungDot("Ghế Couple phải đủ hai ghế liền kề, không qua lối đi.");
                    }
                    cot = keBen;
                } else if (!"THUONG".equals(loai) && !"VIP".equals(loai)) {
                    throw loiXungDot("Loại ghế không hợp lệ.");
                }
                coGhe = true;
            }
            if (!coGhe) throw loiXungDot("Mỗi hàng cần ít nhất một ghế.");
        }
        for (int dong = 0; dong < soDo.size(); dong++) {
            for (int cot = 0; cot < yeuCau.soCot(); cot++) {
                String loai = soDo.get(dong).get(cot);
                if ("LOI_DI".equals(loai)) continue;
                String ma = String.valueOf((char) ('A' + dong)) + (cot + 1);
                khoDuLieu.themGhe(phong, ma, loai);
            }
        }
        return khoDuLieu.dsGhe(phong);
    }

    @Transactional
    public Ghe luuGhe(long phong, long maSo, YeuCauGhe yeuCau, String thuDienTu) {
        yeuCauQuanTri(thuDienTu);
        yeuCauPhong(phong);
        Ghe cu = khoDuLieu.timGhe(phong, maSo);
        if (cu == null) throw new ResponseStatusException(
            HttpStatus.NOT_FOUND,
            "Không tìm thấy ghế trong phòng."
        );
        if ("COUPLE".equals(cu.loai()) || "COUPLE".equals(yeuCau.loai())) {
            return luuCapGhe(phong, cu, yeuCau);
        }
        if (
            !cu.ma().equals(yeuCau.ma()) ||
            !cu.loai().equals(yeuCau.loai()) ||
            !cu.trangThai().equals(yeuCau.trangThai())
        ) {
            if (khoDuLieu.gheCoVe(maSo)) throw loiXungDot(
                "Ghế đã có lịch sử vé; không thể thay đổi."
            );
            if (khoDuLieu.coSuatChieuSapToi(phong, hienTai())) throw loiXungDot(
                "Phòng còn lịch chiếu; chưa thể thay đổi ghế."
            );
        }
        khoDuLieu.capNhatGhe(phong, maSo, yeuCau);
        return new Ghe(maSo, yeuCau.ma(), yeuCau.loai(), yeuCau.trangThai());
    }

    private Ghe luuCapGhe(long phong, Ghe ghe, YeuCauGhe yeuCau) {
        if (!ghe.ma().equals(yeuCau.ma())) {
            throw loiXungDot("Giữ nguyên mã ghế khi thiết lập hoặc thay đổi cặp Couple.");
        }
        var dsGhe = khoDuLieu.dsGhe(phong);
        Ghe gheCungCap;
        if ("COUPLE".equals(ghe.loai())) {
            var cacGheCouple = dsGhe.stream().filter(g -> "COUPLE".equals(g.loai()))
                .map(Ghe::ma).collect(java.util.stream.Collectors.toSet());
            String maGheCungCap = QuanLyPhong.maGheGhepCap(ghe.ma(), cacGheCouple);
            gheCungCap = dsGhe.stream().filter(g -> g.ma().equals(maGheCungCap)).findFirst().orElse(null);
        } else {
            int cot = Integer.parseInt(ghe.ma().substring(1));
            String hang = ghe.ma().substring(0, 1);
            int buoc = cot % 2 == 0 ? -1 : 1;
            gheCungCap = java.util.stream.Stream.of(hang + (cot + buoc), hang + (cot - buoc))
                .flatMap(ma -> dsGhe.stream().filter(g -> g.ma().equals(ma) && !"COUPLE".equals(g.loai())))
                .findFirst().orElse(null);
        }
        if (gheCungCap == null) throw loiXungDot("Cần có ghế liền kề để tạo cặp Couple.");
        if (
            ghe.loai().equals(yeuCau.loai()) &&
            ghe.trangThai().equals(yeuCau.trangThai()) &&
            gheCungCap.loai().equals(yeuCau.loai()) &&
            gheCungCap.trangThai().equals(yeuCau.trangThai())
        ) return ghe;
        if (khoDuLieu.gheCoVe(ghe.maSo()) || khoDuLieu.gheCoVe(gheCungCap.maSo())) {
            throw loiXungDot("Cặp ghế có lịch sử vé; không thể thay đổi.");
        }
        if (khoDuLieu.coSuatChieuSapToi(phong, hienTai())) {
            throw loiXungDot("Phòng còn lịch chiếu; chưa thể thay đổi cặp ghế.");
        }
        khoDuLieu.capNhatGhe(phong, ghe.maSo(), yeuCau);
        khoDuLieu.capNhatGhe(
            phong,
            gheCungCap.maSo(),
            new YeuCauGhe(gheCungCap.ma(), yeuCau.loai(), yeuCau.trangThai())
        );
        return new Ghe(ghe.maSo(), yeuCau.ma(), yeuCau.loai(), yeuCau.trangThai());
    }

    public record KetQua(long maSuat, boolean thanhCong, String thongBao) {}
    public record SuCo(boolean tamNgung, List<Long> quaGio, List<com.cinesnack.catalog.repository.KhoHuySuat.XemTruoc> cacSuat) {}

    @Transactional(readOnly = true)
    public SuCo xemSuCo(long phong, String taiKhoan) {
        yeuCauQuanTri(taiKhoan);
        var luc = hienTai();
        boolean ngung = khoDuLieu.dangSuCo(phong);
        return new SuCo(ngung, ngung ? khoDuLieu.suatQuaGioCoVe(phong, luc) : List.of(),
            khoDuLieu.suatAnhHuong(phong, luc).stream()
            .map(ma -> huySuat.xemTruoc(ma, taiKhoan)).toList());
    }

    @Transactional(propagation = org.springframework.transaction.annotation.Propagation.REQUIRES_NEW)
    public void tamNgung(long phong, String lyDo, boolean xacNhan, String taiKhoan) {
        long nguoi = yeuCauQuanTri(taiKhoan);
        if (!xacNhan || lyDo == null || lyDo.isBlank() || lyDo.length() > 500)
            throw loiXungDot("Cần lý do và xác nhận tạm ngừng.");
        var cu = yeuCauPhong(phong);
        if (khoDuLieu.dangSuCo(phong)) return;
        if (!"HOAT_DONG".equals(cu.trangThai())) throw loiXungDot("Phòng không hoạt động.");
        khoDuLieu.doiTrangThai(phong, nguoi, hienTai(), true, lyDo.strip());
    }

    @Transactional
    public void moLai(long phong, boolean xacNhan, List<Long> daDoiChieu, String taiKhoan) {
        long nguoi = yeuCauQuanTri(taiKhoan);
        var cu = yeuCauPhong(phong);
        if (!xacNhan || !"NGUNG_HOAT_DONG".equals(cu.trangThai()) || !khoDuLieu.dangSuCo(phong))
            throw loiXungDot("Cần xác nhận phòng gặp sự cố đã đủ điều kiện phục vụ.");
        var luc = hienTai();
        if (khoDuLieu.coSuatDangChieu(phong, luc))
            throw loiXungDot("Có suất đang trong giờ chiếu. Cần đối chiếu và xử lý trước khi mở lại phòng.");
        var quaGio = khoDuLieu.suatQuaGioCoVe(phong, luc);
        if (!quaGio.equals(daDoiChieu))
            throw loiXungDot("Cần đối chiếu các suất đã hết giờ trong thời gian tạm ngừng trước khi mở lại.");
        khoDuLieu.doiTrangThai(phong, nguoi, luc, false, "Đã xác nhận đủ điều kiện phục vụ" +
            (quaGio.isEmpty() ? "" : ". Đã đối chiếu thủ công " + quaGio.size() + " suất quá giờ có vé."));
    }

    public List<KetQua> dungCacSuat(long phong, List<Long> cacSuat, String lyDo, String taiKhoan) {
        yeuCauQuanTri(taiKhoan);
        return cacSuat.stream().distinct().map(ma -> {
            try {
                huySuat.dungTrongPhong(phong, ma, lyDo, taiKhoan);
                return new KetQua(ma, true, "Đã hủy");
            } catch (ResponseStatusException loi) {
                return new KetQua(ma, false, loi.getReason());
            } catch (RuntimeException loi) {
                return new KetQua(ma, false, "Chưa hoàn tất. Kiểm tra lại suất trước khi thử lại.");
            }
        }).toList();
    }

    private long yeuCauQuanTri(String thuDienTu) {
        var nguoi = dichVuNguoiDung.layTaiKhoanHoatDong(thuDienTu);
        if (
            !"QUAN_TRI".equals(nguoi.vaiTro())
        ) throw new ResponseStatusException(
            HttpStatus.FORBIDDEN,
            "Chỉ quản trị được quản lý phòng và ghế."
        );
        return nguoi.maSo();
    }

    private Phong yeuCauPhong(long maSo) {
        Phong phong = khoDuLieu.khoaPhong(maSo);
        if (phong == null) throw new ResponseStatusException(
            HttpStatus.NOT_FOUND,
            "Không tìm thấy phòng chiếu."
        );
        return phong;
    }

    private LocalDateTime hienTai() {
        return LocalDateTime.now(dongHo.withZone(ZoneId.of("Asia/Ho_Chi_Minh")));
    }

    private ResponseStatusException loiXungDot(String thongDiep) {
        return new ResponseStatusException(HttpStatus.CONFLICT, thongDiep);
    }
}
