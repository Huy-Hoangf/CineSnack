"use strict";
window.CineSnackBooking = {};
CineSnackBooking.createState = () => {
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
  function luuGio() {
    sessionStorage.setItem(CineSnack.khoaGio, JSON.stringify(g));
  }
  function khoiPhucMon(food, luu) {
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
  function khoiPhucGhe(ghe, luu) {
    const oldIds = new Set(luu.ghe.map((seat) => seat.id));
    g.ghe = ghe.filter(
      (v) => v.available && oldIds.has(v.id) &&
        (v.type !== "COUPLE" || oldIds.has(v.partnerId)),
    );
  }
  return { phim, suat, ghe, food, lanTai, dangTai, ngay, batDauTuan, ngayChon, g, luuGio, khoiPhucMon, khoiPhucGhe };
};
"use strict";
CineSnackBooking.createSummary = ({ state, o, viewOnly }) => {
  const { g } = state;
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
      viewOnly || state.dangTai || !phimDaChon || !CineSnack.gioHopLe(g);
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
      : state.dangTai ? "Đang tải lựa chọn…"
      : chiBapNuoc ? "Chọn món để tiếp tục."
      : !g.phim ? "Chọn phim hoặc chỉ mua bắp nước."
      : !g.suat ? "Chọn suất chiếu để tiếp tục."
      : "Chọn ghế hoặc bắp nước để tiếp tục.";
  }

  return { capNhat };
};
