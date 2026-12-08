"use strict";
(async () => {
  const g = CineSnack.layGio(),
    loi = document.querySelector("#thanh-toan-loi");
  if (!CineSnack.gioHopLe(g)) {
    document.querySelector("#trong-thanh-toan").hidden = false;
    return;
  }
  document.querySelector("#thanh-toan-noi-dung").hidden = false;
  CineSnack.hienTomTat(g);
  document.querySelector("#sua-dat-ve").href = g.phim
    ? "booking.html?phim=" + g.phim.id
    : "booking.html";
  document.querySelector("#xac-nhan-phim").textContent =
    g.phim?.name || "Đơn bắp nước";
  document.querySelector("#xac-nhan-suat").textContent = g.suat
    ? CineSnack.dinhDangSuat(g.suat.startsAt) + " · " + g.suat.roomName
    : "Không đặt vé";
  document.querySelector("#xac-nhan-ghe").textContent = g.ghe.length
    ? g.ghe.map((ghe) => ghe.code).join(", ")
    : "Không đặt vé";
  document.querySelector("#xac-nhan-tong").textContent = CineSnack.dinhDangTien(
    CineSnack.tinhTien(g).tong,
  );
  document.querySelector("#xac-nhan-sua").href =
    document.querySelector("#sua-dat-ve").href;
  const form = document.querySelector("#thanh-toan-bieu-mau"),
    nut = form.querySelector("button[type=submit]"),
    email = document.querySelector("#khach-email"),
    qrDialog = document.querySelector("#checkout-qr-dialog"),
    openQr = document.querySelector("#checkout-open-qr"),
    downloadQr = document.querySelector("#checkout-download-qr"),
    qrStatus = document.querySelector("#checkout-qr-action-status");
  const hienNutThanhToan = (total) => {
    nut.textContent = state.user?.role === "NHAN_VIEN" ? "Tạo đơn tại quầy" : "Thanh toán " + total;
  };
  const state = { user: undefined, gui: false, maDaTao: undefined, khongRo: false, appliedCode: "", previewVersion: 0, previewing: false };
  const voucher = document.querySelector("#checkout-discount"),
    codeInput = document.querySelector("#discount-code"),
    apply = document.querySelector("#discount-apply"),
    remove = document.querySelector("#discount-remove"),
    status = document.querySelector("#discount-status");
  const qr = CineSnackCheckout.createQrDialog({ state, g, loi, email, qrDialog, openQr, downloadQr, qrStatus });
  const payment = CineSnackCheckout.createPayment({ state, g, loi, form, nut, email, voucher, codeInput, status, openQr, watchDeadline: qr.watchDeadline, hienQr: qr.hienQr });
  CineSnackCheckout.createDiscount({ state, g, nut, email, voucher, codeInput, apply, remove, status, hienNutThanhToan, orderBody: payment.orderBody });
  nut.disabled = true;
  try {
    state.user = await CineSnackApi.taiKhoan();
    if (
      state.user?.role === "QUAN_TRI" ||
      (state.user?.role === "NHAN_VIEN" &&
        new URLSearchParams(location.search).get("mode") !== "counter")
    ) {
      location.replace("booking.html");
      return;
    }
    if (state.user?.role === "NHAN_VIEN") {
      document.querySelector("#counter-total").hidden = false;
      document.querySelector("#counter-total strong").textContent =
        CineSnack.dinhDangTien(CineSnack.tinhTien(g).tong);
      document.querySelector("#sua-dat-ve").href +=
        (g.phim ? "&" : "?") + "mode=counter";
      document.querySelector("#xac-nhan-sua").href =
        document.querySelector("#sua-dat-ve").href;
    }
    if (state.user) email.value = state.user.email;
    if (state.user?.role === "NHAN_VIEN") {
      email.value = "";
      email.required = false;
      document.querySelector("#khach-email-label").textContent =
        "Email khách (không bắt buộc)";
      document.querySelector("#khach-email-help").textContent =
        "Để trống nếu khách không cần nhận thông tin đơn qua email.";
      document.querySelector("#checkout-payment-title").textContent =
        "Tạo đơn tại quầy";
      document.querySelector("#checkout-payment-note").textContent =
        "Chọn cách khách thanh toán. Nhân viên xác nhận sau khi đã nhận tiền.";
      document.querySelector("#checkout-staff-method").hidden = false;
    } else if (!state.user) {
      document.querySelector("#checkout-guest-note").hidden = false;
      document.querySelector("#checkout-guest-note").textContent =
        "Bạn đang đặt với tư cách khách. Nhập email để tiếp tục, không cần đăng nhập.";
      document.querySelector("#checkout-login").hidden = false;
    }
    voucher.hidden = state.user?.role === "NHAN_VIEN";
    hienNutThanhToan(document.querySelector("#tom-tat-tong").textContent);
    nut.disabled = false;
  } catch (e) {
    loi.textContent = e.message;
    nut.disabled = true;
  }
  qr.attach();
  payment.attach();
})();
