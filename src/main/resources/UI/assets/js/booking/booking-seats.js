"use strict";
CineSnackBooking.taoGhe = ({
  state: trangThai,
  o: layPhanTu,
  loi,
  worker: nhanVien,
  viewOnly: chiXem,
  capNhat,
}) => {
  const { g: gio } = trangThai;
  function hienTrangThaiGhe(noiDung) {
    layPhanTu("ghe-trang-thai").textContent = noiDung;
    layPhanTu("ghe-so-do-khung").hidden = Boolean(noiDung);
  }
  const vungGhe = layPhanTu("ghe-cuon");
  function capNhatGoiYCuon() {
    const coTheCuon = vungGhe.scrollWidth > vungGhe.clientWidth + 1;
    const conBenPhai = vungGhe.scrollLeft + vungGhe.clientWidth < vungGhe.scrollWidth - 1;
    layPhanTu("ghe-goi-y-cuon").hidden = !coTheCuon;
    layPhanTu("ghe-khung-cuon").classList.toggle("con-ghe-ben-phai", coTheCuon && conBenPhai);
  }
  vungGhe.addEventListener("scroll", capNhatGoiYCuon);
  window.addEventListener("resize", capNhatGoiYCuon);
  layPhanTu("ghe-bo-chon").addEventListener("click", () => {
    if (chiXem || !gio.ghe.length) return;
    gio.ghe = [];
    layPhanTu("hang-ghe")
      .querySelectorAll('[aria-pressed="true"]')
      .forEach((nutGhe) => {
        nutGhe.setAttribute("aria-pressed", "false");
      });
    layPhanTu("ghe-loi").textContent = "";
    layPhanTu("ghe-tieu-de").focus();
    capNhat();
  });
  layPhanTu("ghe-thu-lai").addEventListener("click", () => {
    if (!gio.suat) return;
    layPhanTu("ghe-tieu-de").focus();
    chonSuat(gio.suat);
  });
  async function chonSuat(suatChieu, chonTuDanhSach = false) {
    const lan = ++trangThai.lanTai;
    if (nhanVien)
      layPhanTu("ghe-tieu-de").textContent = suatChieu
        ? [
            suatChieu.movieName || gio.phim?.name,
            suatChieu.roomName,
            CineSnack.gioSuat(suatChieu.startsAt),
          ]
            .filter(Boolean)
            .join(" · ")
        : chiXem
          ? "Sơ đồ ghế"
          : "Chọn ghế cho khách";
    gio.suat = suatChieu;
    gio.maSuatChieu = suatChieu?.id || null;
    gio.ghe = [];
    trangThai.ghe = [];
    layPhanTu("ghe-loi").textContent = "";
    layPhanTu("ghe-thu-lai").hidden = true;
    loi("");
    hienTrangThaiGhe(suatChieu ? "Đang tải sơ đồ ghế…" : "Chọn suất chiếu để xem ghế.");
    trangThai.dangTai = true;
    capNhat();
    layPhanTu("hang-ghe").replaceChildren();
    if (!suatChieu) {
      trangThai.dangTai = false;
      capNhat();
      return;
    }
    try {
      const danhSachGhe = await CineSnackApi.goi(`/api/showtimes/${suatChieu.id}/seats`);
      if (lan !== trangThai.lanTai) return;
      trangThai.ghe = danhSachGhe;
      hienTrangThaiGhe(danhSachGhe.length ? "" : "Suất chiếu chưa được cấu hình ghế.");
      const cacHang = new Map();
      const theoId = new Map(danhSachGhe.map((gheHienTai) => [gheHienTai.id, gheHienTai]));
      const daVe = new Set();
      const cotTiep = new Map();
      const theoMa = [...danhSachGhe].sort((a, b) => a.code.localeCompare(b.code, "vi", { numeric: true }));
      for (const gheHienTai of theoMa) {
        if (daVe.has(gheHienTai.id)) continue;
        const gheDoi = gheHienTai.type === "COUPLE" ? theoId.get(gheHienTai.partnerId) : null;
        const capGhe = gheDoi?.partnerId === gheHienTai.id ? [gheHienTai, gheDoi] : [gheHienTai];
        if (capGhe.length === 2) {
          capGhe.sort((gheTruoc, gheSau) =>
            gheTruoc.code.localeCompare(gheSau.code, "vi", { numeric: true }),
          );
          daVe.add(gheDoi.id);
        }
        const conTrong =
          capGhe.every((gheDon) => gheDon.available) &&
          (gheHienTai.type !== "COUPLE" || capGhe.length === 2);
        const ma = /^[A-Za-z]+/.exec(gheHienTai.code)?.[0] || "Ghế";
        if (!cacHang.has(ma)) {
          const hangGhe = document.createElement("div");
          hangGhe.className = "hang-ghe";
          const tenHang = document.createElement("span");
          tenHang.textContent = ma;
          hangGhe.append(tenHang);
          cacHang.set(ma, hangGhe);
          layPhanTu("hang-ghe").append(hangGhe);
        }
        const nutGhe = document.createElement("button");
        nutGhe.type = "button";
        nutGhe.className = "nut-ghe";
        if (gheHienTai.type === "VIP") nutGhe.classList.add("vip");
        if (capGhe.length === 2) nutGhe.classList.add("couple");
        const cot = Number(/^[A-Z]([1-9]|[12][0-9]|30)$/.exec(capGhe[0].code)?.[1]);
        if (cot) {
          const trong = cot - (cotTiep.get(ma) || 1);
          if (trong > 0) {
            const loiDi = document.createElement("div");
            loiDi.setAttribute("aria-hidden", "true");
            loiDi.style.flex = `0 0 ${trong * 49 - 5}px`;
            cacHang.get(ma).append(loiDi);
          }
          cotTiep.set(ma, cot + capGhe.length);
        }
        nutGhe.dataset.gheId = capGhe[0].id;
        nutGhe.dataset.ghe = capGhe.map((gheDon) => gheDon.code).join("-");
        nutGhe.dataset.seatIds = capGhe.map((gheDon) => gheDon.id).join(" ");
        for (const gheDon of capGhe) {
          const oMa = document.createElement("span");
          oMa.textContent = gheDon.code;
          if (gheDon.type === "VIP") {
            const nhanVip = document.createElement("small");
            nhanVip.textContent = "VIP";
            oMa.append(nhanVip);
          }
          nutGhe.append(oMa);
        }
        nutGhe.disabled = !conTrong;
        if (chiXem) nutGhe.setAttribute("aria-disabled", "true");
        nutGhe.setAttribute("aria-pressed", "false");
        const ten =
          gheHienTai.type === "COUPLE" ? "Couple" : gheHienTai.type === "VIP" ? "VIP" : "thường";
        const gia = capGhe.reduce((tong, gheDon) => tong + Number(gheDon.price), 0);
        nutGhe.setAttribute(
          "aria-label",
          `Ghế ${ten} ${capGhe.map((gheDon) => gheDon.code).join(" và ")}, ${CineSnack.dinhDangTien(gia)}${conTrong ? ", còn trống" : ", không còn trống"}`,
        );
        nutGhe.addEventListener("click", () => {
          if (chiXem) return;
          loi("");
          const daChon = nutGhe.getAttribute("aria-pressed") === "true";
          if (daChon) {
            gio.ghe = gio.ghe.filter(
              (gheDaChon) => !capGhe.some((gheDon) => gheDon.id === gheDaChon.id),
            );
          } else {
            if (gio.ghe.length + capGhe.length > 10) {
              layPhanTu("ghe-loi").textContent = "Tối đa 10 ghế mỗi đơn.";
              return;
            }
            gio.ghe.push(...capGhe);
          }
          nutGhe.setAttribute("aria-pressed", String(!daChon));
          capNhat();
        });
        cacHang.get(ma).append(nutGhe);
      }
      capNhatGoiYCuon();
      if (nhanVien && chonTuDanhSach && danhSachGhe.length) layPhanTu("ghe-tieu-de").focus();
    } catch (loiGoi) {
      if (lan === trangThai.lanTai) {
        hienTrangThaiGhe("Không tải được ghế.");
        layPhanTu("ghe-thu-lai").hidden = false;
        layPhanTu("ghe-loi").textContent = loiGoi.message;
      }
    } finally {
      if (lan === trangThai.lanTai) {
        trangThai.dangTai = false;
        capNhat();
      }
    }
  }

  return { chonSuat, hienTrangThaiGhe };
};
