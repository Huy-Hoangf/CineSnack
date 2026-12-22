"use strict";

window.CineSnackDieuHuong = (() => {
  const cacMuc = [
    { id: "baocao", label: "Tổng quan", role: "QUAN_TRI" },
    { id: "don", label: "Đơn hàng" },
    { id: "duyetinlai", label: "Duyệt in lại vé", role: "QUAN_TRI" },
    { id: "doisoat", label: "Đối soát SePay", role: "QUAN_TRI" },
    { id: "hoantien", label: "Hoàn tiền", role: "QUAN_TRI" },
    { id: "thanhvien", label: "Hạng thành viên", role: "QUAN_TRI" },
    { id: "nhatky", label: "Nhật ký quản trị", role: "QUAN_TRI" },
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
        lienKet.className = "dieu-huong-chuc-nang";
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
    const trinhDonChinh = document.createElement("button");
    const dieuHuong = document.createElement("nav");
    luoi.className = "luoi-chuc-nang luoi-dieu-huong";
    thanhBen.className = "thanh-ben";
    chuThich.className = "mo-ta-bang";
    chuThich.textContent = "CINESNACK · VẬN HÀNH";
    trinhDonChinh.type = "button";
    trinhDonChinh.id = "nut-trinh-don";
    trinhDonChinh.setAttribute("aria-controls", "dieu-huong-van-hanh");
    dieuHuong.id = "dieu-huong-van-hanh";
    dieuHuong.className = "quan-tri-dieu-huong";
    dieuHuong.setAttribute("aria-label", "Không gian làm việc");
    hienThi(dieuHuong, vaiTro);
    thanhBen.append(chuThich, trinhDonChinh, dieuHuong);
    noiDung.before(luoi);
    luoi.append(thanhBen, noiDung);
    document.body.classList.add("trang-dieu-huong");
    const logo = document.querySelector(".web-dau .thuong-hieu");
    if (logo) logo.href = "admin.html";
    const nhanVaiTro = vaiTro === "QUAN_TRI" ? "Quản trị viên" : "Nhân viên quầy";
    function oChon(ma) {
      const muc = cacMuc.find((muc) => muc.id === ma);
      trinhDonChinh.textContent = muc ? nhanVaiTro + " · " + muc.label : nhanVaiTro;
      trinhDonChinh.setAttribute("aria-expanded", "false");
      for (const lienKet of dieuHuong.querySelectorAll("a")) {
        if (lienKet.dataset.workspaceItem === ma) lienKet.setAttribute("aria-current", "page");
        else lienKet.removeAttribute("aria-current");
      }
    }
    oChon(hienTai);
    trinhDonChinh.addEventListener("click", () => {
      trinhDonChinh.setAttribute("aria-expanded", String(trinhDonChinh.getAttribute("aria-expanded") !== "true"));
    });
    dieuHuong.addEventListener("click", (suKien) => {
      if (suKien.target.closest("a")) trinhDonChinh.setAttribute("aria-expanded", "false");
    });
    return oChon;
  }
  return { render: hienThi, attach: gan };
})();
