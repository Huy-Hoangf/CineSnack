package com.cinesnack.catalog.service;

import com.cinesnack.account.service.UserService;
import com.cinesnack.catalog.dto.AdminCatalog;
import com.cinesnack.catalog.dto.Catalog;
import com.cinesnack.catalog.repository.AdminMovieRepository;
import com.cinesnack.catalog.repository.AdminShowtimeRepository;
import java.time.*;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.stream.IntStream;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class AdminCatalogService {

    private static final int CLEANING_MINUTES = 15;
    private static final LocalTime GIO_MO_LICH = LocalTime.of(9, 0);

    private final AdminMovieRepository dsPhim;
    private final AdminShowtimeRepository showtimes;
    private final UserService dichVuNguoiDung;
    private final Clock dongHo;
    private final TheaterPolicyService chinhSach;

    public AdminCatalogService(
        AdminMovieRepository dsPhim,
        AdminShowtimeRepository showtimes,
        UserService dichVuNguoiDung,
        Clock dongHo,
        TheaterPolicyService chinhSach
    ) {
        this.dsPhim = dsPhim;
        this.showtimes = showtimes;
        this.dichVuNguoiDung = dichVuNguoiDung;
        this.dongHo = dongHo;
        this.chinhSach = chinhSach;
    }

    @Transactional(readOnly = true)
    public List<Catalog.Movie> dsPhim(String email, int page, int size) {
        kiemTraQuyenQuanTri(email);
        return dsPhim.dsPhim(page, size);
    }

    @Transactional(readOnly = true)
    public List<Catalog.Show> dsSuatChieu(String email, int page, int size) {
        kiemTraQuyenQuanTri(email);
        return showtimes.dsSuatChieu(page, size);
    }

    @Transactional(readOnly = true)
    public List<Catalog.Show> lichChieu(String email, LocalDate date, Long roomId, String status) {
        kiemTraQuyenQuanTri(email);
        String filter = status == null ? "" : status;
        if (date == null || (roomId != null && roomId <= 0) ||
            !(filter.isEmpty() || List.of("SAP_CHIEU", "DANG_CHIEU", "DA_CHIEU", "HUY").contains(filter))) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Ngày, phòng hoặc trạng thái không hợp lệ.");
        }
        // SQL stores theater-local datetime; each requested date is a Vietnam calendar day.
        return showtimes.lichChieu(date.atStartOfDay(), date.plusDays(1).atStartOfDay(), roomId, filter);
    }

    @Transactional(readOnly = true)
    public List<AdminCatalog.Room> dsPhong(String email) {
        kiemTraQuyenQuanTri(email);
        return showtimes.dsPhong();
    }

    @Transactional
    public Catalog.Movie luuPhim(
        Long id,
        AdminCatalog.MovieRequest yeuCau,
        String email
    ) {
        kiemTraQuyenQuanTri(email);
        if (id == null) {
            if (yeuCau.format() == null) throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST, "Hãy chọn định dạng phim 2D hoặc 3D."
            );
            return dsPhim.timPhim(dsPhim.themPhim(yeuCau));
        }
        Catalog.Movie old = yeuCauPhim(id);
        boolean changesFormat = yeuCau.format() != null && !yeuCau.format().equals(old.dinhDang());
        if (dsPhim.phimCoVe(id) && (
            !Objects.equals(old.ten(), yeuCau.name().trim()) ||
            !Objects.equals(old.theLoai(), yeuCau.genre().trim()) ||
            old.soPhut() != yeuCau.duration() ||
            !Objects.equals(old.doTuoi(), yeuCau.ageRating()) ||
            !Objects.equals(old.trangThai(), yeuCau.status()) ||
            (old.dinhDang() != null && changesFormat)
        )) throw loiXungDot("Phim đã có vé; chỉ được sửa mô tả, diễn viên, poster, đạo diễn và trailer.");
        if (
            old.soPhut() != yeuCau.duration() && dsPhim.phimCoSuatChieu(id)
        ) throw loiXungDot("Phim đã có suất chiếu; không thể đổi thời lượng.");
        if (changesFormat && dsPhim.phimCoSuatToiKhacDinhDangPhong(
            id, yeuCau.format(), LocalDateTime.now(dongHo)
        )) throw loiXungDot("Phim còn suất chiếu trong phòng khác định dạng đã chọn.");
        dsPhim.capNhatPhim(id, yeuCau);
        return dsPhim.timPhim(id);
    }

    @Transactional
    public void xoaPhim(long id, String email) {
        kiemTraQuyenQuanTri(email);
        yeuCauPhim(id);
        if (dsPhim.phimCoVeChoThanhToan(id)) throw loiXungDot(
            "Phim còn vé chờ thanh toán; chưa thể ngừng chiếu."
        );
        var anhHuong = dsPhim.demVeChuaPhucVu(id, LocalDateTime.now(dongHo));
        if (anhHuong != null && anhHuong.soVe() > 0) throw loiXungDot(
            "Phim còn " + anhHuong.soSuat() + " suất với " + anhHuong.soVe()
                + " vé chưa phục vụ xong; chưa thể ngừng chiếu."
        );
        if (dsPhim.phimCoSuatChieu(id)) dsPhim.luuTruPhim(id);
        else dsPhim.xoaPhim(id);
    }

    @Transactional(readOnly = true)
    public List<AdminCatalog.KhungGioTrong> gioTrong(long maPhim, long maPhong, LocalDate ngay, String email) {
        kiemTraQuyenQuanTri(email);
        var phim = dsPhim.timPhim(maPhim);
        if (phim == null || "NGUNG_CHIEU".equals(phim.trangThai())) {
            throw loiXungDot("Phim không còn nhận lịch chiếu.");
        }
        var phong = showtimes.dsPhong().stream().filter(muc -> muc.id() == maPhong).findFirst();
        if (phong.isEmpty() || !phong.get().type().equals(phim.dinhDang()) || !showtimes.coGheHoatDong(maPhong)) {
            throw loiXungDot("Phòng cần hoạt động, đúng định dạng phim và có ghế hoạt động.");
        }
        var hienTai = LocalDateTime.now(dongHo);
        if (ngay.isBefore(hienTai.toLocalDate())) return List.of();
        if (ngay.getYear() > 9998) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Ngày chiếu không hợp lệ.");
        var moLich = ngay.atTime(GIO_MO_LICH);
        var hetNgay = ngay.plusDays(1).atStartOfDay();
        var somNhat = moLich.isAfter(hienTai) ? moLich : hienTai.truncatedTo(ChronoUnit.MINUTES).plusMinutes(1);
        var ketQua = new ArrayList<AdminCatalog.KhungGioTrong>();
        for (var suat : showtimes.lichChieu(
            moLich.minusMinutes(CLEANING_MINUTES), hetNgay.plusMinutes(CLEANING_MINUTES), maPhong, ""
        )) {
            if ("HUY".equals(suat.trangThai())) continue;
            themKhungGio(ketQua, somNhat,
                suat.batDau().toLocalDateTime().minusMinutes(CLEANING_MINUTES + phim.soPhut()));
            var sauDonPhong = suat.ketThuc().toLocalDateTime().plusMinutes(CLEANING_MINUTES);
            if (sauDonPhong.isAfter(somNhat)) somNhat = sauDonPhong;
        }
        themKhungGio(ketQua, somNhat, hetNgay.minusMinutes(phim.soPhut()));
        return ketQua;
    }

    private void themKhungGio(List<AdminCatalog.KhungGioTrong> dsKhung, LocalDateTime somNhat, LocalDateTime muonNhat) {
        if (!somNhat.isAfter(muonNhat)) {
            dsKhung.add(new AdminCatalog.KhungGioTrong(somNhat.toString(), muonNhat.toString()));
        }
    }

    @Transactional
    public List<Catalog.Show> taoNhieuSuat(List<AdminCatalog.ShowRequest> dsYeuCau, String email) {
        kiemTraQuyenQuanTri(email);
        long maPhim = dsYeuCau.get(0).movieId();
        if (dsYeuCau.stream().anyMatch(yeuCau -> yeuCau.movieId() != maPhim || !"SAP_CHIEU".equals(yeuCau.status()))) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Các dòng phải cùng phim và ở trạng thái sắp chiếu.");
        }
        var dsSuat = new Catalog.Show[dsYeuCau.size()];
        var thuTuLuu = IntStream.range(0, dsYeuCau.size()).boxed()
            .sorted(Comparator.comparingLong(viTri -> dsYeuCau.get(viTri).roomId())).toList();
        for (int viTri : thuTuLuu) {
            try {
                dsSuat[viTri] = luuSuatChieu(null, dsYeuCau.get(viTri), email);
            } catch (ResponseStatusException loi) {
                throw new ResponseStatusException(loi.getStatusCode(), "Dòng " + (viTri + 1) + ": " + loi.getReason(), loi);
            }
        }
        return List.of(dsSuat);
    }

    @Transactional
    public Catalog.Show luuSuatChieu(
        Long id,
        AdminCatalog.ShowRequest yeuCau,
        String email
    ) {
        kiemTraQuyenQuanTri(email);
        Catalog.Movie movie = yeuCauPhim(yeuCau.movieId());
        if ("NGUNG_CHIEU".equals(movie.trangThai())) throw loiXungDot(
            "Phim đã ngừng chiếu."
        );
        Catalog.Show old = null;
        if (id != null) {
            old = yeuCauSuatChieu(id);
            if (showtimes.suatChieuCoLichSuHuy(id)) throw loiXungDot(
                "Suất chiếu đã ghi nhận hủy; giữ nguyên lịch sử, không thể sửa hoặc mở bán lại."
            );
            if (showtimes.suatChieuCoVe(id)) throw loiXungDot(
                "Suất chiếu đã có lịch sử vé; không thể sửa."
            );
        }
        String roomType = showtimes.khoaLoaiPhongHoatDong(yeuCau.roomId());
        if (roomType == null) throw loiXungDot(
            "Phòng chiếu không hoạt động hoặc không tồn tại."
        );
        if ("SAP_CHIEU".equals(yeuCau.status()) && !showtimes.coGheHoatDong(yeuCau.roomId())) {
            throw loiXungDot(
                "Phòng chưa có ghế hoạt động. Hãy thiết lập ghế trước khi mở bán suất chiếu."
            );
        }
        LocalDateTime start = yeuCau
            .startsAt()
            .withOffsetSameInstant(ZoneOffset.ofHours(7))
            .toLocalDateTime()
            .truncatedTo(ChronoUnit.SECONDS);
        boolean rescheduled = old == null || old.maPhim() != yeuCau.movieId() ||
            old.maPhong() != yeuCau.roomId() || !start.equals(old.batDau().toLocalDateTime());
        LocalDateTime end = rescheduled ? start.plusMinutes(movie.soPhut()) : old.ketThuc().toLocalDateTime();
        if (
            (old == null || !start.equals(old.batDau().toLocalDateTime())) &&
            !start.isAfter(LocalDateTime.now(dongHo))
        ) throw new ResponseStatusException(
            HttpStatus.BAD_REQUEST,
            "Giờ bắt đầu mới phải ở tương lai."
        );
        boolean reactivated = old != null && "HUY".equals(old.trangThai()) && !"HUY".equals(yeuCau.status());
        if (rescheduled || reactivated) {
            if (movie.dinhDang() == null) throw loiXungDot("Hãy cập nhật định dạng 2D hoặc 3D cho phim trước khi xếp lịch.");
            if (!roomType.equals(movie.dinhDang())) throw loiXungDot(
                "Phim định dạng " + movie.dinhDang() + " phải được xếp vào phòng " + movie.dinhDang() + "."
            );
            if (!"HUY".equals(yeuCau.status()) && showtimes.trungLichChieu(
                yeuCau.roomId(), start.minusMinutes(CLEANING_MINUTES), end.plusMinutes(CLEANING_MINUTES), id == null ? 0 : id
            )) throw loiXungDot("Cần ít nhất 15 phút dọn phòng giữa hai suất chiếu trong cùng phòng.");
        }
        if ("POLICY".equals(yeuCau.pricingMode())) {
            var prices = chinhSach.giaChoSuatChieu(yeuCau.roomId(), yeuCau.startsAt());
            yeuCau = new AdminCatalog.ShowRequest(yeuCau.movieId(),yeuCau.roomId(),yeuCau.startsAt(),
                prices.regular(),prices.vip().subtract(prices.regular()),yeuCau.status(),"POLICY");
        }
        if (id == null) id = showtimes.themSuatChieu(yeuCau, start, end);
        else showtimes.capNhatSuatChieu(id, yeuCau, start, end);
        return showtimes.timSuatChieu(id);
    }

    @Transactional
    public void xoaSuatChieu(long id, String email) {
        kiemTraQuyenQuanTri(email);
        yeuCauSuatChieu(id);
        if (showtimes.suatChieuCoLichSuHuy(id)) throw loiXungDot(
            "Suất chiếu đã ghi nhận hủy; không thể xóa lịch sử."
        );
        if (showtimes.suatChieuCoVe(id)) throw loiXungDot(
            "Suất chiếu đã có lịch sử vé; không thể xóa."
        );
        showtimes.xoaSuatChieu(id);
    }

    public void kiemTraQuyenQuanTri(String email) {
        if (
            !"QUAN_TRI".equals(dichVuNguoiDung.layTaiKhoanHoatDong(email).vaiTro())
        ) throw new ResponseStatusException(
            HttpStatus.FORBIDDEN,
            "Chỉ quản trị được quản lý phim và suất chiếu."
        );
    }

    private Catalog.Movie yeuCauPhim(long id) {
        Catalog.Movie movie = dsPhim.khoaPhim(id);
        if (movie == null) throw new ResponseStatusException(
            HttpStatus.NOT_FOUND,
            "Không tìm thấy phim."
        );
        return movie;
    }

    private Catalog.Show yeuCauSuatChieu(long id) {
        Catalog.Show show = showtimes.khoaSuatChieu(id);
        if (show == null) throw new ResponseStatusException(
            HttpStatus.NOT_FOUND,
            "Không tìm thấy suất chiếu."
        );
        return show;
    }

    private ResponseStatusException loiXungDot(String message) {
        return new ResponseStatusException(HttpStatus.CONFLICT, message);
    }
}
