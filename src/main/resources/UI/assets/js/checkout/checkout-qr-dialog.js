"use strict";
window.CineSnackCheckout = window.CineSnackCheckout || {};
CineSnackCheckout.createQrDialog = ({ state, g, loi, email, qrDialog, openQr, downloadQr, qrStatus }) => {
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
    if (event.persisted && state.maDaTao) {
      const target = state.user?.role === "NHAN_VIEN" ? "admin.html" : "orders.html";
      location.replace(
        target +
          "?code=" +
          encodeURIComponent(state.maDaTao) +
          (state.user ? "" : "&guest=1"),
      );
    }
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
      const prefix = state.user ? "/api/orders" : "/api/guest/orders";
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
  function attach() {
    openQr.addEventListener("click", () => {
      if (paidOrderUrl) location.href = paidOrderUrl;
      else if (deadline?.isActive()) qrDialog.showModal();
    });
    document
      .querySelector("#checkout-copy-account")
      .addEventListener("click", () => copyQr(currentQr?.accountNo));
    document
      .querySelector("#checkout-copy-content")
      .addEventListener("click", () => copyQr(currentQr?.content));
  }

  return { watchDeadline, hienQr, attach };
};
