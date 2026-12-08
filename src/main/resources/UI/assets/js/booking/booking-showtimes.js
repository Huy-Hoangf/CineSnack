"use strict";
CineSnackBooking.createShowtimes = ({ state, o, loi, capNhat, chonSuat, hienTrangThaiGhe }) => {
  const { g } = state;
  function radio(v, ten, text, checked, change) {
    const label = document.createElement("label");
    label.className = "nhan-lua-chon";
    const i = document.createElement("input");
    Object.assign(i, { type: "radio", name: ten, value: String(v), checked });
    const span = document.createElement("span");
    span.textContent = text;
    i.addEventListener("change", change);
    label.append(i, span);
    return label;
  }
  function hienGio(selectedDay, maUuTien = null) {
    state.ngayChon = selectedDay;
    o("chon-gio").replaceChildren();
    const ds = state.suat.filter((s) => CineSnack.ngaySuat(s.startsAt) === selectedDay);
    const daChon = maUuTien ? ds.find((s) => s.id === maUuTien) : null;
    for (const s of ds)
      o("chon-gio").append(
        radio(
          s.id,
          "gio",
          CineSnack.gioSuat(s.startsAt) + " · " + s.roomName,
          s.id === daChon?.id,
          () => chonSuat(s, true),
        ),
      );
    return chonSuat(daChon || null);
  }
  function hienTuan() {
    const ds = state.ngay.slice(state.batDauTuan, state.batDauTuan + 7);
    o("chon-ngay-dieu-huong").hidden = state.ngay.length === 0;
    o("chon-ngay").replaceChildren();
    for (const n of ds)
      o("chon-ngay").append(
        radio(n, "ngay", CineSnack.dinhDangNgay(n), n === state.ngayChon, () =>
          hienGio(n),
        ),
      );
    o("ngay-khoang").textContent = ds.length
      ? `${CineSnack.dinhDangNgay(ds[0])} – ${CineSnack.dinhDangNgay(ds.at(-1))}`
      : "";
    o("ngay-truoc").disabled = state.batDauTuan === 0;
    o("ngay-sau").disabled = state.batDauTuan + 7 >= state.ngay.length;
  }
  for (const [id, delta] of [
    ["ngay-truoc", -7],
    ["ngay-sau", 7],
  ])
    o(id).addEventListener("click", () => {
      state.batDauTuan = Math.max(
        0,
        Math.min(state.batDauTuan + delta, Math.floor((state.ngay.length - 1) / 7) * 7),
      );
      state.ngayChon = state.ngay[state.batDauTuan];
      hienTuan();
      hienGio(state.ngayChon);
    });
  async function doiPhim(maUuTien = null) {
    const lan = ++state.lanTai;
    g.phim = state.phim.find((p) => p.id === Number(o("chon-phim").value)) || null;
    g.ghe = [];
    g.suat = null;
    g.maSuatChieu = null;
    state.dangTai = true;
    capNhat();
    o("chon-ngay").replaceChildren();
    state.ngay = [];
    hienTuan();
    o("chon-gio").replaceChildren();
    o("hang-ghe").replaceChildren();
    o("ghe-loi").textContent = "";
    o("ghe-thu-lai").hidden = true;
    hienTrangThaiGhe(
      g.phim
        ? "Đang tải suất chiếu…"
        : o("chon-phim").value === "snacks"
          ? "Chỉ mua bắp nước: không cần chọn ghế."
          : "Chọn phim trước để xem suất chiếu.",
    );
    loi("");
    if (!g.phim) {
      state.dangTai = false;
      capNhat();
      return;
    }
    try {
      const ds = await CineSnackApi.goi("/api/showtimes?movieId=" + g.phim.id);
      if (lan !== state.lanTai) return;
      state.suat = ds;
      state.ngay = [...new Set(ds.map((s) => CineSnack.ngaySuat(s.startsAt)))];
      const daChon = ds.find((s) => s.id === maUuTien);
      state.ngayChon = daChon ? CineSnack.ngaySuat(daChon.startsAt) : state.ngay[0];
      state.batDauTuan = Math.floor(Math.max(0, state.ngay.indexOf(state.ngayChon)) / 7) * 7;
      hienTuan();
      if (state.ngay.length) await hienGio(state.ngayChon, maUuTien);
      else {
        state.dangTai = false;
        hienTrangThaiGhe("Phim chưa có suất chiếu để chọn ghế.");
        loi("Phim chưa có suất nhận đặt vé. Bạn có thể mua bắp nước riêng.");
        capNhat();
      }
    } catch (e) {
      if (lan === state.lanTai) {
        state.dangTai = false;
        hienTrangThaiGhe(
          "Không tải được suất chiếu. Vui lòng chọn lại phim để thử lại.",
        );
        loi(e.message);
        capNhat();
      }
    }
  }

  return { doiPhim };
};
