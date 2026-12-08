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

