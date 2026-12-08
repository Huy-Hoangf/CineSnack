"use strict";
window.CineSnackCheckout = window.CineSnackCheckout || {};
CineSnackCheckout.createPayment = ({ state, g, loi, form, nut, email, voucher, codeInput, status, openQr, watchDeadline, hienQr }) => {
  function orderBody(code) {
    const body = CineSnack.taoYeuCau(g, email.value.trim());
    if (code) body.discountCode = code;
    return body;
  }
  function attach() {
    form.addEventListener("submit", async (e) => {
      e.preventDefault();
      if (state.gui || state.previewing || state.khongRo || nut.disabled) return;
      if (state.maDaTao) {
        location.href =
          "orders.html?code=" +
          encodeURIComponent(state.maDaTao) +
          (state.user ? "" : "&guest=1");
        return;
      }
      if (!CineSnack.gioHopLe(g)) {
        loi.textContent =
          "Suất chiếu đã bắt đầu hoặc giỏ không hợp lệ. Vui lòng chọn lại.";
        return;
      }
      if (!voucher.hidden && codeInput.value.trim() && !state.appliedCode) {
        status.textContent = "Hãy áp dụng mã hoặc xóa mã để tiếp tục thanh toán.";
        codeInput.focus();
        return;
      }
      state.gui = true;
      voucher.disabled = true;
      email.readOnly = true;
      nut.disabled = true;
      nut.setAttribute("aria-busy", "true");
      loi.textContent = "Đang tạo đơn…";
      try {
        const staff = state.user?.role === "NHAN_VIEN";
        const requestedAt = Date.now();
        const d = await CineSnackApi.goi(
          staff
            ? "/api/admin/orders"
            : state.user
              ? "/api/orders"
              : "/api/guest/orders",
          {
            method: "POST",
            body: orderBody(staff ? "" : state.appliedCode),
          },
        );
        state.maDaTao = d.code;
        try {
          sessionStorage.removeItem(CineSnack.khoaGio);
        } catch {}
        const orderUrl = staff
          ? "admin.html?code=" + encodeURIComponent(d.code)
          : "orders.html?code=" +
            encodeURIComponent(d.code) +
            (state.user ? "" : "&guest=1");
        if (staff && form.elements.paymentMethod.value === "cash") {
          location.href = orderUrl;
          return;
        }
        history.replaceState(null, "", orderUrl);
        nut.hidden = true;
        openQr.hidden = false;
        email.readOnly = true;
        loi.textContent = "";
        watchDeadline(d.expiresAt, d.createdAt, requestedAt);
        await hienQr(d.code, orderUrl, staff);
      } catch (error) {
        state.khongRo = !error.status;
        loi.textContent =
          error.message + " Bạn có thể kiểm tra Đơn của tôi trước khi thử lại.";
      } finally {
        state.gui = false;
        voucher.disabled = Boolean(state.maDaTao) || state.khongRo;
        email.readOnly = Boolean(state.maDaTao) || state.khongRo;
        nut.disabled = state.khongRo;
        nut.removeAttribute("aria-busy");
      }
    });
  }

  return { orderBody, attach };
};
