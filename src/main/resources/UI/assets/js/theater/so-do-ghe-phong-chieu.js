"use strict";
window.CineSnackRap = window.CineSnackRap || {};
function cotGheCoupleCungCap(hang, cot) {
  if (hang[cot] !== "COUPLE") return -1;
  let dau = cot;
  while (dau > 0 && hang[dau - 1] === "COUPLE") dau--;
  return (cot - dau) % 2 === 0 ? cot + 1 : cot - 1;
}

function tinhThayDoiSoDoGhe(soDo, gheDaChon, loai) {
  const moRong = new Set();
  let gheLe = 0;
  soDo.forEach((hang, i) => {
    const ma = cot => `${i}:${cot}`;
    hang.forEach((hienTai, cot) => {
      if (!gheDaChon.has(ma(cot)) || moRong.has(ma(cot))) return;
      if (loai === "COUPLE") {
        if (hienTai === "LOI_DI" || hienTai === "COUPLE") return;
        const hopLe = k => k >= 0 && k < hang.length && hang[k] !== "LOI_DI" &&
          hang[k] !== "COUPLE" && !moRong.has(ma(k));
        const uuTien = [cot + 1, cot - 1].find(k => hopLe(k) && gheDaChon.has(ma(k)));
        const keBen = uuTien ?? [cot ^ 1, (cot ^ 1) < cot ? cot + 1 : cot - 1].find(hopLe);
        if (keBen === undefined) { gheLe++; return; }
        moRong.add(ma(keBen));
      } else if (hienTai === "COUPLE") {
        const keBen = cotGheCoupleCungCap(hang, cot);
        if (hang[keBen] === "COUPLE") moRong.add(ma(keBen));
      }
      moRong.add(ma(cot));
    });
  });
  return { moRong, gheLe };
}

window.CineSnackRap.ghe = (nguCanh) => {
  const {
    layPhanTu,
    field: truong,
    api,
    busy: dangBan,
    action: hanhDong,
    taiPhong,
  } = nguCanh;
  let phongDaChon,
    gheDangSua,
    lanTaiGhe = 0;
  const thietLap = layPhanTu("thiet-lap-ghe");
  const tenLoai = { THUONG: "Thường", VIP: "VIP", COUPLE: "Couple", LOI_DI: "Lối đi" };
  let soDo = [];
  const gheDaChon = new Set();
  const lichSu = [];

  function maViTri(i, cot) {
    return `${i}:${cot}`;
  }

  function doiChon(i, cot) {
    const ma = maViTri(i, cot);
    if (toTrucTiep.checked) {
      gheDaChon.clear();
      gheDaChon.add(ma);
      return apDungLoai();
    }
    if (gheDaChon.has(ma)) {
      gheDaChon.delete(ma);
    } else {
      gheDaChon.add(ma);
    }
    veBanNhap();
  }

  function chonNhom(danhSach) {
    const daChonHet = danhSach.every(
      ma => gheDaChon.has(ma)
    );

    danhSach.forEach(ma => {
      if (daChonHet) {
        gheDaChon.delete(ma);
      } else {
        gheDaChon.add(ma);
      }
    });

    veBanNhap();
  }

  function chonTatCa() {
    soDo.forEach((hang, i) => {
      hang.forEach((_, cot) => {
        gheDaChon.add(maViTri(i, cot));
      });
    });

    veBanNhap();
  }

  function boChon() {
    gheDaChon.clear();
    veBanNhap();
  }

  function apDungLoai() {
    if (!gheDaChon.size) {
      alert("Hãy chọn ghế trước.");
      return;
    }

    const loai = truong(thietLap, "type").value;
    const banMoi = soDo.map(hang => [...hang]);
    const { moRong, gheLe } = tinhThayDoiSoDoGhe(soDo, gheDaChon, loai);
    if (!moRong.size) {
      alert(gheLe ? "Gh\u1ebf \u0111\u00f4i c\u1ea7n hai gh\u1ebf li\u1ec1n k\u1ec1, kh\u00f4ng qua l\u1ed1i \u0111i." : "Kh\u00f4ng c\u00f3 gh\u1ebf m\u1edbi c\u1ea7n thay \u0111\u1ed5i.");
      return;
    }

    if ([...moRong].some(ma => !gheDaChon.has(ma))) {
      const dongY = confirm(
        "Cần đổi cả ghế bên cạnh để giữ đúng cặp ghế đôi. Tiếp tục?"
      );

      if (!dongY) return;
    }

    for (const ma of moRong) {
      const [i, cot] = ma.split(":").map(Number);

      if (banMoi[i] && cot < banMoi[i].length) {
        banMoi[i][cot] = loai;
      }
    }

    if (banMoi.some(hang =>
      hang.every(ghe => ghe === "LOI_DI"))) {

      alert("Mỗi hàng cần ít nhất một ghế.");
      return;
    }

    lichSu.push(soDo.map(hang => [...hang]));

    if (lichSu.length > 50) {
      lichSu.shift();
    }

    soDo = banMoi;
    gheDaChon.clear();
    veBanNhap();
    if (gheLe) alert(`${gheLe} ghế lẻ không có ghế liền kề phù hợp nên được giữ nguyên.`);
  }

  function hoanTac() {
    if (!lichSu.length) return;

    soDo = lichSu.pop();
    gheDaChon.clear();
    veBanNhap();
  }

  function taoNut(noiDung, xuLy) {
    const nut = document.createElement("button");

    nut.type = "button";
    nut.textContent = noiDung;
    nut.className = "ghe-trong-phong nhan-hang";
    nut.style.width = "auto";
    nut.style.minWidth = "44px";
    nut.style.padding = "8px 12px";

    nut.addEventListener("click", xuLy);

    return nut;
  }

  const thanhCongCu = document.createElement("div");

  thanhCongCu.id = "cong-cu-chon-ghe";

  Object.assign(thanhCongCu.style, {
    display: "flex",
    flexWrap: "wrap",
    gap: "8px",
    alignItems: "center",
    margin: "12px 0"
  });

  const demDaChon = document.createElement("span");

  thanhCongCu.append(
    taoNut("Ch\u1ecdn t\u1ea5t c\u1ea3", chonTatCa),
    taoNut("B\u1ecf ch\u1ecdn", boChon),
    taoNut("\u00c1p d\u1ee5ng lo\u1ea1i gh\u1ebf", apDungLoai),
    taoNut("Ho\u00e0n t\u00e1c", hoanTac),
    demDaChon
  );

  const kieuKeo = document.createElement("select");
  kieuKeo.setAttribute("aria-label", "Kiểu kéo");
  kieuKeo.add(new Option("Quét tự do", "quet"));
  kieuKeo.add(new Option("Hình chữ nhật", "vung"));
  const toTrucTiep = document.createElement("input");
  toTrucTiep.type = "checkbox";
  toTrucTiep.onchange = boChon;
  const nhanTo = document.createElement("label");
  nhanTo.classList.add("cong-tac-to-ghe");

  const thanhCongTac = document.createElement("span");
  thanhCongTac.className = "thanh-cong-tac";
  thanhCongTac.setAttribute("aria-hidden", "true");

  const nhanCongTac = document.createElement("span");
  nhanCongTac.className = "nhan-cong-tac";
  nhanCongTac.textContent = "Tô trực tiếp";

  nhanTo.append(toTrucTiep, thanhCongTac, nhanCongTac);

  thanhCongCu.classList.add("thanh-cong-cu-ghe");

  if (!document.getElementById("giao-dien-cong-tac-ghe")) {
    const kieuGiaoDien = document.createElement("style");
    kieuGiaoDien.id = "giao-dien-cong-tac-ghe";
    kieuGiaoDien.textContent = `
      .thanh-cong-cu-ghe {
        display: flex;
        flex-wrap: wrap;
        align-items: center;
        gap: 8px;
      }

      .thanh-cong-cu-ghe > button,
      .thanh-cong-cu-ghe > select {
        min-height: 36px;
        border-radius: 8px;
        font-size: 13px;
      }

      .thanh-cong-cu-ghe .cong-tac-to-ghe {
        position: relative;
        display: inline-flex;
        flex-direction: row;
        align-items: center;
        gap: 8px;
        width: auto;
        min-height: 36px;
        margin: 0;
        padding: 0 6px;
        cursor: pointer;
        white-space: nowrap;
        user-select: none;
      }

      .cong-tac-to-ghe input[type="checkbox"] {
        position: absolute;
        width: 1px;
        height: 1px;
        min-width: 0;
        min-height: 0;
        padding: 0;
        margin: 0;
        opacity: 0;
      }

      .thanh-cong-tac {
        position: relative;
        display: inline-block;
        flex: 0 0 44px;
        width: 44px;
        height: 24px;
        border-radius: 999px;
        background: #cbd5e1;
        transition: background .2s ease;
      }

      .thanh-cong-tac::before {
        content: "";
        position: absolute;
        top: 3px;
        left: 3px;
        width: 18px;
        height: 18px;
        border-radius: 50%;
        background: #fff;
        box-shadow: 0 1px 3px #0002;
        transition: transform .2s ease;
      }

      .thanh-cong-tac::after {
        content: "";
        position: absolute;
        top: 6px;
        left: 29px;
        width: 5px;
        height: 9px;
        border: solid #17364f;
        border-width: 0 2px 2px 0;
        transform: rotate(45deg);
        opacity: 0;
      }

      .cong-tac-to-ghe input:checked + .thanh-cong-tac {
        background: #17364f;
      }

      .cong-tac-to-ghe input:checked + .thanh-cong-tac::before {
        transform: translateX(20px);
      }

      .cong-tac-to-ghe input:checked + .thanh-cong-tac::after {
        opacity: 1;
      }

      .cong-tac-to-ghe input:focus-visible + .thanh-cong-tac {
        outline: 3px solid #93c5fd;
        outline-offset: 3px;
      }

      .cong-tac-to-ghe input:disabled ~ span {
        opacity: .5;
        cursor: not-allowed;
      }

      .nhan-cong-tac {
        font-size: 13px;
        font-weight: 500;
        color: #334155;
      }
    `;
    document.head.append(kieuGiaoDien);
  }
  thanhCongCu.prepend(kieuKeo, nhanTo);
  thietLap.append(thanhCongCu);

  const banVe = layPhanTu("so-do-ghe");
  let keo = null;

  function quet(o) {
    const [hang, cot] = o.dataset.viTri.split(":").map(Number);
    if (keo.vung) {
      for (const nut of keo.moc) nut.classList.remove("dang-quet");
      keo.moc.clear();
      for (let i = Math.min(keo.hang, hang); i <= Math.max(keo.hang, hang); i++)
        for (let k = Math.min(keo.cot, cot); k <= Math.max(keo.cot, cot); k++)
          keo.moc.add(keo.cacNut[i * soDo[0].length + k]);
    } else keo.moc.add(o);
    for (const nut of keo.moc) nut.classList.add("dang-quet");
    demDaChon.textContent = keo.moc.size + " vị trí đang quét";
  }

  banVe.addEventListener("pointerdown", e => {
    if (keo || e.pointerType !== "mouse" || e.button !== 0 || thietLap.hidden || !e.target.dataset.viTri) return;
    e.preventDefault();
    const [hang, cot] = e.target.dataset.viTri.split(":").map(Number);
    keo = { id: e.pointerId, x: e.clientX, y: e.clientY, hang, cot, moc: new Set(),
      vung: kieuKeo.value === "vung", cacNut: banVe.querySelectorAll("[data-vi-tri]") };
    banVe.setPointerCapture(e.pointerId);
    quet(e.target);
  });
  banVe.addEventListener("pointermove", e => {
    if (keo?.id !== e.pointerId || !(e.buttons & 1)) return;
    const dx = e.clientX - keo.x, dy = e.clientY - keo.y;
    const buoc = keo.vung ? 1 : Math.max(1, Math.ceil(Math.hypot(dx, dy) / 10));
    for (let i = 1; i <= buoc; i++) {
      const nut = document.elementFromPoint(keo.x + dx * i / buoc, keo.y + dy * i / buoc);
      if (nut?.dataset.viTri && banVe.contains(nut)) quet(nut);
    }
    keo.x = e.clientX;
    keo.y = e.clientY;
  });
  function ketThucKeo(e) {
    if (!keo || (e.type !== "blur" && keo.id !== e.pointerId)) return;
    const { moc, hang, cot } = keo;
    keo = null;
    if (e.type !== "pointerup") return veBanNhap();
    if (moc.size === 1) return doiChon(hang, cot);
    if (toTrucTiep.checked) gheDaChon.clear();
    for (const nut of moc) gheDaChon.add(nut.dataset.viTri);
    veBanNhap();
    if (toTrucTiep.checked) apDungLoai();
  }
  for (const ten of ["pointerup", "pointercancel", "lostpointercapture"])
    banVe.addEventListener(ten, ketThucKeo);
  window.addEventListener("blur", ketThucKeo);

  function veBanNhap() {
    const luoi = layPhanTu("so-do-ghe");

    if (!soDo.length || !soDo[0].length) return;

    luoi.replaceChildren();

    luoi.style.gridTemplateColumns =
      `repeat(${soDo[0].length + 1}, 44px)`;

    const dem = {
      THUONG: 0,
      VIP: 0,
      COUPLE: 0,
      LOI_DI: 0
    };

    luoi.append(
      hanhDong("#", chonTatCa, "ghe-trong-phong nhan-hang")
    );

    soDo[0].forEach((_, cot) => {
      const nut = hanhDong(
        String(cot + 1),
        () => chonNhom(
          soDo.map((_, i) => maViTri(i, cot))
        ),
        "ghe-trong-phong nhan-hang"
      );

      nut.title = "Chọn cả cột " + (cot + 1);
      luoi.append(nut);
    });

    soDo.forEach((hang, i) => {
      const chu = String.fromCharCode(65 + i);

      const dauHang = hanhDong(
        chu,
        () => chonNhom(
          hang.map((_, cot) => maViTri(i, cot))
        ),
        "ghe-trong-phong nhan-hang"
      );

      dauHang.title = "Chọn cả hàng " + chu;
      luoi.append(dauHang);

      hang.forEach((loai, cot) => {
        dem[loai]++;

        const ma = chu + (cot + 1);
        const daChon = gheDaChon.has(
          maViTri(i, cot)
        );

        const nut = hanhDong(
          loai === "LOI_DI" ? "\u00b7" : ma,
          () => doiChon(i, cot),
          "ghe-trong-phong " + loai.toLowerCase()
        );

        nut.dataset.viTri = maViTri(i, cot);
        nut.title = ma + " · " + tenLoai[loai];

        nut.setAttribute(
          "aria-pressed",
          String(daChon)
        );

        nut.setAttribute(
          "aria-label",
          nut.title
        );

        if (daChon) {
          nut.style.outline = "3px solid #3b82f6";
          nut.style.outlineOffset = "-3px";
          nut.style.backgroundColor = "#2563eb";
          nut.style.color = "#ffffff";
        }

        luoi.append(nut);
      });
    });

    demDaChon.textContent =
      gheDaChon.size + " gh\u1ebf \u0111ang ch\u1ecdn";

    layPhanTu("thong-ke-ghe").textContent =
      `${dem.THUONG} th\u01b0\u1eddng | ` +
      `${dem.VIP} VIP | ` +
      `${dem.COUPLE / 2} c\u1eb7p Couple | ` +
      `${dem.LOI_DI} \u00f4 l\u1ed1i \u0111i | ` +
      `S\u1ee9c ch\u1ee9a: ${
        dem.THUONG + dem.VIP + dem.COUPLE
      }`;
  }

  function taoBanNhap(datLai = false) {
    if (!thietLap.checkValidity()) return;
    gheDaChon.clear();
    if (datLai) lichSu.length = 0;
    const dong = Number(truong(thietLap, "rows").value);
    const cot = Number(truong(thietLap, "columns").value);
    soDo = Array.from({ length: dong }, (_, i) => Array.from({ length: cot }, (_, k) => {
      const loai = datLai ? "THUONG" : soDo[i]?.[k] || "THUONG";
      return loai === "COUPLE" && cotGheCoupleCungCap(soDo[i], k) >= cot ? "THUONG" : loai;
    }));
    veBanNhap();
  }
  for (const ten of ["rows", "columns"]) {
    truong(thietLap, ten).addEventListener("input", () => { lichSu.length = 0; taoBanNhap(); });
  }
  layPhanTu("dat-lai-ghe").addEventListener("click", () => taoBanNhap(true));
  function suaGhe(ghe) {
    gheDangSua = { ...ghe, roomId: phongDaChon.id };
    const bieuMau = layPhanTu("mau-ghe");
    for (const ten of ["code", "type", "status"]) truong(bieuMau, ten).value = ghe[ten];
    layPhanTu("tieu-de-sua-ghe").textContent = phongDaChon.name + " · Ghế " + ghe.code;
    layPhanTu("loi-ghe").textContent = "";
    layPhanTu("hop-ghe").showModal();
  }
  async function moGhe(phong) {
    CineSnackCauHinhRap.boPhong();
    const lanTai = ++lanTaiGhe;
    layPhanTu("khung-ghe").hidden = true;
    const ghe = await api(`/${phong.id}/seats`);
    if (lanTai !== lanTaiGhe) return;
    keo = null;
    toTrucTiep.checked = false;
    phongDaChon = phong;
    layPhanTu("khung-ghe").hidden = false;
    layPhanTu("tieu-de-ghe").textContent = "Sơ đồ ghế · " + phong.name;
    layPhanTu("thiet-lap-ghe").hidden = ghe.length > 0 || phong.status !== "HOAT_DONG";
    layPhanTu("thong-ke-ghe").textContent =
      ghe.length +
      " ghế · " +
      ghe.filter((ghe) => ghe.status === "HOAT_DONG").length +
      " ghế hoạt động";
    const banDo = layPhanTu("so-do-ghe");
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
        "ghe-trong-phong" +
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
    layPhanTu("tieu-de-ghe").focus();
  }
  layPhanTu("thiet-lap-ghe").addEventListener("submit", (suKien) => {
    suKien.preventDefault();
    const bieuMau = suKien.currentTarget;
    const phong = phongDaChon;
    dangBan(bieuMau.querySelector('[type="submit"]'), async () => {
      if (gheDaChon.size) {
        throw new Error("Hãy áp dụng loại ghế hoặc bỏ chọn trước khi lưu.");
      }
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
      layPhanTu("trang-thai-rap").textContent = "Đã tạo sơ đồ ghế.";
    });
  });
  layPhanTu("mau-ghe").addEventListener("submit", (suKien) => {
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
        layPhanTu("hop-ghe").close();
        if (phongDaChon?.id === ghe.roomId) await moGhe(phongDaChon);
        layPhanTu("trang-thai-rap").textContent = "Đã lưu ghế.";
      },
      layPhanTu("loi-ghe"),
    );
  });
  return {
    moGhe,
    get phongDaChon() {
      return phongDaChon;
    },
    set phongDaChon(phong) {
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
