"use strict";
(async () => {
  const layPhanTu = (ma) => document.getElementById(ma);
  const truong = (bieuMau, ten) => bieuMau.elements.namedItem(ten);
  const phanTu = (the, vanBan, lop) => {
    const phanTu = document.createElement(the);
    if (vanBan !== undefined) phanTu.textContent = vanBan;
    if (lop) phanTu.className = lop;
    return phanTu;
  };
  let nguoiDung;
  const api = (duongDan, tuyChon) =>
    CineSnackApi.goi("/api/admin/rooms" + duongDan, tuyChon);
  function loi(suCo) {
    layPhanTu("theater-error").textContent = suCo.message;
    layPhanTu("theater-error").focus();
  }
  async function dangBan(nut, hanhDong, khungLoi = null) {
    if (nut.disabled) return;
    nut.disabled = true;
    nut.setAttribute("aria-busy", "true");
    layPhanTu("theater-error").textContent = "";
    if (khungLoi) khungLoi.textContent = "";
    try {
      await hanhDong();
    } catch (suCo) {
      if (khungLoi) khungLoi.textContent = suCo.message;
      else loi(suCo);
    } finally {
      nut.disabled = false;
      nut.removeAttribute("aria-busy");
    }
  }
  function hanhDong(nhan, xuLy, tenLop = "account-button") {
    const nut = phanTu("button", nhan, tenLop);
    nut.type = "button";
    nut.addEventListener("click", () => dangBan(nut, xuLy));
    return nut;
  }
  const nguCanh = {
    layPhanTu,
    field: truong,
    node: phanTu,
    api,
    error: loi,
    busy: dangBan,
    action: hanhDong,
  };
  const { stopCamera: dungCamera } = CineSnackTheater.camera(nguCanh);
  const ghe = CineSnackTheater.seats({
    ...nguCanh,
    loadRooms: () => phong.loadRooms(),
  });
  const phong = CineSnackTheater.rooms({ ...nguCanh, seats: ghe });
  const { loadRooms: taiPhong } = phong;
  CineSnackTheater.tickets({ ...nguCanh, stopCamera: dungCamera });
  document
    .querySelectorAll("[data-close]")
    .forEach((nut) =>
      nut.addEventListener("click", () => layPhanTu(nut.dataset.close).close()),
    );
  try {
    nguoiDung = await CineSnackApi.taiKhoan();
    if (!nguoiDung) {
      layPhanTu("theater-login").hidden = false;
      return;
    }
    if (!["NHAN_VIEN", "QUAN_TRI"].includes(nguoiDung.role))
      throw new Error("Tài khoản không có quyền vận hành rạp.");
    const nhanVien = nguoiDung.role === "NHAN_VIEN";
    const tieuDe = nhanVien ? "Nhận vé / Soát vé" : "Phòng & ghế";
    document.title = tieuDe + " | CineSnack";
    layPhanTu("theater-title").textContent = tieuDe;
    layPhanTu("rooms-panel").hidden = nhanVien;
    layPhanTu("checkin-panel").hidden = !nhanVien;
    layPhanTu("ticket-modes").hidden = !nhanVien;
    layPhanTu("scan-panel").hidden = true;
    if (!nhanVien && location.hash === "#check-in") {
      history.replaceState(
        history.state,
        "",
        location.pathname + location.search,
      );
    }
    CineSnackWorkspace.attach(nguoiDung.role, nhanVien ? "ve" : "phong");
    layPhanTu("theater-workspace").hidden = false;
    if (nhanVien) {
      layPhanTu("issue-code").focus({ preventScroll: true });
    } else {
      await CineSnackTheaterSettings.init();
      await taiPhong();
    }
  } catch (suCo) {
    loi(suCo);
  }
})();
