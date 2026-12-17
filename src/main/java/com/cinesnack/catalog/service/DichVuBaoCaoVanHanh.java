package com.cinesnack.catalog.service;

import com.cinesnack.account.service.DichVuNguoiDung;
import com.cinesnack.catalog.repository.KhoBaoCaoVanHanh;
import com.cinesnack.payment.service.PhanBoTienHoan;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class DichVuBaoCaoVanHanh {

    public record LapDay(
        String loai,
        long ma,
        String ten,
        long soSuat,
        Long sucChua,
        long daBan,
        long dangGiu,
        Long conTrong,
        BigDecimal tyLe,
        long suatThieuSnapshot
    ) {}

    public record PhimBanChay(
        long ma,
        String ten,
        long soVe,
        long soSuat,
        BigDecimal doanhThuTruocGiam,
        BigDecimal tienVeSauGiam,
        BigDecimal tyLeLapDay
    ) {}

    public record BaoCao(List<LapDay> lapDay, List<PhimBanChay> phimBanChay) {}

    private final KhoBaoCaoVanHanh kho;
    private final DichVuNguoiDung nguoiDung;

    public DichVuBaoCaoVanHanh(KhoBaoCaoVanHanh kho, DichVuNguoiDung nguoiDung) {
        this.kho = kho;
        this.nguoiDung = nguoiDung;
    }

    private LapDay tong(String loai, long ma, String ten, List<KhoBaoCaoVanHanh.Suat> ds) {
        long thieu = ds
            .stream()
            .filter(s -> s.sucChua() == null)
            .count();
        Long sucChua =
            thieu > 0
                ? null
                : ds
                      .stream()
                      .mapToLong(s -> s.sucChua())
                      .sum();
        long ban = ds
                .stream()
                .mapToLong(s -> s.daBan())
                .sum(),
            giu = ds
                .stream()
                .mapToLong(s -> s.dangGiu())
                .sum();
        return new LapDay(
            loai,
            ma,
            ten,
            ds.size(),
            sucChua,
            ban,
            giu,
            sucChua == null ? null : Math.max(0, sucChua - ban - giu),
            sucChua == null || sucChua == 0
                ? null
                : BigDecimal.valueOf(ban * 100).divide(
                      BigDecimal.valueOf(sucChua),
                      2,
                      RoundingMode.HALF_UP
                  ),
            thieu
        );
    }

    @Transactional(
        readOnly = true,
        isolation = org.springframework.transaction.annotation.Isolation.REPEATABLE_READ
    )
    public BaoCao xem(LocalDate tu, LocalDate den, String thuDienTu) {
        if (
            !"QUAN_TRI".equals(nguoiDung.layTaiKhoanHoatDong(thuDienTu).vaiTro())
        ) throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        if (
            tu.isAfter(den) ||
            java.time.temporal.ChronoUnit.DAYS.between(tu, den) > 365 ||
            tu.getYear() < 1 ||
            den.getYear() > 9998
        ) throw new ResponseStatusException(
            HttpStatus.BAD_REQUEST,
            "Chọn khoảng báo cáo tối đa 366 ngày hợp lệ."
        );
        var ds = kho.cacSuat(tu, den);
        var lapDay = new ArrayList<LapDay>();
        for (var suat : ds)
            lapDay.add(
                tong("SUAT", suat.maSuat(), suat.tenPhim() + " · " + suat.tenPhong(), List.of(suat))
            );
        var phong = new LinkedHashMap<Long, List<KhoBaoCaoVanHanh.Suat>>();
        var phim = new LinkedHashMap<Long, List<KhoBaoCaoVanHanh.Suat>>();
        ds.forEach(s -> {
            phong.computeIfAbsent(s.maPhong(), k -> new ArrayList<>()).add(s);
            phim.computeIfAbsent(s.maPhim(), k -> new ArrayList<>()).add(s);
        });
        phong.forEach((ma, cacSuat) ->
            lapDay.add(tong("PHONG", ma, cacSuat.get(0).tenPhong(), cacSuat))
        );
        phim.forEach((ma, cacSuat) ->
            lapDay.add(tong("PHIM", ma, cacSuat.get(0).tenPhim(), cacSuat))
        );
        var goc = new HashMap<Long, BigDecimal>();
        var thu = new HashMap<Long, BigDecimal>();
        for (var don : kho.cacDon(tu, den)) {
            var donVi = kho.donVi(don.ma(), tu, den);
            var cacGia = new ArrayList<PhanBoTienHoan.DongGia>();
            var phimTheoVe = new HashMap<Long, Long>();
            for (var dong : donVi) {
                if (dong.maPhim() != null) phimTheoVe.put(dong.ma(), dong.maPhim());
                for (int i = 1; i <= dong.soLuong(); i++) cacGia.add(
                    new PhanBoTienHoan.DongGia(dong.loai(), dong.ma(), i, dong.gia())
                );
            }
            try {
                for (var dong : PhanBoTienHoan.phanBo(cacGia, don.daThu()))
                    if ("VE".equals(dong.loai()) && phimTheoVe.containsKey(dong.maChiTiet())) {
                        long maPhim = phimTheoVe.get(dong.maChiTiet());
                        goc.merge(maPhim, dong.giaGoc(), BigDecimal::add);
                        thu.merge(maPhim, dong.thucThu(), BigDecimal::add);
                    }
            } catch (IllegalArgumentException loi) {
                throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Có snapshot giá lịch sử chưa phù hợp để phân bổ VND. Cần đối chiếu dữ liệu trước khi xem báo cáo này."
                );
            }
        }
        var xepHang = new ArrayList<PhimBanChay>();
        for (var muc : phim.entrySet()) {
            var tong = tong("PHIM", muc.getKey(), muc.getValue().get(0).tenPhim(), muc.getValue());
            xepHang.add(
                new PhimBanChay(
                    tong.ma(),
                    tong.ten(),
                    tong.daBan(),
                    tong.soSuat(),
                    goc.getOrDefault(tong.ma(), BigDecimal.ZERO),
                    thu.getOrDefault(tong.ma(), BigDecimal.ZERO),
                    tong.tyLe()
                )
            );
        }
        xepHang.sort(
            Comparator.comparingLong(PhimBanChay::soVe)
                .reversed()
                .thenComparingLong(PhimBanChay::ma)
        );
        return new BaoCao(List.copyOf(lapDay), List.copyOf(xepHang));
    }
}
