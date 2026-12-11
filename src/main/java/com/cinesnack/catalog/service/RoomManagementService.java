package com.cinesnack.catalog.service;

import com.cinesnack.account.service.UserService;
import com.cinesnack.catalog.dto.RoomManagement;
import com.cinesnack.catalog.dto.RoomManagement.*;
import com.cinesnack.catalog.repository.RoomManagementRepository;
import java.time.*;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class RoomManagementService {

    private final RoomManagementRepository khoDuLieu;
    private final UserService dichVuNguoiDung;
    private final Clock dongHo;

    public RoomManagementService(
        RoomManagementRepository khoDuLieu,
        UserService dichVuNguoiDung,
        Clock dongHo
    ) {
        this.khoDuLieu = khoDuLieu;
        this.dichVuNguoiDung = dichVuNguoiDung;
        this.dongHo = dongHo;
    }

    @Transactional(readOnly = true)
    public List<Room> dsPhong(int page, int size, String email) {
        yeuCauQuanTri(email);
        return khoDuLieu.dsPhong(page, size);
    }

    @Transactional(readOnly = true)
    public List<Room> phongDaLuuTru(int page, int size, String email) {
        yeuCauQuanTri(email);
        return khoDuLieu.phongDaLuuTru(page, size);
    }

    @Transactional
    public void khoiPhucPhong(long id, String email) {
        yeuCauQuanTri(email);
        if (khoDuLieu.khoiPhucPhong(id) != 1) throw new ResponseStatusException(
            HttpStatus.NOT_FOUND,
            "Không tìm thấy phòng đã lưu trữ."
        );
    }

    @Transactional
    public long luuPhong(Long id, RoomRequest yeuCau, String email) {
        yeuCauQuanTri(email);
        if (id == null) return khoDuLieu.themPhong(yeuCau);
        Room old = yeuCauPhong(id);
        if (!old.type().equalsIgnoreCase(yeuCau.type().trim()) && khoDuLieu.coSuatChieuSapToi(id, hienTai())) {
            throw loiXungDot("Phòng còn lịch chiếu chưa kết thúc; chưa thể đổi định dạng phòng.");
        }
        if (
            !"HOAT_DONG".equals(yeuCau.status()) &&
            khoDuLieu.coSuatChieuSapToi(id, hienTai())
        ) throw loiXungDot(
            "Phòng còn lịch chiếu chưa kết thúc; chưa thể ngừng hoạt động."
        );
        if (
            (!old.name().equals(yeuCau.name().trim()) ||
                !old.type().equals(yeuCau.type().trim())) &&
            khoDuLieu.phongCoVe(id)
        ) throw loiXungDot(
            "Phòng đã có lịch sử vé; không thể đổi tên hoặc loại phòng."
        );
        khoDuLieu.capNhatPhong(id, yeuCau);
        return id;
    }

    @Transactional
    public void xoaPhong(long id, String email) {
        yeuCauQuanTri(email);
        yeuCauPhong(id);
        if (khoDuLieu.coSuatChieuSapToi(id, hienTai())) throw loiXungDot(
            "Phòng còn lịch chiếu chưa kết thúc; chưa thể xóa."
        );
        if (khoDuLieu.phongCoSuatChieu(id)) khoDuLieu.luuTruPhong(id);
        else {
            khoDuLieu.xoaGhe(id);
            khoDuLieu.xoaPhong(id);
        }
    }

    @Transactional(readOnly = true)
    public List<Seat> dsGhe(long room, String email) {
        yeuCauQuanTri(email);
        return khoDuLieu.dsGhe(room);
    }

    @Transactional
    public List<Seat> taoSoDoGhe(long room, SetupRequest yeuCau, String email) {
        yeuCauQuanTri(email);
        Room current = yeuCauPhong(room);
        if (!"HOAT_DONG".equals(current.status())) throw loiXungDot(
            "Hãy bật hoạt động phòng trước khi thiết lập ghế."
        );
        if (khoDuLieu.demGhe(room) > 0) throw loiXungDot(
            "Phòng đã có sơ đồ ghế; hãy sửa từng ghế để giữ nguyên dữ liệu."
        );
        if (khoDuLieu.coSuatChieuSapToi(room, hienTai())) throw loiXungDot(
            "Phòng còn lịch chiếu; chưa thể thiết lập lại ghế."
        );
        if ("COUPLE".equals(yeuCau.type()) && yeuCau.columns() % 2 != 0) {
            throw loiXungDot("Sơ đồ ghế Couple cần số ghế chẵn trên mỗi hàng.");
        }
        for (int row = 0; row < yeuCau.rows(); row++) for (
            int col = 1;
            col <= yeuCau.columns();
            col++
        ) khoDuLieu.themGhe(
            room,
            String.valueOf((char) ('A' + row)) + col,
            yeuCau.type()
        );
        return khoDuLieu.dsGhe(room);
    }

    @Transactional
    public Seat luuGhe(
        long room,
        long id,
        SeatRequest yeuCau,
        String email
    ) {
        yeuCauQuanTri(email);
        yeuCauPhong(room);
        Seat old = khoDuLieu.timGhe(room, id);
        if (old == null) throw new ResponseStatusException(
            HttpStatus.NOT_FOUND,
            "Không tìm thấy ghế trong phòng."
        );
        if ("COUPLE".equals(old.type()) || "COUPLE".equals(yeuCau.type())) {
            return luuCapGhe(room, old, yeuCau);
        }
        if (
            !old.code().equals(yeuCau.code()) ||
            !old.type().equals(yeuCau.type()) ||
            !old.status().equals(yeuCau.status())
        ) {
            if (khoDuLieu.gheCoVe(id)) throw loiXungDot(
                "Ghế đã có lịch sử vé; không thể thay đổi."
            );
            if (khoDuLieu.coSuatChieuSapToi(room, hienTai())) throw loiXungDot(
                "Phòng còn lịch chiếu; chưa thể thay đổi ghế."
            );
        }
        khoDuLieu.capNhatGhe(room, id, yeuCau);
        return new Seat(id, yeuCau.code(), yeuCau.type(), yeuCau.status());
    }

    private Seat luuCapGhe(long room, Seat seat, SeatRequest yeuCau) {
        if (!seat.code().equals(yeuCau.code())) {
            throw loiXungDot("Giữ nguyên mã ghế khi thiết lập hoặc thay đổi cặp Couple.");
        }
        String partnerCode = RoomManagement.maGheGhepCap(seat.code());
        Seat partner = khoDuLieu.dsGhe(room).stream()
            .filter(other -> other.code().equals(partnerCode))
            .findFirst().orElse(null);
        if (partner == null) throw loiXungDot("Cần có ghế liền kề để tạo cặp Couple.");
        if (seat.type().equals(yeuCau.type()) && seat.status().equals(yeuCau.status())
            && partner.type().equals(yeuCau.type()) && partner.status().equals(yeuCau.status())) return seat;
        if (khoDuLieu.gheCoVe(seat.id()) || khoDuLieu.gheCoVe(partner.id())) {
            throw loiXungDot("Cặp ghế có lịch sử vé; không thể thay đổi.");
        }
        if (khoDuLieu.coSuatChieuSapToi(room, hienTai())) {
            throw loiXungDot("Phòng còn lịch chiếu; chưa thể thay đổi cặp ghế.");
        }
        khoDuLieu.capNhatGhe(room, seat.id(), yeuCau);
        khoDuLieu.capNhatGhe(room, partner.id(), new SeatRequest(partner.code(), yeuCau.type(), yeuCau.status()));
        return new Seat(seat.id(), yeuCau.code(), yeuCau.type(), yeuCau.status());
    }

    private void yeuCauQuanTri(String email) {
        if (
            !"QUAN_TRI".equals(dichVuNguoiDung.layTaiKhoanHoatDong(email).vaiTro())
        ) throw new ResponseStatusException(
            HttpStatus.FORBIDDEN,
            "Chỉ quản trị được quản lý phòng và ghế."
        );
    }

    private Room yeuCauPhong(long id) {
        Room room = khoDuLieu.khoaPhong(id);
        if (room == null) throw new ResponseStatusException(
            HttpStatus.NOT_FOUND,
            "Không tìm thấy phòng chiếu."
        );
        return room;
    }

    private LocalDateTime hienTai() {
        return LocalDateTime.now(dongHo.withZone(ZoneId.of("Asia/Ho_Chi_Minh")));
    }

    private ResponseStatusException loiXungDot(String message) {
        return new ResponseStatusException(HttpStatus.CONFLICT, message);
    }
}
