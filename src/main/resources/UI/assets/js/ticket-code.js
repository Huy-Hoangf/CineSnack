"use strict";
window.CineSnackTicketCode = (() => {
  function create(code) {
    if (typeof code !== "string" || !/^[A-Za-z0-9]{1,30}$/.test(code))
      throw new Error("Mã vé không hợp lệ.");
    if (typeof window.JsBarcode !== "function")
      throw new Error("Không tải được bộ tạo mã vạch vé. Bạn vẫn có thể dùng mã văn bản.");
    const svg = document.createElementNS("http://www.w3.org/2000/svg", "svg");
    svg.classList.add("ticket-barcode");
    svg.setAttribute("role", "img");
    svg.setAttribute("aria-label", "Mã vạch vé " + code);
    window.JsBarcode(svg, code, {
      format: "CODE128",
      width: 2,
      height: 96,
      displayValue: false,
      margin: 20,
      marginTop: 8,
      marginBottom: 8,
    });
    return svg;
  }
  return { create };
})();
