"use strict";
CineSnackBooking.taoSuatChieu = ({
  state: trangThai,
  o: layPhanTu,
  loi,
  capNhat,
  chonSuat,
  hienTrangThaiGhe,
}) => {
  const { g: gio } = trangThai;
  function taoNutChon(giaTri, ten, noiDung, duocChon, khiDoi) {
    const nhanLuaChon = document.createElement("label");
    nhanLuaChon.className = "nhan-lua-chon";
    const oChon = document.createElement("input");
    Object.assign(oChon, { type: "radio", name: ten, value: String(giaTri), checked: duocChon });
    const chuThich = document.createElement("span");
    chuThich.textContent = noiDung;
    oChon.addEventListener("change", khiDoi);
    nhanLuaChon.append(oChon, chuThich);
    return nhanLuaChon;
  }
  function hienGio(ngayChon, maUuTien = null) {
    trangThai.ngayChon = ngayChon;
    layPhanTu("chon-gio").replaceChildren();
    const danhSach = trangThai.suat.filter(
      (suatChieu) => CineSnack.ngaySuat(suatChieu.startsAt) === ngayChon,
    );
    const daChon = maUuTien ? danhSach.find((suatChieu) => suatChieu.id === maUuTien) : null;
    for (const suatChieu of danhSach)
      layPhanTu("chon-gio").append(
        taoNutChon(
          suatChieu.id,
          "gio",
          CineSnack.gioSuat(suatChieu.startsAt) + " · " + suatChieu.roomName,
          suatChieu.id === daChon?.id,
          () => chonSuat(suatChieu, true),
        ),
      );
    return chonSuat(daChon || null);
  }
  function hienTuan() {
    const danhSach = trangThai.ngay.slice(trangThai.batDauTuan, trangThai.batDauTuan + 7);
    layPhanTu("chon-ngay-dieu-huong").hidden = trangThai.ngay.length === 0;
    layPhanTu("chon-ngay").replaceChildren();
    for (const ngay of danhSach)
      layPhanTu("chon-ngay").append(
        taoNutChon(ngay, "ngay", CineSnack.dinhDangNgay(ngay), ngay === trangThai.ngayChon, () =>
          hienGio(ngay),
        ),
      );
    layPhanTu("ngay-khoang").textContent = danhSach.length
      ? `${CineSnack.dinhDangNgay(danhSach[0])} – ${CineSnack.dinhDangNgay(danhSach.at(-1))}`
      : "";
    layPhanTu("ngay-truoc").disabled = trangThai.batDauTuan === 0;
    layPhanTu("ngay-sau").disabled = trangThai.batDauTuan + 7 >= trangThai.ngay.length;
  }
  for (const [maPhanTu, buocDoi] of [
    ["ngay-truoc", -7],
    ["ngay-sau", 7],
  ])
    layPhanTu(maPhanTu).addEventListener("click", () => {
      trangThai.batDauTuan = Math.max(
        0,
        Math.min(trangThai.batDauTuan + buocDoi, Math.floor((trangThai.ngay.length - 1) / 7) * 7),
      );
      trangThai.ngayChon = trangThai.ngay[trangThai.batDauTuan];
      hienTuan();
      hienGio(trangThai.ngayChon);
    });
  async function doiPhim(maUuTien = null) {
    const lan = ++trangThai.lanTai;
    gio.phim =
      trangThai.phim.find((phimChon) => phimChon.id === Number(layPhanTu("chon-phim").value)) ||
      null;
    gio.ghe = [];
    gio.suat = null;
    gio.maSuatChieu = null;
    trangThai.dangTai = true;
    capNhat();
    layPhanTu("chon-ngay").replaceChildren();
    trangThai.ngay = [];
    hienTuan();
    layPhanTu("chon-gio").replaceChildren();
    layPhanTu("hang-ghe").replaceChildren();
    layPhanTu("ghe-loi").textContent = "";
    layPhanTu("ghe-thu-lai").hidden = true;
    hienTrangThaiGhe(
      gio.phim
        ? "Đang tải suất chiếu…"
        : layPhanTu("chon-phim").value === "snacks"
          ? "Chỉ mua bắp nước: không cần chọn ghế."
          : "Chọn phim trước để xem suất chiếu.",
    );
    loi("");
    if (!gio.phim) {
      trangThai.dangTai = false;
      capNhat();
      return;
    }
    try {
      const danhSach = await CineSnackApi.goi("/api/showtimes?movieId=" + gio.phim.id);
      if (lan !== trangThai.lanTai) return;
      trangThai.suat = danhSach;
      trangThai.ngay = [
        ...new Set(danhSach.map((suatChieu) => CineSnack.ngaySuat(suatChieu.startsAt))),
      ];
      const daChon = danhSach.find((suatChieu) => suatChieu.id === maUuTien);
      trangThai.ngayChon = daChon ? CineSnack.ngaySuat(daChon.startsAt) : trangThai.ngay[0];
      trangThai.batDauTuan =
        Math.floor(Math.max(0, trangThai.ngay.indexOf(trangThai.ngayChon)) / 7) * 7;
      hienTuan();
      if (trangThai.ngay.length) await hienGio(trangThai.ngayChon, maUuTien);
      else {
        trangThai.dangTai = false;
        hienTrangThaiGhe("Phim chưa có suất chiếu để chọn ghế.");
        loi("Phim chưa có suất nhận đặt vé. Bạn có thể mua bắp nước riêng.");
        capNhat();
      }
    } catch (loiGoi) {
      if (lan === trangThai.lanTai) {
        trangThai.dangTai = false;
        hienTrangThaiGhe("Không tải được suất chiếu. Vui lòng chọn lại phim để thử lại.");
        loi(loiGoi.message);
        capNhat();
      }
    }
  }

  return { doiPhim };
};
