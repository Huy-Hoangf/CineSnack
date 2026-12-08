"use strict";
window.CineSnackAccountHeader = {
  initialize: async () => {
  if (!document.querySelector(".account-actions, .chinh-dieu-huong, #bieu-mau-tai-khoan")) return null;
  document.querySelectorAll(".chinh-dieu-huong").forEach((menu) => {
    const khung = document.createElement("div");
    khung.className = "dieu-huong-khung";
    menu.before(khung);
    khung.append(menu);
    const update = () =>
      khung.classList.toggle(
        "con-noi-dung",
        menu.scrollLeft + menu.clientWidth < menu.scrollWidth - 1,
      );
    menu.addEventListener("scroll", update);
    window.addEventListener("resize", update);
    update();
  });
  document.querySelectorAll(".mobile-navigation").forEach((menu) => {
    menu.addEventListener("click", (event) => {
      if (event.target.closest("a")) menu.open = false;
    });
    menu.addEventListener("keydown", (event) => {
      if (event.key === "Escape" && menu.open) {
        menu.open = false;
        menu.querySelector("summary").focus();
      }
    });
  });
  const form = document.querySelector("#bieu-mau-tai-khoan");
  const loginButton = document.querySelector("#gui-tai-khoan");
  if (loginButton) loginButton.disabled = true;
  let user;
  try {
    user = await CineSnackApi.taiKhoan();
  } catch {
    user = undefined;
  }
  const workRole = user && ["NHAN_VIEN", "QUAN_TRI"].includes(user.role);
  if (workRole &&
      (location.pathname === "/" || /^\/(?:html\/)?index\.html$/.test(location.pathname))) {
    location.replace("/html/admin.html");
    return;
  }
  const counterCheckout = user?.role === "NHAN_VIEN" &&
    new URLSearchParams(location.search).get("mode") === "counter";
  if (counterCheckout && /\/checkout\.html$/.test(location.pathname)) {
    document.body.classList.add("ops");
    document.querySelector(".trang-mo-dau h1").textContent = "Thanh toán tại quầy";
    document.querySelector(".trang-mo-dau .bao > p").textContent = "Đối chiếu tổng tiền và chọn phương thức thanh toán của khách.";
    document.querySelector("#trong-thanh-toan a").href = "booking.html?mode=counter";
  }
  const redirectToAdmin = workRole && (
    /\/orders\.html$/.test(location.pathname) ||
    (/\/checkout\.html$/.test(location.pathname) && !counterCheckout)
  );
  if (redirectToAdmin) {
    location.replace("admin.html");
    return;
  }
  if (workRole)
    document
      .querySelectorAll(".dau-nut")
      .forEach((node) => { node.textContent = "Xem lịch & ghế"; });
  if (workRole && (/\/booking\.html$/.test(location.pathname) || counterCheckout && /\/checkout\.html$/.test(location.pathname))) {
    const counterBooking = user.role === "NHAN_VIEN" &&
      new URLSearchParams(location.search).get("mode") === "counter";
    document.body.classList.add("ops");
    CineSnackWorkspace.attach(user.role, counterBooking ? "ban-tai-quay" : "xem-lich");
  }
  const returnTo = location.pathname + location.search;
  for (const box of document.querySelectorAll(".account-actions")) {
    box.replaceChildren();
    if (user) {
      const identity = document.createElement("span");
      identity.className = "account-identity";
      identity.textContent =
        user.role === "QUAN_TRI"
          ? "Quản trị viên"
          : user.role === "NHAN_VIEN"
            ? "Nhân viên quầy"
            : "Tài khoản của bạn";
      box.append(identity);
    }
    const link = document.createElement("a");
    link.className = "account-button";
    link.href = workRole
      ? "admin.html"
      : user
        ? "orders.html"
        : "orders.html?guest=1";
    link.textContent = workRole
      ? user.role === "QUAN_TRI"
        ? "Quản trị rạp"
        : "Quầy nhân viên"
      : "Đơn của tôi";
    box.append(link);
    if (user) {
      const logout = document.createElement("button");
      logout.type = "button";
      logout.className = "account-button account-secondary";
      logout.textContent = "Đăng xuất";
      logout.addEventListener("click", async () => {
        logout.disabled = true;
        try {
          await CineSnackApi.dangXuat();
          location.href = "index.html";
        } catch (error) {
          logout.disabled = false;
          logout.textContent = "Thử đăng xuất lại";
          logout.title = error.message;
        }
      });
      box.append(logout);
    } else {
      const login = document.createElement("a");
      login.className = "account-button account-primary";
      login.href = "authentication.html?next=" + encodeURIComponent(returnTo);
      login.textContent = "Đăng nhập";
      box.append(login);
    }
  }
  return { form, loginButton };
  },
};
