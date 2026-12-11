"use strict";
(async () => {
  const dauTrang = await CineSnackAccountHeader.khoiTao();
  if (!dauTrang) return;
  const { form: bieuMau, loginButton: nutDangNhap } = dauTrang;
  if (!bieuMau) return;
  document.querySelectorAll("[data-hien-mat-khau]").forEach((nut) => {
    nut.addEventListener("click", () => {
      const oNhap = document.getElementById(nut.dataset.hienMatKhau);
      const hien = oNhap.type === "password";
      oNhap.type = hien ? "text" : "password";
      nut.setAttribute(
        "aria-label",
        (hien ? "Ẩn " : "Hiện ") + nut.dataset.nhanMatKhau,
      );
      nut.setAttribute("aria-pressed", String(hien));
    });
  });
  const thongDiep = document.querySelector("#thong-bao-tai-khoan");
  const thamSo = new URLSearchParams(location.search);
  let cheDo = thamSo.get("mode") === "register" ? "register" : "login";
  const trangTiep = thamSo.get("next");
  let duongDan = null;
  if (trangTiep) {
    try {
      duongDan = new URL(trangTiep, location.href);
    } catch {
      duongDan = null;
    }
  }
  const khach = document.querySelector("[data-tiep-tuc-khach]");
  if (
    duongDan &&
    duongDan.origin === location.origin &&
    (/^\/html\/(admin|theater)\.html$/.test(duongDan.pathname) ||
      (/^\/html\/(booking|checkout)\.html$/.test(duongDan.pathname) &&
        duongDan.searchParams.get("mode") === "counter"))
  ) {
    document.body.classList.add("ops");
  }
  if (khach && duongDan) {
    if (
      duongDan.origin === location.origin &&
      /^\/html\/(booking|checkout|orders|movies|index)\.html$/.test(
        duongDan.pathname,
      )
    )
      khach.href = duongDan.pathname + duongDan.search;
  }
  function trangDich(taiKhoan) {
    const nhanVien = ["NHAN_VIEN", "QUAN_TRI"].includes(taiKhoan.role);
    const trangMacDinh = nhanVien ? "admin.html" : "orders.html";
    if (!duongDan) return trangMacDinh;
    const duocPhep =
      (taiKhoan.role === "NHAN_VIEN" &&
        /^\/html\/(admin|booking|checkout|theater)\.html$/.test(
          duongDan.pathname,
        ) &&
        (duongDan.pathname !== "/html/checkout.html" ||
          duongDan.searchParams.get("mode") === "counter")) ||
      (taiKhoan.role === "QUAN_TRI" &&
        /^\/html\/(admin|theater|booking|movies)\.html$/.test(
          duongDan.pathname,
        )) ||
      (!nhanVien &&
        /^\/html\/(booking|checkout|orders|movies|index)\.html$/.test(
          duongDan.pathname,
        ));
    return duongDan.origin === location.origin && duocPhep
      ? duongDan.pathname + duongDan.search
      : trangMacDinh;
  }
  function hienThiCheDo() {
    document.querySelectorAll("[data-che-do]").forEach((the) => {
      the.addEventListener("click", (suKien) => {
        suKien.preventDefault();
        cheDo = the.dataset.cheDo;
        thongDiep.textContent = "";
        hienThiCheDoNoListeners();
        const truongDau = cheDo === "register" ? "#ho-ten" : "#email";
        document.querySelector(truongDau).focus();
      });
    });
    hienThiCheDoNoListeners();
  }
  function hienThiCheDoNoListeners() {
    const dangKy = cheDo === "register";
    document.querySelectorAll("[data-dang-ky]").forEach((truong) => {
      truong.hidden = !dangKy;
      const oNhap = truong.querySelector("input");
      oNhap.disabled = !dangKy;
      oNhap.required = dangKy;
    });
    document.querySelectorAll("[data-che-do]").forEach((the) => {
      if (the.dataset.cheDo === cheDo) the.setAttribute("aria-current", "page");
      else the.removeAttribute("aria-current");
    });
    const tieuDe = document.querySelector("#tieu-de-tai-khoan");
    const moTa = document.querySelector("#mo-ta-tai-khoan");
    const goiY = document.querySelector("#goi-y-mat-khau");
    const matKhau = document.querySelector("#mat-khau");
    if (tieuDe) tieuDe.textContent = dangKy ? "Đăng ký" : "Đăng nhập";
    const ghiChuCheDo = document.querySelector("[data-auth-mode-note]");
    if (ghiChuCheDo)
      ghiChuCheDo.textContent = dangKy
        ? "Đã có tài khoản?"
        : "Chưa có tài khoản?";
    if (moTa)
      moTa.textContent = dangKy
        ? "Tạo tài khoản khách hàng CineSnack."
        : "Chào mừng bạn trở lại với CineSnack.";
    if (goiY) goiY.hidden = !dangKy;
    if (matKhau) {
      matKhau.autocomplete = dangKy ? "new-password" : "current-password";
      matKhau.minLength = dangKy ? 8 : 0;
    }
    nutDangNhap.textContent = dangKy ? "Đăng ký" : "Đăng nhập";
  }
  hienThiCheDo();
  bieuMau.addEventListener("submit", async (suKien) => {
    suKien.preventDefault();
    if (nutDangNhap.disabled || !bieuMau.reportValidity()) return;
    if (cheDo === "register") {
      const matKhau = document.querySelector("#mat-khau").value;
      if (matKhau !== document.querySelector("#xac-nhan-mat-khau").value) {
        thongDiep.textContent = "Mật khẩu xác nhận không khớp.";
        thongDiep.focus();
        return;
      }
      nutDangNhap.disabled = true;
      nutDangNhap.textContent = "Đang đăng ký…";
      nutDangNhap.setAttribute("aria-busy", "true");
      thongDiep.textContent = "Đang đăng ký…";
      try {
        await CineSnackApi.dangKy({
          hoTen: document.querySelector("#ho-ten").value.trim(),
          email: document.querySelector("#email").value.trim(),
          matKhau: matKhau,
        });
        document.querySelector("#mat-khau").value = "";
        document.querySelector("#xac-nhan-mat-khau").value = "";
        cheDo = "login";
        hienThiCheDoNoListeners();
        thongDiep.textContent = "Đăng ký thành công. Vui lòng đăng nhập.";
        thongDiep.focus();
      } catch (suCo) {
        thongDiep.textContent =
          suCo.status === 409 ? "Email đã được sử dụng." : suCo.message;
        thongDiep.focus();
      } finally {
        nutDangNhap.disabled = false;
        nutDangNhap.removeAttribute("aria-busy");
        nutDangNhap.textContent =
          cheDo === "register" ? "Đăng ký" : "Đăng nhập";
      }
      return;
    }
    nutDangNhap.disabled = true;
    nutDangNhap.textContent = "Đang đăng nhập…";
    nutDangNhap.setAttribute("aria-busy", "true");
    thongDiep.textContent = "Đang đăng nhập…";
    try {
      const taiKhoan = await CineSnackApi.dangNhap(
        document.querySelector("#email").value.trim(),
        document.querySelector("#mat-khau").value,
      );

      document.querySelector("#mat-khau").value = "";

      // Dat lai trang thai popup cho phien dang nhap moi
      if (taiKhoan?.role === "KHACH_HANG") {
        try {
          sessionStorage.removeItem(
            "cinesnack-thong-bao-da-hien:" + taiKhoan.id,
          );
        } catch (loi) {
          console.warn("Không đặt lại được trạng thái thông báo", loi);
        }
      }

      location.href = trangDich(taiKhoan);
    } catch (suCo) {
      thongDiep.textContent =
        suCo.status === 401 ? "Email hoặc mật khẩu không đúng." : suCo.message;
      thongDiep.focus();
    } finally {
      nutDangNhap.disabled = false;
      nutDangNhap.removeAttribute("aria-busy");
      nutDangNhap.textContent = "Đăng nhập";
    }
  });
  nutDangNhap.disabled = false;
})();
