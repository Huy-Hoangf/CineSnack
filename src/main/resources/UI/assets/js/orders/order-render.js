"use strict";

window.CineSnackOrderModules = window.CineSnackOrderModules || {};
window.CineSnackOrderModules.render = () => {
  const nhan = {
    CHO_THANH_TOAN: "Chờ thanh toán",
    DA_THANH_TOAN: "Đã thanh toán",
    CHO_NHAN: "Chờ nhận",
    DA_NHAN: "Đã giao",
    HUY: "Đã hủy",
  };
  const taoPhanTu = (tag, text, cls) => {
    const n = document.createElement(tag);
    if (text !== undefined) n.textContent = text;
    if (cls) n.className = cls;
    return n;
  };
  function taoThongTinDon(duLieu) {
    const donHang = duLieu.order,
      root = taoPhanTu("div", undefined, "order-detail"),
      dl = taoPhanTu("dl");
    const paid =
      document.body.classList.contains("orders-page") && donHang.status === "DA_THANH_TOAN";
    if (paid) {
      const banner = taoPhanTu("section", undefined, "order-success");
      const marker = taoPhanTu("span", "✓", "order-success-mark");
      marker.setAttribute("aria-hidden", "true");
      const ma = taoPhanTu("strong", donHang.code);
      ma.id = "ma-don";
      const label = taoPhanTu("p", "Mã đơn: ");
      label.append(ma);
      banner.append(
        marker,
        taoPhanTu("h3", duLieu.tickets.length ? "Đặt vé thành công!" : "Thanh toán thành công!"),
        label,
      );
      if (duLieu.tickets.length) {
        const view = taoPhanTu("button", "Xem vé", "nut phu order-view-ticket");
        view.type = "button";
        view.addEventListener("click", () => {
          const cacVe = root.querySelector(".ticket-codes");
          if (!cacVe) return;
          cacVe.open = true;
          cacVe.querySelector("summary").focus();
        });
        banner.append(view);
      }
      root.append(banner);
    }
    for (const [khoa, giaTri, maSo] of [
      ...(!paid ? [["Mã đơn", donHang.code, "ma-don"]] : []),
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
      const show = taoPhanTu("section", undefined, "order-show");
      show.append(taoPhanTu("h3", dau.movieName || "Vé xem phim"));
      const parts = [
        dau.roomName,
        dau.startsAt ? CineSnack.dinhDangSuat(dau.startsAt) : null,
      ].filter(Boolean);
      if (parts.length) show.append(taoPhanTu("p", parts.join(" · ")));
      show.append(
        taoPhanTu("strong", "Ghế " + duLieu.tickets.map((v) => v.seatCode || v.seatId).join(", ")),
      );
      root.append(show);
    }
    root.append(dl);
    return root;
  }
  function themVeVaBapNuoc(root, duLieu, nguoiDung, run, giaoMon) {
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
        const deliver = taoPhanTu("button", "Xác nhận đã giao", "account-button");
        deliver.type = "button";
        deliver.addEventListener("click", () =>
          run(deliver, async () => {
            await giaoMon(s.id);
          }),
        );
        matHang.append(" ", deliver);
      }
      danhSach.append(matHang);
    }
    root.append(danhSach);
    if (donHang.status === "DA_THANH_TOAN" && duLieu.tickets.some((ve) => ve.status === "HUY")) {
      root.append(
        taoPhanTu(
          "p",
          `Một số vé đã bị hủy và không còn dùng để vào rạp. Vui lòng liên hệ rạp theo mã đơn ${donHang.code} để đối chiếu yêu cầu hoàn tiền đang chờ xử lý. Các vé còn hiệu lực và phần bắp nước chưa bị hủy vẫn hiển thị bên dưới.`,
          "thong-bao",
        ),
      );
    }
    if (duLieu.tickets.length && donHang.status === "DA_THANH_TOAN") {
      const codes = taoPhanTu("details", undefined, "ticket-codes"),
        values = taoPhanTu("ul");
      for (const ve of duLieu.tickets) {
        const matHang = taoPhanTu("li", `${ve.seatCode ? "Ghế " + ve.seatCode : "Vé"}: ${ve.code}`);
        if (ve.status === "DA_SOAT") matHang.append(taoPhanTu("strong", "Vé đã soát"));
        else if (ve.status === "HUY")
          matHang.append(taoPhanTu("strong", "Vé đã hủy · Không còn hiệu lực"));
        else if (ve.status === "DA_THANH_TOAN") {
          try {
            matHang.append(CineSnackTicketCode.taoMaVach(ve.code));
          } catch (loi) {
            matHang.append(taoPhanTu("p", loi.message));
          }
        }
        values.append(matHang);
      }
      codes.append(taoPhanTu("summary", "Xem mã vé để cung cấp tại rạp"), values);
      if (document.body.classList.contains("orders-page")) {
        const electronic = taoPhanTu("section", undefined, "electronic-ticket");
        electronic.append(taoPhanTu("h3", "Vé điện tử"), codes);
        root.append(electronic);
      } else {
        root.append(codes);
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
