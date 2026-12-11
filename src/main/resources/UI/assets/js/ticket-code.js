"use strict";
window.CineSnackTicketCode = (() => {
  function taoMaVach(maVe) {
    if (typeof maVe !== "string" || !/^[A-Za-z0-9]{1,30}$/.test(maVe))
      throw new Error("Mã vé không hợp lệ.");
    if (typeof window.JsBarcode !== "function")
      throw new Error("Không tải được bộ tạo mã vạch vé. Bạn vẫn có thể dùng mã văn bản.");
    const hinhMaVach = document.createElementNS("http://www.w3.org/2000/svg", "svg");
    hinhMaVach.classList.add("ticket-barcode");
    hinhMaVach.setAttribute("role", "img");
    hinhMaVach.setAttribute("aria-label", "Mã vạch vé " + maVe);
    window.JsBarcode(hinhMaVach, maVe, {
      format: "CODE128",
      width: 2,
      height: 96,
      displayValue: false,
      margin: 20,
      marginTop: 8,
      marginBottom: 8,
    });
    return hinhMaVach;
  }
  return { taoMaVach };
})();
