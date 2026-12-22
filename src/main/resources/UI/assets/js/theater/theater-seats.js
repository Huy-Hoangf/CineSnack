"use strict";
window.CineSnackTheater = window.CineSnackTheater || {};
window.CineSnackTheater.seats = (nguCanh) => {
  const {
    layPhanTu,
    field: truong,
    api,
    busy: dangBan,
    action: hanhDong,
    loadRooms: taiPhong,
  } = nguCanh;
  let phongDaChon,
    gheDangSua,
    lanTaiGhe = 0;
  const thietLap = layPhanTu("seat-setup");
  const tenLoai = { THUONG: "Thường", VIP: "VIP", COUPLE: "Couple", LOI_DI: "Lối đi" };
  let soDo = [];
  function veBanNhap() {
    const luoi = layPhanTu("seat-map");
    luoi.replaceChildren();
    luoi.style.gridTemplateColumns = `repeat(${soDo[0].length + 1}, 44px)`;
    const dem = { THUONG: 0, VIP: 0, COUPLE: 0, LOI_DI: 0 };
    soDo.forEach((hang, i) => {
      const chu = String.fromCharCode(65 + i);
      const dauHang = hanhDong(chu, () => doiLoai(i), "theater-seat row-label");
      dauHang.setAttribute("aria-label", "Áp dụng cho hàng " + chu);
      luoi.append(dauHang);
      hang.forEach((loai, cot) => {
        dem[loai]++;
        const ma = chu + (cot + 1);
        const nut = hanhDong(loai === "LOI_DI" ? "·" : ma, () => doiLoai(i, cot),
          "theater-seat " + loai.toLowerCase());
        nut.title = ma + " · " + tenLoai[loai];
        nut.setAttribute("aria-label", nut.title);
        luoi.append(nut);
      });
    });
    layPhanTu("seat-summary").textContent =
      `${dem.THUONG} thường · ${dem.VIP} VIP · ${dem.COUPLE / 2} cặp Couple · ${dem.LOI_DI} ô lối đi`;
  }
  function doiLoai(i, cot) {
    const hang = soDo[i];
    const loai = truong(thietLap, "type").value;
    const caHang = cot === undefined;
    const keBen = cot ^ 1;
    if (loai === "COUPLE" && (caHang ? hang.length % 2 : keBen >= hang.length)) {
      throw new Error("Cần đủ hai ô liền nhau cho mỗi cặp. Hãy chọn cặp 1–2, 3–4…");
    }
    if (caHang) {
      if (loai === "LOI_DI") throw new Error("Mỗi hàng cần ít nhất một ghế.");
      hang.fill(loai);
    } else {
      if (loai === "COUPLE" || hang[cot] === "COUPLE") hang[keBen] = loai;
      hang[cot] = loai;
    }
    veBanNhap();
    const viTri = i * (hang.length + 1) + (caHang ? 0 : cot + 1);
    layPhanTu("seat-map").children[viTri].focus({ preventScroll: true });
  }
  function taoBanNhap(datLai = false) {
    if (!thietLap.checkValidity()) return;
    const dong = Number(truong(thietLap, "rows").value);
    const cot = Number(truong(thietLap, "columns").value);
    soDo = Array.from({ length: dong }, (_, i) => Array.from({ length: cot }, (_, k) => {
      const loai = datLai ? "THUONG" : soDo[i]?.[k] || "THUONG";
      return loai === "COUPLE" && (k ^ 1) >= cot ? "THUONG" : loai;
    }));
    veBanNhap();
  }
  for (const ten of ["rows", "columns"]) {
    truong(thietLap, ten).addEventListener("input", () => taoBanNhap());
  }
  layPhanTu("seat-reset").addEventListener("click", () => taoBanNhap(true));
  function suaGhe(ghe) {
    gheDangSua = { ...ghe, roomId: phongDaChon.id };
    const bieuMau = layPhanTu("seat-form");
    for (const ten of ["code", "type", "status"]) truong(bieuMau, ten).value = ghe[ten];
    layPhanTu("seat-title").textContent = phongDaChon.name + " · Ghế " + ghe.code;
    layPhanTu("seat-error").textContent = "";
    layPhanTu("seat-dialog").showModal();
  }
  async function moGhe(phong) {
    CineSnackTheaterSettings.clearRoom();
    const lanTai = ++lanTaiGhe;
    layPhanTu("seats-panel").hidden = true;
    const ghe = await api(`/${phong.id}/seats`);
    if (lanTai !== lanTaiGhe) return;
    phongDaChon = phong;
    layPhanTu("seats-panel").hidden = false;
    layPhanTu("seats-title").textContent = "Sơ đồ ghế · " + phong.name;
    layPhanTu("seat-setup").hidden = ghe.length > 0 || phong.status !== "HOAT_DONG";
    layPhanTu("seat-summary").textContent =
      ghe.length +
      " ghế · " +
      ghe.filter((ghe) => ghe.status === "HOAT_DONG").length +
      " ghế hoạt động";
    const banDo = layPhanTu("seat-map");
    banDo.replaceChildren();
    const daPhanTich = ghe.map((ghe) => ({
      seat: ghe,
      match: /^([A-Z])(\d+)$/.exec(ghe.code),
    }));
    const soCot = Math.max(
      1,
      ...daPhanTich.map((toaDo) => (toaDo.match ? Number(toaDo.match[2]) : 1)),
    );
    banDo.style.gridTemplateColumns = `repeat(${Math.min(soCot, 100)}, 44px)`;
    for (const { seat: ghe, match: khop } of daPhanTich) {
      const nut = hanhDong(ghe.code, () => suaGhe(ghe));
      nut.className =
        "theater-seat" +
        (ghe.type === "VIP" ? " vip" : "") +
        (ghe.type === "COUPLE" ? " couple" : "") +
        (ghe.status !== "HOAT_DONG" ? " locked" : "");
      const loai = ghe.type === "COUPLE" ? "Couple" : ghe.type === "VIP" ? "VIP" : "thường";
      nut.setAttribute(
        "aria-label",
        `Ghế ${ghe.code}, ${loai}, ${ghe.status === "HOAT_DONG" ? "hoạt động" : "đang khóa"}`,
      );
      if (khop) {
        nut.style.gridRow = String(khop[1].charCodeAt(0) - 64);
        nut.style.gridColumn = String(Number(khop[2]));
      }
      banDo.append(nut);
    }
    if (!thietLap.hidden) {
      thietLap.reset();
      taoBanNhap(true);
    }
    layPhanTu("seats-title").focus();
  }
  layPhanTu("seat-setup").addEventListener("submit", (suKien) => {
    suKien.preventDefault();
    const bieuMau = suKien.currentTarget;
    const phong = phongDaChon;
    dangBan(bieuMau.querySelector('[type="submit"]'), async () => {
      taoBanNhap();
      if (soDo.some((hang) => hang.every((loai) => loai === "LOI_DI"))) {
        throw new Error("Mỗi hàng cần ít nhất một ghế.");
      }
      await api(`/${phong.id}/seats/setup`, {
        method: "POST",
        body: {
          rows: Number(truong(bieuMau, "rows").value),
          columns: Number(truong(bieuMau, "columns").value),
          layout: soDo,
        },
      });
      await taiPhong();
      if (phongDaChon?.id === phong.id) await moGhe(phong);
      layPhanTu("theater-status").textContent = "Đã tạo sơ đồ ghế.";
    });
  });
  layPhanTu("seat-form").addEventListener("submit", (suKien) => {
    suKien.preventDefault();
    const bieuMau = suKien.currentTarget;
    const ghe = gheDangSua;
    dangBan(
      bieuMau.querySelector('[type="submit"]'),
      async () => {
        const noiDung = Object.fromEntries(
          ["code", "type", "status"].map((khoa) => [khoa, truong(bieuMau, khoa).value.trim()]),
        );
        await api(`/${ghe.roomId}/seats/${ghe.id}`, { method: "PUT", body: noiDung });
        layPhanTu("seat-dialog").close();
        if (phongDaChon?.id === ghe.roomId) await moGhe(phongDaChon);
        layPhanTu("theater-status").textContent = "Đã lưu ghế.";
      },
      layPhanTu("seat-error"),
    );
  });
  return {
    openSeats: moGhe,
    get selectedRoom() {
      return phongDaChon;
    },
    set selectedRoom(phong) {
      phongDaChon = phong;
    },
    get generation() {
      return lanTaiGhe;
    },
    set generation(giaTri) {
      lanTaiGhe = giaTri;
    },
  };
};
