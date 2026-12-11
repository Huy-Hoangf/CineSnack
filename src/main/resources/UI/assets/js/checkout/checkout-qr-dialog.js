"use strict";
window.CineSnackCheckout = window.CineSnackCheckout || {};
CineSnackCheckout.taoHopQr = ({ state: trangThaiGiaoDich, g: gio, loi, email, qrDialog: hopQr, openQr: nutMoQr, downloadQr: nutTaiQr, qrStatus: trangThaiQr }) => {
  let maQrHienTai = null;
  let duongDanAnhQr = null;
  let boDemHan = null;
  let dungTheoDoiThanhToan, duongDanDonDaTra;
  function goQr() {
    dungTheoDoiThanhToan?.();
    boDemHan?.stop();
    maQrHienTai = null;
    nutMoQr.disabled = true;
    for (const maMuc of ["account", "content"])
      document.querySelector("#checkout-copy-" + maMuc).disabled = true;
    nutTaiQr.hidden = true;
    nutTaiQr.removeAttribute("href");
    if (duongDanAnhQr) URL.revokeObjectURL(duongDanAnhQr);
    duongDanAnhQr = null;
    document.querySelector("#checkout-qr-image").replaceChildren();
  }
  function hetHanQr() {
    goQr();
    const noiDung =
      "Đã hết thời gian giữ chỗ. Không chuyển tiền cho đơn này. Mở đơn để kiểm tra trạng thái.";
    document.querySelector("#checkout-qr-error").textContent = noiDung;
    loi.textContent = noiDung;
  }
  function theoDoiHan(hetHanLuc, gioMayChu, yeuCauLuc) {
    boDemHan?.stop();
    boDemHan = CineSnackDeadline.start({
      expiresAt: hetHanLuc,
      serverTime: gioMayChu,
      requestedAt: yeuCauLuc,
      onTick: (noiDung) =>
        (document.querySelector("#checkout-countdown").textContent = noiDung),
      onExpire: hetHanQr,
    });
  }
  document.addEventListener("visibilitychange", () => {
    if (!document.hidden) boDemHan?.refresh();
  });
  window.addEventListener("pagehide", () => {
    dungTheoDoiThanhToan?.();
    boDemHan?.stop();
    maQrHienTai = null;
    document.querySelector("#checkout-qr-image").replaceChildren();
    nutTaiQr.hidden = true;
    nutTaiQr.removeAttribute("href");
    if (duongDanAnhQr) URL.revokeObjectURL(duongDanAnhQr);
  });
  window.addEventListener("pageshow", (suKien) => {
    if (suKien.persisted && trangThaiGiaoDich.maDaTao) {
      const dichDen = trangThaiGiaoDich.user?.role === "NHAN_VIEN" ? "admin.html" : "orders.html";
      location.replace(
        dichDen +
          "?code=" +
          encodeURIComponent(trangThaiGiaoDich.maDaTao) +
          (trangThaiGiaoDich.user ? "" : "&guest=1"),
      );
    }
  });
  async function saoChepQr(giaTri) {
    if (!giaTri) return;
    try {
      await navigator.clipboard.writeText(giaTri);
      trangThaiQr.textContent = "Đã sao chép.";
    } catch {
      trangThaiQr.textContent =
        "Không thể sao chép tự động. Hãy nhấn giữ để chọn và sao chép.";
    }
  }
  async function hienQr(ma, duongDanDon, nhanVien) {
    const loiQr = document.querySelector("#checkout-qr-error");
    document.querySelector("#checkout-order-link").href = duongDanDon;
    document.querySelector("#checkout-order-link").textContent = nhanVien
      ? "Mở đơn để xác nhận thanh toán"
      : "Xem trạng thái đơn";
    document.querySelector("#checkout-qr-code").textContent = ma;
    if (!boDemHan?.isActive()) return;
    document.querySelector("#checkout-qr-image").replaceChildren();
    for (const maMuc of ["bank", "account", "account-name", "amount", "content"])
      document.querySelector("#checkout-" + maMuc).textContent = "";
    maQrHienTai = null;
    if (duongDanAnhQr) URL.revokeObjectURL(duongDanAnhQr);
    duongDanAnhQr = null;
    nutTaiQr.hidden = true;
    nutTaiQr.removeAttribute("href");
    trangThaiQr.textContent = "";
    loiQr.textContent = "";
    hopQr.showModal();
    try {
      const duongDanGoc = trangThaiGiaoDich.user ? "/api/orders" : "/api/guest/orders";
      const yeuCauLuc = Date.now();
      const qr = await CineSnackApi.goi(
        `${duongDanGoc}/${encodeURIComponent(ma)}/payment-qr`,
      );
      if (!boDemHan.isActive()) return;
      if (qr.expiresAt && qr.serverTime)
        theoDoiHan(qr.expiresAt, qr.serverTime, yeuCauLuc);
      if (!boDemHan.isActive()) return;
      maQrHienTai = qr;
      const anh = document.createElement("img");
      anh.width = 260;
      anh.height = 260;
      anh.crossOrigin = "anonymous";
      anh.alt = `QR chuyển khoản ${CineSnack.dinhDangTien(qr.amount)}, nội dung ${qr.content}`;
      anh.addEventListener("load", async () => {
        if (!boDemHan.isActive() || maQrHienTai !== qr) return;
        try {
          const anhPng = await CineSnack.qrPngUrl(anh);
          if (!boDemHan.isActive() || maQrHienTai !== qr) {
            URL.revokeObjectURL(anhPng);
            return;
          }
          duongDanAnhQr = anhPng;
          nutTaiQr.href = duongDanAnhQr;
          nutTaiQr.download = `CineSnack-${ma}.png`;
          nutTaiQr.hidden = false;
        } catch {
          if (!boDemHan.isActive()) return;
          trangThaiQr.textContent =
            "Không tạo được ảnh PNG từ QR. Bạn vẫn có thể quét mã đang hiển thị.";
        }
      });
      anh.addEventListener("error", () => {
        if (!boDemHan.isActive()) return;
        anh.remove();
        loiQr.textContent = "Không tải được ảnh QR. Mở đơn để thử lại.";
      });
      anh.src = qr.imageUrl;
      document.querySelector("#checkout-qr-image").replaceChildren(anh);
      for (const [maMuc, giaTri] of Object.entries({
        bank: qr.bankName,
        account: qr.accountNo,
        "account-name": qr.accountName,
        amount: CineSnack.dinhDangTien(qr.amount),
        content: qr.content,
      }))
        document.querySelector("#checkout-" + maMuc).textContent = giaTri || "—";
      if (qr.autoConfirm) {
        const ghiChu = document.querySelector("#checkout-qr-note");
        ghiChu.textContent =
          "Chuyển đúng số tiền và nội dung. CineSnack sẽ tự cập nhật khi nhận được giao dịch.";
        dungTheoDoiThanhToan = CineSnackDeadline.watchOrder(
          `${duongDanGoc}/${encodeURIComponent(ma)}`,
          (trangThai) => {
            if (trangThai === "HUY") {
              goQr();
              loiQr.textContent = loi.textContent =
                "Đơn đã hủy. Không chuyển tiền cho đơn này.";
              return;
            }
            goQr();
            duongDanDonDaTra = duongDanDon;
            nutMoQr.disabled = false;
            nutMoQr.textContent = "Xem đơn đã thanh toán";
            document.querySelector("#checkout-order-link").textContent =
              "Xem đơn đã thanh toán";
            if (hopQr.open) hopQr.close();
            CineSnackOrderQr.showSuccess({
              hasEmail: Boolean(email.value.trim()),
              hasTickets: gio.ghe.length > 0,
              orderUrl: duongDanDon,
            });
          },
        );
      }
    } catch (loiGoi) {
      if (!boDemHan.isActive()) return;
      loiQr.textContent =
        loiGoi.message + " Đơn đã được tạo; bạn có thể mở đơn để xem lại.";
    }
  }
  function ganSuKien() {
    nutMoQr.addEventListener("click", () => {
      if (duongDanDonDaTra) location.href = duongDanDonDaTra;
      else if (boDemHan?.isActive()) hopQr.showModal();
    });
    document
      .querySelector("#checkout-copy-account")
      .addEventListener("click", () => saoChepQr(maQrHienTai?.accountNo));
    document
      .querySelector("#checkout-copy-content")
      .addEventListener("click", () => saoChepQr(maQrHienTai?.content));
  }

  return { theoDoiHan, hienQr, ganSuKien };
};
