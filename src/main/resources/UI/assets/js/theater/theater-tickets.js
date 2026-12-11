"use strict";
window.CineSnackTheater = window.CineSnackTheater || {};
window.CineSnackTheater.tickets = (nguCanh) => {
  const { layPhanTu, field: truong, node: phanTu, busy: dangBan, stopCamera: dungCamera } = nguCanh;
  function chonCheDoVe(phatVe) {
    dungCamera();
    layPhanTu("issue-panel").hidden = !phatVe;
    layPhanTu("scan-panel").hidden = phatVe;
    layPhanTu("choose-issue").setAttribute("aria-pressed", String(phatVe));
    layPhanTu("choose-scan").setAttribute("aria-pressed", String(!phatVe));
    layPhanTu(phatVe ? "issue-code" : "ticket-code").focus();
  }
  layPhanTu("choose-issue").addEventListener("click", () => chonCheDoVe(true));
  layPhanTu("choose-scan").addEventListener("click", () => chonCheDoVe(false));
  layPhanTu("checkin-form").addEventListener("submit", (suKien) => {
    suKien.preventDefault();
    const bieuMau = suKien.currentTarget;
    dangBan(bieuMau.querySelector('[type="submit"]'), async () => {
      layPhanTu("checkin-result").replaceChildren();
      const ketQua = await CineSnackApi.goi("/api/staff/tickets/scan", {
        method: "POST",
        body: { code: truong(bieuMau, "code").value.trim() },
      });
      const ve = ketQua.ticket;
      layPhanTu("checkin-result").append(
        phanTu("strong", "Đã soát vé · Ghế " + ve.seatCode),
        phanTu("h3", ve.movieName),
        phanTu("p", ve.roomName + " · " + CineSnack.dinhDangSuat(ve.startsAt)),
        phanTu("p", "Mã vé: " + ve.code),
        phanTu("p", "Soát lúc: " + CineSnack.dinhDangSuat(ketQua.checkedAt)),
      );
      truong(bieuMau, "code").value = "";
      truong(bieuMau, "code").focus();
    }, layPhanTu("checkin-error"));
  });
  layPhanTu("issue-form").addEventListener("submit", (suKien) => {
    suKien.preventDefault();
    const bieuMau = suKien.currentTarget;
    dangBan(bieuMau.querySelector('[type="submit"]'), async () => {
      layPhanTu("issue-result").replaceChildren();
      const ketQua = await CineSnackApi.goi("/api/staff/tickets/issue", {
        method: "POST",
        body: { code: truong(bieuMau, "code").value.trim() },
      });
      layPhanTu("issue-result").append(
        phanTu("strong", "Đã cấp lượt in cho vé " + ketQua.ticket.code),
      );
      truong(bieuMau, "code").value = "";
      truong(bieuMau, "code").focus();
      await CineSnackPrint.printIssued(ketQua.ticket);
    }, layPhanTu("issue-error"));
  });
  return { chooseTicketMode: chonCheDoVe };
};
