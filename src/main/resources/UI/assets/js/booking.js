"use strict";
(async () => {
  const layPhanTu = (maPhanTu) => document.getElementById(maPhanTu);
  const trangThai = CineSnackBooking.taoTrangThai();
  const { g: gio } = trangThai;
  const luu = CineSnack.layGio();
  const thamSo = new URLSearchParams(location.search);
  let nguoiDung;
  try {
    nguoiDung = await CineSnackApi.taiKhoan();
  } catch (loiGoi) {
    layPhanTu("dat-ve-loi").textContent = loiGoi.message;
    return;
  }
  const nhanVien = ["NHAN_VIEN", "QUAN_TRI"].includes(nguoiDung?.role);
  const cheDoQuay = nguoiDung?.role === "NHAN_VIEN" && thamSo.get("mode") === "counter";
  if (nguoiDung?.role === "NHAN_VIEN" && !cheDoQuay) {
    location.replace("admin.html");
    return;
  }
  const chiXem = nhanVien && !cheDoQuay;
  if (nhanVien) {
    document.body.classList.add("ops");
    layPhanTu("ghe-tieu-de").textContent = chiXem ? "Sơ đồ ghế" : "Chọn ghế cho khách";
    layPhanTu("combo-tieu-de").textContent = "Bắp nước và combo";
    document.querySelector('label[for="chon-phim"]').textContent = "Phim";
  }
  if (chiXem) {
    document.body.classList.add("booking-view-only");
    layPhanTu("booking-view-note").hidden = false;
    document.querySelector(".trang-mo-dau h1").textContent = "Lịch chiếu & sơ đồ ghế";
    document.querySelector(".trang-mo-dau .bao > p").textContent =
      "Chọn phim và suất chiếu để xem tình trạng ghế của rạp.";
    for (const boChon of [".tien-trinh-buoc", ".don-tom-tat", ".dat-ve-di-dong", "#combo"])
      document.querySelector(boChon).hidden = true;
    layPhanTu("counter-booking-link").hidden = nguoiDung?.role !== "NHAN_VIEN";
    layPhanTu("counter-booking-link").href =
      "booking.html?mode=counter" +
      (thamSo.has("phim") ? "&phim=" + encodeURIComponent(thamSo.get("phim")) : "");
  } else if (cheDoQuay) {
    document.querySelector(".trang-mo-dau h1").textContent = "Bán vé tại quầy";
    document.querySelector(".trang-mo-dau .bao > p").textContent =
      "Chọn vé và bắp nước cho khách mua trực tiếp tại rạp.";
  }
  const maYeuCau = Number(thamSo.get("phim"));
  const chiMuaBap = !chiXem && thamSo.get("snacks") === "1";
  const khoiPhuc =
    !chiXem &&
    CineSnack.gioHopLe(luu) &&
    (!thamSo.has("phim") || maYeuCau === luu.phim?.id) &&
    (!chiMuaBap || !luu.phim);
  const loi = (noiDung) => {
    layPhanTu("dat-ve-loi").textContent = noiDung;
  };
  const { capNhat } = CineSnackBooking.taoTomTat({
    state: trangThai,
    o: layPhanTu,
    viewOnly: chiXem,
  });
  const { chonSuat, hienTrangThaiGhe } = CineSnackBooking.taoGhe({
    state: trangThai,
    o: layPhanTu,
    loi,
    worker: nhanVien,
    viewOnly: chiXem,
    capNhat,
  });
  const { doiPhim } = CineSnackBooking.taoSuatChieu({
    state: trangThai,
    o: layPhanTu,
    loi,
    capNhat,
    chonSuat,
    hienTrangThaiGhe,
  });
  const { hienMon } = CineSnackBooking.taoBapNuoc({
    state: trangThai,
    o: layPhanTu,
    viewOnly: chiXem,
    capNhat,
  });
  layPhanTu("di-dong-tiep").addEventListener("click", () => layPhanTu("tiep-dat-ve").click());
  layPhanTu("chon-phim").addEventListener("change", () => doiPhim());
  layPhanTu("tiep-dat-ve").addEventListener("click", () => {
    if (chiXem) return;
    if (!CineSnack.gioHopLe(gio)) {
      loi("Suất hoặc lựa chọn không còn hợp lệ. Hãy chọn lại.");
      return;
    }
    try {
      trangThai.luuGio();
      location.href = cheDoQuay ? "checkout.html?mode=counter" : "checkout.html";
    } catch {
      loi("Trình duyệt không cho phép lưu giỏ. Bật lưu trữ của trang để tiếp tục.");
    }
  });
  capNhat();
  try {
    const [cacPhim, cacMon] = await Promise.all([
      CineSnackApi.goi("/api/movies?status=DANG_CHIEU&size=100"),
      CineSnackApi.goi("/api/snacks"),
    ]);
    trangThai.phim = cacPhim;
    trangThai.food = cacMon;
    const ma = khoiPhuc ? luu.phim?.id : maYeuCau;
    if (ma && !trangThai.phim.some((phim) => phim.id === ma)) {
      const phim = await CineSnackApi.goi("/api/movies/" + ma);
      if (phim.status === "DANG_CHIEU") trangThai.phim.push(phim);
    }
    layPhanTu("chon-phim").replaceChildren();
    const luaChonRong = document.createElement("option");
    luaChonRong.value = "";
    luaChonRong.textContent = "Chọn phim";
    layPhanTu("chon-phim").append(luaChonRong);
    const luaChonChiBapNuoc = document.createElement("option");
    luaChonChiBapNuoc.value = "snacks";
    luaChonChiBapNuoc.textContent = "Chỉ mua bắp nước";
    if (!chiXem) layPhanTu("chon-phim").append(luaChonChiBapNuoc);
    for (const phim of trangThai.phim) {
      const luaChon = document.createElement("option");
      luaChon.value = phim.id;
      luaChon.textContent = phim.name;
      layPhanTu("chon-phim").append(luaChon);
    }
    layPhanTu("chon-phim").value = String(
      trangThai.phim.find((phim) => phim.id === ma)?.id ||
        (chiMuaBap || (khoiPhuc && !luu.phim) ? "snacks" : ""),
    );
    if (khoiPhuc) {
      trangThai.khoiPhucMon(trangThai.food, luu);
    }
    hienMon();
    await doiPhim(khoiPhuc ? luu.maSuatChieu : null);
    if (khoiPhuc && gio.maSuatChieu === luu.maSuatChieu) {
      trangThai.khoiPhucGhe(trangThai.ghe, luu);
      document
        .querySelectorAll("[data-ghe-id]")
        .forEach((phanTu) =>
          phanTu.setAttribute(
            "aria-pressed",
            String(
              phanTu.dataset.seatIds
                .split(" ")
                .every((maGhe) => gio.ghe.some((ghe) => ghe.id === Number(maGhe))),
            ),
          ),
        );
      if (gio.ghe.length !== luu.ghe.length)
        loi("Một số ghế đã được giữ hoặc ngừng bán. Vui lòng chọn lại ghế.");
    } else if (khoiPhuc && luu.ghe.length)
      loi("Suất đã lưu không còn nhận đặt vé. Vui lòng chọn suất mới.");
    capNhat();
  } catch (loiTai) {
    trangThai.dangTai = true;
    hienTrangThaiGhe("Không tải được danh mục. Tải lại trang để thử lại.");
    loi(loiTai.message + " Tải lại trang để thử lại.");
    capNhat();
  }
})();
