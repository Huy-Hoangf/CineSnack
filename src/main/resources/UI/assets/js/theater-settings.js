"use strict";
window.CineSnackTheaterSettings = (() => {
  let phongDaChon = null,
    lanTai = 0;
  const layTheoMa = (ma) => document.getElementById(ma);
  const truong = (bieuMau, ten) => bieuMau.elements.namedItem(ten);
  const tenMucGia = ["weekdayRegular", "weekdayVip", "weekdayCouple", "weekendRegular", "weekendVip", "weekendCouple"];
  async function luu(bieuMau, trangThai, congViec, conHieuLuc = () => true) {
    const nut = bieuMau.querySelector('[type="submit"]');
    if (nut.disabled || !bieuMau.reportValidity()) return;
    trangThai.textContent = "Đang lưu…";
    nut.disabled = true;
    nut.setAttribute("aria-busy", "true");
    try {
      await congViec();
      if (conHieuLuc()) trangThai.textContent = "Đã lưu.";
    } catch (suCo) {
      if (conHieuLuc()) trangThai.textContent = suCo.message;
    } finally {
      if (conHieuLuc()) {
        nut.disabled = false;
        nut.removeAttribute("aria-busy");
      }
    }
  }
  async function chonPhong(phong) {
    const hienTai = ++lanTai;
    phongDaChon = phong;
    const bieuMau = layTheoMa("room-pricing-form"),
      trangThai = layTheoMa("room-pricing-status");
    bieuMau.reset();
    layTheoMa("room-pricing-panel").hidden = false;
    layTheoMa("room-pricing-title").textContent = "Bảng giá · " + phong.name;
    trangThai.textContent = "Đang tải bảng giá…";
    const nut = bieuMau.querySelector('[type="submit"]');
    const nutThuLai = layTheoMa("room-pricing-retry");
    nut.disabled = true;
    nut.removeAttribute("aria-busy");
    nutThuLai.hidden = true;
    try {
      const duLieu = await CineSnackApi.goi(`/api/admin/rooms/${phong.id}/pricing`);
      if (hienTai !== lanTai) return;
      duLieu.weekdayCouple ??= 2 * duLieu.weekdayVip;
      duLieu.weekendCouple ??= 2 * duLieu.weekendVip;
      for (const ten of tenMucGia) truong(bieuMau, ten).value = duLieu[ten];
      trangThai.textContent = "";
      nut.disabled = false;
    } catch (suCo) {
      if (hienTai !== lanTai) return;
      const chuaCoBangGia =
        suCo.status === 409 && suCo.message.startsWith("Phòng chưa có bảng giá.");
      trangThai.textContent = chuaCoBangGia
        ? "Phòng chưa có bảng giá. Nhập đủ sáu giá để dùng cho suất mới."
        : suCo.message;
      nut.disabled = !chuaCoBangGia;
      nutThuLai.hidden = chuaCoBangGia;
    }
    if (hienTai === lanTai) layTheoMa("room-pricing-title").focus();
  }
  function xoaPhong() {
    lanTai++;
    phongDaChon = null;
    layTheoMa("room-pricing-panel").hidden = true;
  }
  async function khoiTao() {
    const bangGia = layTheoMa("room-pricing-form"),
      chinhSach = layTheoMa("theater-policy-form");
    bangGia.addEventListener("submit", (suKien) => {
      suKien.preventDefault();
      const phong = phongDaChon;
      const hienTai = lanTai;
      if (!phong) return;
      luu(
        bangGia,
        layTheoMa("room-pricing-status"),
        async () => {
          const noiDung = Object.fromEntries(
            tenMucGia.map((ten) => [ten, Number(truong(bangGia, ten).value)]),
          );
          if (
            Object.values(noiDung).some(
              (gia) => !Number.isSafeInteger(gia) || gia < 1 || gia > 9999999999,
            )
          )
            throw new Error("Giá vé phải là số nguyên từ 1 đến 9.999.999.999 đồng.");
          if (noiDung.weekdayCouple < 2 || noiDung.weekendCouple < 2)
            throw new Error("Giá cả cặp Couple phải từ 2 đồng.");
          if (
            noiDung.weekdayVip < noiDung.weekdayRegular ||
            noiDung.weekendVip < noiDung.weekendRegular
          )
            throw new Error("Giá VIP phải lớn hơn hoặc bằng giá thường cùng loại ngày.");
          await CineSnackApi.goi(`/api/admin/rooms/${phong.id}/pricing`, {
            method: "PUT",
            body: noiDung,
          });
        },
        () => hienTai === lanTai,
      );
    });
    chinhSach.addEventListener("submit", (suKien) => {
      suKien.preventDefault();
      luu(chinhSach, layTheoMa("theater-policy-status"), () =>
        CineSnackApi.goi("/api/admin/theater-policy", {
          method: "PUT",
          body: {
            lateCheckInMinutes:
              truong(chinhSach, "lateCheckInMinutes").value === ""
                ? null
                : Number(truong(chinhSach, "lateCheckInMinutes").value),
          },
        }),
      );
    });
    layTheoMa("room-pricing-retry").addEventListener("click", () => {
      if (phongDaChon) chonPhong(phongDaChon);
    });
    const nutThuLaiChinhSach = layTheoMa("theater-policy-retry");
    const trangThaiChinhSach = layTheoMa("theater-policy-status");
    const nutChinhSach = chinhSach.querySelector('[type="submit"]');
    async function taiChinhSach() {
      nutChinhSach.disabled = true;
      nutThuLaiChinhSach.hidden = true;
      trangThaiChinhSach.textContent = "Đang tải chính sách…";
      try {
        const duLieu = await CineSnackApi.goi("/api/admin/theater-policy");
        truong(chinhSach, "lateCheckInMinutes").value = duLieu.lateCheckInMinutes ?? "";
        trangThaiChinhSach.textContent = "";
        nutChinhSach.disabled = false;
      } catch (suCo) {
        trangThaiChinhSach.textContent = suCo.message;
        nutThuLaiChinhSach.hidden = false;
      }
    }
    nutThuLaiChinhSach.addEventListener("click", () => {
      truong(chinhSach, "lateCheckInMinutes").focus();
      taiChinhSach();
    });
    layTheoMa("theater-policy-panel").hidden = false;
    await taiChinhSach();
  }
  return { init: khoiTao, selectRoom: chonPhong, clearRoom: xoaPhong };
})();
