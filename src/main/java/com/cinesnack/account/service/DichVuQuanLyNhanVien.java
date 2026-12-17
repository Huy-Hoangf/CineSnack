package com.cinesnack.account.service;

import com.cinesnack.account.dto.TaiKhoanNhanVien;
import com.cinesnack.account.repository.KhoQuanLyNhanVien;
import com.cinesnack.common.repository.KhoNhatKyQuanTri;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Locale;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class DichVuQuanLyNhanVien {
    private final KhoQuanLyNhanVien kho;
    private final DichVuNguoiDung nguoiDung;
    private final PasswordEncoder maHoa;
    private final KhoNhatKyQuanTri nhatKy;
    private final Clock dongHo;
    public DichVuQuanLyNhanVien(KhoQuanLyNhanVien kho,DichVuNguoiDung nguoiDung,PasswordEncoder maHoa,KhoNhatKyQuanTri nhatKy,Clock dongHo) {
        this.kho=kho;this.nguoiDung=nguoiDung;this.maHoa=maHoa;this.nhatKy=nhatKy;this.dongHo=dongHo;
    }
    @Transactional
    public TaiKhoanNhanVien tao(String hoTen,String email,String matKhau,String vaiTro,String emailQuanTri) {
        var quanTri=nguoiDung.layTaiKhoanHoatDong(emailQuanTri);
        if(!"QUAN_TRI".equals(quanTri.vaiTro()))throw new ResponseStatusException(HttpStatus.FORBIDDEN,"Chỉ quản trị được tạo tài khoản vận hành.");
        if(hoTen==null||hoTen.isBlank()||hoTen.trim().length()>100||email==null||email.isBlank()||email.length()>150
            ||matKhau==null||matKhau.isBlank()||matKhau.length()<8||matKhau.getBytes(StandardCharsets.UTF_8).length>72
            ||!java.util.Set.of("NHAN_VIEN","QUAN_TRI").contains(vaiTro==null?"":vaiTro))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Thông tin tài khoản chưa hợp lệ; mật khẩu cần ít nhất 8 ký tự và tối đa 72 byte UTF-8.");
        String thuDienTu=email.trim().toLowerCase(Locale.ROOT);
        try { kho.taoNhanVien(hoTen.trim(),thuDienTu,maHoa.encode(matKhau),vaiTro); }
        catch(DataIntegrityViolationException loi) { throw new ResponseStatusException(HttpStatus.CONFLICT,"Email đã được sử dụng."); }
        var daTao=kho.timTheoThuDienTu(thuDienTu);
        if(daTao==null)throw new IllegalStateException("Không đọc được tài khoản vừa tạo.");
        nhatKy.ghi(quanTri.maSo(),LocalDateTime.now(dongHo).withNano(0),"TAO_TAI_KHOAN_VAN_HANH","NGUOI_DUNG",Long.toString(daTao.maSo()),"Tạo tài khoản với vai trò "+vaiTro+".");
        return daTao;
    }
}
