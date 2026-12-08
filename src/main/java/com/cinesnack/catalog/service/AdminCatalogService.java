package com.cinesnack.catalog.service;

import com.cinesnack.account.service.UserService;
import com.cinesnack.catalog.dto.AdminCatalog;
import com.cinesnack.catalog.dto.Catalog;
import com.cinesnack.catalog.repository.AdminMovieRepository;
import com.cinesnack.catalog.repository.AdminShowtimeRepository;
import java.time.*;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Objects;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class AdminCatalogService {

    private static final int CLEANING_MINUTES = 15;

    private final AdminMovieRepository movies;
    private final AdminShowtimeRepository showtimes;
    private final UserService users;
    private final Clock clock;
    private final TheaterPolicyService policy;

    public AdminCatalogService(
        AdminMovieRepository movies,
        AdminShowtimeRepository showtimes,
        UserService users,
        Clock clock,
        TheaterPolicyService policy
    ) {
        this.movies = movies;
        this.showtimes = showtimes;
        this.users = users;
        this.clock = clock;
        this.policy = policy;
    }

    @Transactional(readOnly = true)
    public List<Catalog.Movie> movies(String email, int page, int size) {
        kiemTraQuyenQuanTri(email);
        return movies.movies(page, size);
    }

    @Transactional(readOnly = true)
    public List<Catalog.Show> shows(String email, int page, int size) {
        kiemTraQuyenQuanTri(email);
        return showtimes.shows(page, size);
    }

    @Transactional(readOnly = true)
    public List<Catalog.Show> timeline(String email, LocalDate date, Long roomId, String status) {
        kiemTraQuyenQuanTri(email);
        String filter = status == null ? "" : status;
        if (date == null || (roomId != null && roomId <= 0) ||
            !(filter.isEmpty() || List.of("SAP_CHIEU", "DANG_CHIEU", "DA_CHIEU", "HUY").contains(filter))) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Ngày, phòng hoặc trạng thái không hợp lệ.");
        }
        // SQL stores theater-local datetime; each requested date is a Vietnam calendar day.
        return showtimes.timeline(date.atStartOfDay(), date.plusDays(1).atStartOfDay(), roomId, filter);
    }

    @Transactional(readOnly = true)
    public List<AdminCatalog.Room> rooms(String email) {
        kiemTraQuyenQuanTri(email);
        return showtimes.rooms();
    }

    @Transactional
    public Catalog.Movie saveMovie(
        Long id,
        AdminCatalog.MovieRequest request,
        String email
    ) {
        kiemTraQuyenQuanTri(email);
        if (id == null) {
            if (request.format() == null) throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST, "Hãy chọn định dạng phim 2D hoặc 3D."
            );
            return movies.movie(movies.insertMovie(request));
        }
        Catalog.Movie old = requireMovie(id);
        boolean changesFormat = request.format() != null && !request.format().equals(old.dinhDang());
        if (movies.movieHasTickets(id) && (
            !Objects.equals(old.ten(), request.name().trim()) ||
            !Objects.equals(old.theLoai(), request.genre().trim()) ||
            old.soPhut() != request.duration() ||
            !Objects.equals(old.doTuoi(), request.ageRating()) ||
            !Objects.equals(old.trangThai(), request.status()) ||
            (old.dinhDang() != null && changesFormat)
        )) throw conflict("Phim đã có vé; chỉ được sửa mô tả, diễn viên, poster, đạo diễn và trailer.");
        if (
            old.soPhut() != request.duration() && movies.movieHasShows(id)
        ) throw conflict("Phim đã có suất chiếu; không thể đổi thời lượng.");
        if (changesFormat && movies.movieHasUpcomingShowsWithDifferentRoomFormat(
            id, request.format(), LocalDateTime.now(clock)
        )) throw conflict("Phim còn suất chiếu trong phòng khác định dạng đã chọn.");
        movies.updateMovie(id, request);
        return movies.movie(id);
    }

    @Transactional
    public void deleteMovie(long id, String email) {
        kiemTraQuyenQuanTri(email);
        requireMovie(id);
        if (movies.movieHasPendingTickets(id)) throw conflict(
            "Phim còn vé chờ thanh toán; chưa thể ngừng chiếu."
        );
        if (movies.movieHasShows(id)) movies.archiveMovie(id);
        else movies.deleteMovie(id);
    }

    @Transactional
    public Catalog.Show saveShow(
        Long id,
        AdminCatalog.ShowRequest request,
        String email
    ) {
        kiemTraQuyenQuanTri(email);
        Catalog.Movie movie = requireMovie(request.movieId());
        if ("NGUNG_CHIEU".equals(movie.trangThai())) throw conflict(
            "Phim đã ngừng chiếu."
        );
        Catalog.Show old = null;
        if (id != null) {
            old = requireShow(id);
            if (showtimes.showHasTickets(id)) throw conflict(
                "Suất chiếu đã có lịch sử vé; không thể sửa."
            );
        }
        String roomType = showtimes.lockActiveRoomType(request.roomId());
        if (roomType == null) throw conflict(
            "Phòng chiếu không hoạt động hoặc không tồn tại."
        );
        if ("SAP_CHIEU".equals(request.status()) && !showtimes.hasActiveSeat(request.roomId())) {
            throw conflict(
                "Phòng chưa có ghế hoạt động. Hãy thiết lập ghế trước khi mở bán suất chiếu."
            );
        }
        LocalDateTime start = request
            .startsAt()
            .withOffsetSameInstant(ZoneOffset.ofHours(7))
            .toLocalDateTime()
            .truncatedTo(ChronoUnit.SECONDS);
        boolean rescheduled = old == null || old.maPhim() != request.movieId() ||
            old.maPhong() != request.roomId() || !start.equals(old.batDau().toLocalDateTime());
        LocalDateTime end = rescheduled ? start.plusMinutes(movie.soPhut()) : old.ketThuc().toLocalDateTime();
        if (
            (old == null || !start.equals(old.batDau().toLocalDateTime())) &&
            !start.isAfter(LocalDateTime.now(clock))
        ) throw new ResponseStatusException(
            HttpStatus.BAD_REQUEST,
            "Giờ bắt đầu mới phải ở tương lai."
        );
        boolean reactivated = old != null && "HUY".equals(old.trangThai()) && !"HUY".equals(request.status());
        if (rescheduled || reactivated) {
            if (movie.dinhDang() == null) throw conflict("Hãy cập nhật định dạng 2D hoặc 3D cho phim trước khi xếp lịch.");
            if (!roomType.equals(movie.dinhDang())) throw conflict(
                "Phim định dạng " + movie.dinhDang() + " phải được xếp vào phòng " + movie.dinhDang() + "."
            );
            if (!"HUY".equals(request.status()) && showtimes.overlaps(
                request.roomId(), start.minusMinutes(CLEANING_MINUTES), end.plusMinutes(CLEANING_MINUTES), id == null ? 0 : id
            )) throw conflict("Cần ít nhất 15 phút dọn phòng giữa hai suất chiếu trong cùng phòng.");
        }
        if ("POLICY".equals(request.pricingMode())) {
            var prices = policy.pricesForShow(request.roomId(), request.startsAt());
            request = new AdminCatalog.ShowRequest(request.movieId(),request.roomId(),request.startsAt(),
                prices.regular(),prices.vip().subtract(prices.regular()),request.status(),"POLICY");
        }
        if (id == null) id = showtimes.insertShow(request, start, end);
        else showtimes.updateShow(id, request, start, end);
        return showtimes.show(id);
    }

    @Transactional
    public void deleteShow(long id, String email) {
        kiemTraQuyenQuanTri(email);
        requireShow(id);
        if (showtimes.showHasTickets(id)) throw conflict(
            "Suất chiếu đã có lịch sử vé; không thể xóa."
        );
        showtimes.deleteShow(id);
    }

    public void kiemTraQuyenQuanTri(String email) {
        if (
            !"QUAN_TRI".equals(users.layTaiKhoanHoatDong(email).vaiTro())
        ) throw new ResponseStatusException(
            HttpStatus.FORBIDDEN,
            "Chỉ quản trị được quản lý phim và suất chiếu."
        );
    }

    private Catalog.Movie requireMovie(long id) {
        Catalog.Movie movie = movies.lockMovie(id);
        if (movie == null) throw new ResponseStatusException(
            HttpStatus.NOT_FOUND,
            "Không tìm thấy phim."
        );
        return movie;
    }

    private Catalog.Show requireShow(long id) {
        Catalog.Show show = showtimes.lockShow(id);
        if (show == null) throw new ResponseStatusException(
            HttpStatus.NOT_FOUND,
            "Không tìm thấy suất chiếu."
        );
        return show;
    }

    private ResponseStatusException conflict(String message) {
        return new ResponseStatusException(HttpStatus.CONFLICT, message);
    }
}
