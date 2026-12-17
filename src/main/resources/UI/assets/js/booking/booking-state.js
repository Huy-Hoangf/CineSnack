"use strict";
window.CineSnackBooking = {};
CineSnackBooking.taoTrangThai = () => {
  let phim = [],
    suat = [],
    ghe = [],
    monAn,
    lanTai = 0,
    dangTai = true;
  let ngay = [],
    batDauTuan = 0,
    ngayChon = null;
  let gio = {
    version: 2,
    maSuatChieu: null,
    phim: null,
    suat: null,
    ghe: [],
    snacks: [],
    combos: [],
  };
  function luuGio() {
    sessionStorage.setItem(CineSnack.khoaGio, JSON.stringify(gio));
  }
  function khoiPhucMon(monAn, luu) {
    for (const [khoa, khoaMa, danhSach] of [
      ["combos", "comboId", monAn.combos],
      ["snacks", "productId", monAn.products],
    ]) {
      gio[khoa] = danhSach.flatMap((mon) => {
        const chon = luu[khoa].find((muc) => muc[khoaMa] === mon.id);
        return chon
          ? [
              {
                [khoaMa]: mon.id,
                name: mon.name,
                quantity: chon.quantity,
                unitPrice: mon.price,
              },
            ]
          : [];
      });
    }
  }
  function khoiPhucGhe(ghe, luu) {
    const maGheCu = new Set(luu.ghe.map((gheDon) => gheDon.id));
    gio.ghe = ghe.filter(
      (muc) =>
        muc.available &&
        maGheCu.has(muc.id) &&
        (muc.type !== "COUPLE" || maGheCu.has(muc.partnerId)),
    );
  }
  return {
    phim,
    suat,
    ghe,
    food: monAn,
    lanTai,
    dangTai,
    ngay,
    batDauTuan,
    ngayChon,
    g: gio,
    luuGio,
    khoiPhucMon,
    khoiPhucGhe,
  };
};
("use strict");
CineSnackBooking.taoTomTat = ({ state: trangThai, o: layPhanTu, viewOnly: chiXem }) => {
  const { g: gio } = trangThai;
  function capNhat() {
    CineSnack.hienTomTat(gio);
    layPhanTu("tom-tat-anh").hidden = !gio.phim;
    layPhanTu("tom-tat-tieu-de").textContent = gio.phim?.name || "Chọn phim hoặc bắp nước";
    layPhanTu("booking-summary-movie").textContent = gio.phim?.name || "—";
    layPhanTu("booking-room").hidden = !gio.suat?.roomName;
    layPhanTu("booking-room").textContent = gio.suat?.roomName
      ? "Phòng chiếu · " + gio.suat.roomName
      : "";
    layPhanTu("ghe-bo-chon").hidden = chiXem || !gio.ghe.length;
    const phimDaChon = layPhanTu("chon-phim").value;
    const chiBapNuoc = phimDaChon === "snacks";
    const coMon = gio.combos.length > 0 || gio.snacks.length > 0;
    const tiep = layPhanTu("tiep-dat-ve");
    tiep.disabled = chiXem || trangThai.dangTai || !phimDaChon || !CineSnack.gioHopLe(gio);
    layPhanTu("di-dong-tiep").disabled = tiep.disabled;
    const luaChon = gio.ghe.length
      ? `${gio.ghe.length} ghế đã chọn`
      : coMon
        ? "Đã chọn bắp nước"
        : chiBapNuoc
          ? "Chưa chọn bắp nước"
          : "Chưa chọn ghế";
    layPhanTu("di-dong-so-ghe").textContent = luaChon;
    layPhanTu("di-dong-tong").textContent = CineSnack.dinhDangTien(CineSnack.tinhTien(gio).tong);
    layPhanTu("tiep-goi-y").textContent = !tiep.disabled
      ? luaChon + "."
      : trangThai.dangTai
        ? "Đang tải lựa chọn…"
        : chiBapNuoc
          ? "Chọn món để tiếp tục."
          : !gio.phim
            ? "Chọn phim hoặc chỉ mua bắp nước."
            : !gio.suat
              ? "Chọn suất chiếu để tiếp tục."
              : "Chọn ghế hoặc bắp nước để tiếp tục.";
  }

  return { capNhat };
};
