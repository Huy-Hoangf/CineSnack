"use strict";

window.CineSnackWorkspace = (() => {
  const items = [
    { id: "baocao", label: "Tổng quan", role: "QUAN_TRI" },
    { id: "don", label: "Đơn hàng" },
    { id: "xem-lich", label: "Xem lịch & ghế", role: "NHAN_VIEN", href: "booking.html" },
    { id: "ban-tai-quay", label: "Tạo đơn tại quầy", role: "NHAN_VIEN", href: "booking.html?mode=counter" },
    { id: "ve", label: "Nhận vé / Soát vé", role: "NHAN_VIEN", href: "theater.html#check-in" },
    { id: "giao", label: "Giao bắp nước" },
    { id: "phong", label: "Phòng & ghế", role: "QUAN_TRI", href: "theater.html" },
    { id: "phim", label: "Quản lý phim", role: "QUAN_TRI" },
    { id: "suat", label: "Lịch chiếu", role: "QUAN_TRI" },
    { id: "bap", label: "Bắp nước", role: "QUAN_TRI" },
    { id: "giamgia", label: "Mã giảm giá", role: "QUAN_TRI" },
    { id: "nhanvien", label: "Nhân sự", role: "QUAN_TRI" },
  ];
  function render(nav, role, inAdmin = false) {
    const links = items.filter((item) => !item.role || item.role === role).map((item) => {
      const isSection = inAdmin && !item.href;
      const link = document.createElement(isSection ? "button" : "a");
      link.className = "workspace-nav";
      link.dataset.workspaceItem = item.id;
      link.textContent = item.label;
      if (isSection) {
        link.type = "button";
        link.dataset.muc = item.id;
        link.setAttribute("aria-controls", "muc-" + item.id);
        link.setAttribute("aria-pressed", "false");
      } else {
        link.href = item.href || "admin.html?muc=" + item.id;
      }
      return link;
    });
    nav.replaceChildren(...links);
  }
  function attach(role, current) {
    const content = document.getElementById("noi-dung");
    const grid = document.createElement("div");
    const sidebar = document.createElement("aside");
    const caption = document.createElement("p");
    const menu = document.createElement("button");
    const nav = document.createElement("nav");
    grid.className = "workspace-grid workspace-route-grid";
    sidebar.className = "workspace-sidebar";
    caption.className = "workspace-caption";
    caption.textContent = "CINESNACK · VẬN HÀNH";
    menu.type = "button";
    menu.id = "ops-menu";
    menu.setAttribute("aria-controls", "ops-navigation");
    nav.id = "ops-navigation";
    nav.className = "quan-tri-dieu-huong";
    nav.setAttribute("aria-label", "Không gian làm việc");
    render(nav, role);
    sidebar.append(caption, menu, nav);
    content.before(grid);
    grid.append(sidebar, content);
    document.body.classList.add("workspace-route-page");
    const logo = document.querySelector(".web-dau .thuong-hieu");
    if (logo) logo.href = "admin.html";
    const roleLabel = role === "QUAN_TRI" ? "Quản trị viên" : "Nhân viên quầy";
    function select(id) {
      const item = items.find((entry) => entry.id === id);
      menu.textContent = item ? roleLabel + " · " + item.label : roleLabel;
      menu.setAttribute("aria-expanded", "false");
      for (const link of nav.querySelectorAll("a")) {
        if (link.dataset.workspaceItem === id) link.setAttribute("aria-current", "page");
        else link.removeAttribute("aria-current");
      }
    }
    select(current);
    menu.addEventListener("click", () => {
      menu.setAttribute("aria-expanded", String(menu.getAttribute("aria-expanded") !== "true"));
    });
    nav.addEventListener("click", (event) => {
      if (event.target.closest("a")) menu.setAttribute("aria-expanded", "false");
    });
    return select;
  }
  return { render, attach };
})();

(async () => {
  if (!document.querySelector(".account-actions, .chinh-dieu-huong, #bieu-mau-tai-khoan")) return;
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
  if (!form) return;
  document.querySelectorAll("[data-hien-mat-khau]").forEach((button) => {
    button.addEventListener("click", () => {
      const input = document.getElementById(button.dataset.hienMatKhau);
      const hien = input.type === "password";
      input.type = hien ? "text" : "password";
      button.setAttribute(
        "aria-label",
        (hien ? "Ẩn " : "Hiện ") + button.dataset.nhanMatKhau,
      );
      button.setAttribute("aria-pressed", String(hien));
    });
  });
  const message = document.querySelector("#thong-bao-tai-khoan");
  const params = new URLSearchParams(location.search);
  let cheDo = params.get("mode") === "register" ? "register" : "login";
  const next = params.get("next");
  let url = null;
  if (next) {
    try {
      url = new URL(next, location.href);
    } catch {
      url = null;
    }
  }
  const guest = document.querySelector("[data-tiep-tuc-khach]");
  if (url && url.origin === location.origin &&
      (/^\/html\/(admin|theater)\.html$/.test(url.pathname) ||
       (/^\/html\/(booking|checkout)\.html$/.test(url.pathname) && url.searchParams.get("mode") === "counter"))) {
    document.body.classList.add("ops");
  }
  if (guest && url) {
    if (
      url.origin === location.origin &&
      /^\/html\/(booking|checkout|orders|movies|index)\.html$/.test(
        url.pathname,
      )
    )
      guest.href = url.pathname + url.search;
  }
  function destination(account) {
    const worker = ["NHAN_VIEN", "QUAN_TRI"].includes(account.role);
    const fallback = worker ? "admin.html" : "orders.html";
    if (!url) return fallback;
    const allowed =
      (account.role === "NHAN_VIEN" &&
        /^\/html\/(admin|booking|checkout|theater)\.html$/.test(
          url.pathname,
        ) && (url.pathname !== "/html/checkout.html" || url.searchParams.get("mode") === "counter")) ||
      (account.role === "QUAN_TRI" &&
        /^\/html\/(admin|theater|booking|movies)\.html$/.test(url.pathname)) ||
      (!worker &&
        /^\/html\/(booking|checkout|orders|movies|index)\.html$/.test(
          url.pathname,
        ));
    return url.origin === location.origin && allowed
      ? url.pathname + url.search
      : fallback;
  }
  function hienThiCheDo() {
    document.querySelectorAll("[data-che-do]").forEach((tab) => {
      tab.addEventListener("click", (event) => {
        event.preventDefault();
        cheDo = tab.dataset.cheDo;
        message.textContent = "";
        hienThiCheDoNoListeners();
        const firstField = cheDo === "register" ? "#ho-ten" : "#email";
        document.querySelector(firstField).focus();
      });
    });
    hienThiCheDoNoListeners();
  }
  function hienThiCheDoNoListeners() {
    const dangKy = cheDo === "register";
    document.querySelectorAll("[data-dang-ky]").forEach((field) => {
      field.hidden = !dangKy;
      const input = field.querySelector("input");
      input.disabled = !dangKy;
      input.required = dangKy;
    });
    document.querySelectorAll("[data-che-do]").forEach((tab) => {
      if (tab.dataset.cheDo === cheDo) tab.setAttribute("aria-current", "page");
      else tab.removeAttribute("aria-current");
    });
    const title = document.querySelector("#tieu-de-tai-khoan");
    const description = document.querySelector("#mo-ta-tai-khoan");
    const hint = document.querySelector("#goi-y-mat-khau");
    const password = document.querySelector("#mat-khau");
    if (title) title.textContent = dangKy ? "Đăng ký" : "Đăng nhập";
    const modeNote = document.querySelector("[data-auth-mode-note]");
    if (modeNote) modeNote.textContent = dangKy ? "Đã có tài khoản?" : "Chưa có tài khoản?";
    if (description)
      description.textContent = dangKy
        ? "Tạo tài khoản khách hàng CineSnack."
        : "Chào mừng bạn trở lại với CineSnack.";
    if (hint) hint.hidden = !dangKy;
    if (password) {
      password.autocomplete = dangKy ? "new-password" : "current-password";
      password.minLength = dangKy ? 8 : 0;
    }
    loginButton.textContent = dangKy ? "Đăng ký" : "Đăng nhập";
  }
  hienThiCheDo();
  form.addEventListener("submit", async (event) => {
    event.preventDefault();
    if (loginButton.disabled || !form.reportValidity()) return;
    if (cheDo === "register") {
      const password = document.querySelector("#mat-khau").value;
      if (password !== document.querySelector("#xac-nhan-mat-khau").value) {
        message.textContent = "Mật khẩu xác nhận không khớp.";
        message.focus();
        return;
      }
      loginButton.disabled = true;
      loginButton.textContent = "Đang đăng ký…";
      loginButton.setAttribute("aria-busy", "true");
      message.textContent = "Đang đăng ký…";
      try {
        await CineSnackApi.dangKy({
          hoTen: document.querySelector("#ho-ten").value.trim(),
          email: document.querySelector("#email").value.trim(),
          matKhau: password,
        });
        document.querySelector("#mat-khau").value = "";
        document.querySelector("#xac-nhan-mat-khau").value = "";
        cheDo = "login";
        hienThiCheDoNoListeners();
        message.textContent = "Đăng ký thành công. Vui lòng đăng nhập.";
        message.focus();
      } catch (error) {
        message.textContent =
          error.status === 409 ? "Email đã được sử dụng." : error.message;
        message.focus();
      } finally {
        loginButton.disabled = false;
        loginButton.removeAttribute("aria-busy");
        loginButton.textContent =
          cheDo === "register" ? "Đăng ký" : "Đăng nhập";
      }
      return;
    }
    loginButton.disabled = true;
    loginButton.textContent = "Đang đăng nhập…";
    loginButton.setAttribute("aria-busy", "true");
    message.textContent = "Đang đăng nhập…";
    try {
      const account = await CineSnackApi.dangNhap(
        document.querySelector("#email").value.trim(),
        document.querySelector("#mat-khau").value,
      );
      document.querySelector("#mat-khau").value = "";
      location.href = destination(account);
    } catch (error) {
      message.textContent =
        error.status === 401
          ? "Email hoặc mật khẩu không đúng."
          : error.message;
      message.focus();
    } finally {
      loginButton.disabled = false;
      loginButton.removeAttribute("aria-busy");
      loginButton.textContent = "Đăng nhập";
    }
  });
  loginButton.disabled = false;
})();
