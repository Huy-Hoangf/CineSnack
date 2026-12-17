package com.cinesnack.payment.service;

import java.math.BigDecimal;
import java.util.*;

/** Phân bổ VND theo tỷ trọng; phần lẻ lớn hơn nhận trước, hòa thì theo loại/mã/thứ tự. */
public final class PhanBoTienHoan {

    private PhanBoTienHoan() {}

    public record DongGia(String loai, long maChiTiet, int thuTu, BigDecimal giaGoc) {}

    public record KetQua(
        String loai,
        long maChiTiet,
        int thuTu,
        BigDecimal giaGoc,
        BigDecimal tienGiam,
        BigDecimal thucThu
    ) {}

    private record PhanDu(int viTri, BigDecimal giaTri) {}

    public static List<KetQua> phanBo(List<DongGia> cacDong, BigDecimal thucThu) {
        if (
            cacDong == null ||
            cacDong.isEmpty() ||
            cacDong.size() > 1000 ||
            thucThu == null ||
            thucThu.signum() < 0 ||
            thucThu.stripTrailingZeros().scale() > 0
        ) throw new IllegalArgumentException("Dữ liệu phân bổ VND không hợp lệ.");
        var ds = cacDong
            .stream()
            .sorted(
                Comparator.comparing(DongGia::loai)
                    .thenComparingLong(DongGia::maChiTiet)
                    .thenComparingInt(DongGia::thuTu)
            )
            .toList();
        var maDaCo = new HashSet<String>();
        BigDecimal tongGoc = BigDecimal.ZERO;
        for (var dong : ds) {
            if (
                dong.giaGoc() == null ||
                dong.giaGoc().signum() < 0 ||
                dong.giaGoc().stripTrailingZeros().scale() > 0 ||
                !Set.of("VE", "BAP").contains(dong.loai()) ||
                dong.maChiTiet() <= 0 ||
                dong.thuTu() <= 0 ||
                !maDaCo.add(dong.loai() + ":" + dong.maChiTiet() + ":" + dong.thuTu())
            ) throw new IllegalArgumentException(
                "Snapshot giá thiếu, trùng hoặc có phần lẻ VND; cần đối chiếu thủ công."
            );
            tongGoc = tongGoc.add(dong.giaGoc());
        }
        if (thucThu.compareTo(tongGoc) > 0) throw new IllegalArgumentException(
            "Số tiền thu vượt giá trị dịch vụ."
        );
        var cacPhan = new ArrayList<BigDecimal>();
        var phanDu = new ArrayList<PhanDu>();
        BigDecimal daPhanBo = BigDecimal.ZERO;
        for (int i = 0; i < ds.size(); i++) {
            var tuSo = thucThu.multiply(ds.get(i).giaGoc());
            var soTien =
                tongGoc.signum() == 0
                    ? BigDecimal.ZERO
                    : tuSo.divideToIntegralValue(tongGoc).setScale(0);
            cacPhan.add(soTien);
            daPhanBo = daPhanBo.add(soTien);
            phanDu.add(
                new PhanDu(i, tongGoc.signum() == 0 ? BigDecimal.ZERO : tuSo.remainder(tongGoc))
            );
        }
        phanDu.sort(
            Comparator.comparing(PhanDu::giaTri).reversed().thenComparingInt(PhanDu::viTri)
        );
        int conLai = thucThu.subtract(daPhanBo).intValueExact();
        for (int i = 0; i < conLai; i++) {
            int viTri = phanDu.get(i).viTri();
            cacPhan.set(viTri, cacPhan.get(viTri).add(BigDecimal.ONE));
        }
        var ketQua = new ArrayList<KetQua>();
        for (int i = 0; i < ds.size(); i++) {
            var dong = ds.get(i);
            ketQua.add(
                new KetQua(
                    dong.loai(),
                    dong.maChiTiet(),
                    dong.thuTu(),
                    dong.giaGoc(),
                    dong.giaGoc().subtract(cacPhan.get(i)),
                    cacPhan.get(i)
                )
            );
        }
        return List.copyOf(ketQua);
    }
}
