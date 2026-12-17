"use strict";

window.CineSnackWorkspace = (() => {
  const cacMuc = [
    { id: "baocao", label: "Tổng quan", role: "QUAN_TRI" },
    { id: "don", label: "Đơn hàng" },
    { id: "doisoat", label: "Đối soát SePay", role: "QUAN_TRI" },
    { id: "hoantien", label: "Hoàn tiền", role: "QUAN_TRI" },
    { id: "thanhvien", label: "Hạng thành viên", role: "QUAN_TRI" },
    { id: "nhatky", label: "Nhật ký quản trị", role: "QUAN_TRI" },
    { id: "xem-lich", label: "Xem lịch & ghế", role: "NHAN_VIEN", href: "booking.html" },
    {
      id: "ban-tai-quay",
      label: "Tạo đơn tại quầy",
      role: "NHAN_VIEN",
      href: "booking.html?mode=counter",
    },
    { id: "ve", label: "Nhận vé / Soát vé", role: "NHAN_VIEN", href: "theater.html#check-in" },
    { id: "giao", label: "Giao bắp nước" },
    { id: "phong", label: "Phòng & ghế", role: "QUAN_TRI", href: "theater.html" },
    { id: "phim", label: "Quản lý phim", role: "QUAN_TRI" },
    { id: "suat", label: "Lịch chiếu", role: "QUAN_TRI" },
    { id: "bap", label: "Bắp nước", role: "QUAN_TRI" },
    { id: "giamgia", label: "Mã giảm giá", role: "QUAN_TRI" },
    { id: "nhanvien", label: "Nhân sự", role: "QUAN_TRI" },
  ];
  function hienThi(dieuHuong, vaiTro, trongQuanTri = false) {
    const lienKet = cacMuc
      .filter((muc) => !muc.role || muc.role === vaiTro)
      .map((muc) => {
        const laMuc = trongQuanTri && !muc.href;
        const lienKet = document.createElement(laMuc ? "button" : "a");
        lienKet.className = "workspace-nav";
        lienKet.dataset.workspaceItem = muc.id;
        lienKet.textContent = muc.label;
        if (laMuc) {
          lienKet.type = "button";
          lienKet.dataset.muc = muc.id;
          lienKet.setAttribute("aria-controls", "muc-" + muc.id);
          lienKet.setAttribute("aria-pressed", "false");
        } else {
          lienKet.href = muc.href || "admin.html?muc=" + muc.id;
        }
        return lienKet;
      });
    dieuHuong.replaceChildren(...lienKet);
  }
  function gan(vaiTro, hienTai) {
    const noiDung = document.getElementById("noi-dung");
    const luoi = document.createElement("div");
    const thanhBen = document.createElement("aside");
    const chuThich = document.createElement("p");
    const menu = document.createElement("button");
    const dieuHuong = document.createElement("nav");
    luoi.className = "workspace-grid workspace-route-grid";
    thanhBen.className = "workspace-sidebar";
    chuThich.className = "workspace-caption";
    chuThich.textContent = "CINESNACK · VẬN HÀNH";
    menu.type = "button";
    menu.id = "ops-menu";
    menu.setAttribute("aria-controls", "ops-navigation");
    dieuHuong.id = "ops-navigation";
    dieuHuong.className = "quan-tri-dieu-huong";
    dieuHuong.setAttribute("aria-label", "Không gian làm việc");
    hienThi(dieuHuong, vaiTro);
    thanhBen.append(chuThich, menu, dieuHuong);
    noiDung.before(luoi);
    luoi.append(thanhBen, noiDung);
    document.body.classList.add("workspace-route-page");
    const logo = document.querySelector(".web-dau .thuong-hieu");
    if (logo) logo.href = "admin.html";
    const nhanVaiTro = vaiTro === "QUAN_TRI" ? "Quản trị viên" : "Nhân viên quầy";
    function oChon(ma) {
      const muc = cacMuc.find((muc) => muc.id === ma);
      menu.textContent = muc ? nhanVaiTro + " · " + muc.label : nhanVaiTro;
      menu.setAttribute("aria-expanded", "false");
      for (const lienKet of dieuHuong.querySelectorAll("a")) {
        if (lienKet.dataset.workspaceItem === ma) lienKet.setAttribute("aria-current", "page");
        else lienKet.removeAttribute("aria-current");
      }
    }
    oChon(hienTai);
    menu.addEventListener("click", () => {
      menu.setAttribute("aria-expanded", String(menu.getAttribute("aria-expanded") !== "true"));
    });
    dieuHuong.addEventListener("click", (suKien) => {
      if (suKien.target.closest("a")) menu.setAttribute("aria-expanded", "false");
    });
    return oChon;
  }
  return { render: hienThi, attach: gan };
})();
