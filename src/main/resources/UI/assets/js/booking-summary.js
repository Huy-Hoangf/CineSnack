"use strict";
CineSnack.hienTomTat = function (gio) {
  const tien = CineSnack.tinhTien(gio);
  document.querySelector("#tom-tat-tieu-de").textContent =
    gio.phim?.name || "Đơn bắp nước";
  const anh = document.querySelector("#tom-tat-anh");
  anh.src = CineSnack.poster(gio.phim?.posterUrl);
  anh.alt = gio.phim?.name ? "Poster " + gio.phim.name : "CineSnack";
  document.querySelector("#tom-tat-suat").textContent = gio.suat
    ? CineSnack.dinhDangSuat(gio.suat.startsAt) + " · " + gio.suat.roomName
    : "Không đặt vé";
  document.querySelector("#tom-tat-ghe").textContent = gio.ghe.length
    ? gio.ghe.map((ve) => ve.code).join(", ")
    : "Chưa chọn ghế";
  for (const [khoa, ma] of [
    ["tienVe", "tienVe"],
    ["tienBap", "tienBap"],
    ["tong", "tong"],
  ])
    document.querySelector("#tom-tat-" + ma).textContent =
      CineSnack.dinhDangTien(tien[khoa]);
};
