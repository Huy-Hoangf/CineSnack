"use strict";
window.CineSnackIn = (() => {
  function taoMaYeuCau() {
    if (window.crypto?.randomUUID) return window.crypto.randomUUID();
    const cacByte = window.crypto.getRandomValues(new Uint8Array(16));
    cacByte[6] = (cacByte[6] & 15) | 64;
    cacByte[8] = (cacByte[8] & 63) | 128;
    const ma = Array.from(cacByte, (so) => so.toString(16).padStart(2, "0")).join("");
    return `${ma.slice(0, 8)}-${ma.slice(8, 12)}-${ma.slice(12, 16)}-${ma.slice(16, 20)}-${ma.slice(20)}`;
  }
  const suKien = (the, vanBan, lop) => {
    const phanTu = document.createElement(the);
    if (vanBan !== undefined) {
      phanTu.textContent = vanBan;
    }
    if (lop) {
      phanTu.className = lop;
    }
    return phanTu;
  };
  function taoMaVach(ma) {
    if (typeof JsBarcode !== "function") {
      throw new Error("Chưa tải được thư viện tạo mã vạch. Vui lòng tải lại trang.");
    }
    const hinhSvg = document.createElementNS("http://www.w3.org/2000/svg", "svg");
    hinhSvg.setAttribute("role", "img");
    hinhSvg.setAttribute("aria-label", "Mã vạch " + ma);
    JsBarcode(hinhSvg, ma, {
      format: "CODE128",
      width: 2,
      height: 65,
      displayValue: false,
      margin: 14,
    });
    return hinhSvg;
  }
  function theVe(ve) {
    const thePhim = suKien("article", undefined, "cinema-ticket print-page");
    thePhim.append(
      suKien("p", "CINESNACK · VÉ XEM PHIM", "print-brand"),
      suKien("h3", ve.movieName),
      suKien("p", ve.roomName),
      suKien("p", CineSnack.dinhDangSuat(ve.startsAt)),
      suKien("strong", "GHẾ " + ve.seatCode, "print-seat"),
      suKien("p", "Giá vé: " + CineSnack.dinhDangTien(ve.unitPrice)),
    );
    if (ve.status === "DA_SOAT") {
      thePhim.append(suKien("strong", "VÉ ĐÃ SOÁT · KHÔNG ĐƯỢC DÙNG LẠI"));
    } else {
      thePhim.append(taoMaVach(ve.code));
    }
    thePhim.append(
      suKien("p", ve.code, "print-code"),
      suKien("small", "Mỗi vé dành cho một ghế. Giữ mã vé để soát khi vào rạp."),
    );
    return thePhim;
  }
  function theHoaDon(hoaDon) {
    const thePhim = suKien("article", undefined, "cinema-invoice print-page");
    thePhim.append(
      suKien("p", "CINESNACK", "print-brand"),
      suKien("h3", hoaDon.type === "VE" ? "HÓA ĐƠN VÉ" : "HÓA ĐƠN BỎNG NƯỚC"),
      suKien("p", "Mã hóa đơn: " + hoaDon.code),
      suKien("p", "Phát hành: " + CineSnack.dinhDangSuat(hoaDon.issuedAt)),
    );
    const cacDong = suKien("ul");
    for (const dong of hoaDon.lines) {
      cacDong.append(
        suKien(
          "li",
          `${dong.quantity} × ${dong.description} · ${CineSnack.dinhDangTien(dong.quantity * dong.unitPrice)}`,
        ),
      );
    }
    thePhim.append(
      cacDong,
      suKien("strong", "TỔNG: " + CineSnack.dinhDangTien(hoaDon.total)),
      suKien("p", "Đã thanh toán"),
    );
    if (hoaDon.type !== "VE") {
      thePhim.append(
        taoMaVach(hoaDon.code),
        suKien("p", hoaDon.code, "print-code"),
        suKien(
          "small",
          "Xuất trình mã vạch tại quầy để nhận bỏng nước. Mỗi hóa đơn chỉ nhận một lần.",
        ),
      );
    }
    return thePhim;
  }
  async function inThe(cacThe, tieuDe) {
    if (!cacThe.length) {
      return;
    }
    document.getElementById("cinema-print-frame")?.remove();
    const khung = document.createElement("iframe");
    khung.id = "cinema-print-frame";
    khung.title = tieuDe;
    khung.style.cssText = "position:fixed;left:-10000px;top:0;width:800px;height:1000px;border:0";
    document.body.append(khung);
    const taiLieu = khung.contentDocument;
    taiLieu.documentElement.lang = "vi";
    taiLieu.title = tieuDe;
    const kieu = taiLieu.createElement("style");
    kieu.textContent = `
      @page { size: 80mm 180mm; margin: 5mm; }
      * { box-sizing: border-box; }
      body { margin: 0; color: #000; background: #fff; font: 13px Arial, sans-serif; }
      article { max-width: 70mm; margin: 0 auto; padding: 4mm 0; }
      .print-page { break-after: page; page-break-after: always; }
      .cinema-ticket { break-inside: avoid; page-break-inside: avoid; }
      .print-page:last-child { break-after: auto; page-break-after: auto; }
      h3 { font-size: 19px; line-height: 1.3; margin: 12px 0; }
      p, li { line-height: 1.5; overflow-wrap: anywhere; }
      ul { padding-left: 16px; } li { margin: 10px 0; }
      .print-brand { font-size: 14px; font-weight: bold; border-bottom: 1px dashed; padding-bottom: 10px; }
      .print-seat { display: block; font-size: 30px; margin: 16px 0; }
      .print-code { font: 11px monospace; text-align: center; }
       svg { width: 100%; height: auto; display: block; }
       .ticket-qr { width: 36mm; height: 36mm; margin: 3mm auto; }
      small { display: block; padding-top: 10px; border-top: 1px dashed; }
    `;
    taiLieu.head.append(kieu);
    for (const thePhim of cacThe) {
      taiLieu.body.append(taiLieu.importNode(thePhim, true));
    }
    khung.contentWindow.addEventListener("afterprint", () => khung.remove(), {
      once: true,
    });
    await taiLieu.fonts.ready;
    khung.contentWindow.focus();
    khung.contentWindow.print();
  }
  function inVeDaPhat(ve) {
    return inThe([theVe(ve)], "Vé ghế " + ve.seatCode);
  }
  function nutInVe(ve, thucHien) {
    const nut = suKien(
      "button",
      ve.some((ve) => ve.status === "DA_THANH_TOAN" && !ve.printed) ? "In vé chưa in" : "Yêu cầu in lại vé",
      "nut phu",
    );
    let yeuCau;
    nut.type = "button";
    nut.addEventListener("click", () =>
      thucHien(nut, async () => {
        const veHopLe = ve.filter((ve) => ve.status === "DA_THANH_TOAN");
        if (!veHopLe.length) throw new Error("Không còn vé đủ điều kiện in.");
        const coTheIn = veHopLe.filter((ve) => !ve.printed);
        if (!coTheIn.length) {
          const thamSo = veHopLe.length === 1 ? "?reprint=" + encodeURIComponent(veHopLe[0].code) : "";
          window.location.href = "theater.html" + thamSo;
          return;
        }
        if (!yeuCau) {
          yeuCau = {
            codes: coTheIn.map((ve) => ve.code),
            reason: null,
            requestId: taoMaYeuCau(),
          };
        }
        // Validate barcode generation before recording the print request.
        coTheIn.forEach(theVe);
        const ketQua = await CineSnackApi.goi("/api/staff/tickets/issue-batch", {
          method: "POST",
          body: yeuCau,
        });
        coTheIn.forEach((ve) => {
          ve.printed = true;
        });
        yeuCau = null;
        nut.textContent = "Yêu cầu in lại vé";
        await inThe(
          ketQua.map((ketQua) => theVe(ketQua.ticket)),
          "CineSnack · Vé từng ghế",
        );
      }),
    );
    return nut;
  }
  function nutInHoaDon(hoaDon) {
    const nut = suKien(
      "button",
      hoaDon.type === "VE" ? "In hóa đơn vé" : "In hóa đơn bỏng nước",
      "nut phu",
    );
    nut.type = "button";
    nut.addEventListener("click", () => inThe([theHoaDon(hoaDon)], "CineSnack · " + hoaDon.code));
    return nut;
  }
  return {
    printIssued: inVeDaPhat,
    invoiceButton: nutInHoaDon,
    ticketsButton: nutInVe,
    taoMaYeuCau,
  };
})();
