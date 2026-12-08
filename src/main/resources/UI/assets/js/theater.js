"use strict";
(async () => {
  const layPhanTu = (id) => document.getElementById(id);
  const field = (form, name) => form.elements.namedItem(name);
  const node = (tag, text, cls) => {
    const n = document.createElement(tag);
    if (text !== undefined) n.textContent = text;
    if (cls) n.className = cls;
    return n;
  };
  let user;
  const api = (path, options) =>
    CineSnackApi.goi("/api/admin/rooms" + path, options);
  function error(err) {
    layPhanTu("theater-error").textContent = err.message;
    layPhanTu("theater-error").focus();
  }
  async function busy(button, action, errorBox = null) {
    if (button.disabled) return;
    button.disabled = true;
    button.setAttribute("aria-busy", "true");
    layPhanTu("theater-error").textContent = "";
    if (errorBox) errorBox.textContent = "";
    try {
      await action();
    } catch (err) {
      if (errorBox) errorBox.textContent = err.message;
      else error(err);
    } finally {
      button.disabled = false;
      button.removeAttribute("aria-busy");
    }
  }
  function action(label, handler, className = "account-button") {
    const b = node("button", label, className);
    b.type = "button";
    b.addEventListener("click", () => busy(b, handler));
    return b;
  }
  const context = { layPhanTu, field, node, api, error, busy, action };
  const { stopCamera } = CineSnackTheater.camera(context);
  const seats = CineSnackTheater.seats({ ...context, loadRooms: () => rooms.loadRooms() });
  const rooms = CineSnackTheater.rooms({ ...context, seats });
  const { loadRooms } = rooms;
  CineSnackTheater.tickets({ ...context, stopCamera });
  document
    .querySelectorAll("[data-close]")
    .forEach((b) =>
      b.addEventListener("click", () => layPhanTu(b.dataset.close).close()),
    );
  try {
    user = await CineSnackApi.taiKhoan();
    if (!user) {
      layPhanTu("theater-login").hidden = false;
      return;
    }
    if (!["NHAN_VIEN", "QUAN_TRI"].includes(user.role))
      throw new Error("Tài khoản không có quyền vận hành rạp.");
    const staff = user.role === "NHAN_VIEN";
    const title = staff ? "Nhận vé / Soát vé" : "Phòng & ghế";
    document.title = title + " | CineSnack";
    layPhanTu("theater-title").textContent = title;
    layPhanTu("rooms-panel").hidden = staff;
    layPhanTu("checkin-panel").hidden = !staff;
    layPhanTu("ticket-modes").hidden = !staff;
    layPhanTu("scan-panel").hidden = true;
    if (!staff && location.hash === "#check-in") {
      history.replaceState(history.state, "", location.pathname + location.search);
    }
    CineSnackWorkspace.attach(user.role, staff ? "ve" : "phong");
    layPhanTu("theater-workspace").hidden = false;
    if (staff) {
      layPhanTu("issue-code").focus({ preventScroll: true });
    } else {
      await CineSnackTheaterSettings.init();
      await loadRooms();
    }
  } catch (err) {
    error(err);
  }
})();
