"use strict";
window.CineSnackThanhToan = window.CineSnackThanhToan || {};
CineSnackThanhToan.taoThanhToan = ({
  state: trangThai,
  g: gio,
  loi,
  form: bieuMau,
  nut,
  email: oEmail,
  voucher: khungUuDai,
  codeInput: oNhapMa,
  status: trangThaiUuDai,
  openQr: nutMoQr,
  watchDeadline: theoDoiHan,
  hienQr,
}) => {
  function taoNoiDungDon(maGiamGia) {
    const noiDungDon = CineSnack.taoYeuCau(gio, oEmail.value.trim());
    if (maGiamGia) noiDungDon.discountCode = maGiamGia;
    if (trangThai.user?.role === "NHAN_VIEN" && trangThai.maThanhVien)
      noiDungDon.memberId = trangThai.maThanhVien;
    return noiDungDon;
  }
  const khoaYeuCau = "cinesnack-checkout-request";
  function ganMaYeuCau(noiDungDon, phamViCheckout) {
    const phamVi = trangThai.user ? trangThai.user.role + ":" + trangThai.user.id : "GUEST";
    const noiDung = JSON.stringify(noiDungDon);
    let daLuu;
    try {
      daLuu = JSON.parse(sessionStorage.getItem(khoaYeuCau) || "null");
    } catch {
      daLuu = null;
    }
    if (daLuu?.phamVi === "GUEST" && phamVi === "GUEST" && daLuu.noiDung === noiDung && phamViCheckout && daLuu.phamViCheckout !== phamViCheckout)
      throw Object.assign(new Error("Phiên giữ đơn đã thay đổi. Hãy khôi phục đơn bằng email trước khi thử lại; hệ thống chưa tạo đơn mới."), { status: 409 });
    if (
      daLuu &&
      (daLuu.phamVi !== phamVi || daLuu.noiDung !== noiDung) &&
      !confirm(
        "Giỏ, email hoặc tài khoản đã thay đổi. Kiểm tra Đơn của tôi nếu lần trước mất phản hồi. Xác nhận tạo yêu cầu mới?",
      )
    )
      return null;
    if (!daLuu || daLuu.phamVi !== phamVi || daLuu.noiDung !== noiDung) {
      daLuu = {
        phamVi,
        phamViCheckout: phamViCheckout || null,
        noiDung,
        maYeuCau:
          window.crypto?.randomUUID?.() ||
          Date.now().toString(36) +
            "-" +
            Math.random().toString(36).slice(2) +
            Math.random().toString(36).slice(2),
      };
      // Lưu trước khi gửi để tải lại trang sau khi mất phản hồi vẫn dùng cùng mã yêu cầu.
      sessionStorage.setItem(khoaYeuCau, JSON.stringify(daLuu));
    }
    return { ...noiDungDon, requestId: daLuu.maYeuCau };
  }
  function ganSuKien() {
    bieuMau.addEventListener("submit", async (suKien) => {
      suKien.preventDefault();
      if (trangThai.gui || trangThai.previewing || trangThai.khongRo || nut.disabled) return;
      if (trangThai.maDaTao) {
        location.href =
          (trangThai.user?.role === "NHAN_VIEN" ? "admin.html?code=" : "orders.html?code=") +
          encodeURIComponent(trangThai.maDaTao) +
          (trangThai.user ? "" : "&guest=1");
        return;
      }
      if (trangThai.thanhVienBatBuoc && !trangThai.maThanhVien) {
        loi.textContent = "Vui lòng tra cứu xác nhận thành viên hoặc chọn khách vãng lai.";
        return;
      }
      if (!CineSnack.gioHopLe(gio)) {
        loi.textContent = "Suất chiếu đã bắt đầu hoặc giỏ không hợp lệ. Vui lòng chọn lại.";
        return;
      }
      if (!khungUuDai.hidden && oNhapMa.value.trim() && !trangThai.appliedCode) {
        trangThaiUuDai.textContent = "Hãy áp dụng mã hoặc xóa mã để tiếp tục thanh toán.";
        oNhapMa.focus();
        return;
      }
      trangThai.gui = true;
      khungUuDai.disabled = true;
      oEmail.readOnly = true;
      trangThai.khoaThanhVien?.(true);
      nut.disabled = true;
      nut.setAttribute("aria-busy", "true");
      loi.textContent = "Đang tạo đơn…";
      try {
        const nhanVien = trangThai.user?.role === "NHAN_VIEN";
        const tongXemTruoc = trangThai.tongXemTruoc ?? CineSnack.tinhTien?.(gio)?.tong;
        const phamViCheckout = !trangThai.user ? await CineSnackApi.layPhamViThanhToan?.() : null;
        const noiDungDon = ganMaYeuCau(taoNoiDungDon(nhanVien ? "" : trangThai.appliedCode),phamViCheckout);
        if (!noiDungDon) {
          loi.textContent = "Chưa tạo yêu cầu mới.";
          return;
        }
        const yeuCauLuc = Date.now();
        const donHang = await CineSnackApi.goi(
          nhanVien ? "/api/admin/orders" : trangThai.user ? "/api/orders" : "/api/guest/orders",
          {
            method: "POST",
            body: noiDungDon,
          },
        );
        trangThai.maDaTao = donHang.code;
        const duongDanDon = nhanVien
          ? "admin.html?code=" + encodeURIComponent(donHang.code)
          : "orders.html?code=" +
            encodeURIComponent(donHang.code) +
            (trangThai.user ? "" : "&guest=1");
        if (donHang.status && donHang.status !== "CHO_THANH_TOAN") {
          sessionStorage.removeItem(khoaYeuCau);
          sessionStorage.removeItem(CineSnack.khoaGio);
          location.href = duongDanDon;
          return;
        }
        // Bao gia chi de tham khao; hien thi gia server da chot truoc khi quet QR.
        const tongDaChot = CineSnack.dinhDangTien(donHang.total);
        document.querySelector("#tom-tat-tong").textContent = tongDaChot;
        document.querySelector("#xac-nhan-tong").textContent = tongDaChot;
        if (nhanVien) document.querySelector("#counter-total strong").textContent = tongDaChot;
        document.querySelector("#subtotal-row").hidden = !(Number(donHang.discount) > 0);
        document.querySelector("#discount-row").hidden = !(Number(donHang.discount) > 0);
        document.querySelector("#discount-subtotal").textContent = CineSnack.dinhDangTien(
          Number(donHang.total) + Number(donHang.discount || 0),
        );
        document.querySelector("#discount-amount").textContent =
          "−" + CineSnack.dinhDangTien(donHang.discount || 0);
        document.querySelector("#discount-source").textContent = donHang.discountCode
          ? "Giảm giá · " + donHang.discountCode
          : "Ưu đãi thành viên";
        if (
          Number.isFinite(Number(tongXemTruoc)) &&
          Number(tongXemTruoc) !== Number(donHang.total) &&
          !confirm(
            "Tổng tiền đã thay đổi từ " +
              CineSnack.dinhDangTien(tongXemTruoc) +
              " thành " +
              tongDaChot +
              ". Xác nhận giá mới trước khi tiếp tục thanh toán đơn " +
              donHang.code +
              "?",
          )
        ) {
          loi.textContent =
            "Đơn " +
            donHang.code +
            " đã tạo, chưa mở QR. Hãy xem lại đơn hoặc hủy nếu không đồng ý giá mới.";
          nut.textContent = "Xem đơn đã tạo";
          return;
        }
        sessionStorage.removeItem(khoaYeuCau);
        try {
          sessionStorage.removeItem(CineSnack.khoaGio);
        } catch {}
        if (nhanVien && bieuMau.elements.paymentMethod.value === "cash") {
          location.href = duongDanDon;
          return;
        }
        history.replaceState(null, "", duongDanDon);
        nut.hidden = true;
        nutMoQr.hidden = false;
        oEmail.readOnly = true;
        loi.textContent = "";
        theoDoiHan(donHang.expiresAt, donHang.createdAt, yeuCauLuc);
        await hienQr(donHang.code, duongDanDon, nhanVien);
      } catch (loiGoi) {
        trangThai.khongRo = !loiGoi.status;
        loi.textContent = loiGoi.message + " Bạn có thể kiểm tra Đơn của tôi trước khi thử lại.";
      } finally {
        trangThai.gui = false;
        khungUuDai.disabled = Boolean(trangThai.maDaTao) || trangThai.khongRo;
        oEmail.readOnly = Boolean(trangThai.maDaTao) || trangThai.khongRo;
        trangThai.khoaThanhVien?.(Boolean(trangThai.maDaTao) || trangThai.khongRo);
        nut.disabled = trangThai.khongRo;
        nut.removeAttribute("aria-busy");
      }
    });
  }

  return { taoNoiDungDon, ganSuKien };
};
