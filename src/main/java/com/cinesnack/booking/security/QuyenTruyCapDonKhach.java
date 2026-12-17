package com.cinesnack.booking.security;

import com.cinesnack.booking.entity.DonHang;
import jakarta.servlet.http.HttpSession;
import java.util.LinkedHashSet;
import java.util.Set;
import org.springframework.stereotype.Component;

@Component
public class QuyenTruyCapDonKhach {

    private static final String KHOA_PHIEN = "cinesnack.guest.orders";
    private static final int SO_DON_KHACH_TOI_DA_MOI_PHIEN = 100;
    public static String layPhamViCheckout(HttpSession phien) {
        synchronized(phien) {
            String ma=(String)phien.getAttribute("cinesnack.checkout.scope");
            if(ma==null) { ma=java.util.UUID.randomUUID().toString();phien.setAttribute("cinesnack.checkout.scope",ma); }
            return ma;
        }
    }

    public void ghiNhanDonDaTao(HttpSession session, DonHang donHang) {
        if (donHang.maNguoiDung() != null) {
            throw new IllegalArgumentException("Chỉ ghi nhận đơn khách vãng lai");
        }
        synchronized (session) {
            @SuppressWarnings("unchecked")
            Set<String> maDon = (Set<String>) session.getAttribute(KHOA_PHIEN);
            if (maDon == null) {
                maDon = new LinkedHashSet<>();
                session.setAttribute(KHOA_PHIEN, maDon);
            }
            maDon.add(donHang.ma());
            while (maDon.size() > SO_DON_KHACH_TOI_DA_MOI_PHIEN) {
                maDon.remove(maDon.iterator().next());
            }
        }
    }

    public Set<String> layMaDon(HttpSession session) {
        if (session == null) return Set.of();
        synchronized (session) {
            @SuppressWarnings("unchecked")
            Set<String> maDon = (Set<String>) session.getAttribute(KHOA_PHIEN);
            return maDon == null ? Set.of() : Set.copyOf(maDon);
        }
    }
}
