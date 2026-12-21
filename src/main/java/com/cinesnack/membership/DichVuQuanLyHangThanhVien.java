package com.cinesnack.membership;

import com.cinesnack.account.entity.NguoiDung;
import com.cinesnack.account.service.DichVuNguoiDung;
import com.cinesnack.common.repository.KhoNhatKyQuanTri;
import java.math.BigDecimal;
import java.time.*;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;

@Service
public class DichVuQuanLyHangThanhVien {
    private final KhoHangThanhVien kho;
    private final DichVuNguoiDung taiKhoan;
    private final KhoNhatKyQuanTri nhatKy;
    private final Clock dongHo;
    public DichVuQuanLyHangThanhVien(KhoHangThanhVien kho,DichVuNguoiDung taiKhoan,KhoNhatKyQuanTri nhatKy,Clock dongHo) {
        this.kho=kho;this.taiKhoan=taiKhoan;this.nhatKy=nhatKy;this.dongHo=dongHo;
    }
    private NguoiDung quanTri(String thuDienTu) {
        var nguoiDung=taiKhoan.layTaiKhoanHoatDong(thuDienTu);
        if(!"QUAN_TRI".equals(nguoiDung.vaiTro()))throw new ResponseStatusException(HttpStatus.FORBIDDEN,"Chỉ quản trị được cấu hình hạng thành viên.");
        return nguoiDung;
    }
    @Transactional(readOnly=true)
    public List<KhoHangThanhVien.Hang> danhSach(String thuDienTu) { quanTri(thuDienTu);return kho.danhSach(); }
    @Transactional
    public void capNhat(String maHang,KhoHangThanhVien.CauHinh cauHinh,String thuDienTu) {
        var nguoiDung=quanTri(thuDienTu);
        var cacHang=kho.khoaDanhSach();
        int viTri=-1;
        for(int i=0;i<cacHang.size();i++)if(cacHang.get(i).maHang().equals(maHang))viTri=i;
        if(viTri<0)throw new ResponseStatusException(HttpStatus.NOT_FOUND,"Không tìm thấy hạng thành viên.");
        if(cauHinh.tenHang()==null||cauHinh.tenHang().isBlank()||cauHinh.tenHang().trim().length()>50
            ||cauHinh.chiTieuToiThieu()==null||cauHinh.phanTramGiam()==null||cauHinh.giamToiDa()==null)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Nhập đầy đủ cấu hình hạng thành viên hợp lệ.");
        var mucGiam=cauHinh.giamToiDa();
        if(mucGiam.signum()<0||mucGiam.stripTrailingZeros().scale()>0||mucGiam.compareTo(new BigDecimal("9999999999"))>0)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Mức giảm tối đa phải là số nguyên từ 0 đến 9.999.999.999 đồng.");
        var nguong=cauHinh.chiTieuToiThieu();
        if(nguong.signum()<0||nguong.scale()>2||nguong.precision()-nguong.scale()>17
            ||cauHinh.phanTramGiam().signum()<0||cauHinh.phanTramGiam().compareTo(new BigDecimal("100"))>0||cauHinh.phanTramGiam().scale()>2)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Ngưỡng chi tiêu và phần trăm giảm cần nằm trong giới hạn cho phép, tối đa hai chữ số thập phân.");
        if((viTri==0&&nguong.signum()!=0)||(viTri>0&&nguong.compareTo(cacHang.get(viTri-1).chiTieuToiThieu())<=0)
            ||(viTri+1<cacHang.size()&&nguong.compareTo(cacHang.get(viTri+1).chiTieuToiThieu())>=0))
            throw new ResponseStatusException(HttpStatus.CONFLICT,"Hạng đầu tiên cần ngưỡng 0; ngưỡng các hạng phải tăng theo thứ tự hiện có.");
        var cu=cacHang.get(viTri);
        if(cu.tenHang().equals(cauHinh.tenHang().trim())&&cu.chiTieuToiThieu().compareTo(nguong)==0
            &&cu.phanTramGiam().compareTo(cauHinh.phanTramGiam())==0&&cu.giamToiDa().compareTo(cauHinh.giamToiDa())==0)return;
        kho.capNhat(maHang,cauHinh);
        nhatKy.ghi(nguoiDung.maSo(),LocalDateTime.now(dongHo).withNano(0),"DOI_HANG_THANH_VIEN","HANG_THANH_VIEN",maHang,
            "Cấu hình cũ: "+cu+"; cấu hình mới: "+cauHinh+". Đơn đã mua giữ nguyên snapshot ưu đãi.");
    }
}
