"use strict";
(async () => {
  const header = await CineSnackAccountHeader.initialize();
  if (!header) return;
  const { form, loginButton } = header;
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
