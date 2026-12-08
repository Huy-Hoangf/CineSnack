"use strict";
window.CineSnackTheater = window.CineSnackTheater || {};
window.CineSnackTheater.tickets = (context) => {
  const { layPhanTu, field, node, busy, stopCamera } = context;
  function chooseTicketMode(issue) {
    stopCamera();
    layPhanTu("issue-panel").hidden = !issue;
    layPhanTu("scan-panel").hidden = issue;
    layPhanTu("choose-issue").setAttribute("aria-pressed", String(issue));
    layPhanTu("choose-scan").setAttribute("aria-pressed", String(!issue));
    layPhanTu(issue ? "issue-code" : "ticket-code").focus();
  }
  layPhanTu("choose-issue").addEventListener("click", () => chooseTicketMode(true));
  layPhanTu("choose-scan").addEventListener("click", () => chooseTicketMode(false));
  layPhanTu("checkin-form").addEventListener("submit", (event) => {
    event.preventDefault();
    const f = event.currentTarget;
    busy(f.querySelector('[type="submit"]'), async () => {
      layPhanTu("checkin-result").replaceChildren();
      const result = await CineSnackApi.goi("/api/staff/tickets/scan", {
        method: "POST",
        body: { code: field(f, "code").value.trim() },
      });
      const t = result.ticket;
      layPhanTu("checkin-result").append(
        node("strong", "Đã soát vé · Ghế " + t.seatCode),
        node("h3", t.movieName),
        node("p", t.roomName + " · " + CineSnack.dinhDangSuat(t.startsAt)),
        node("p", "Mã vé: " + t.code),
        node("p", "Soát lúc: " + CineSnack.dinhDangSuat(result.checkedAt)),
      );
      field(f, "code").value = "";
      field(f, "code").focus();
    }, layPhanTu("checkin-error"));
  });
  layPhanTu("issue-form").addEventListener("submit", (event) => {
    event.preventDefault();
    const f = event.currentTarget;
    busy(f.querySelector('[type="submit"]'), async () => {
      layPhanTu("issue-result").replaceChildren();
      const result = await CineSnackApi.goi("/api/staff/tickets/issue", {
        method: "POST",
        body: { code: field(f, "code").value.trim() },
      });
      layPhanTu("issue-result").append(
        node("strong", "Đã cấp lượt in cho vé " + result.ticket.code),
      );
      field(f, "code").value = "";
      field(f, "code").focus();
      await CineSnackPrint.printIssued(result.ticket);
    }, layPhanTu("issue-error"));
  });
  return { chooseTicketMode };
};
