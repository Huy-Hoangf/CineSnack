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

    public DichVuQuanLyPhong(
        KhoQuanLyPhong khoDuLieu,
        DichVuNguoiDung dichVuNguoiDung,
        Clock dongHo
    ) {
        this.khoDuLieu = khoDuLieu;
        this.dichVuNguoiDung = dichVuNguoiDung;
        this.dongHo = dongHo;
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
        if (khoDuLieu.coSuatChieuSapToi(phong, hienTai())) throw loiXungDot(
            "Phòng còn lịch chiếu; chưa thể thiết lập lại ghế."
        );
        var soDo = yeuCau.layout();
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
                    int keBen = cot ^ 1; // A1–A2, A3–A4, … như khi đặt vé
                    if (keBen >= hang.size() || !"COUPLE".equals(hang.get(keBen))) {
                        throw loiXungDot("Ghế Couple phải đủ cặp 1–2, 3–4… trong cùng hàng.");
                    }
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
        String partnerCode = QuanLyPhong.maGheGhepCap(ghe.ma());
        Ghe partner = khoDuLieu
            .dsGhe(phong)
            .stream()
            .filter(other -> other.ma().equals(partnerCode))
            .findFirst()
            .orElse(null);
        if (partner == null) throw loiXungDot("Cần có ghế liền kề để tạo cặp Couple.");
        if (
            ghe.loai().equals(yeuCau.loai()) &&
            ghe.trangThai().equals(yeuCau.trangThai()) &&
            partner.loai().equals(yeuCau.loai()) &&
            partner.trangThai().equals(yeuCau.trangThai())
        ) return ghe;
        if (khoDuLieu.gheCoVe(ghe.maSo()) || khoDuLieu.gheCoVe(partner.maSo())) {
            throw loiXungDot("Cặp ghế có lịch sử vé; không thể thay đổi.");
        }
        if (khoDuLieu.coSuatChieuSapToi(phong, hienTai())) {
            throw loiXungDot("Phòng còn lịch chiếu; chưa thể thay đổi cặp ghế.");
        }
        khoDuLieu.capNhatGhe(phong, ghe.maSo(), yeuCau);
        khoDuLieu.capNhatGhe(
            phong,
            partner.maSo(),
            new YeuCauGhe(partner.ma(), yeuCau.loai(), yeuCau.trangThai())
        );
        return new Ghe(ghe.maSo(), yeuCau.ma(), yeuCau.loai(), yeuCau.trangThai());
    }

    private void yeuCauQuanTri(String thuDienTu) {
        if (
            !"QUAN_TRI".equals(dichVuNguoiDung.layTaiKhoanHoatDong(thuDienTu).vaiTro())
        ) throw new ResponseStatusException(
            HttpStatus.FORBIDDEN,
            "Chỉ quản trị được quản lý phòng và ghế."
        );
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
