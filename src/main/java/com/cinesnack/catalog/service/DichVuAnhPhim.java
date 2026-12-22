package com.cinesnack.catalog.service;

import com.cinesnack.catalog.dto.DanhMuc;
import com.cinesnack.catalog.dto.DanhMucQuanTri;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;

@Service
public class DichVuAnhPhim {

    private final DichVuQuanLyDanhMuc danhMuc;
    private final DichVuAnhDanhMuc posters;

    public DichVuAnhPhim(DichVuQuanLyDanhMuc danhMuc, DichVuAnhDanhMuc posters) {
        this.danhMuc = danhMuc;
        this.posters = posters;
    }

    @Transactional
    public DanhMuc.Phim luuAnhPhim(
        Long maSo,
        DanhMucQuanTri.YeuCauPhim yeuCau,
        MultipartFile poster,
        String thuDienTu
    ) {
        danhMuc.kiemTraQuyenQuanTri(thuDienTu);
        String duongDanAnh = yeuCau.duongDanAnh();
        if (poster != null) {
            duongDanAnh = posters.luu(poster);
            String daTaiLen = duongDanAnh;
            try {
                TransactionSynchronizationManager.registerSynchronization(
                    new TransactionSynchronization() {
                        @Override
                        public void afterCompletion(int trangThai) {
                            if (trangThai == STATUS_ROLLED_BACK) posters.xoaAnhMoi(daTaiLen);
                        }
                    }
                );
            } catch (RuntimeException ex) {
                posters.xoaAnhMoi(daTaiLen);
                throw ex;
            }
        }
        var daCapNhat = new DanhMucQuanTri.YeuCauPhim(
            yeuCau.ten(),
            yeuCau.theLoai(),
            yeuCau.moTa(),
            yeuCau.dienVien(),
            yeuCau.thoiLuong(),
            yeuCau.phanLoaiDoTuoi(),
            duongDanAnh,
            yeuCau.trangThai(),
            yeuCau.daoDien(),
            yeuCau.duongDanTrailer(),
            yeuCau.dinhDang()
        );
        return danhMuc.luuPhim(maSo, daCapNhat, thuDienTu);
    }
}
