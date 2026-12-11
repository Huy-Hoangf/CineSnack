package com.cinesnack.catalog.service;

import com.cinesnack.account.service.UserService;
import com.cinesnack.catalog.dto.TheaterPolicy;
import com.cinesnack.catalog.repository.TheaterPolicyRepository;
import java.time.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class TheaterPolicyService {
    private final TheaterPolicyRepository khoDuLieu;
    private final UserService dichVuNguoiDung;
    public TheaterPolicyService(TheaterPolicyRepository khoDuLieu, UserService dichVuNguoiDung) { this.khoDuLieu=khoDuLieu; this.dichVuNguoiDung=dichVuNguoiDung; }
    @Transactional(readOnly=true)
    public TheaterPolicy.RoomPricing pricing(long roomId, String email) {
        yeuCauQuanTri(email);
        if (!khoDuLieu.phongTonTai(roomId)) throw new ResponseStatusException(HttpStatus.NOT_FOUND,"Không tìm thấy phòng.");
        return yeuCauBangGia(roomId);
    }
    @Transactional
    public TheaterPolicy.RoomPricing luuBangGia(long roomId, TheaterPolicy.RoomPricing pricing, String email) {
        yeuCauQuanTri(email);
        if (!khoDuLieu.khoaPhong(roomId)) throw new ResponseStatusException(HttpStatus.NOT_FOUND,"Không tìm thấy phòng.");
        khoDuLieu.luuBangGia(roomId,pricing);
        return pricing;
    }
    @Transactional(readOnly=true)
    public TheaterPolicy.Settings chinhSach(String email) { yeuCauQuanTri(email); return chinhSachHienTai(); }
    @Transactional
    public TheaterPolicy.Settings luuChinhSach(TheaterPolicy.Settings chinhSach, String email) {
        yeuCauQuanTri(email); khoDuLieu.luuChinhSach(chinhSach); return chinhSach;
    }
    @Transactional(readOnly=true)
    public TheaterPolicy.Settings chinhSachHienTai() { return khoDuLieu.chinhSach(); }
    // Called only when an administrator explicitly saves a POLICY show; the show snapshots these values.
    public TheaterPolicy.ShowPrices giaChoSuatChieu(long roomId, OffsetDateTime startsAt) {
        var p = yeuCauBangGia(roomId);
        var day = startsAt.atZoneSameInstant(ZoneId.of("Asia/Ho_Chi_Minh")).getDayOfWeek();
        boolean weekend = day == DayOfWeek.SATURDAY || day == DayOfWeek.SUNDAY;
        return new TheaterPolicy.ShowPrices(weekend ? p.weekendRegular() : p.weekdayRegular(), weekend ? p.weekendVip() : p.weekdayVip());
    }
    private TheaterPolicy.RoomPricing yeuCauBangGia(long roomId) {
        var p=khoDuLieu.pricing(roomId);
        if(p==null) throw new ResponseStatusException(HttpStatus.CONFLICT,"Phòng chưa có bảng giá. Hãy cấu hình trước khi lấy giá theo chính sách.");
        return p;
    }
    private void yeuCauQuanTri(String email) {
        if(!"QUAN_TRI".equals(dichVuNguoiDung.layTaiKhoanHoatDong(email).vaiTro()))
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,"Chỉ quản trị được cấu hình giá và chính sách rạp.");
    }
}
