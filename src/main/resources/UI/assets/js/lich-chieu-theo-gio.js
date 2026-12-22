"use strict";
(function (goc) {
  const MOT_NGAY = 86400000;
  const nhan = {
    SAP_CHIEU: "Sắp chiếu",
    DANG_CHIEU: "Đang chiếu",
    DA_CHIEU: "Đã chiếu",
    HUY: "Đã hủy",
  };
  const thoiGian = (giaTri) =>
    new Intl.DateTimeFormat("vi-VN", {
      timeZone: "Asia/Ho_Chi_Minh",
      hour: "2-digit",
      minute: "2-digit",
      day: "2-digit",
      month: "2-digit",
    }).format(new Date(giaTri));
  const dongHo = new Intl.DateTimeFormat("vi-VN", {
    timeZone: "Asia/Ho_Chi_Minh",
    hour: "2-digit",
    minute: "2-digit",
  });
  function dauNgay(ngay) {
    return Date.parse(ngay + "T00:00:00+07:00");
  }
  function doiNgay(ngay, doLech) {
    return new Date(Date.parse(ngay + "T00:00:00Z") + doLech * MOT_NGAY).toISOString().slice(0, 10);
  }
  function sapXep(suatChieu, ngay) {
    const batDau = dauNgay(ngay),
      ketThuc = batDau + MOT_NGAY;
    const cacMuc = suatChieu
      .filter((suat) => Date.parse(suat.startsAt) < ketThuc && Date.parse(suat.endsAt) > batDau)
      .map((suat) => ({
        ...suat,
        startMinute: (Math.max(batDau, Date.parse(suat.startsAt)) - batDau) / 60000,
        endMinute: (Math.min(ketThuc, Date.parse(suat.endsAt)) - batDau) / 60000,
      }))
      .sort(
        (suatA, suatB) =>
          suatA.roomId - suatB.roomId ||
          Date.parse(suatA.startsAt) - Date.parse(suatB.startsAt) ||
          suatA.id - suatB.id,
      );
    let maPhong,
      cacLan = [];
    for (const muc of cacMuc) {
      if (maPhong !== muc.roomId) {
        maPhong = muc.roomId;
        cacLan = [];
      }
      let lan = cacLan.findIndex((denLuc) => denLuc <= muc.startMinute);
      if (lan < 0) lan = cacLan.length;
      cacLan[lan] = muc.endMinute;
      muc.lane = lan;
    }
    return cacMuc;
  }
  function taoPhanTu(the, vanBan, tenLop) {
    const phanTu = document.createElement(the);
    if (vanBan != null) phanTu.textContent = vanBan;
    if (tenLop) phanTu.className = tenLop;
    return phanTu;
  }
  function hanhDong(vanBan, goiLai) {
    const phanTu = taoPhanTu("button", vanBan, "nut-tai-khoan");
    phanTu.type = "button";
    phanTu.addEventListener("click", goiLai);
    return phanTu;
  }
  function hienThi(khungChua, suatChieu, ngay, cacPhong, khiSua) {
    const cacMuc = sapXep(suatChieu, ngay);
    const cuonCu = khungChua.querySelector(".cuon-lich");
    const viTriCu = khungChua.dataset.timelineDate === ngay ? cuonCu?.scrollLeft : null;
    khungChua.dataset.timelineDate = ngay;
    khungChua.replaceChildren();
    if (!cacMuc.length) {
      khungChua.append(taoPhanTu("p", "Không có suất chiếu phù hợp trong ngày này."));
      return;
    }
    const vungCuon = taoPhanTu("div", null, "cuon-lich");
    vungCuon.tabIndex = 0;
    vungCuon.setAttribute("role", "region");
    vungCuon.setAttribute(
      "aria-label",
      "Timeline lịch chiếu ngày " + ngay + ". Cuộn ngang để xem đủ 24 giờ.",
    );
    const bieuDo = taoPhanTu("div", null, "bieu-do-lich");
    const truc = taoPhanTu("div", null, "truc-gio");
    truc.append(taoPhanTu("strong", "Phòng / giờ", "phong-tren-lich"));
    for (let gio = 0; gio <= 24; gio++) {
      const mocGio = taoPhanTu("span", String(gio).padStart(2, "0") + ":00", "moc-gio");
      mocGio.style.left = 160 + gio * 60 + "px";
      truc.append(mocGio);
    }
    bieuDo.append(truc);
    const banDoPhong = new Map(cacPhong.map((phong) => [Number(phong.id), phong.name]));
    for (const suat of cacMuc) banDoPhong.set(suat.roomId, suat.roomName);
    for (const [maPhong, ten] of [...banDoPhong].sort((suatA, suatB) => suatA[0] - suatB[0])) {
      const suatTrongPhong = cacMuc.filter((suat) => suat.roomId === maPhong);
      const hang = taoPhanTu("div", null, "hang-lich");
      hang.style.height = Math.max(1, ...suatTrongPhong.map((suat) => suat.lane + 1)) * 88 + "px";
      hang.append(taoPhanTu("strong", ten, "phong-tren-lich"));
      for (const suat of suatTrongPhong) {
        const moTa =
          suat.movieName +
          " · " +
          thoiGian(suat.startsAt) +
          " → " +
          thoiGian(suat.endsAt) +
          " · " +
          (nhan[suat.status] || suat.status);
        const khoi = hanhDong("", () => khiSua(suat));
        khoi.className = "khoi-suat";
        khoi.dataset.status = suat.status;
        khoi.style.left = 160 + suat.startMinute + "px";
        khoi.style.width = Math.max(1, suat.endMinute - suat.startMinute - 2) + "px";
        khoi.style.top = suat.lane * 88 + 4 + "px";
        khoi.title = moTa;
        khoi.setAttribute("aria-label", "Sửa " + moTa);
        khoi.append(
          taoPhanTu("strong", suat.movieName),
          taoPhanTu("small", thoiGian(suat.startsAt) + " → " + thoiGian(suat.endsAt)),
          taoPhanTu("small", nhan[suat.status] || suat.status),
        );
        hang.append(khoi);
      }
      bieuDo.append(hang);
    }
    vungCuon.append(bieuDo);
    khungChua.append(vungCuon);
    const somNhat = Math.min(...cacMuc.map((suat) => suat.startMinute));
    vungCuon.scrollLeft = viTriCu ?? Math.max(0, somNhat - 40);
    const lichTrinh = taoPhanTu("ol", null, "lich-trong-ngay");
    lichTrinh.setAttribute("aria-label", "Suất chiếu theo giờ bắt đầu");
    const theoGioBatDau = [...cacMuc].sort(
      (suatA, suatB) =>
        Date.parse(suatA.startsAt) - Date.parse(suatB.startsAt) || suatA.id - suatB.id,
    );
    for (const suat of theoGioBatDau) {
      const hang = taoPhanTu("li");
      const muc = hanhDong("", () => khiSua(suat));
      muc.className = "agenda-entry";
      const batDau = new Date(suat.startsAt),
        ketThuc = new Date(suat.endsAt);
      const gio = dongHo.format(batDau) + " – " + dongHo.format(ketThuc);
      const doan = taoPhanTu("span", gio, "agenda-hours");
      if (batDau.getTime() < dauNgay(ngay)) doan.append(taoPhanTu("small", "Từ hôm trước"));
      if (ketThuc.getTime() >= dauNgay(ngay) + MOT_NGAY)
        doan.append(taoPhanTu("small", "Đến hôm sau"));
      const thongTin = taoPhanTu("span", null, "agenda-info");
      thongTin.append(
        taoPhanTu("strong", suat.movieName),
        taoPhanTu("small", suat.roomName + " · " + (nhan[suat.status] || suat.status)),
      );
      muc.append(doan, thongTin);
      muc.setAttribute(
        "aria-label",
        "Sửa " +
          suat.movieName +
          ", " +
          thoiGian(suat.startsAt) +
          " → " +
          thoiGian(suat.endsAt) +
          ", " +
          thongTin.lastChild.textContent,
      );
      hang.append(muc);
      lichTrinh.append(hang);
    }
    khungChua.append(lichTrinh);
    const chiTiet = taoPhanTu("section", null, "bang-lich-chieu");
    chiTiet.append(
      taoPhanTu("h3", "Danh sách đầy đủ trong ngày (" + cacMuc.length + " suất)"),
    );
    const cuonBang = taoPhanTu("div", null, "bang-cuon");
    cuonBang.tabIndex = 0;
    cuonBang.setAttribute("role", "region");
    cuonBang.setAttribute("aria-label", "Danh sách suất chiếu trong ngày");
    const bang = taoPhanTu("table", null, "bang-du-lieu");
    bang.append(taoPhanTu("caption", "Lịch chiếu ngày " + ngay + " · giờ Việt Nam"));
    const dauTrang = taoPhanTu("tr");
    for (const vanBan of ["Phòng", "Phim", "Bắt đầu → kết thúc", "Trạng thái", "Thao tác"]) {
      const oTieuDe = taoPhanTu("th", vanBan);
      oTieuDe.scope = "col";
      dauTrang.append(oTieuDe);
    }
    const dauBang = taoPhanTu("thead");
    dauBang.append(dauTrang);
    bang.append(dauBang);
    const noiDung = taoPhanTu("tbody");
    for (const suat of cacMuc) {
      const hang = taoPhanTu("tr");
      for (const vanBan of [
        suat.roomName,
        suat.movieName,
        thoiGian(suat.startsAt) + " → " + thoiGian(suat.endsAt),
        nhan[suat.status] || suat.status,
      ])
        hang.append(taoPhanTu("td", vanBan));
      const o = taoPhanTu("td");
      const nhanNut = suat.status === "DANG_CHIEU" ? "Dừng suất khẩn cấp · " : "Sửa ";
      o.append(hanhDong(nhanNut + suat.movieName, () => khiSua(suat)));
      hang.append(o);
      noiDung.append(hang);
    }
    bang.append(noiDung);
    cuonBang.append(bang);
    chiTiet.append(cuonBang);
    khungChua.append(chiTiet);
  }
  function khoiTao({
    container: khungChua,
    listElement: phanTuDanhSach,
    countElement: phanTuSoLuong,
    request: yeuCau,
    onEdit: khiSua,
    onError: khiLoi,
  }) {
    let dangHoatDong = false,
      lanTai = 0,
      cacPhong = [],
      daTaiPhong = false;
    const thanhCongCu = taoPhanTu("div", null, "thanh-cong-cu dieu-khien-lich");
    const dieuKhien = taoPhanTu("form", null, "mau-nhap-lieu dieu-khien-lich");
    dieuKhien.hidden = true;
    const khungXem = taoPhanTu("div");
    khungXem.hidden = true;
    const trangThai = taoPhanTu("p", "", "goi-y-thao-tac");
    trangThai.setAttribute("role", "status");
    const ngay = taoPhanTu("input");
    ngay.type = "date";
    ngay.required = true;
    ngay.value = new Intl.DateTimeFormat("en-CA", { timeZone: "Asia/Ho_Chi_Minh" }).format(
      new Date(),
    );
    function ganNhan(vanBan, oNhap) {
      const nhan = taoPhanTu("label", vanBan);
      oNhap.setAttribute("aria-label", vanBan);
      nhan.append(oNhap);
      return nhan;
    }
    const phong = taoPhanTu("select"),
      phim = taoPhanTu("select"),
      loc = taoPhanTu("select");
    function luaChon(oChon, giaTri, vanBan) {
      const phanTu = taoPhanTu("option", vanBan);
      phanTu.value = giaTri;
      oChon.append(phanTu);
    }
    luaChon(phong, "", "Tất cả phòng");
    luaChon(phim, "", "Tất cả phim");
    luaChon(loc, "", "Tất cả trạng thái");
    for (const [giaTri, vanBan] of Object.entries(nhan)) luaChon(loc, giaTri, vanBan);
    const nutDanhSach = hanhDong("Danh sách", () => doiKieuXem(false));
    const nutDongThoiGian = hanhDong("Lịch theo ngày", () => doiKieuXem(true));
    thanhCongCu.setAttribute("role", "group");
    thanhCongCu.setAttribute("aria-label", "Chế độ xem lịch chiếu");
    thanhCongCu.append(nutDanhSach, nutDongThoiGian);
    dieuKhien.append(
      hanhDong("← Ngày trước", () => diChuyen(-1)),
      ganNhan("Ngày (giờ Việt Nam)", ngay),
      hanhDong("Ngày sau →", () => diChuyen(1)),
      ganNhan("Phòng", phong),
      ganNhan("Phim", phim),
      ganNhan("Trạng thái", loc),
    );
    const nutLamMoi = taoPhanTu("button", "Cập nhật", "nut-tai-khoan");
    nutLamMoi.type = "submit";
    dieuKhien.append(nutLamMoi);
    khungChua.append(thanhCongCu, dieuKhien, trangThai, khungXem);
    function nutSua(suat) {
      Promise.resolve()
        .then(() => khiSua(suat))
        .catch(khiLoi);
    }
    async function lamMoi() {
      if (!dangHoatDong || !dieuKhien.reportValidity()) return;
      const hienTai = ++lanTai,
        ngayDaChon = ngay.value;
      trangThai.textContent = "Đang tải lịch chiếu…";
      if (khungXem.dataset.timelineDate !== ngayDaChon) khungXem.replaceChildren();
      khungXem.inert = true;
      khungXem.setAttribute("aria-busy", "true");
      try {
        const thamSo = new URLSearchParams({ date: ngayDaChon, status: loc.value });
        if (phong.value) thamSo.set("roomId", phong.value);
        const [suatChieu, phongDaTai] = await Promise.all([
          yeuCau("/api/admin/showtimes/timeline?" + thamSo),
          daTaiPhong ? Promise.resolve(cacPhong) : yeuCau("/api/admin/rooms"),
        ]);
        if (hienTai !== lanTai || !dangHoatDong) return;
        cacPhong = phongDaTai;
        daTaiPhong = true;
        const phongDaChon = phong.value,
          daBiet = new Map(cacPhong.map((phong) => [Number(phong.id), phong.name]));
        for (const suat of suatChieu) daBiet.set(suat.roomId, suat.roomName);
        // Keep archived rooms selectable after changing day or status.
        for (const truocDo of [...phong.options].slice(1))
          if (!daBiet.has(Number(truocDo.value)))
            daBiet.set(Number(truocDo.value), truocDo.textContent);
        phong.replaceChildren();
        luaChon(phong, "", "Tất cả phòng");
        for (const [ma, ten] of [...daBiet].sort((suatA, suatB) => suatA[0] - suatB[0]))
          luaChon(phong, ma, ten);
        phong.value = phongDaChon;
        const phongHienThi = cacPhong.filter(
          (phong) => !phongDaChon || String(phong.id) === phongDaChon,
        );
        const phimDaChon = phim.value, cacPhim = new Map(suatChieu.map(s => [String(s.movieId),s.movieName]));
        for (const truocDo of [...phim.options].slice(1)) if (!cacPhim.has(truocDo.value)) cacPhim.set(truocDo.value,truocDo.textContent);
        phim.replaceChildren(); luaChon(phim,"","Tất cả phim");
        for (const [ma,ten] of [...cacPhim].sort((a,b)=>a[1].localeCompare(b[1],"vi"))) luaChon(phim,ma,ten);
        phim.value = phimDaChon;
        const dsLoc = suatChieu.filter(s => !phimDaChon || String(s.movieId)===phimDaChon);
        hienThi(khungXem, dsLoc, ngayDaChon, phongHienThi, nutSua);
        trangThai.textContent = ngayDaChon + " · " + dsLoc.length + " suất · giờ Việt Nam";
      } catch (suCo) {
        if (hienTai !== lanTai || !dangHoatDong) return;
        khungXem.replaceChildren();
        trangThai.textContent =
          "Không tải được lịch chiếu. Chọn Cập nhật để thử lại. " + suCo.message;
      } finally {
        if (hienTai === lanTai) {
          khungXem.inert = false;
          khungXem.removeAttribute("aria-busy");
        }
      }
    }
    function doiKieuXem(giaTri, taiLai = true) {
      dangHoatDong = giaTri;
      lanTai++;
      dieuKhien.hidden = khungXem.hidden = !giaTri;
      phanTuDanhSach.hidden = phanTuSoLuong.hidden = giaTri;
      nutDanhSach.setAttribute("aria-pressed", String(!giaTri));
      nutDongThoiGian.setAttribute("aria-pressed", String(giaTri));
      trangThai.textContent = "";
      khungXem.inert = false;
      khungXem.removeAttribute("aria-busy");
      if (giaTri && taiLai) lamMoi();
    }
    function diChuyen(doLech) {
      if (ngay.value) {
        ngay.value = doiNgay(ngay.value, doLech);
        lamMoi();
      }
    }
    dieuKhien.addEventListener("submit", (suKien) => {
      suKien.preventDefault();
      lamMoi();
    });
    for (const oNhap of [ngay, phong, phim, loc]) oNhap.addEventListener("change", lamMoi);
    doiKieuXem(true, false);
    return { refresh: lamMoi };
  }
  const api = { layout: sapXep, shiftDate: doiNgay, render: hienThi, init: khoiTao };
  if (typeof module !== "undefined" && module.exports) module.exports = api;
  else goc.CineSnackLichChieu = api;
})(typeof window === "undefined" ? globalThis : window);
