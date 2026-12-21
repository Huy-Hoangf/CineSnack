"use strict";
(async () => {
  const gio = CineSnack.layGio(),
    loi = document.querySelector("#thanh-toan-loi");
  if (!CineSnack.gioHopLe(gio)) {
    document.querySelector("#trong-thanh-toan").hidden = false;
    return;
  }
  document.querySelector("#thanh-toan-noi-dung").hidden = false;
  CineSnack.hienTomTat(gio);
  document.querySelector("#sua-dat-ve").href = gio.phim
    ? "booking.html?phim=" + gio.phim.id
    : "booking.html";
  document.querySelector("#xac-nhan-phim").textContent = gio.phim?.name || "Đơn bắp nước";
  document.querySelector("#xac-nhan-suat").textContent = gio.suat
    ? CineSnack.dinhDangSuat(gio.suat.startsAt) + " · " + gio.suat.roomName
    : "Không đặt vé";
  document.querySelector("#xac-nhan-ghe").textContent = gio.ghe.length
    ? gio.ghe.map((ghe) => ghe.code).join(", ")
    : "Không đặt vé";
  document.querySelector("#xac-nhan-tong").textContent = CineSnack.dinhDangTien(
    CineSnack.tinhTien(gio).tong,
  );
  document.querySelector("#xac-nhan-sua").href = document.querySelector("#sua-dat-ve").href;
  const bieuMau = document.querySelector("#thanh-toan-bieu-mau"),
    nut = bieuMau.querySelector("button[type=submit]"),
    oEmail = document.querySelector("#khach-email"),
    hopQr = document.querySelector("#checkout-qr-dialog"),
    nutMoQr = document.querySelector("#checkout-open-qr"),
    nutTaiQr = document.querySelector("#checkout-download-qr"),
    trangThaiQr = document.querySelector("#checkout-qr-action-status");
  const hienNutThanhToan = (tongTien) => {
    nut.textContent =
      trangThai.user?.role === "NHAN_VIEN" ? "Tạo đơn tại quầy" : "Thanh toán " + tongTien;
    if (trangThai.user?.role === "NHAN_VIEN")
      document.querySelector("#counter-total strong").textContent = tongTien;
  };
  const trangThai = {
    user: undefined,
    gui: false,
    maDaTao: undefined,
    khongRo: false,
    appliedCode: "",
    previewVersion: 0,
    previewing: false,
  };
  const khungUuDai = document.querySelector("#checkout-discount"),
    oNhapMa = document.querySelector("#discount-code"),
    nutApDung = document.querySelector("#discount-apply"),
    nutGoMa = document.querySelector("#discount-remove"),
    trangThaiUuDai = document.querySelector("#discount-status");
  const maQr = CineSnackCheckout.taoHopQr({
    state: trangThai,
    g: gio,
    loi,
    email: oEmail,
    qrDialog: hopQr,
    openQr: nutMoQr,
    downloadQr: nutTaiQr,
    qrStatus: trangThaiQr,
  });
  const thanhToan = CineSnackCheckout.taoThanhToan({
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
    watchDeadline: maQr.theoDoiHan,
    hienQr: maQr.hienQr,
  });
  const uuDai = CineSnackCheckout.taoUuDai({
    state: trangThai,
    g: gio,
    nut,
    email: oEmail,
    voucher: khungUuDai,
    codeInput: oNhapMa,
    apply: nutApDung,
    remove: nutGoMa,
    status: trangThaiUuDai,
    hienNutThanhToan,
    orderBody: thanhToan.taoNoiDungDon,
  });
  nut.disabled = true;
  try {
    trangThai.user = await CineSnackApi.taiKhoan();
    if (
      trangThai.user?.role === "QUAN_TRI" ||
      (trangThai.user?.role === "NHAN_VIEN" &&
        new URLSearchParams(location.search).get("mode") !== "counter")
    ) {
      location.replace("booking.html");
      return;
    }
    if (trangThai.user?.role === "NHAN_VIEN") {
      document.querySelector("#counter-total").hidden = false;
      document.querySelector("#counter-total strong").textContent = CineSnack.dinhDangTien(
        CineSnack.tinhTien(gio).tong,
      );
      document.querySelector("#sua-dat-ve").href += (gio.phim ? "&" : "?") + "mode=counter";
      document.querySelector("#xac-nhan-sua").href = document.querySelector("#sua-dat-ve").href;
    }
    if (trangThai.user) oEmail.value = trangThai.user.email;
    if (trangThai.user?.role === "NHAN_VIEN") {
      oEmail.value = "";
      oEmail.required = false;
      document.querySelector("#khach-email-label").textContent = "Email khách (không bắt buộc)";
      document.querySelector("#khach-email-help").textContent =
        "Để trống nếu khách không cần nhận thông tin đơn qua email.";
      document.querySelector("#checkout-payment-title").textContent = "Tạo đơn tại quầy";
      document.querySelector("#checkout-payment-note").textContent =
        "Chọn cách khách thanh toán. Nhân viên xác nhận sau khi đã nhận tiền.";
      document.querySelector("#checkout-staff-method").hidden = false;
      CineSnackCheckout.ganThanhVienTaiQuay({
        trangThai, gio, nut, oEmail, uuDai,
      });
    } else if (!trangThai.user) {
      document.querySelector("#checkout-guest-note").hidden = false;
      document.querySelector("#checkout-guest-note").textContent =
        "Bạn đang đặt với tư cách khách. Nhập email để tiếp tục, không cần đăng nhập.";
      document.querySelector("#checkout-login").hidden = false;
    }
    khungUuDai.hidden = trangThai.user?.role === "NHAN_VIEN";
    if (trangThai.user?.role === "KHACH_HANG") {
      oNhapMa.disabled = true;
      try {
        await uuDai.lamMoiUuDaiThanhVien();
      } finally {
        oNhapMa.disabled = false;
      }
    }
    hienNutThanhToan(document.querySelector("#tom-tat-tong").textContent);
    nut.disabled = false;
  } catch (e) {
    loi.textContent = e.message;
    nut.disabled = true;
  }
  maQr.ganSuKien();
  thanhToan.ganSuKien();
})();
