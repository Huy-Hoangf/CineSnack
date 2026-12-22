"use strict";
(async () => {
  const tuKhoa = (chuoi) => document.querySelector(chuoi);
  const thamSo = new URLSearchParams(location.search);
  let trang = 0,
    trangThai = thamSo.get("status") === "SAP_CHIEU" ? "SAP_CHIEU" : "DANG_CHIEU",
    ds = [],
    lan = 0,
    henGio;
  const boLoc = [...document.querySelectorAll("[data-trang-thai]")];
  const trangThaiLoc = (nut) =>
    nut.dataset.trangThai === "sap-chieu" ? "SAP_CHIEU" : "DANG_CHIEU";
  function capNhatBoLoc() {
    for (const nut of boLoc) {
      const dangHoatDong = trangThaiLoc(nut) === trangThai;
      nut.classList.toggle("da-chon", dangHoatDong);
      nut.setAttribute("aria-pressed", String(dangHoatDong));
    }
  }
  function vanBan(the, giaTri, lop) {
    const loi = document.createElement(the);
    loi.textContent = giaTri;
    if (lop) loi.className = lop;
    return loi;
  }
  function chiTiet(phim) {
    const khung = tuKhoa("#phim-chi-tiet");
    khung.replaceChildren();
    const h = vanBan("h2", phim.name);
    h.id = "chi-tiet-tieu-de";
    khung.append(h, vanBan("p", phim.genre + " · " + phim.duration + " phút · " + phim.ageRating));
    if (phim.description) khung.append(vanBan("p", phim.description));
    if (phim.actors) khung.append(vanBan("p", "Diễn viên: " + phim.actors));
    if (phim.director) khung.append(vanBan("p", "Đạo diễn: " + phim.director));
    if (phim.trailerUrl) {
      try {
        const duongDan = new URL(phim.trailerUrl);
        if (
          duongDan.protocol === "https:" &&
          duongDan.hostname &&
          !duongDan.username &&
          !duongDan.password
        ) {
          const trailer = vanBan("a", "Xem trailer (mở tab mới)", "nut phu");
          trailer.href = duongDan.href;
          trailer.target = "_blank";
          trailer.rel = "noopener noreferrer";
          khung.append(trailer);
        }
      } catch (_boQua) {
        /* Old or malformed links are omitted. */
      }
    }
    if (phim.status === "DANG_CHIEU") {
      const lienKet = vanBan("a", "Chọn suất chiếu", "nut");
      lienKet.href = "booking.html?phim=" + phim.id;
      khung.append(lienKet);
    } else khung.append(vanBan("p", "Chưa mở đặt vé."));
    tuKhoa("#hop-phim").showModal();
  }
  async function tai() {
    const so = ++lan;
    const loi = tuKhoa("#luoi-phim");
    tuKhoa("#khong-phim").hidden = true;
    tuKhoa("#so-phim").textContent = "Đang tải…";
    tuKhoa("#phim-truoc").disabled = true;
    tuKhoa("#phim-sau").disabled = true;
    phanTrang.hidden = true;
    try {
      const trangDangTai = trang;
      const truyVan = `/api/movies?status=${trangThai}&q=${encodeURIComponent(tuKhoa("#tim-phim").value.trim())}`;
      const taiTrang = (soTrang) => CineSnackApi.goi(`${truyVan}&page=${soTrang}&size=20`);
      const duLieu = await taiTrang(trangDangTai);
      if (so !== lan) return;
      if (duLieu.length === 0 && trangDangTai > 0) {
        trang = trangDangTai - 1;
        return tai();
      }
      let conTrangSau = duLieu.length === 20;
      if (conTrangSau) {
        try {
          conTrangSau = (await taiTrang(trangDangTai + 1)).length > 0;
        } catch {
          // Nếu chưa kiểm tra được trang sau, vẫn cho phép người dùng thử lại.
        }
        if (so !== lan) return;
      }
      ds = duLieu;
      loi.replaceChildren();
      for (const phim of ds) {
        const thePhim = document.createElement("article");
        thePhim.className = "the-phim";
        const nut = document.createElement("button");
        nut.type = "button";
        nut.className = "anh";
        nut.dataset.chiTiet = phim.id;
        nut.setAttribute("aria-label", "Thông tin phim " + phim.name);
        const anh = document.createElement("img");
        anh.src = CineSnack.poster(phim.posterUrl);
        anh.alt = "Poster " + phim.name;
        anh.width = 500;
        anh.height = 750;
        anh.loading = "lazy";
        anh.addEventListener(
          "error",
          () => {
            anh.src = "../assets/images/poster-placeholder.svg";
          },
          { once: true },
        );
        nut.append(anh);
        nut.addEventListener("click", () => chiTiet(phim));
        thePhim.append(
          nut,
          vanBan("h3", phim.name),
          vanBan(
            "p",
            [phim.ageRating, phim.duration ? phim.duration + " phút" : ""]
              .filter(Boolean)
              .join(" · "),
            "thoi-luong",
          ),
        );
        if (phim.status === "DANG_CHIEU") {
          const lienKet = vanBan("a", "Đặt vé", "nut phim-nut");
          lienKet.href = "booking.html?phim=" + phim.id;
          thePhim.append(lienKet);
        } else thePhim.append(vanBan("span", "Chưa mở đặt vé", "sap-nhan"));
        loi.append(thePhim);
      }
      tuKhoa("#khong-phim").hidden = ds.length > 0;
      tuKhoa("#so-phim").textContent = `Trang ${trang + 1} · ${ds.length} phim`;
      tuKhoa("#phim-truoc").disabled = trang === 0;
      tuKhoa("#phim-sau").disabled = !conTrangSau;
      nhanTrang.textContent = `Trang ${trang + 1}`;
      phanTrang.hidden = trang === 0 && !conTrangSau;
    } catch {
      if (so !== lan) return;
      loi.replaceChildren();
      const nutThuLai = vanBan("button", "Thử tải lại", "nut phu");
      nutThuLai.type = "button";
      nutThuLai.addEventListener(
        "click",
        () => {
          tuKhoa("#tim-phim").focus();
          tai();
        },
        { once: true },
      );
      tuKhoa("#so-phim").replaceChildren("Không tải được danh sách phim. ", nutThuLai);
    }
  }
  const phanTrang = document.createElement("div");
  phanTrang.className = "phan-trang phim-phan-trang";
  phanTrang.hidden = true;
  phanTrang.setAttribute("role", "group");
  phanTrang.setAttribute("aria-label", "Phân trang phim");
  const nhanTrang = vanBan("span", "Trang 1", "phim-nhan-trang");
  for (const [ma, nhan, thayDoi] of [
    ["phim-truoc", "Trang trước", -1],
    ["phim-sau", "Trang sau", 1],
  ]) {
    const nut = vanBan("button", nhan, "nut phu");
    nut.type = "button";
    nut.id = ma;
    nut.addEventListener("click", () => {
      trang = Math.max(0, trang + thayDoi);
      tai();
    });
    if (thayDoi === 1) phanTrang.append(nhanTrang);
    phanTrang.append(nut);
  }
  tuKhoa(".danh-muc-muc .mau-luu-y").before(phanTrang);
  for (const nut of boLoc) {
    nut.addEventListener("click", () => {
      trangThai = trangThaiLoc(nut);
      trang = 0;
      capNhatBoLoc();
      tai();
    });
  }
  capNhatBoLoc();
  tuKhoa("#tim-phim").addEventListener("input", () => {
    clearTimeout(henGio);
    henGio = setTimeout(() => {
      trang = 0;
      tai();
    }, 200);
  });
  tuKhoa("#xoa-tim").addEventListener("click", () => {
    tuKhoa("#tim-phim").value = "";
    trang = 0;
    tai();
    tuKhoa("#tim-phim").focus();
  });
  await tai();
  const ma = Number(thamSo.get("phim"));
  if (Number.isSafeInteger(ma) && ma > 0) {
    try {
      const phim = await CineSnackApi.goi("/api/movies/" + ma);
      if (trangThai !== phim.status) {
        trangThai = phim.status;
        trang = 0;
        capNhatBoLoc();
        await tai();
      }
      chiTiet(phim);
    } catch (suCo) {
      tuKhoa("#so-phim").textContent = suCo.message;
    }
  }
})();
