"use strict";
(async () => {
  async function layPhimChoBanner() {
    const ketQua = [];
    const size = 100;
    for (let page = 0; ; page++) {
      const ds = await CineSnackApi.goi(
        `/api/movies?status=DANG_CHIEU&page=${page}&size=${size}`,
      );
      ketQua.push(...ds.filter((phim) => phim.status === "DANG_CHIEU"));
      if (ds.length < size) return ketQua;
    }
  }
  function khoiTaoSlide(phimDangChieu) {
    const banner = document.querySelector("#phim-noi-bat");
    const dieuKhien = document.querySelector("#banner-dieu-khien");
    const truoc = document.querySelector("#banner-truoc"),
      sau = document.querySelector("#banner-sau");
    const datVe = document.querySelector("#noi-bat-dat-ve"),
      viTri = document.querySelector("#banner-vi-tri"),
      anh = document.querySelector("#noi-bat-anh"),
      nen = document.querySelector("#noi-bat-nen");
    if (!phimDangChieu.length) {
      banner.hidden = true;
      return;
    }
    const giamChuyenDong = window.matchMedia("(prefers-reduced-motion: reduce)");
    let hienTai = 0, yeuCauAnh = 0, dangTaiAnh = false, timer;
    const cham = document.querySelector("#banner-cham");
    for (let i = 0; i < Math.min(5, phimDangChieu.length); i++)
      cham.append(document.createElement("span"));
    async function hienPhim() {
      const yeuCau = ++yeuCauAnh;
      const phim = phimDangChieu[hienTai];
      const poster = new Image();
      dangTaiAnh = true;
      poster.fetchPriority = anh.fetchPriority;
      poster.src = CineSnack.poster(phim.posterUrl);
      try {
        await poster.decode();
      } catch {
        poster.src = CineSnack.poster();
        await poster.decode().catch(() => {});
      }
      if (yeuCau !== yeuCauAnh) return;
      dangTaiAnh = false;
      anh.src = poster.src;
      nen.src = poster.src;
      document.querySelector("#noi-bat-tieu-de").textContent = phim.name;
      document.querySelector("#noi-bat-thong-tin").textContent =
        [phim.genre, phim.duration ? phim.duration + " phút" : "", phim.ageRating].filter(Boolean).join(" · ");
      const moTa = document.querySelector("#noi-bat-mo-ta");
      moTa.textContent = phim.description || "";
      moTa.hidden = !phim.description;
      datVe.href = "booking.html?phim=" + encodeURIComponent(phim.id);
      viTri.textContent = `${hienTai + 1} / ${phimDangChieu.length}`;
      const dau = Math.min(Math.max(0, hienTai - 2), phimDangChieu.length - cham.children.length);
      Array.from(cham.children).forEach((node, index) => {
        node.classList.toggle("hien-tai", index + dau === hienTai);
      });
      banner.hidden = false;
      datLich();
    }
    function chuyen(buoc) {
      hienTai = (hienTai + buoc + phimDangChieu.length) % phimDangChieu.length;
      hienPhim();
    }
    function datLich() {
      clearInterval(timer);
      if (giamChuyenDong.matches || document.hidden || phimDangChieu.length < 2) return;
      timer = setInterval(() => {
        if (
          !dangTaiAnh &&
          !datVe.matches(":hover") &&
          !banner.querySelector(":focus-visible")
        ) {
          chuyen(1);
        }
      }, 2000);
    }
    truoc.addEventListener("click", () => chuyen(-1));
    sau.addEventListener("click", () => chuyen(1));
    document.addEventListener("visibilitychange", datLich);
    giamChuyenDong.addEventListener("change", datLich);
    dieuKhien.hidden = phimDangChieu.length < 2;
    hienPhim();
  }
  function hienDanhSach(box, films, dangChieu) {
    const cards = films.map((p) => {
      const card = document.createElement("article");
      card.className = "the-phim";
      const chiTiet = "movies.html?phim=" + encodeURIComponent(p.id);
      const a = document.createElement("a");
      a.className = "anh";
      a.href = chiTiet;
      const img = document.createElement("img");
      img.addEventListener("error", () => {
        img.src = "../assets/images/poster-placeholder.svg";
      }, { once: true });
      img.src = CineSnack.poster(p.posterUrl);
      img.alt = "Thông tin phim " + p.name;
      img.width = 500;
      img.height = 750;
      img.loading = "lazy";
      a.append(img);
      const h = document.createElement("h3");
      const ten = document.createElement("a");
      ten.href = chiTiet;
      ten.textContent = p.name;
      h.append(ten);
      const thongTin = document.createElement("p");
      thongTin.className = "thoi-luong";
      thongTin.textContent = [p.duration ? p.duration + " phút" : "", p.ageRating].filter(Boolean).join(" · ");
      card.append(a, h, thongTin);
      if (dangChieu) {
        const dat = document.createElement("a");
        dat.className = "nut";
        dat.href = "booking.html?phim=" + encodeURIComponent(p.id);
        dat.textContent = "Đặt vé";
        dat.setAttribute("aria-label", "Đặt vé " + p.name);
        card.append(dat);
      }
      return card;
    });
    box.replaceChildren(...cards);
  }
  function taiNhom(box, trangThai, layPhim, gioiHan, dangChieu) {
    async function tai() {
      trangThai.textContent = "Đang tải phim…";
      try {
        const films = await layPhim();
        if (dangChieu) khoiTaoSlide(films);
        hienDanhSach(box, films.slice(0, gioiHan), dangChieu);
        trangThai.textContent = films.length ? "" : "Chưa có phim trong danh mục.";
      } catch {
        const retry = document.createElement("button");
        retry.type = "button";
        retry.className = "nut phu";
        retry.textContent = "Thử tải lại";
        retry.addEventListener("click", () => {
          trangThai.closest("section").querySelector(".chu-lien-ket").focus();
          tai();
        }, { once: true });
        trangThai.replaceChildren("Không tải được phim. ", retry);
      }
    }
    return tai();
  }
  await Promise.all([
    taiNhom(
      document.querySelector(".dang-luoi"), document.querySelector("#dang-chieu-status"),
      layPhimChoBanner, 4, true,
    ),
    taiNhom(
      document.querySelector(".chieu-luoi"), document.querySelector("#sap-chieu-status"),
      () => CineSnackApi.goi("/api/movies?status=SAP_CHIEU&size=3"), 3, false,
    ),
  ]);
})();
