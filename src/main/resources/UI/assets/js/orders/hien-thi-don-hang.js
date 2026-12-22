"use strict";

window.CineSnackXuLyDon = window.CineSnackXuLyDon || {};
window.CineSnackXuLyDon.hienThi = () => {
  const nhan = {
    CHO_THANH_TOAN: "Chờ thanh toán",
    DA_THANH_TOAN: "Đã thanh toán",
    CHO_NHAN: "Chờ nhận",
    DA_NHAN: "Đã giao",
    HUY: "Đã hủy",
  };
  const taoPhanTu = (tenThe, noiDungChu, lopHienThi) => {
    const n = document.createElement(tenThe);
    if (noiDungChu !== undefined) n.textContent = noiDungChu;
    if (lopHienThi) n.className = lopHienThi;
    return n;
  };
  function taoThongTinDon(duLieu) {
    const donHang = duLieu.order,
      phanTuGoc = taoPhanTu("div", undefined, "khung-chi-tiet-don"),
      dl = taoPhanTu("dl");
    const daTra =
      document.body.classList.contains("trang-don-hang") && donHang.status === "DA_THANH_TOAN";
    if (daTra) {
      const anhBia = taoPhanTu("section", undefined, "dat-don-thanh-cong");
      const dauMoc = taoPhanTu("span", "✓", "dau-thanh-cong");
      dauMoc.setAttribute("aria-hidden", "true");
      const ma = taoPhanTu("strong", donHang.code);
      ma.id = "ma-don";
      const label = taoPhanTu("p", "Mã đơn: ");
      label.append(ma);
      anhBia.append(
        dauMoc,
        taoPhanTu("h3", duLieu.tickets.length ? "Đặt vé thành công!" : "Thanh toán thành công!"),
        label,
      );
      if (duLieu.tickets.length) {
        const kieuXem = taoPhanTu("button", "Xem vé", "nut phu xem-ve");
        kieuXem.type = "button";
        kieuXem.addEventListener("click", () => {
          const cacVe = phanTuGoc.querySelector(".danh-sach-ma-ve");
          if (!cacVe) return;
          cacVe.tabIndex = -1;
          cacVe.focus();
        });
        anhBia.append(kieuXem);
      }
      phanTuGoc.append(anhBia);
    }
    for (const [khoa, giaTri, maSo] of [
      ...(!daTra ? [["Mã đơn", donHang.code, "ma-don"]] : []),
      ["Trạng thái", nhan[donHang.status] || donHang.status, "trang-thai-don"],
      ...(Number(donHang.discount) > 0
        ? [
            ["Tạm tính", CineSnack.dinhDangTien(Number(donHang.total) + Number(donHang.discount))],
            [
              donHang.discountCode ? "Giảm giá · " + donHang.discountCode : "Ưu đãi thành viên",
              "−" + CineSnack.dinhDangTien(donHang.discount),
            ],
          ]
        : []),
      ["Tổng tiền", CineSnack.dinhDangTien(donHang.total), "tong-tien-don"],
      ["Email", donHang.email],
      ["Hết hạn giữ chỗ", donHang.expiresAt ? CineSnack.dinhDangSuat(donHang.expiresAt) : "—"],
    ]) {
      const dong = taoPhanTu("div"),
        dd = taoPhanTu("dd", giaTri);
      if (maSo) dd.id = maSo;
      dong.append(taoPhanTu("dt", khoa), dd);
      dl.append(dong);
    }
    if (duLieu.tickets.length) {
      const dau = duLieu.tickets[0];
      const suatDangXet = taoPhanTu("section", undefined, "suat-trong-don");
      suatDangXet.append(taoPhanTu("h3", dau.movieName || "Vé xem phim"));
      const cacPhan = [
        dau.roomName,
        dau.startsAt ? CineSnack.dinhDangSuat(dau.startsAt) : null,
      ].filter(Boolean);
      if (cacPhan.length) suatDangXet.append(taoPhanTu("p", cacPhan.join(" · ")));
      suatDangXet.append(
        taoPhanTu("strong", "Ghế " + duLieu.tickets.map((v) => v.seatCode || v.seatId).join(", ")),
      );
      phanTuGoc.append(suatDangXet);
    }
    phanTuGoc.append(dl);
    return phanTuGoc;
  }
  function themVeVaBapNuoc(phanTuGoc, duLieu, nguoiDung, thucThi, giaoMon) {
    const donHang = duLieu.order;
    const danhSach = taoPhanTu("ul");
    for (const v of duLieu.tickets)
      danhSach.append(
        taoPhanTu(
          "li",
          `Ghế ${v.seatCode || "#" + v.seatId} · ${CineSnack.dinhDangTien(v.unitPrice)} · ${nhan[v.status] || v.status}`,
        ),
      );
    for (const s of duLieu.snacks) {
      const matHang = taoPhanTu(
        "li",
        `${s.quantity} × ${s.name} · ${CineSnack.dinhDangTien(s.quantity * s.unitPrice)} · ${nhan[s.status] || s.status}`,
      );
      if (s.comboId) {
        let thanhPhan = [];
        try {
          thanhPhan = JSON.parse(s.componentsSnapshot || "[]");
        } catch {
          /* Dữ liệu cũ chưa có snapshot. */
        }
        matHang.append(
          taoPhanTu(
            "small",
            thanhPhan.length
              ? " · Mỗi combo gồm: " + thanhPhan.map((p) => `${p.quantity} × ${p.name}`).join(", ")
              : " · Đơn cũ chưa lưu thành phần tại thời điểm mua.",
          ),
        );
      }
      if (["NHAN_VIEN", "QUAN_TRI"].includes(nguoiDung?.role) && s.status === "CHO_NHAN") {
        const giaoHang = taoPhanTu("button", "Xác nhận đã giao", "nut-tai-khoan");
        giaoHang.type = "button";
        giaoHang.addEventListener("click", () =>
          thucThi(giaoHang, async () => {
            await giaoMon(s.id);
          }),
        );
        matHang.append(" ", giaoHang);
      }
      danhSach.append(matHang);
    }
    phanTuGoc.append(danhSach);
    if (donHang.status === "DA_THANH_TOAN" && duLieu.tickets.some((ve) => ve.status === "HUY")) {
      phanTuGoc.append(
        taoPhanTu(
          "p",
          `Một số vé đã bị hủy và không còn dùng để vào rạp. Vui lòng liên hệ rạp theo mã đơn ${donHang.code} để đối chiếu yêu cầu hoàn tiền đang chờ xử lý. Các vé còn hiệu lực và phần bắp nước chưa bị hủy vẫn hiển thị bên dưới.`,
          "thong-bao",
        ),
      );
    }
    if (duLieu.tickets.length && donHang.status === "DA_THANH_TOAN") {
      const khungMaVe = taoPhanTu("section", undefined, "danh-sach-ma-ve"),
        cacGiaTriNhap = taoPhanTu("ul");
      for (const ve of duLieu.tickets) {
        const matHang = taoPhanTu("li", `${ve.seatCode ? "Ghế " + ve.seatCode : "Vé"}: ${ve.code}`);
        if (ve.status === "DA_SOAT") matHang.append(taoPhanTu("strong", "Vé đã soát"));
        else if (ve.status === "HUY")
          matHang.append(taoPhanTu("strong", "Vé đã hủy · Không còn hiệu lực"));
        else if (ve.status === "DA_THANH_TOAN") {
          try {
            matHang.append(CineSnackMaVe.taoMaVach(ve.code));
          } catch (loi) {
            matHang.append(taoPhanTu("p", loi.message));
          }
        }
        cacGiaTriNhap.append(matHang);
      }
      khungMaVe.append(taoPhanTu("h3", "Xem mã vé để cung cấp tại rạp"), cacGiaTriNhap);
      if (document.body.classList.contains("trang-don-hang")) {
        const veDienTu = taoPhanTu("section", undefined, "ve-dien-tu");
        veDienTu.append(taoPhanTu("h3", "Vé điện tử"), khungMaVe);
        phanTuGoc.append(veDienTu);
      } else {
        phanTuGoc.append(khungMaVe);
      }
    }
  }
  return {
    nhan,
    taoPhanTu,
    taoThongTinDon,
    themVeVaBapNuoc,
  };
};
