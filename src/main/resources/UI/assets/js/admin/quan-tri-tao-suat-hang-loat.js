"use strict";
window.CineSnackQuanTri = window.CineSnackQuanTri || {};
CineSnackQuanTri.ganTaoNhieuSuat = (
  { layPhanTu, taoPhanTu, laQuanTri, error: baoLoi, notice: thongBao },
  taiLaiLich,
) => {
  const nutMo = layPhanTu("them-suat");
  const hop = layPhanTu("nhieu-suat-hop");
  const bieuMau = layPhanTu("nhieu-suat-form");
  const chonPhim = layPhanTu("nhieu-suat-phim");
  const danhSach = layPhanTu("nhieu-suat-danh-sach");
  const nutThem = layPhanTu("nhieu-suat-them");
  const nutDong = layPhanTu("nhieu-suat-dong");
  const mucLoi = layPhanTu("nhieu-suat-loi");
  const nutLuu = bieuMau.querySelector('[type="submit"]');
  const dsDong = [];
  const muiGioVietNam = 7 * 60 * 60 * 1000;
  const donPhong = 15 * 60 * 1000;
  let dsPhim = [],
    dsPhong = [];

  const phimDaChon = () => dsPhim.find((phim) => String(phim.id) === chonPhim.value);
  const doiSangSo = (gio) => Date.parse(gio + "+07:00");
  const doiSangGio = (so) => new Date(so + muiGioVietNam).toISOString().slice(0, 19);
  function luaChon(nhan, giaTri = "") {
    const muc = taoPhanTu("option", nhan);
    muc.value = giaTri;
    return muc;
  }

  function catKhoangTrung(dsKhoang, gioDaChon, doDai) {
    const truoc = gioDaChon - doDai - donPhong;
    const sau = gioDaChon + doDai + donPhong;
    return dsKhoang.flatMap(([dau, cuoi]) =>
      [
        [dau, Math.min(cuoi, truoc)],
        [Math.max(dau, sau), cuoi],
      ].filter(([a, b]) => a <= b),
    );
  }

  function capNhatGio(dong) {
    if (!dong.dsKhung) return;
    const doDai = phimDaChon().duration * 60 * 1000;
    let dsKhoang = dong.dsKhung.map((khung) => [
      doiSangSo(khung.somNhat),
      doiSangSo(khung.muonNhat),
    ]);
    for (const dongKhac of dsDong) {
      if (dongKhac !== dong && dongKhac.phong.value === dong.phong.value && dongKhac.gio.value) {
        dsKhoang = catKhoangTrung(dsKhoang, doiSangSo(dongKhac.gio.value), doDai);
      }
    }
    const daChon = dong.gio.value;
    dong.gio.replaceChildren(
      luaChon(dsKhoang.length ? "Chọn giờ còn trống" : "Không còn giờ phù hợp"),
    );
    const buocGio = 15 * 60 * 1000;
    const dsGio = new Set();

    for (const [dau, cuoi] of dsKhoang) {
      if (!Number.isFinite(dau) ||
          !Number.isFinite(cuoi) ||
          dau > cuoi) {
        continue;
      }

      // Keep exact boundaries returned by backend.
      dsGio.add(dau);
      dsGio.add(cuoi);

      // Generate selectable times every 15 minutes.
      const mocDau = Math.ceil(dau / buocGio) * buocGio;

      for (let moc = mocDau; moc <= cuoi; moc += buocGio) {
        dsGio.add(moc);
      }

      // Preserve previous selection if still valid.
      const gioCu = daChon ? doiSangSo(daChon) : NaN;

      if (gioCu >= dau && gioCu <= cuoi) {
        dsGio.add(gioCu);
      }
    }

    for (const moc of [...dsGio].sort((a, b) => a - b)) {
      const gio = doiSangGio(moc);

      const hienGio = gio.slice(
        11,
        gio.endsWith(":00") ? 16 : 19
      );

      const ketThuc = doiSangGio(
        moc + doDai
      ).slice(11, 16);

      dong.gio.append(
        luaChon(hienGio + " - " + ketThuc, gio)
      );
    }

    dong.gio.value = Array.from(dong.gio.options).some((muc) => muc.value === daChon) ? daChon : "";
    dong.trangThai.textContent = dsKhoang.length
      ? ""
      : "Không còn giờ phù hợp cho phòng trong ngày này.";
  }

  function capNhatTatCa() {
    dsDong.forEach((dong, viTri) => {
      dong.khung.querySelector("legend").textContent = "Suất " + (viTri + 1);
      dong.xoa.disabled = dsDong.length === 1;
      capNhatGio(dong);
    });
    nutThem.disabled =
      dsDong.length >= 30 ||
      layPhongHopLe().length === 0;

    nutLuu.disabled =
      !phimDaChon() ||
      !layPhongHopLe().length ||
      !dsDong.length ||
      dsDong.some((dong) =>
        !dong.phong.value ||
        !dong.ngay.validity.valid ||
        !dong.gio.value ||
        !layPhongHopLe().some(
          (phong) => String(phong.id) === dong.phong.value
        )
      );
    nutLuu.textContent = dsDong.length > 1 ? "Lưu tất cả" : "Lưu suất chiếu";
  }

  async function taiGio(dong) {
    const lan = ++dong.lanTai;
    dong.dsKhung = null;
    dong.gio.replaceChildren(luaChon("Chọn phòng và ngày"));
    dong.trangThai.textContent = "";
    capNhatTatCa();
    if (!chonPhim.value || !dong.phong.value || !dong.ngay.validity.valid) return;
    dong.trangThai.textContent = "Đang tìm giờ trống…";
    const thamSo = new URLSearchParams({
      movieId: chonPhim.value,
      roomId: dong.phong.value,
      date: dong.ngay.value,
    });
    try {
      const dsKhung = await CineSnackApi.goi("/api/admin/showtimes/availability?" + thamSo);
      if (lan !== dong.lanTai || !dsDong.includes(dong)) return;
      dong.dsKhung = dsKhung;
      capNhatTatCa();
    } catch (loi) {
      if (lan === dong.lanTai) dong.trangThai.textContent = loi.message;
    }
  }

  function layPhongHopLe() {
    const dinhDang = phimDaChon()?.format;

    if (!["2D", "3D"].includes(dinhDang)) {
      return [];
    }

    return dsPhong.filter(
      (phong) =>
        phong.type === dinhDang
    );
  }

  function locPhong(dong) {
    const dangChon = dong.phong.value;
    const phim = phimDaChon();
    const phongHopLe = layPhongHopLe();

    const nhan = !phim
      ? "Ch\u1ecdn phim tr\u01b0\u1edbc"
      : !["2D", "3D"].includes(phim.format)
        ? "Phim ch\u01b0a c\u00f3 \u0111\u1ecbnh d\u1ea1ng"
        : phongHopLe.length
          ? "Ch\u1ecdn ph\u00f2ng " + phim.format
          : "Kh\u00f4ng c\u00f3 ph\u00f2ng " + phim.format + " ho\u1ea1t \u0111\u1ed9ng";

    dong.phong.replaceChildren(
      luaChon(nhan),
      ...phongHopLe.map((phong) =>
        luaChon(
          `${phong.name} (${phong.type})`,
          phong.id
        )
      )
    );

    dong.phong.disabled = !phongHopLe.length;

    if (phongHopLe.some(
      (phong) => String(phong.id) === dangChon
    )) {
      dong.phong.value = dangChon;
    } else {
      dong.phong.value = "";
    }

    taiGio(dong);
    capNhatTatCa();
  }


  function themDong() {
    if (dsDong.length >= 30) return;
    const khung = layPhanTu("nhieu-suat-mau").content.firstElementChild.cloneNode(true);
    const truong = (ten) => khung.querySelector('[data-truong="' + ten + '"]');
    const dong = {
      khung,
      phong: truong("phong"),
      ngay: truong("ngay"),
      gio: truong("gio"),
      trangThai: truong("trang-thai"),
      xoa: truong("xoa"),
      lanTai: 0,
    };
    dong.ngay.min = doiSangGio(Date.now()).slice(0, 10);
    dong.ngay.value = dsDong.at(-1)?.ngay.value || dong.ngay.min;
    dong.phong.addEventListener("change", () => taiGio(dong));
    dong.ngay.addEventListener("change", () => taiGio(dong));
    truong("tai-gio").addEventListener("click", () => taiGio(dong));
    dong.gio.addEventListener("change", capNhatTatCa);
    dong.xoa.addEventListener("click", () => {
      dsDong.splice(dsDong.indexOf(dong), 1);
      khung.remove();
      capNhatTatCa();
    });
    dsDong.push(dong);
    danhSach.append(khung);
    locPhong(dong);
  }

  chonPhim.addEventListener("change", () => dsDong.forEach(locPhong));
  nutThem.addEventListener("click", themDong);
  nutDong.addEventListener("click", () => hop.close());
  hop.addEventListener("cancel", (suKien) => {
    if (chonPhim.disabled) suKien.preventDefault();
  });
  nutMo.addEventListener("click", async () => {
    if (!laQuanTri()) return;
    nutMo.disabled = true;
    try {
      [dsPhim, dsPhong] = await Promise.all([
        CineSnackApi.goi("/api/admin/movies?size=100"),
        CineSnackApi.goi("/api/admin/rooms"),
      ]);
      dsPhim = dsPhim.filter((phim) => phim.status !== "NGUNG_CHIEU");
      chonPhim.replaceChildren(
        luaChon("Chọn phim"),
        ...dsPhim.map((phim) => {
          const muc = luaChon(
            phim.format ? phim.name : phim.name + " (chưa có định dạng)",
            phim.id,
          );
                    muc.disabled = !["2D", "3D"].includes(phim.format);

          if (!muc.disabled) {
            muc.textContent = `${phim.name} (${phim.format})`;
          }
          return muc;
        }),
      );
      dsDong.length = 0;
      danhSach.replaceChildren();
      mucLoi.textContent = "";
      themDong();
      hop.showModal();
    } catch (loi) {
      baoLoi(loi);
    } finally {
      nutMo.disabled = false;
    }
  });
  bieuMau.addEventListener("submit", async (suKien) => {
    suKien.preventDefault();
    if (!laQuanTri() || nutLuu.disabled || !bieuMau.reportValidity()) return;
    const phongHopLe = layPhongHopLe();

    if (!phongHopLe.length ||
        dsDong.some((dong) =>
          !phongHopLe.some(
            (phong) => String(phong.id) === dong.phong.value
          )
        )) {

      mucLoi.textContent =
        "Ph\u00f2ng chi\u1ebfu kh\u00f4ng t\u01b0\u01a1ng th\u00edch v\u1edbi \u0111\u1ecbnh d\u1ea1ng phim.";

      return;
    }

    const dsSuat = dsDong.map((dong) => ({
      movieId: Number(chonPhim.value),
      roomId: Number(dong.phong.value),
      startsAt: dong.gio.value + "+07:00",
      status: "SAP_CHIEU",
      pricingMode: "POLICY",
    }));
    nutLuu.disabled = nutThem.disabled = nutDong.disabled = chonPhim.disabled = true;
    dsDong.forEach((dong) => {
      dong.khung.disabled = true;
    });
    mucLoi.textContent = "";
    try {
      await CineSnackApi.goi("/api/admin/showtimes/batch", { method: "POST", body: { dsSuat } });
    } catch (loi) {
      mucLoi.textContent = loi.message;
      return;
    } finally {
      nutLuu.disabled = nutDong.disabled = chonPhim.disabled = false;
      nutThem.disabled =
      dsDong.length >= 30 ||
      layPhongHopLe().length === 0;

    nutLuu.disabled =
      !phimDaChon() ||
      !layPhongHopLe().length ||
      !dsDong.length ||
      dsDong.some((dong) =>
        !dong.phong.value ||
        !dong.ngay.validity.valid ||
        !dong.gio.value ||
        !layPhongHopLe().some(
          (phong) => String(phong.id) === dong.phong.value
        )
      );
      dsDong.forEach((dong) => {
        dong.khung.disabled = false;
      });
    }
    hop.close();
    thongBao("Đã lưu " + dsSuat.length + " suất chiếu.");
    taiLaiLich().catch(baoLoi);
  });
};
