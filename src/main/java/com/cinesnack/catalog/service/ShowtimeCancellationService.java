package com.cinesnack.catalog.service;

import com.cinesnack.account.service.UserService;
import com.cinesnack.booking.repository.OrderRepository;
import com.cinesnack.catalog.repository.ShowtimeCancellationRepository;
import java.time.Clock;
import java.time.LocalDateTime;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class ShowtimeCancellationService {
    private final ShowtimeCancellationRepository kho;
    private final OrderRepository don;
    private final UserService dichVuNguoiDung;
    private final Clock dongHo;
    public ShowtimeCancellationService(ShowtimeCancellationRepository kho,OrderRepository don,UserService dichVuNguoiDung,Clock dongHo) {
        this.kho=kho;this.don=don;this.dichVuNguoiDung=dichVuNguoiDung;this.dongHo=dongHo;
    }
    private long quanTri(String email) {
        var nguoiDung=dichVuNguoiDung.layTaiKhoanHoatDong(email);
        if(!"QUAN_TRI".equals(nguoiDung.vaiTro())) throw new ResponseStatusException(HttpStatus.FORBIDDEN,"Chỉ quản trị được hủy suất chiếu.");
        return nguoiDung.maSo();
    }
    @Transactional(readOnly=true)
    public ShowtimeCancellationRepository.Preview xemTruoc(long maSuat,String email) {
        quanTri(email);return yeuCauSuat(maSuat);
    }
    private ShowtimeCancellationRepository.Preview yeuCauSuat(long maSuat) {
        var suat=kho.xemTruoc(maSuat);
        if(suat==null)throw new ResponseStatusException(HttpStatus.NOT_FOUND,"Không tìm thấy suất chiếu.");
        return suat;
    }
    @Transactional
    public ShowtimeCancellationRepository.Preview huy(long maSuat,String lyDo,boolean xacNhan,String email) {
        long maQuanTri=quanTri(email);
        if(!xacNhan||lyDo==null||lyDo.isBlank()||lyDo.trim().length()>500)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Cần lý do và xác nhận hủy suất chiếu.");
        // Same order→show lock direction as payment. After taking the show lock,
        // detect an order created during discovery and roll back instead of reversing locks.
        var cacMa=kho.maDonAnhHuong(maSuat);
        for(var ma:cacMa)don.timVaKhoa(ma);
        if(!kho.khoaSuat(maSuat))throw new ResponseStatusException(HttpStatus.NOT_FOUND,"Không tìm thấy suất chiếu.");
        if(!cacMa.equals(kho.maDonAnhHuong(maSuat)))throw new ResponseStatusException(HttpStatus.CONFLICT,"Có đơn mới vừa tạo; hãy xem lại ảnh hưởng trước khi hủy.");
        kho.khoaVe(maSuat);
        var suat=yeuCauSuat(maSuat);
        if(suat.cancellationRecorded())return suat;
        var hienTai=LocalDateTime.now(dongHo).withNano(0);
        if(!suat.startsAt().isAfter(hienTai)||suat.checkedTickets()>0||!"SAP_CHIEU".equals(suat.status()))
            throw new ResponseStatusException(HttpStatus.CONFLICT,"Chỉ hủy suất chưa bắt đầu và chưa có vé đã soát; trường hợp khác cần xử lý ngoại lệ thủ công.");
        if(kho.coDonChuaTraHonHop(maSuat))throw new ResponseStatusException(HttpStatus.CONFLICT,"Có đơn chưa trả tiền thuộc nhiều suất; cần xử lý thủ công để giữ đúng giảm giá và phần không bị ảnh hưởng.");
        kho.ghiNhanHuy(maSuat,maQuanTri,lyDo.trim(),hienTai);
        kho.taoYeuCauHoan(maSuat);
        kho.voHieuHoaVeVaDonChuaTra(maSuat);
        return yeuCauSuat(maSuat);
    }
}
