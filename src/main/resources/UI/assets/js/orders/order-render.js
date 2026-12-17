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
  function taoThongTinDon(data) {
    const donHang = data.order,
      root = taoPhanTu("div", undefined, "order-detail"),
      dl = taoPhanTu("dl");
    const paid = document.body.classList.contains("orders-page") &&
      donHang.status === "DA_THANH_TOAN";
    if (paid) {
      const banner = taoPhanTu("section", undefined, "order-success");
      const marker = taoPhanTu("span", "✓", "order-success-mark");
      marker.setAttribute("aria-hidden", "true");
      const code = taoPhanTu("strong", donHang.code);
      code.id = "ma-don";
      const label = taoPhanTu("p", "Mã đơn: ");
      label.append(code);
      banner.append(marker, taoPhanTu("h3", data.tickets.length ?
        "Đặt vé thành công!" : "Thanh toán thành công!"), label);
      if (data.tickets.length) {
        const view = taoPhanTu("button", "Xem vé", "nut phu order-view-ticket");
        view.type = "button";
        view.addEventListener("click", () => {
          const tickets = root.querySelector(".ticket-codes");
          if (!tickets) return;
          tickets.open = true;
          tickets.querySelector("summary").focus();
        });
        banner.append(view);
      }
      root.append(banner);
    }
    for (const [key, value, id] of [
      ...(!paid ? [["Mã đơn", donHang.code, "ma-don"]] : []),
      ["Trạng thái", nhan[donHang.status] || donHang.status, "trang-thai-don"],
      ...(Number(donHang.discount) > 0 ? [
        ["Tạm tính", CineSnack.dinhDangTien(Number(donHang.total) + Number(donHang.discount))],
        [donHang.discountCode ? "Giảm giá · " + donHang.discountCode : "Ưu đãi thành viên", "−" + CineSnack.dinhDangTien(donHang.discount)],
      ] : []),
      ["Tổng tiền", CineSnack.dinhDangTien(donHang.total), "tong-tien-don"],
      ["Email", donHang.email],
      [
        "Hết hạn giữ chỗ",
        donHang.expiresAt ? CineSnack.dinhDangSuat(donHang.expiresAt) : "—",
      ],
    ]) {
      const row = taoPhanTu("div"),
        dd = taoPhanTu("dd", value);
      if (id) dd.id = id;
      row.append(taoPhanTu("dt", key), dd);
      dl.append(row);
    }
    if (data.tickets.length) {
      const first = data.tickets[0];
      const show = taoPhanTu("section", undefined, "order-show");
      show.append(taoPhanTu("h3", first.movieName || "Vé xem phim"));
      const parts = [
        first.roomName,
        first.startsAt ? CineSnack.dinhDangSuat(first.startsAt) : null,
      ].filter(Boolean);
      if (parts.length) show.append(taoPhanTu("p", parts.join(" · ")));
      show.append(
        taoPhanTu(
          "strong",
          "Ghế " + data.tickets.map((v) => v.seatCode || v.seatId).join(", "),
        ),
      );
      root.append(show);
    }
    root.append(dl);
    return root;
  }

  function themVeVaBapNuoc(root, data, user, run, giaoMon) {
    const donHang = data.order;
    const list = taoPhanTu("ul");
    for (const v of data.tickets)
      list.append(
        taoPhanTu(
          "li",
          `Ghế ${v.seatCode || "#" + v.seatId} · ${CineSnack.dinhDangTien(v.unitPrice)} · ${nhan[v.status] || v.status}`,
        ),
      );
    for (const s of data.snacks) {
      const item = taoPhanTu(
        "li",
        `${s.quantity} × ${s.name} · ${CineSnack.dinhDangTien(s.quantity * s.unitPrice)} · ${nhan[s.status] || s.status}`,
      );
      if (s.comboId) {
        let thanhPhan = [];
        try { thanhPhan = JSON.parse(s.componentsSnapshot || "[]"); } catch { /* Dữ liệu cũ chưa có snapshot. */ }
        item.append(taoPhanTu("small", thanhPhan.length
          ? " · Mỗi combo gồm: " + thanhPhan.map(p => `${p.quantity} × ${p.name}`).join(", ")
          : " · Đơn cũ chưa lưu thành phần tại thời điểm mua."));
      }
      if (
        ["NHAN_VIEN", "QUAN_TRI"].includes(user?.role) &&
        s.status === "CHO_NHAN"
      ) {
        const deliver = taoPhanTu(
          "button",
          "Xác nhận đã giao",
          "account-button",
        );
        deliver.type = "button";
        deliver.addEventListener("click", () =>
          run(deliver, async () => {
            await giaoMon(s.id);
          }),
        );
        item.append(" ", deliver);
      }
      list.append(item);
    }
    root.append(list);
    if (donHang.status === "DA_THANH_TOAN" && data.tickets.some((ve) => ve.status === "HUY")) {
      root.append(taoPhanTu("p", `Một số vé đã bị hủy và không còn dùng để vào rạp. Vui lòng liên hệ rạp theo mã đơn ${donHang.code} để đối chiếu yêu cầu hoàn tiền đang chờ xử lý. Các vé còn hiệu lực và phần bắp nước chưa bị hủy vẫn hiển thị bên dưới.`, "thong-bao"));
    }
    if (data.tickets.length && donHang.status === "DA_THANH_TOAN") {
      const codes = taoPhanTu("details", undefined, "ticket-codes"),
        values = taoPhanTu("ul");
      for (const ticket of data.tickets) {
        const item = taoPhanTu("li", `${ticket.seatCode ? "Ghế " + ticket.seatCode : "Vé"}: ${ticket.code}`);
        if (ticket.status === "DA_SOAT") item.append(taoPhanTu("strong", "Vé đã soát"));
        else if (ticket.status === "HUY") item.append(taoPhanTu("strong", "Vé đã hủy · Không còn hiệu lực"));
        else if (ticket.status === "DA_THANH_TOAN") {
          try { item.append(CineSnackTicketCode.taoMaVach(ticket.code)); }
          catch (error) { item.append(taoPhanTu("p", error.message)); }
        }
        values.append(item);
      }
      codes.append(
        taoPhanTu("summary", "Xem mã vé để cung cấp tại rạp"),
        values,
      );
      if (document.body.classList.contains("orders-page")) {
        const electronic = taoPhanTu("section", undefined, "electronic-ticket");
        electronic.append(taoPhanTu("h3", "Vé điện tử"), codes);
        root.append(electronic);
      } else {
        root.append(codes);
      }
    }
  }

  return { nhan, taoPhanTu, taoThongTinDon, themVeVaBapNuoc };
};
