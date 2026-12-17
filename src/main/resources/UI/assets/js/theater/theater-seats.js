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
    layPhanTu("seats-title").focus();
  }
  layPhanTu("seat-setup").addEventListener("submit", (suKien) => {
    suKien.preventDefault();
    const bieuMau = suKien.currentTarget;
    const phong = phongDaChon;
    dangBan(bieuMau.querySelector('[type="submit"]'), async () => {
      await api(`/${phong.id}/seats/setup`, {
        method: "POST",
        body: {
          rows: Number(truong(bieuMau, "rows").value),
          columns: Number(truong(bieuMau, "columns").value),
          type: truong(bieuMau, "type").value,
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
