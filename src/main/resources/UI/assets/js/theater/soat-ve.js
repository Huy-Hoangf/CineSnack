"use strict";
window.CineSnackRap = window.CineSnackRap || {};
window.CineSnackRap.ve = (nguCanh) => {
  let yeuCauIn;
  const { layPhanTu, field: truong, node: phanTu, busy: dangBan, action: hanhDong } = nguCanh;
  function chonCheDoVe(phatVe) {
    layPhanTu("issue-panel").hidden = !phatVe;
    layPhanTu("scan-panel").hidden = phatVe;
    layPhanTu("choose-issue").setAttribute("aria-pressed", String(phatVe));
    layPhanTu("choose-scan").setAttribute("aria-pressed", String(!phatVe));
    layPhanTu(phatVe ? "issue-code" : "ticket-code").focus();
  }
  layPhanTu("choose-issue").addEventListener("click", () => chonCheDoVe(true));
  layPhanTu("choose-scan").addEventListener("click", () => chonCheDoVe(false));
  const trangThaiInLai = {
    CHO_DUYET: "Chờ Admin duyệt", DA_DUYET_IN_LAI: "Đã duyệt",
    TU_CHOI_IN_LAI: "Từ chối", DA_IN_LAI: "Đã in lại",
  };
  let laNhanVien = false;
  const maLanIn = new Map();
  async function taiYeuCauInLai() {
    const thongBao = layPhanTu("reprint-status");
    try {
      const ds = await CineSnackApi.goi("/api/staff/tickets/reprint-requests");
      const bang = layPhanTu("reprint-list");
      bang.replaceChildren();
      for (const yc of ds) {
        const hang = phanTu("tr");
        for (const giaTri of [yc.code, `#${yc.staffId}`, yc.reason, trangThaiInLai[yc.status] || yc.status])
          hang.append(phanTu("td", giaTri));
        const thaoTac = phanTu("td");
        if (!laNhanVien && yc.status === "CHO_DUYET") {
          for (const [nhan, duyet] of [["Duyệt", true], ["Từ chối", false]]) {
            thaoTac.append(hanhDong(nhan, async () => {
              const ghiChu = window.prompt("Nhập lý do quyết định:")?.trim();
              if (!ghiChu) return;
              await CineSnackApi.goi(`/api/staff/tickets/reprint-requests/${yc.id}/decision`, {
                method: "POST", body: { approved: duyet, note: ghiChu },
              });
              await taiYeuCauInLai();
            }));
          }
        } else if (laNhanVien && yc.status === "DA_DUYET_IN_LAI") {
          thaoTac.append(hanhDong("In lại vé", async () => {
            if (!maLanIn.has(yc.id)) maLanIn.set(yc.id, CineSnackIn.taoMaYeuCau());
            const ketQua = await CineSnackApi.goi("/api/staff/tickets/issue", { method: "POST",
              body: { code: yc.code, reason: yc.reason, requestId: maLanIn.get(yc.id) } });
            maLanIn.delete(yc.id);
            await taiYeuCauInLai();
            await CineSnackIn.printIssued(ketQua.ticket);
          }));
        }
        hang.append(thaoTac);
        bang.append(hang);
      }
      thongBao.textContent = ds.length ? `${ds.length} yêu cầu gần nhất` : "Chưa có yêu cầu in lại.";
    } catch (loi) { thongBao.textContent = loi.message; }
  }
  async function khoiTaoInLai(nhanVien) {
    laNhanVien = nhanVien;
    layPhanTu("reprint-title").textContent = nhanVien ? "Yêu cầu in lại của bạn" : "Duyệt yêu cầu in lại vé";
    await taiYeuCauInLai();
  }
  layPhanTu("reprint-refresh").addEventListener("click", taiYeuCauInLai);
  layPhanTu("request-reprint").addEventListener("click", (suKien) => {
    const mau = layPhanTu("issue-form");
    if (!mau.reportValidity()) return;
    dangBan(suKien.currentTarget, async () => {
      const code = truong(mau, "code").value.trim();
      const reason = truong(mau, "reason").value.trim();
      if (!reason) throw new Error("Nhập lý do in lại trước khi gửi yêu cầu.");
      const yc = await CineSnackApi.goi("/api/staff/tickets/reprint-request", { method: "POST", body: { code, reason } });
      layPhanTu("issue-result").replaceChildren(phanTu("strong", `Vé ${code}: ${trangThaiInLai[yc.status]}`));
      truong(mau, "code").value = "";
      truong(mau, "reason").value = "";
      await taiYeuCauInLai();
    }, layPhanTu("issue-error"));
  });
  layPhanTu("checkin-form").addEventListener("submit", (suKien) => {
    suKien.preventDefault();
    const bieuMau = suKien.currentTarget;
    dangBan(
      bieuMau.querySelector('[type="submit"]'),
      async () => {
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
      },
      layPhanTu("checkin-error"),
    );
  });
  layPhanTu("issue-form").addEventListener("submit", (suKien) => {
    suKien.preventDefault();
    const bieuMau = suKien.currentTarget;
    dangBan(
      bieuMau.querySelector('[type="submit"]'),
      async () => {
        layPhanTu("issue-result").replaceChildren();
        const maVe = truong(bieuMau, "code").value.trim();
        const lyDo = truong(bieuMau, "reason").value.trim();
        if (!yeuCauIn || yeuCauIn.code !== maVe || yeuCauIn.reason !== lyDo) {
          yeuCauIn = { code: maVe, reason: lyDo, requestId: CineSnackIn.taoMaYeuCau() };
        }
        const ketQua = await CineSnackApi.goi("/api/staff/tickets/issue", {
          method: "POST",
          body: yeuCauIn,
        });
        layPhanTu("issue-result").append(
          phanTu("strong", "Đã ghi nhận yêu cầu in cho vé " + ketQua.ticket.code),
        );
        yeuCauIn = null;
        truong(bieuMau, "reason").value = "";
        truong(bieuMau, "code").value = "";
        truong(bieuMau, "code").focus();
        await CineSnackIn.printIssued(ketQua.ticket);
        await taiYeuCauInLai();
      },
      layPhanTu("issue-error"),
    );
  });
  return { chooseTicketMode: chonCheDoVe, khoiTaoInLai };
};
