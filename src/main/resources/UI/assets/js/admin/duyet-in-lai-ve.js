"use strict";
window.CineSnackQuanTri = window.CineSnackQuanTri || {};
window.CineSnackQuanTri.duyetInLai = ({ layPhanTu, taoPhanTu, laQuanTri, button: nut }) => {
  const hop = layPhanTu("duyet-in-lai-hop");
  const mau = layPhanTu("duyet-in-lai-mau");
  const trangThai = layPhanTu("duyet-in-lai-trang-thai");
  const loi = layPhanTu("duyet-in-lai-loi");
  const daThongBao = new Set();
  const nhan = { CHO_DUYET: "Chờ duyệt", DA_DUYET_IN_LAI: "Đã duyệt", TU_CHOI_IN_LAI: "Từ chối", DA_IN_LAI: "Đã in lại" };
  let dangTai = null, dangXuLy = false, yeuCauDangMo = null, boDem, dauVet;

  function moYeuCau(yc) {
    if (!laQuanTri() || hop.open || document.querySelector("dialog[open]")) return;
    yeuCauDangMo = yc;
    daThongBao.add(yc.id);
    mau.reset();
    loi.textContent = "";
    layPhanTu("duyet-in-lai-chi-tiet").replaceChildren(
      taoPhanTu("p", "Mã vé: " + yc.code),
      taoPhanTu("p", "Nhân viên: #" + yc.staffId),
      taoPhanTu("p", "Thời gian: " + (yc.requestedAt || "").replace("T", " ")),
      taoPhanTu("p", "Lý do: " + yc.reason),
    );
    hop.showModal();
    mau.elements.note.focus();
  }

  function hienThi(ds) {
    const dangCho = ds.filter(yc => yc.status === "CHO_DUYET");
    const menu = document.querySelector('[data-muc="duyetinlai"]');
    if (menu) menu.textContent = `Duyệt in lại vé${dangCho.length ? ` (${dangCho.length})` : ""}`;
    trangThai.textContent = `${dangCho.length} yêu cầu chờ duyệt · ${ds.length} yêu cầu gần nhất`;
    const vetMoi = JSON.stringify(ds);
    if (dauVet !== vetMoi) {
      const bang = layPhanTu("duyet-in-lai-danh-sach");
      bang.replaceChildren();
      for (const yc of ds) {
        const hang = taoPhanTu("tr");
        for (const giaTri of [yc.code, `#${yc.staffId}`, yc.reason, (yc.requestedAt || "").replace("T", " "), nhan[yc.status] || yc.status])
          hang.append(taoPhanTu("td", giaTri));
        const thaoTac = taoPhanTu("td");
        if (yc.status === "CHO_DUYET") thaoTac.append(nut("Xác nhận", () => moYeuCau(yc)));
        hang.append(thaoTac);
        bang.append(hang);
      }
      dauVet = vetMoi;
    }
    // Chỉ tự mở khi Admin không đang nhập liệu hoặc thao tác trong hộp thoại khác.
    if (!document.hidden && !document.querySelector("dialog[open]") &&
        !document.activeElement?.matches("input, textarea, select, [contenteditable=true]")) {
      const moi = dangCho.find(yc => !daThongBao.has(yc.id));
      if (moi) moYeuCau(moi);
    }
  }

  function taiYeuCau() {
    if (!laQuanTri() || dangXuLy) return Promise.resolve();
    if (dangTai) return dangTai;
    dangTai = (async () => {
      try {
        const ds = await CineSnackApi.goi("/api/staff/tickets/reprint-requests");
        if (!dangXuLy && laQuanTri()) hienThi(ds);
      } catch (suCo) {
        trangThai.textContent = "Không tải được yêu cầu: " + suCo.message;
      } finally { dangTai = null; }
    })();
    return dangTai;
  }

  function batDauTheoDoi() {
    if (!laQuanTri() || boDem) return;
    taiYeuCau();
    boDem = window.setInterval(() => { if (!document.hidden) taiYeuCau(); }, 5000);
  }
  document.addEventListener("visibilitychange", () => { if (!document.hidden && boDem) taiYeuCau(); });
  window.addEventListener("pagehide", () => { window.clearInterval(boDem); boDem = null; });
  window.addEventListener("pageshow", () => { if (laQuanTri()) batDauTheoDoi(); });
  layPhanTu("duyet-in-lai-tai").addEventListener("click", taiYeuCau);
  layPhanTu("duyet-in-lai-dong").addEventListener("click", () => { if (!dangXuLy) hop.close(); });
  hop.addEventListener("cancel", suKien => { if (dangXuLy) suKien.preventDefault(); });
  hop.addEventListener("close", () => { if (!hop.open) yeuCauDangMo = null; });
  mau.addEventListener("submit", async suKien => {
    suKien.preventDefault();
    const giaTri = suKien.submitter?.value;
    if (dangXuLy || !hop.open || !yeuCauDangMo || !laQuanTri() || !["approve", "reject"].includes(giaTri)) return;
    const note = mau.elements.note.value.trim();
    if (!note) { loi.textContent = "Nhập ghi chú quyết định trước khi xác nhận."; return; }
    const id = yeuCauDangMo.id;
    dangXuLy = true;
    loi.textContent = "";
    const cacNut = mau.querySelectorAll("button");
    cacNut.forEach(o => { o.disabled = true; });
    let thanhCong = false;
    try {
      await CineSnackApi.goi(`/api/staff/tickets/reprint-requests/${id}/decision`, {
        method: "POST", body: { approved: giaTri === "approve", note },
      });
      thanhCong = true;
      hop.close();
    } catch (suCo) { loi.textContent = suCo.message; }
    finally {
      dangXuLy = false;
      cacNut.forEach(o => { o.disabled = false; });
      if (thanhCong) { if (dangTai) await dangTai; await taiYeuCau(); }
    }
  });
  return { taiYeuCau, batDauTheoDoi };
};
