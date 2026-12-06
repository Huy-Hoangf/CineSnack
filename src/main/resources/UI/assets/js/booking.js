"use strict";
(async () => {
  const o = (id) => document.getElementById(id);
  let phim = [],
    suat = [],
    ghe = [],
    food,
    lanTai = 0,
    dangTai = true;
  let ngay = [],
    batDauTuan = 0,
    ngayChon = null;
  let g = {
    version: 2,
    maSuatChieu: null,
    phim: null,
    suat: null,
    ghe: [],
    snacks: [],
    combos: [],
  };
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
  function hienTrangThaiGhe(text) {
    o("ghe-trang-thai").textContent = text;
    o("ghe-so-do-khung").hidden = Boolean(text);
  }
  function capNhat() {
    CineSnack.hienTomTat(g);
    o("tom-tat-anh").hidden = !g.phim;
    o("tom-tat-tieu-de").textContent = g.phim?.name || "Chọn phim hoặc bắp nước";
    o("booking-summary-movie").textContent = g.phim?.name || "—";
    o("booking-room").hidden = !g.suat?.roomName;
    o("booking-room").textContent = g.suat?.roomName ? "Phòng chiếu · " + g.suat.roomName : "";
    o("ghe-bo-chon").hidden = viewOnly || !g.ghe.length;
    const phimDaChon = o("chon-phim").value;
    const chiBapNuoc = phimDaChon === "snacks";
    const coMon = g.combos.length > 0 || g.snacks.length > 0;
    const tiep = o("tiep-dat-ve");
    tiep.disabled =
      viewOnly || dangTai || !phimDaChon || !CineSnack.gioHopLe(g);
    o("di-dong-tiep").disabled = tiep.disabled;
    const luaChon = g.ghe.length
      ? `${g.ghe.length} ghế đã chọn`
      : coMon ? "Đã chọn bắp nước"
      : chiBapNuoc ? "Chưa chọn bắp nước" : "Chưa chọn ghế";
    o("di-dong-so-ghe").textContent = luaChon;
    o("di-dong-tong").textContent = CineSnack.dinhDangTien(
      CineSnack.tinhTien(g).tong,
    );
    o("tiep-goi-y").textContent = !tiep.disabled
      ? luaChon + "."
      : dangTai ? "Đang tải lựa chọn…"
      : chiBapNuoc ? "Chọn món để tiếp tục."
      : !g.phim ? "Chọn phim hoặc chỉ mua bắp nước."
      : !g.suat ? "Chọn suất chiếu để tiếp tục."
      : "Chọn ghế hoặc bắp nước để tiếp tục.";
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
  o("di-dong-tiep").addEventListener("click", () => o("tiep-dat-ve").click());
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
  async function chonSuat(s, fromPicker = false) {
    const lan = ++lanTai;
    if (worker) o("ghe-tieu-de").textContent = s
      ? [s.movieName || g.phim?.name, s.roomName, CineSnack.gioSuat(s.startsAt)].filter(Boolean).join(" · ")
      : viewOnly ? "Sơ đồ ghế" : "Chọn ghế cho khách";
    g.suat = s;
    g.maSuatChieu = s?.id || null;
    g.ghe = [];
    ghe = [];
    o("ghe-loi").textContent = "";
    o("ghe-thu-lai").hidden = true;
    loi("");
    hienTrangThaiGhe(s ? "Đang tải sơ đồ ghế…" : "Chọn suất chiếu để xem ghế.");
    dangTai = true;
    capNhat();
    o("hang-ghe").replaceChildren();
    if (!s) {
      dangTai = false;
      capNhat();
      return;
    }
    try {
      const ds = await CineSnackApi.goi(`/api/showtimes/${s.id}/seats`);
      if (lan !== lanTai) return;
      ghe = ds;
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
      if (lan === lanTai) {
        hienTrangThaiGhe(
          "Không tải được ghế.",
        );
        o("ghe-thu-lai").hidden = false;
        o("ghe-loi").textContent = e.message;
      }
    } finally {
      if (lan === lanTai) {
        dangTai = false;
        capNhat();
      }
    }
  }
  function hienGio(ngay, maUuTien = null) {
    ngayChon = ngay;
    o("chon-gio").replaceChildren();
    const ds = suat.filter((s) => CineSnack.ngaySuat(s.startsAt) === ngay);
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
    const ds = ngay.slice(batDauTuan, batDauTuan + 7);
    o("chon-ngay-dieu-huong").hidden = ngay.length === 0;
    o("chon-ngay").replaceChildren();
    for (const n of ds)
      o("chon-ngay").append(
        radio(n, "ngay", CineSnack.dinhDangNgay(n), n === ngayChon, () =>
          hienGio(n),
        ),
      );
    o("ngay-khoang").textContent = ds.length
      ? `${CineSnack.dinhDangNgay(ds[0])} – ${CineSnack.dinhDangNgay(ds.at(-1))}`
      : "";
    o("ngay-truoc").disabled = batDauTuan === 0;
    o("ngay-sau").disabled = batDauTuan + 7 >= ngay.length;
  }
  for (const [id, delta] of [
    ["ngay-truoc", -7],
    ["ngay-sau", 7],
  ])
    o(id).addEventListener("click", () => {
      batDauTuan = Math.max(
        0,
        Math.min(batDauTuan + delta, Math.floor((ngay.length - 1) / 7) * 7),
      );
      ngayChon = ngay[batDauTuan];
      hienTuan();
      hienGio(ngayChon);
    });
  async function doiPhim(maUuTien = null) {
    const lan = ++lanTai;
    g.phim = phim.find((p) => p.id === Number(o("chon-phim").value)) || null;
    g.ghe = [];
    g.suat = null;
    g.maSuatChieu = null;
    dangTai = true;
    capNhat();
    o("chon-ngay").replaceChildren();
    ngay = [];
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
      dangTai = false;
      capNhat();
      return;
    }
    try {
      const ds = await CineSnackApi.goi("/api/showtimes?movieId=" + g.phim.id);
      if (lan !== lanTai) return;
      suat = ds;
      ngay = [...new Set(ds.map((s) => CineSnack.ngaySuat(s.startsAt)))];
      const daChon = ds.find((s) => s.id === maUuTien);
      ngayChon = daChon ? CineSnack.ngaySuat(daChon.startsAt) : ngay[0];
      batDauTuan = Math.floor(Math.max(0, ngay.indexOf(ngayChon)) / 7) * 7;
      hienTuan();
      if (ngay.length) await hienGio(ngayChon, maUuTien);
      else {
        dangTai = false;
        hienTrangThaiGhe("Phim chưa có suất chiếu để chọn ghế.");
        loi("Phim chưa có suất nhận đặt vé. Bạn có thể mua bắp nước riêng.");
        capNhat();
      }
    } catch (e) {
      if (lan === lanTai) {
        dangTai = false;
        hienTrangThaiGhe(
          "Không tải được suất chiếu. Vui lòng chọn lại phim để thử lại.",
        );
        loi(e.message);
        capNhat();
      }
    }
  }
  function hienFood() {
    o("chon-combo").replaceChildren();
    if (viewOnly) return;
    if (!food.combos.length && !food.products.length) {
      const empty = document.createElement("p");
      empty.className = "goi-y";
      empty.textContent = "Rạp chưa có bắp nước để đặt.";
      o("chon-combo").append(empty);
      return;
    }
    for (const [key, idKey, ds] of [
      ["combos", "comboId", food.combos],
      ["snacks", "productId", food.products],
    ])
      for (const h of ds) {
        const row = document.createElement("article");
        row.className = "combo-hang";
        const info = document.createElement("div");
        info.className = "combo-mo-ta";
        const name = document.createElement("h3");
        name.textContent = h.name;
        const price = document.createElement("strong");
        price.textContent = CineSnack.dinhDangTien(h.price);
        info.append(name, price);
        const group = document.createElement("div");
        group.className = "chon-luong";
        group.setAttribute("role", "group");
        group.setAttribute("aria-label", "Số lượng " + h.name);
        const output = document.createElement("output");
        const daLuu = g[key].find((v) => v[idKey] === h.id)?.quantity || 0;
        output.textContent = daLuu;
        output.id = `luong-${key}-${h.id}`;
        output.setAttribute("aria-live", "polite");
        const thayDoi = (n) => {
          const old = g[key].find((v) => v[idKey] === h.id);
          const q = (old?.quantity || 0) + n;
          if (q < 0 || q > 10) return;
          g[key] = g[key].filter((v) => v[idKey] !== h.id);
          if (q)
            g[key].push({
              [idKey]: h.id,
              name: h.name,
              quantity: q,
              unitPrice: h.price,
            });
          output.textContent = q;
          tru.disabled = q === 0;
          cong.disabled = q === 10;
          capNhat();
        };
        const tru = document.createElement("button");
        tru.type = "button";
        tru.textContent = "−";
        tru.disabled = daLuu === 0;
        tru.setAttribute("aria-label", "Giảm " + h.name);
        tru.addEventListener("click", () => thayDoi(-1));
        const cong = document.createElement("button");
        cong.type = "button";
        cong.textContent = "+";
        cong.disabled = daLuu === 10;
        cong.dataset.combo = h.id;
        cong.dataset.loai = key;
        cong.dataset.doi = "1";
        cong.setAttribute("aria-label", "Tăng " + h.name);
        cong.addEventListener("click", () => thayDoi(1));
        group.append(tru, output, cong);
        row.append(info, group);
        o("chon-combo").append(row);
      }
  }
  o("chon-phim").addEventListener("change", () => doiPhim());
  o("tiep-dat-ve").addEventListener("click", () => {
    if (viewOnly) return;
    if (!CineSnack.gioHopLe(g)) {
      loi("Suất hoặc lựa chọn không còn hợp lệ. Hãy chọn lại.");
      return;
    }
    try {
      sessionStorage.setItem(CineSnack.khoaGio, JSON.stringify(g));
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
    phim = p;
    food = f;
    const ma = khoiPhuc ? luu.phim?.id : maYeuCau;
    if (ma && !phim.some(movie => movie.id === ma)) {
      const movie = await CineSnackApi.goi("/api/movies/" + ma);
      if (movie.status === "DANG_CHIEU") phim.push(movie);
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
    for (const p of phim) {
      const option = document.createElement("option");
      option.value = p.id;
      option.textContent = p.name;
      o("chon-phim").append(option);
    }
    o("chon-phim").value = String(
      phim.find((p) => p.id === ma)?.id ||
        (chiMuaBap || (khoiPhuc && !luu.phim) ? "snacks" : ""),
    );
    if (khoiPhuc) {
      for (const [key, idKey, ds] of [
        ["combos", "comboId", food.combos],
        ["snacks", "productId", food.products],
      ]) {
        g[key] = ds.flatMap((h) => {
          const chon = luu[key].find((v) => v[idKey] === h.id);
          return chon
            ? [
                {
                  [idKey]: h.id,
                  name: h.name,
                  quantity: chon.quantity,
                  unitPrice: h.price,
                },
              ]
            : [];
        });
      }
    }
    hienFood();
    await doiPhim(khoiPhuc ? luu.maSuatChieu : null);
    if (khoiPhuc && g.maSuatChieu === luu.maSuatChieu) {
      const oldIds = new Set(luu.ghe.map((seat) => seat.id));
      g.ghe = ghe.filter(
        (v) => v.available && oldIds.has(v.id) &&
          (v.type !== "COUPLE" || oldIds.has(v.partnerId)),
      );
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
    dangTai = true;
    hienTrangThaiGhe("Không tải được danh mục. Tải lại trang để thử lại.");
    loi(e.message + " Tải lại trang để thử lại.");
    capNhat();
  }
})();
