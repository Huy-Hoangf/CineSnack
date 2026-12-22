"use strict";
(async () => {
  async function layPhimChoBanner() {
    const ketQua = [];
    const kichThuoc = 100;
    for (let trang = 0; ; trang++) {
      const danhSach = await CineSnackApi.goi(
        `/api/movies?status=DANG_CHIEU&page=${trang}&size=${kichThuoc}`,
      );
      ketQua.push(...danhSach.filter((phim) => phim.status === "DANG_CHIEU"));
      if (danhSach.length < kichThuoc) return ketQua;
    }
  }
  function khoiTaoTrinhChieu(phimDangChieu) {
    const anhBia = document.querySelector("#phim-noi-bat");
    const dieuKhien = document.querySelector("#banner-dieu-khien");
    const truoc = document.querySelector("#banner-truoc"),
      sau = document.querySelector("#banner-sau");
    const datVe = document.querySelector("#noi-bat-dat-ve"),
      viTri = document.querySelector("#banner-vi-tri"),
      anh = document.querySelector("#noi-bat-anh"),
      nen = document.querySelector("#noi-bat-nen");
    if (!phimDangChieu.length) {
      anhBia.hidden = true;
      return;
    }
    const giamChuyenDong = window.matchMedia("(prefers-reduced-motion: reduce)");
    let hienTai = 0,
      yeuCauAnh = 0,
      dangTaiAnh = false,
      henGio;
    const cham = document.querySelector("#banner-cham");
    for (let chiSo = 0; chiSo < Math.min(5, phimDangChieu.length); chiSo++)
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
      document.querySelector("#noi-bat-thong-tin").textContent = [
        phim.genre,
        phim.duration ? phim.duration + " phút" : "",
        phim.ageRating,
      ]
        .filter(Boolean)
        .join(" · ");
      const moTa = document.querySelector("#noi-bat-mo-ta");
      moTa.textContent = phim.description || "";
      moTa.hidden = !phim.description;
      datVe.href = "booking.html?phim=" + encodeURIComponent(phim.id);
      viTri.textContent = `${hienTai + 1} / ${phimDangChieu.length}`;
      const dau = Math.min(Math.max(0, hienTai - 2), phimDangChieu.length - cham.children.length);
      Array.from(cham.children).forEach((nutCham, chiSo) => {
        nutCham.classList.toggle("hien-tai", chiSo + dau === hienTai);
      });
      anhBia.hidden = false;
      datLich();
    }
    function chuyen(buoc) {
      hienTai = (hienTai + buoc + phimDangChieu.length) % phimDangChieu.length;
      hienPhim();
    }
    function datLich() {
      clearInterval(henGio);
      if (giamChuyenDong.matches || document.hidden || phimDangChieu.length < 2) return;
      henGio = setInterval(() => {
        if (!dangTaiAnh && !datVe.matches(":hover") && !anhBia.querySelector(":focus-visible")) {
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
  function hienDanhSach(khung, phim, dangChieu) {
    const thePhim = phim.map((phim) => {
      const thePhim = document.createElement("article");
      thePhim.className = "the-phim";
      const chiTiet = "movies.html?phim=" + encodeURIComponent(phim.id);
      const lienKet = document.createElement("a");
      lienKet.className = "anh";
      lienKet.href = chiTiet;
      const anh = document.createElement("img");
      anh.addEventListener(
        "error",
        () => {
          anh.src = "../assets/images/poster-placeholder.svg";
        },
        { once: true },
      );
      anh.src = CineSnack.poster(phim.posterUrl);
      anh.alt = "Thông tin phim " + phim.name;
      anh.width = 500;
      anh.height = 750;
      anh.loading = "lazy";
      lienKet.append(anh);
      const tieuDe = document.createElement("h3");
      const ten = document.createElement("a");
      ten.href = chiTiet;
      ten.textContent = phim.name;
      tieuDe.append(ten);
      const thongTin = document.createElement("p");
      thongTin.className = "thoi-luong";
      thongTin.textContent = [phim.duration ? phim.duration + " phút" : "", phim.ageRating]
        .filter(Boolean)
        .join(" · ");
      thePhim.append(lienKet, tieuDe, thongTin);
      if (dangChieu) {
        const dat = document.createElement("a");
        dat.className = "nut";
        dat.href = "booking.html?phim=" + encodeURIComponent(phim.id);
        dat.textContent = "Đặt vé";
        dat.setAttribute("aria-label", "Đặt vé " + phim.name);
        thePhim.append(dat);
      }
      return thePhim;
    });
    khung.replaceChildren(...thePhim);
  }
  function taiNhom(khung, trangThai, layPhim, gioiHan, dangChieu) {
    async function tai() {
      trangThai.textContent = "Đang tải phim…";
      try {
        const phim = await layPhim();
        if (dangChieu) khoiTaoTrinhChieu(phim);
        hienDanhSach(khung, phim.slice(0, gioiHan), dangChieu);
        trangThai.textContent = phim.length ? "" : "Chưa có phim trong danh mục.";
      } catch {
        const nutThuLai = document.createElement("button");
        nutThuLai.type = "button";
        nutThuLai.className = "nut phu";
        nutThuLai.textContent = "Thử tải lại";
        nutThuLai.addEventListener(
          "click",
          () => {
            trangThai.closest("section").querySelector(".chu-lien-ket").focus();
            tai();
          },
          { once: true },
        );
        trangThai.replaceChildren("Không tải được phim. ", nutThuLai);
      }
    }
    return tai();
  }
  await Promise.all([
    taiNhom(
      document.querySelector(".dang-luoi"),
      document.querySelector("#dang-chieu-status"),
      layPhimChoBanner,
      4,
      true,
    ),
    taiNhom(
      document.querySelector(".chieu-luoi"),
      document.querySelector("#sap-chieu-status"),
      () => CineSnackApi.goi("/api/movies?status=SAP_CHIEU&size=3"),
      3,
      false,
    ),
  ]);
})();
