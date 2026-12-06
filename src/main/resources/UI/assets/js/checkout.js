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
    nut.textContent = user?.role === "NHAN_VIEN" ? "Tạo đơn tại quầy" : "Thanh toán " + total;
  };
  let currentQr = null;
  let currentQrPngUrl = null;
  let deadline = null;
  let stopWatchingPayment, paidOrderUrl;
  function removeQr() {
    stopWatchingPayment?.();
    deadline?.stop();
    currentQr = null;
    openQr.disabled = true;
    for (const id of ["account", "content"])
      document.querySelector("#checkout-copy-" + id).disabled = true;
    downloadQr.hidden = true;
    downloadQr.removeAttribute("href");
    if (currentQrPngUrl) URL.revokeObjectURL(currentQrPngUrl);
    currentQrPngUrl = null;
    document.querySelector("#checkout-qr-image").replaceChildren();
  }
  function expireQr() {
    removeQr();
    const text =
      "Đã hết thời gian giữ chỗ. Không chuyển tiền cho đơn này. Mở đơn để kiểm tra trạng thái.";
    document.querySelector("#checkout-qr-error").textContent = text;
    loi.textContent = text;
  }
  function watchDeadline(expiresAt, serverTime, requestedAt) {
    deadline?.stop();
    deadline = CineSnackDeadline.start({
      expiresAt,
      serverTime,
      requestedAt,
      onTick: (text) =>
        (document.querySelector("#checkout-countdown").textContent = text),
      onExpire: expireQr,
    });
  }
  document.addEventListener("visibilitychange", () => {
    if (!document.hidden) deadline?.refresh();
  });
  window.addEventListener("pagehide", () => {
    stopWatchingPayment?.();
    deadline?.stop();
    currentQr = null;
    document.querySelector("#checkout-qr-image").replaceChildren();
    downloadQr.hidden = true;
    downloadQr.removeAttribute("href");
    if (currentQrPngUrl) URL.revokeObjectURL(currentQrPngUrl);
  });
  window.addEventListener("pageshow", (event) => {
    if (event.persisted && maDaTao) {
      const target = user?.role === "NHAN_VIEN" ? "admin.html" : "orders.html";
      location.replace(
        target +
          "?code=" +
          encodeURIComponent(maDaTao) +
          (user ? "" : "&guest=1"),
      );
    }
  });
  let user,
    gui = false,
    maDaTao,
    khongRo = false;
  const voucher = document.querySelector("#checkout-discount"),
    codeInput = document.querySelector("#discount-code"),
    apply = document.querySelector("#discount-apply"),
    remove = document.querySelector("#discount-remove"),
    status = document.querySelector("#discount-status");
  let appliedCode = "",
    previewVersion = 0,
    previewing = false;
  function orderBody(code) {
    const body = CineSnack.taoYeuCau(g, email.value.trim());
    if (code) body.discountCode = code;
    return body;
  }
  function renderDiscount(code, quote) {
    appliedCode = code;
    codeInput.readOnly = Boolean(code);
    apply.hidden = Boolean(code);
    remove.hidden = !code;
    document.querySelector("#subtotal-row").hidden = !quote;
    document.querySelector("#discount-row").hidden = !quote;
    if (quote) {
      document.querySelector("#discount-subtotal").textContent =
        CineSnack.dinhDangTien(quote.subtotal);
      document.querySelector("#discount-amount").textContent =
        "−" + CineSnack.dinhDangTien(quote.discount);
    }
    const total = CineSnack.dinhDangTien(
      quote?.total ?? CineSnack.tinhTien(g).tong,
    );
    document.querySelector("#tom-tat-tong").textContent = total;
    document.querySelector("#xac-nhan-tong").textContent = total;
    hienNutThanhToan(total);
  }
  function resetDiscount(message) {
    previewVersion++;
    previewing = false;
    apply.disabled = false;
    nut.disabled = false;
    renderDiscount("", null);
    status.textContent = message;
  }
  codeInput.addEventListener("input", () => resetDiscount(""));
  email.addEventListener("input", () => {
    if (previewing || appliedCode)
      resetDiscount("Email đã thay đổi. Hãy áp dụng lại mã.");
  });
  remove.addEventListener("click", () => {
    codeInput.value = "";
    resetDiscount("Đã gỡ mã giảm giá.");
    codeInput.focus();
  });
  apply.addEventListener("click", async () => {
    const code = codeInput.value.trim();
    if (!code) {
      status.textContent = "Vui lòng nhập mã giảm giá.";
      codeInput.focus();
      return;
    }
    if (!email.reportValidity()) return;
    const version = ++previewVersion;
    previewing = true;
    apply.disabled = true;
    nut.disabled = true;
    status.textContent = "Đang kiểm tra mã…";
    try {
      const quote = await CineSnackApi.goi("/api/discounts/preview", {
        method: "POST",
        body: orderBody(code),
      });
      if (version !== previewVersion) return;
      codeInput.value = code;
      renderDiscount(code, quote);
      status.textContent = "Đã áp dụng mã " + code + ".";
      remove.focus();
    } catch (error) {
      if (version === previewVersion) status.textContent = error.message;
    } finally {
      if (version === previewVersion) {
        previewing = false;
        apply.disabled = false;
        nut.disabled = false;
      }
    }
  });
  codeInput.addEventListener("keydown", (event) => {
    if (event.key === "Enter" && !appliedCode) {
      event.preventDefault();
      apply.click();
    }
  });
  nut.disabled = true;
  try {
    user = await CineSnackApi.taiKhoan();
    if (
      user?.role === "QUAN_TRI" ||
      (user?.role === "NHAN_VIEN" &&
        new URLSearchParams(location.search).get("mode") !== "counter")
    ) {
      location.replace("booking.html");
      return;
    }
    if (user?.role === "NHAN_VIEN") {
      document.querySelector("#counter-total").hidden = false;
      document.querySelector("#counter-total strong").textContent =
        CineSnack.dinhDangTien(CineSnack.tinhTien(g).tong);
      document.querySelector("#sua-dat-ve").href +=
        (g.phim ? "&" : "?") + "mode=counter";
      document.querySelector("#xac-nhan-sua").href =
        document.querySelector("#sua-dat-ve").href;
    }
    if (user) email.value = user.email;
    if (user?.role === "NHAN_VIEN") {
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
    } else if (!user) {
      document.querySelector("#checkout-guest-note").hidden = false;
      document.querySelector("#checkout-guest-note").textContent =
        "Bạn đang đặt với tư cách khách. Nhập email để tiếp tục, không cần đăng nhập.";
      document.querySelector("#checkout-login").hidden = false;
    }
    voucher.hidden = user?.role === "NHAN_VIEN";
    hienNutThanhToan(document.querySelector("#tom-tat-tong").textContent);
    nut.disabled = false;
  } catch (e) {
    loi.textContent = e.message;
    nut.disabled = true;
  }
  openQr.addEventListener("click", () => {
    if (paidOrderUrl) location.href = paidOrderUrl;
    else if (deadline?.isActive()) qrDialog.showModal();
  });
  async function copyQr(value) {
    if (!value) return;
    try {
      await navigator.clipboard.writeText(value);
      qrStatus.textContent = "Đã sao chép.";
    } catch {
      qrStatus.textContent =
        "Không thể sao chép tự động. Hãy nhấn giữ để chọn và sao chép.";
    }
  }
  document
    .querySelector("#checkout-copy-account")
    .addEventListener("click", () => copyQr(currentQr?.accountNo));
  document
    .querySelector("#checkout-copy-content")
    .addEventListener("click", () => copyQr(currentQr?.content));
  async function hienQr(ma, orderUrl, staff) {
    const qrError = document.querySelector("#checkout-qr-error");
    document.querySelector("#checkout-order-link").href = orderUrl;
    document.querySelector("#checkout-order-link").textContent = staff
      ? "Mở đơn để xác nhận thanh toán"
      : "Xem trạng thái đơn";
    document.querySelector("#checkout-qr-code").textContent = ma;
    if (!deadline?.isActive()) return;
    document.querySelector("#checkout-qr-image").replaceChildren();
    for (const id of ["bank", "account", "account-name", "amount", "content"])
      document.querySelector("#checkout-" + id).textContent = "";
    currentQr = null;
    if (currentQrPngUrl) URL.revokeObjectURL(currentQrPngUrl);
    currentQrPngUrl = null;
    downloadQr.hidden = true;
    downloadQr.removeAttribute("href");
    qrStatus.textContent = "";
    qrError.textContent = "";
    qrDialog.showModal();
    try {
      const prefix = user ? "/api/orders" : "/api/guest/orders";
      const requestedAt = Date.now();
      const qr = await CineSnackApi.goi(
        `${prefix}/${encodeURIComponent(ma)}/payment-qr`,
      );
      if (!deadline.isActive()) return;
      if (qr.expiresAt && qr.serverTime)
        watchDeadline(qr.expiresAt, qr.serverTime, requestedAt);
      if (!deadline.isActive()) return;
      currentQr = qr;
      const image = document.createElement("img");
      image.width = 260;
      image.height = 260;
      image.crossOrigin = "anonymous";
      image.alt = `QR chuyển khoản ${CineSnack.dinhDangTien(qr.amount)}, nội dung ${qr.content}`;
      image.addEventListener("load", async () => {
        if (!deadline.isActive() || currentQr !== qr) return;
        try {
          const png = await CineSnack.qrPngUrl(image);
          if (!deadline.isActive() || currentQr !== qr) {
            URL.revokeObjectURL(png);
            return;
          }
          currentQrPngUrl = png;
          downloadQr.href = currentQrPngUrl;
          downloadQr.download = `CineSnack-${ma}.png`;
          downloadQr.hidden = false;
        } catch {
          if (!deadline.isActive()) return;
          qrStatus.textContent =
            "Không tạo được ảnh PNG từ QR. Bạn vẫn có thể quét mã đang hiển thị.";
        }
      });
      image.addEventListener("error", () => {
        if (!deadline.isActive()) return;
        image.remove();
        qrError.textContent = "Không tải được ảnh QR. Mở đơn để thử lại.";
      });
      image.src = qr.imageUrl;
      document.querySelector("#checkout-qr-image").replaceChildren(image);
      for (const [id, value] of Object.entries({
        bank: qr.bankName,
        account: qr.accountNo,
        "account-name": qr.accountName,
        amount: CineSnack.dinhDangTien(qr.amount),
        content: qr.content,
      }))
        document.querySelector("#checkout-" + id).textContent = value || "—";
      if (qr.autoConfirm) {
        const note = document.querySelector("#checkout-qr-note");
        note.textContent =
          "Chuyển đúng số tiền và nội dung. CineSnack sẽ tự cập nhật khi nhận được giao dịch.";
        stopWatchingPayment = CineSnackDeadline.watchOrder(
          `${prefix}/${encodeURIComponent(ma)}`,
          (status) => {
            if (status === "HUY") {
              removeQr();
              qrError.textContent = loi.textContent =
                "Đơn đã hủy. Không chuyển tiền cho đơn này.";
              return;
            }
            removeQr();
            paidOrderUrl = orderUrl;
            openQr.disabled = false;
            openQr.textContent = "Xem đơn đã thanh toán";
            document.querySelector("#checkout-order-link").textContent =
              "Xem đơn đã thanh toán";
            if (qrDialog.open) qrDialog.close();
            CineSnackOrderQr.showSuccess({
              hasEmail: Boolean(email.value.trim()),
              hasTickets: g.ghe.length > 0,
              orderUrl,
            });
          },
        );
      }
    } catch (error) {
      if (!deadline.isActive()) return;
      qrError.textContent =
        error.message + " Đơn đã được tạo; bạn có thể mở đơn để xem lại.";
    }
  }
  form.addEventListener("submit", async (e) => {
    e.preventDefault();
    if (gui || previewing || khongRo || nut.disabled) return;
    if (maDaTao) {
      location.href =
        "orders.html?code=" +
        encodeURIComponent(maDaTao) +
        (user ? "" : "&guest=1");
      return;
    }
    if (!CineSnack.gioHopLe(g)) {
      loi.textContent =
        "Suất chiếu đã bắt đầu hoặc giỏ không hợp lệ. Vui lòng chọn lại.";
      return;
    }
    if (!voucher.hidden && codeInput.value.trim() && !appliedCode) {
      status.textContent = "Hãy áp dụng mã hoặc xóa mã để tiếp tục thanh toán.";
      codeInput.focus();
      return;
    }
    gui = true;
    voucher.disabled = true;
    email.readOnly = true;
    nut.disabled = true;
    nut.setAttribute("aria-busy", "true");
    loi.textContent = "Đang tạo đơn…";
    try {
      const staff = user?.role === "NHAN_VIEN";
      const requestedAt = Date.now();
      const d = await CineSnackApi.goi(
        staff
          ? "/api/admin/orders"
          : user
            ? "/api/orders"
            : "/api/guest/orders",
        {
          method: "POST",
          body: orderBody(staff ? "" : appliedCode),
        },
      );
      maDaTao = d.code;
      try {
        sessionStorage.removeItem(CineSnack.khoaGio);
      } catch {}
      const orderUrl = staff
        ? "admin.html?code=" + encodeURIComponent(d.code)
        : "orders.html?code=" +
          encodeURIComponent(d.code) +
          (user ? "" : "&guest=1");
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
      khongRo = !error.status;
      loi.textContent =
        error.message + " Bạn có thể kiểm tra Đơn của tôi trước khi thử lại.";
    } finally {
      gui = false;
      voucher.disabled = Boolean(maDaTao) || khongRo;
      email.readOnly = Boolean(maDaTao) || khongRo;
      nut.disabled = khongRo;
      nut.removeAttribute("aria-busy");
    }
  });
})();
