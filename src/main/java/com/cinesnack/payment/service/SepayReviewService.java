package com.cinesnack.payment.service;

import com.cinesnack.account.service.UserService;
import com.cinesnack.payment.repository.SepayReviewRepository;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

@Service
public class SepayReviewService {
    public record KetQua(String status, String note, String reference, BigDecimal amount, boolean confirmed,String evidenceId) {
        public KetQua(String status,String note,String reference,BigDecimal amount,boolean confirmed) { this(status,note,reference,amount,confirmed,null); }
    }
    private final SepayReviewRepository kho;
    private final UserService nguoiDung;
    private final Clock dongHo;
    private final com.cinesnack.payment.repository.KhoChungTuGiaoDich chungTu;
    private final com.cinesnack.payment.repository.KhoHoanTien hoanTien;
    public SepayReviewService(SepayReviewRepository kho, UserService nguoiDung, Clock dongHo,
        com.cinesnack.payment.repository.KhoChungTuGiaoDich chungTu,com.cinesnack.payment.repository.KhoHoanTien hoanTien) {
        this.kho = kho; this.nguoiDung = nguoiDung; this.dongHo = dongHo;
        this.chungTu=chungTu; this.hoanTien=hoanTien;
    }
    private long quanTri(String email) {
        var taiKhoan = nguoiDung.layTaiKhoanHoatDong(email);
        if (!"QUAN_TRI".equals(taiKhoan.vaiTro())) throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        return taiKhoan.maSo();
    }
    @Transactional(readOnly = true)
    public List<SepayReviewRepository.DongDoiSoat> danhSach(int page, int size, String q, String status, String reason, String email) {
        quanTri(email);
        return kho.danhSach(page, size, q.trim(), status, reason);
    }
    @Transactional
    public void xuLy(long id, KetQua ketQua, String email) {
        long maNguoiDung = quanTri(email);
        if (ketQua == null || !ketQua.confirmed() || ketQua.note() == null || ketQua.note().isBlank()
            || ketQua.note().length() > 500 || !List.of("DA_XU_LY", "DA_HOAN_TIEN").contains(ketQua.status() == null ? "" : ketQua.status()))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Vui lòng xác nhận kết quả và nhập ghi chú hợp lệ");
        boolean hoanTien = "DA_HOAN_TIEN".equals(ketQua.status());
        if (hoanTien && (ketQua.reference() == null || ketQua.reference().isBlank() || ketQua.reference().length() > 100
            || ketQua.amount() == null || ketQua.amount().signum() <= 0 || ketQua.amount().stripTrailingZeros().scale() > 0))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Cần số tiền VND và mã tham chiếu hoàn tiền thực tế");
        if (!hoanTien && (ketQua.amount() != null || ketQua.reference() != null || ketQua.evidenceId()!=null))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Chỉ nhập thông tin hoàn khi đã hoàn tiền");
        var hienTai=LocalDateTime.now(dongHo).withNano(0);
        if(hoanTien) {
            if(ketQua.evidenceId()==null || !ketQua.evidenceId().matches("[a-f0-9-]{36}"))
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Cần chứng từ hoàn tiền thực tế đã tải lên.");
            var dong=kho.layVaKhoa(id);
            if("CHO_XU_LY".equals(dong.get("trang_thai_xu_ly"))) {
                var tep=chungTu.tim(ketQua.evidenceId(),true);
                if(tep==null || tep.nguoiTaiLen()!=maNguoiDung) throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Chứng từ phải do Admin đang xác minh tải lên.");
                if(chungTu.daSuDung(tep.ma()) || this.hoanTien.daDungThamChieu(ketQua.reference().trim()))
                    throw new ResponseStatusException(HttpStatus.CONFLICT,"Chứng từ hoặc tham chiếu hoàn đã được sử dụng.");
                this.hoanTien.luuChiTra(ketQua.reference().trim(),null,id,tep.ma(),ketQua.amount(),maNguoiDung,hienTai);
            }
        }
        kho.xuLy(id, ketQua, maNguoiDung, hienTai);
    }

    @Transactional(readOnly=true)
    public SepayReviewRepository.ChiTiet chiTiet(long ma,String email) {
        quanTri(email);
        return kho.chiTiet(ma);
    }
}
