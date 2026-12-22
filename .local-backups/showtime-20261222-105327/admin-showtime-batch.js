"use strict";
window.CineSnackAdmin = window.CineSnackAdmin || {};
CineSnackAdmin.ganTaoNhieuSuat = (
  { layPhanTu, taoPhanTu, isAdmin: laQuanTri, error: baoLoi, notice: thongBao },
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
    for (const [dau, cuoi] of dsKhoang) {
      const gioCu = daChon && doiSangSo(daChon);
      const gio = gioCu && gioCu >= dau && gioCu <= cuoi ? daChon : doiSangGio(dau);
      const hienGio = gio.slice(11, gio.endsWith(":00") ? 16 : 19);
      const ketThuc = doiSangGio(doiSangSo(gio) + doDai).slice(11, 16);
      dong.gio.append(luaChon(hienGio + " – " + ketThuc, gio));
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
    nutThem.disabled = dsDong.length >= 30;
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
      capNhatGio(dong);
    } catch (loi) {
      if (lan === dong.lanTai) dong.trangThai.textContent = loi.message;
    }
  }

  function locPhong(dong) {
    const dangChon = dong.phong.value;
    const phongHopLe = dsPhong.filter((phong) => phong.type === phimDaChon()?.format);
    dong.phong.replaceChildren(
      luaChon(phongHopLe.length ? "Chọn phòng" : "Chưa có phòng phù hợp"),
      ...phongHopLe.map((phong) => luaChon(phong.name, phong.id)),
    );
    if (phongHopLe.some((phong) => String(phong.id) === dangChon)) dong.phong.value = dangChon;
    taiGio(dong);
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
    if (nutLuu.disabled) suKien.preventDefault();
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
          muc.disabled = !phim.format;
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
      nutThem.disabled = dsDong.length >= 30;
      dsDong.forEach((dong) => {
        dong.khung.disabled = false;
      });
    }
    hop.close();
    thongBao("Đã lưu " + dsSuat.length + " suất chiếu.");
    taiLaiLich().catch(baoLoi);
  });
};
