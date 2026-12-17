package com.cinesnack.catalog.service;

import com.cinesnack.catalog.dto.DanhMuc;
import com.cinesnack.catalog.repository.KhoDanhMuc;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class DichVuDanhMuc {

    private final KhoDanhMuc kho;
    private final Clock dongHo;

    public DichVuDanhMuc(KhoDanhMuc kho, Clock dongHo) {
        this.kho = kho;
        this.dongHo = dongHo;
    }

    public List<DanhMuc.Phim> layPhim(String tu, String trangThai, int trang, int soLuong) {
        return kho.layPhim(tu, trangThai, trang, soLuong);
    }

    public DanhMuc.Phim layPhimTheoMa(long maPhim) {
        var phim = kho.timPhim(maPhim);
        if (phim == null) throw new ResponseStatusException(
            HttpStatus.NOT_FOUND,
            "Không tìm thấy phim"
        );
        return phim;
    }

    public List<DanhMuc.SuatChieu> laySuat(Long maPhim) {
        return kho.laySuat(maPhim, LocalDateTime.now(dongHo));
    }

    public List<DanhMuc.Ghe> layGhe(long maSuat) {
        var ds = kho.layGhe(maSuat, LocalDateTime.now(dongHo));
        if (ds.isEmpty()) throw new ResponseStatusException(
            HttpStatus.NOT_FOUND,
            "Không tìm thấy suất chiếu hoặc ghế"
        );
        return ds;
    }

    public DanhMuc.BapNuoc layBapNuoc() {
        return kho.layBapNuoc();
    }
}
