"use strict";
CineSnackBooking.createSeats = ({ state, o, loi, worker, viewOnly, capNhat }) => {
  const { g } = state;
  function hienTrangThaiGhe(text) {
    o("ghe-trang-thai").textContent = text;
    o("ghe-so-do-khung").hidden = Boolean(text);
  }
  const vungGhe = o("ghe-cuon");
  function capNhatGoiYCuon() {
    const coTheCuon = vungGhe.scrollWidth > vungGhe.clientWidth + 1;
    const conBenPhai =
      vungGhe.scrollLeft + vungGhe.clientWidth < vungGhe.scrollWidth - 1;
    o("ghe-goi-y-cuon").hidden = !coTheCuon;
    o("ghe-khung-cuon").classList.toggle(
      "con-ghe-ben-phai",
      coTheCuon && conBenPhai,
    );
  }
  vungGhe.addEventListener("scroll", capNhatGoiYCuon);
  window.addEventListener("resize", capNhatGoiYCuon);
  o("ghe-bo-chon").addEventListener("click", () => {
    if (viewOnly || !g.ghe.length) return;
    g.ghe = [];
    o("hang-ghe").querySelectorAll('[aria-pressed="true"]').forEach((button) => {
      button.setAttribute("aria-pressed", "false");
    });
    o("ghe-loi").textContent = "";
    o("ghe-tieu-de").focus();
    capNhat();
  });
  o("ghe-thu-lai").addEventListener("click", () => {
    if (!g.suat) return;
    o("ghe-tieu-de").focus();
    chonSuat(g.suat);
  });
  async function chonSuat(s, fromPicker = false) {
    const lan = ++state.lanTai;
    if (worker) o("ghe-tieu-de").textContent = s
      ? [s.movieName || g.phim?.name, s.roomName, CineSnack.gioSuat(s.startsAt)].filter(Boolean).join(" · ")
      : viewOnly ? "Sơ đồ ghế" : "Chọn ghế cho khách";
    g.suat = s;
    g.maSuatChieu = s?.id || null;
    g.ghe = [];
    state.ghe = [];
    o("ghe-loi").textContent = "";
    o("ghe-thu-lai").hidden = true;
    loi("");
    hienTrangThaiGhe(s ? "Đang tải sơ đồ ghế…" : "Chọn suất chiếu để xem ghế.");
    state.dangTai = true;
    capNhat();
    o("hang-ghe").replaceChildren();
    if (!s) {
      state.dangTai = false;
      capNhat();
      return;
    }
    try {
      const ds = await CineSnackApi.goi(`/api/showtimes/${s.id}/seats`);
      if (lan !== state.lanTai) return;
      state.ghe = ds;
      hienTrangThaiGhe(ds.length ? "" : "Suất chiếu chưa được cấu hình ghế.");
      const hang = new Map();
      const theoId = new Map(ds.map((v) => [v.id, v]));
      const daVe = new Set();
      for (const v of ds) {
        if (daVe.has(v.id)) continue;
        const partner = v.type === "COUPLE" ? theoId.get(v.partnerId) : null;
        const capGhe = partner?.partnerId === v.id ? [v, partner] : [v];
        if (capGhe.length === 2) {
          capGhe.sort((a, b) => a.code.localeCompare(b.code, "vi", { numeric: true }));
          daVe.add(partner.id);
        }
        const conTrong = capGhe.every((seat) => seat.available) &&
          (v.type !== "COUPLE" || capGhe.length === 2);
        const ma = /^[A-Za-z]+/.exec(v.code)?.[0] || "Ghế";
        if (!hang.has(ma)) {
          const row = document.createElement("div");
          row.className = "hang-ghe";
          const name = document.createElement("span");
          name.textContent = ma;
          row.append(name);
          hang.set(ma, row);
          o("hang-ghe").append(row);
        }
        const b = document.createElement("button");
        b.type = "button";
        b.className = "nut-ghe";
        if (v.type === "VIP") b.classList.add("vip");
        if (capGhe.length === 2) b.classList.add("couple");
        if (/^[A-Za-z]+7$/.test(capGhe[0].code)) b.classList.add("seat-after-aisle");
        b.dataset.gheId = capGhe[0].id;
        b.dataset.ghe = capGhe.map((seat) => seat.code).join("-");
        b.dataset.seatIds = capGhe.map((seat) => seat.id).join(" ");
        for (const seat of capGhe) {
          const code = document.createElement("span");
          code.textContent = seat.code;
          if (seat.type === "VIP") {
            const label = document.createElement("small");
            label.textContent = "VIP";
            code.append(label);
          }
          b.append(code);
        }
        b.disabled = !conTrong;
        if (viewOnly) b.setAttribute("aria-disabled", "true");
        b.setAttribute("aria-pressed", "false");
        const ten = v.type === "COUPLE" ? "Couple" : v.type === "VIP" ? "VIP" : "thường";
        const gia = capGhe.reduce((total, seat) => total + Number(seat.price), 0);
        b.setAttribute(
          "aria-label",
          `Ghế ${ten} ${capGhe.map((seat) => seat.code).join(" và ")}, ${CineSnack.dinhDangTien(gia)}${conTrong ? ", còn trống" : ", không còn trống"}`,
        );
        b.addEventListener("click", () => {
          if (viewOnly) return;
          loi("");
          const daChon = b.getAttribute("aria-pressed") === "true";
          if (daChon) {
            g.ghe = g.ghe.filter((x) => !capGhe.some((seat) => seat.id === x.id));
          } else {
            if (g.ghe.length + capGhe.length > 10) {
              o("ghe-loi").textContent = "Tối đa 10 ghế mỗi đơn.";
              return;
            }
            g.ghe.push(...capGhe);
          }
          b.setAttribute("aria-pressed", String(!daChon));
          capNhat();
        });
        hang.get(ma).append(b);
      }
      capNhatGoiYCuon();
      if (worker && fromPicker && ds.length) o("ghe-tieu-de").focus();
    } catch (e) {
      if (lan === state.lanTai) {
        hienTrangThaiGhe(
          "Không tải được ghế.",
        );
        o("ghe-thu-lai").hidden = false;
        o("ghe-loi").textContent = e.message;
      }
    } finally {
      if (lan === state.lanTai) {
        state.dangTai = false;
        capNhat();
      }
    }
  }

  return { chonSuat, hienTrangThaiGhe };
};
