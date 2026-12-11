"use strict";
window.CineSnackAdmin = window.CineSnackAdmin || {};
window.CineSnackAdmin.discounts = (nguCanh) => {
  const { layPhanTu, taoPhanTu, error: loi, notice: thongBao, button: nut, badge: nhanTrangThai, isAdmin: laQuanTri } = nguCanh;
  const bieuMauGiamGia = layPhanTu("discount-create");
  const truongGiamGia = bieuMauGiamGia.elements;
  function capNhatLoaiGiamGia() {
    const phanTram = truongGiamGia.type.value === "PHAN_TRAM";
    layPhanTu("discount-value-label").textContent = phanTram
      ? "Mức giảm (%)"
      : "Mức giảm (đồng)";
    truongGiamGia.value.step = phanTram ? "0.01" : "1";
    truongGiamGia.value.min = phanTram ? "0.01" : "1";
    truongGiamGia.cap.disabled = !phanTram;
    if (!phanTram) truongGiamGia.cap.value = "";
    if (phanTram) truongGiamGia.value.max = "100";
    else truongGiamGia.value.removeAttribute("max");
  }
  truongGiamGia.type.addEventListener("change", capNhatLoaiGiamGia);
  for (const oNhap of [truongGiamGia.startsAt, truongGiamGia.endsAt]) {
    oNhap.addEventListener("input", () =>
      truongGiamGia.endsAt.setCustomValidity(""),
    );
  }
  bieuMauGiamGia.addEventListener("submit", async (suKien) => {
    suKien.preventDefault();
    if (!laQuanTri()) return;
    const nutGui = bieuMauGiamGia.querySelector('[type="submit"]');
    if (nutGui.disabled) return;
    if (truongGiamGia.endsAt.value <= truongGiamGia.startsAt.value) {
      truongGiamGia.endsAt.setCustomValidity(
        "Thời điểm kết thúc phải sau thời điểm bắt đầu.",
      );
      truongGiamGia.endsAt.reportValidity();
      return;
    }
    nutGui.disabled = true;
    try {
      const ma = truongGiamGia.code.value.trim().toUpperCase();
      await CineSnackApi.goi("/api/admin/discounts", {
        method: "POST",
        body: {
          code: ma,
          type: truongGiamGia.type.value,
          value: truongGiamGia.value.valueAsNumber,
          minimum: truongGiamGia.minimum.valueAsNumber,
          cap: truongGiamGia.cap.value ? truongGiamGia.cap.valueAsNumber : null,
          tenChuongTrinh: truongGiamGia.tenChuongTrinh.value.trim() || null,
          hangToiThieu: truongGiamGia.hangToiThieu.value || null,
          gioiHanMoiNguoi: truongGiamGia.gioiHanMoiNguoi.value ? truongGiamGia.gioiHanMoiNguoi.valueAsNumber : null,
          guiThongBao: truongGiamGia.guiThongBao.checked,
          startsAt: truongGiamGia.startsAt.value,
          endsAt: truongGiamGia.endsAt.value,
          usageLimit: truongGiamGia.usageLimit.valueAsNumber,
        },
      });
      thongBao("Đã tạo mã " + ma + ".");
      bieuMauGiamGia.reset();
      capNhatLoaiGiamGia();
      await taiGiamGia();
    } catch (suCo) {
      loi(suCo);
    } finally {
      nutGui.disabled = false;
    }
  });
  async function taiGiamGia() {
    const duLieu = await CineSnackApi.goi("/api/admin/discounts");
    const danhSach = layPhanTu("discount-list");
    danhSach.replaceChildren();
    if (!duLieu.length) danhSach.append(taoPhanTu("p", "Chưa có mã giảm giá."));
    const dinhDangTien = CineSnack.dinhDangTien;
    for (const [viTri, muc] of duLieu.entries()) {
      const hang = taoPhanTu("article", undefined, "ops-person");
      const chiTiet = taoPhanTu("div");
      const soTien =
        muc.type === "PHAN_TRAM" ? muc.value + "%" : dinhDangTien(muc.value);
      const gioiHan = muc.cap == null ? "" : ", tối đa " + dinhDangTien(muc.cap);
      const toiThieu = muc.minimum > 0 ? " · Đơn từ " + dinhDangTien(muc.minimum) : "";
      const batDau = CineSnack.dinhDangSuat(muc.startsAt + "+07:00");
      const ketThuc = CineSnack.dinhDangSuat(muc.endsAt + "+07:00");
      chiTiet.append(taoPhanTu("small", "STT " + (viTri + 1)));
      chiTiet.append(
        taoPhanTu("strong", muc.tenChuongTrinh ? muc.tenChuongTrinh + " · " + muc.code : muc.code),
        taoPhanTu("small", (muc.hangToiThieu ? "Hạng từ " + muc.hangToiThieu : "Mọi khách") +
          (muc.gioiHanMoiNguoi ? " · " + muc.gioiHanMoiNguoi + " lượt/thành viên" : "") +
          (muc.guiThongBao ? " · Có thông báo" : "")),
        taoPhanTu(
          "small",
          "Giảm " + soTien + gioiHan + toiThieu,
        ),
        taoPhanTu("small", batDau + " – " + ketThuc),
      );
      hang.append(
        chiTiet,
        taoPhanTu("span", "Đã dùng " + muc.used + "/" + muc.usageLimit),
        nhanTrangThai(
          muc.active ? "Đã bật" : "Đã tạm dừng",
          muc.active ? "paid" : "closed",
        ),
      );
      if (muc.active)
        hang.append(
          nut("Tạm dừng", async () => {
            if (!confirm("Tạm dừng mã " + muc.code + "?")) return;
            await CineSnackApi.goi(
              `/api/admin/discounts/${encodeURIComponent(muc.code)}/pause`,
              { method: "POST" },
            );
            thongBao("Đã tạm dừng mã " + muc.code + ".");
            await taiGiamGia();
          }),
        );
      danhSach.append(hang);
    }
  }
  return { loadDiscounts: taiGiamGia };
};
