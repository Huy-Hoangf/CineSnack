package com.cinesnack.common.service;

import com.cinesnack.account.service.DichVuNguoiDung;
import com.cinesnack.common.repository.KhoNhatKyQuanTri;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class DichVuTraCuuNhatKy {
    private final KhoNhatKyQuanTri kho;
    private final DichVuNguoiDung nguoiDung;
    public DichVuTraCuuNhatKy(KhoNhatKyQuanTri kho,DichVuNguoiDung nguoiDung) { this.kho=kho;this.nguoiDung=nguoiDung; }
    @Transactional(readOnly=true)
    public List<KhoNhatKyQuanTri.DongNhatKy> danhSach(int trang,int kichThuoc,String tim,String hanhDong,String email) {
        if(!"QUAN_TRI".equals(nguoiDung.layTaiKhoanHoatDong(email).vaiTro()))throw new ResponseStatusException(HttpStatus.FORBIDDEN,"Chỉ quản trị được xem nhật ký.");
        return kho.danhSach(trang,kichThuoc,tim.trim(),hanhDong);
    }
}
