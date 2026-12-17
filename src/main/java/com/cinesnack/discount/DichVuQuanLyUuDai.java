package com.cinesnack.discount;

import com.cinesnack.account.service.DichVuNguoiDung;
import com.cinesnack.common.repository.KhoNhatKyQuanTri;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class DichVuQuanLyUuDai {

    private final KhoUuDai kho;
    private final DichVuNguoiDung nguoiDung;
    private final KhoNhatKyQuanTri nhatKy;
    private final Clock dongHo;

    public DichVuQuanLyUuDai(
        KhoUuDai kho,
        DichVuNguoiDung nguoiDung,
        KhoNhatKyQuanTri nhatKy,
        Clock dongHo
    ) {
        this.kho = kho;
        this.nguoiDung = nguoiDung;
        this.nhatKy = nhatKy;
        this.dongHo = dongHo;
    }

    private long quanTri(String thuDienTu) {
        var taiKhoan = nguoiDung.layTaiKhoanHoatDong(thuDienTu);
        if (!"QUAN_TRI".equals(taiKhoan.vaiTro())) throw new ResponseStatusException(
            HttpStatus.FORBIDDEN,
            "Chỉ quản trị được quản lý ưu đãi."
        );
        return taiKhoan.maSo();
    }

    @Transactional(readOnly = true)
    public List<KhoUuDai.MucUuDai> danhSach(String thuDienTu) {
        quanTri(thuDienTu);
        return kho.danhSach(LocalDateTime.now(dongHo));
    }

    @Transactional
    public void tao(KhoUuDai.CauHinh cauHinh, String thuDienTu) {
        long ma = quanTri(thuDienTu);
        kho.taoMaGiamGia(cauHinh);
        nhatKy.ghi(
            ma,
            LocalDateTime.now(dongHo).withNano(0),
            "TAO_UU_DAI",
            "MA_GIAM_GIA",
            cauHinh.ma(),
            "Tạo mã giảm giá và cấu hình điều kiện sử dụng."
        );
    }

    @Transactional
    public void tamDung(String maUuDai, String thuDienTu) {
        long ma = quanTri(thuDienTu);
        if (
            maUuDai == null || !maUuDai.matches("[A-Za-z0-9_-]{1,32}")
        ) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Mã ưu đãi không hợp lệ.");
        kho.tamDungMaGiamGia(maUuDai);
        nhatKy.ghi(
            ma,
            LocalDateTime.now(dongHo).withNano(0),
            "TAM_DUNG_UU_DAI",
            "MA_GIAM_GIA",
            maUuDai,
            "Ngừng áp dụng mã giảm giá."
        );
    }
}
