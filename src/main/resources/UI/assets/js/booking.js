"use strict";
(async () => {
  const o = (id) => document.getElementById(id);
  const state = CineSnackBooking.createState();
  const { g } = state;
  const luu = CineSnack.layGio();
  const params = new URLSearchParams(location.search);
  let user;
  try {
    user = await CineSnackApi.taiKhoan();
  } catch (error) {
    o("dat-ve-loi").textContent = error.message;
    return;
  }
  const worker = ["NHAN_VIEN", "QUAN_TRI"].includes(user?.role);
  const counterMode = user?.role === "NHAN_VIEN" && params.get("mode") === "counter";
  const viewOnly = worker && !counterMode;
  if (worker) {
    document.body.classList.add("ops");
    o("ghe-tieu-de").textContent = viewOnly ? "Sơ đồ ghế" : "Chọn ghế cho khách";
    o("combo-tieu-de").textContent = "Bắp nước và combo";
    document.querySelector('label[for="chon-phim"]').textContent = "Phim";
  }
  if (viewOnly) {
    document.body.classList.add("booking-view-only");
    o("booking-view-note").hidden = false;
    document.querySelector(".trang-mo-dau h1").textContent = "Lịch chiếu & sơ đồ ghế";
    document.querySelector(".trang-mo-dau .bao > p").textContent = "Chọn phim và suất chiếu để xem tình trạng ghế của rạp.";
    for (const selector of [".tien-trinh-buoc", ".don-tom-tat", ".dat-ve-di-dong", "#combo"])
      document.querySelector(selector).hidden = true;
    o("counter-booking-link").hidden = user?.role !== "NHAN_VIEN";
    o("counter-booking-link").href = "booking.html?mode=counter" +
      (params.has("phim") ? "&phim=" + encodeURIComponent(params.get("phim")) : "");
  } else if (counterMode) {
    document.querySelector(".trang-mo-dau h1").textContent = "Bán vé tại quầy";
    document.querySelector(".trang-mo-dau .bao > p").textContent = "Chọn vé và bắp nước cho khách mua trực tiếp tại rạp.";
  }
  const maYeuCau = Number(params.get("phim"));
  const chiMuaBap = !viewOnly && params.get("snacks") === "1";
  const khoiPhuc =
    !viewOnly && CineSnack.gioHopLe(luu) &&
    (!params.has("phim") || maYeuCau === luu.phim?.id) &&
    (!chiMuaBap || !luu.phim);
  const loi = (text) => {
    o("dat-ve-loi").textContent = text;
  };
  const { capNhat } = CineSnackBooking.createSummary({ state, o, viewOnly });
  const { chonSuat, hienTrangThaiGhe } = CineSnackBooking.createSeats({ state, o, loi, worker, viewOnly, capNhat });
  const { doiPhim } = CineSnackBooking.createShowtimes({ state, o, loi, capNhat, chonSuat, hienTrangThaiGhe });
  const { hienFood } = CineSnackBooking.createSnacks({ state, o, viewOnly, capNhat });
  o("di-dong-tiep").addEventListener("click", () => o("tiep-dat-ve").click());
  o("chon-phim").addEventListener("change", () => doiPhim());
  o("tiep-dat-ve").addEventListener("click", () => {
    if (viewOnly) return;
    if (!CineSnack.gioHopLe(g)) {
      loi("Suất hoặc lựa chọn không còn hợp lệ. Hãy chọn lại.");
      return;
    }
    try {
      state.luuGio();
      location.href = counterMode ? "checkout.html?mode=counter" : "checkout.html";
    } catch {
      loi(
        "Trình duyệt không cho phép lưu giỏ. Bật lưu trữ của trang để tiếp tục.",
      );
    }
  });
  capNhat();
  try {
    const [p, f] = await Promise.all([
      CineSnackApi.goi("/api/movies?status=DANG_CHIEU&size=100"),
      CineSnackApi.goi("/api/snacks"),
    ]);
    state.phim = p;
    state.food = f;
    const ma = khoiPhuc ? luu.phim?.id : maYeuCau;
    if (ma && !state.phim.some(movie => movie.id === ma)) {
      const movie = await CineSnackApi.goi("/api/movies/" + ma);
      if (movie.status === "DANG_CHIEU") state.phim.push(movie);
    }
    o("chon-phim").replaceChildren();
    const empty = document.createElement("option");
    empty.value = "";
    empty.textContent = "Chọn phim";
    o("chon-phim").append(empty);
    const onlySnacks = document.createElement("option");
    onlySnacks.value = "snacks";
    onlySnacks.textContent = "Chỉ mua bắp nước";
    if (!viewOnly) o("chon-phim").append(onlySnacks);
    for (const p of state.phim) {
      const option = document.createElement("option");
      option.value = p.id;
      option.textContent = p.name;
      o("chon-phim").append(option);
    }
    o("chon-phim").value = String(
      state.phim.find((p) => p.id === ma)?.id ||
        (chiMuaBap || (khoiPhuc && !luu.phim) ? "snacks" : ""),
    );
    if (khoiPhuc) {
      state.khoiPhucMon(state.food, luu);
    }
    hienFood();
    await doiPhim(khoiPhuc ? luu.maSuatChieu : null);
    if (khoiPhuc && g.maSuatChieu === luu.maSuatChieu) {
      state.khoiPhucGhe(state.ghe, luu);
      document
        .querySelectorAll("[data-ghe-id]")
        .forEach((n) =>
          n.setAttribute(
            "aria-pressed",
            String(n.dataset.seatIds.split(" ").every((id) =>
              g.ghe.some((seat) => seat.id === Number(id)))),
          ),
        );
      if (g.ghe.length !== luu.ghe.length)
        loi("Một số ghế đã được giữ hoặc ngừng bán. Vui lòng chọn lại ghế.");
    } else if (khoiPhuc && luu.ghe.length)
      loi("Suất đã lưu không còn nhận đặt vé. Vui lòng chọn suất mới.");
    capNhat();
  } catch (e) {
    state.dangTai = true;
    hienTrangThaiGhe("Không tải được danh mục. Tải lại trang để thử lại.");
    loi(e.message + " Tải lại trang để thử lại.");
    capNhat();
  }
})();
