"use strict";
(function (goc) {
  function batDau({
    expiresAt: hetHanLuc,
    serverTime: gioMayChu,
    requestedAt: yeuCauLuc,
    onTick: khiDemNguoc = () => {},
    onExpire: khiHetHan = () => {},
    now: bayGio = () => Date.now(),
    schedule: henGio = (ham) => setInterval(ham, 1000),
    cancel: huyHenGio = (maHen) => clearInterval(maHen),
  }) {
    const hanChot = Date.parse(hetHanLuc);
    const gioChu = gioMayChu == null ? null : Date.parse(gioMayChu);
    if (!Number.isFinite(hanChot) || (gioChu !== null && !Number.isFinite(gioChu)))
      throw new Error("Không xác định được thời hạn giữ chỗ.");
    const nhanLuc = bayGio();
    // Charge the full round trip conservatively; a delayed response must not
    // grant extra hold time when synchronizing with the server clock.
    const doTre = yeuCauLuc == null ? 0 : Math.max(0, nhanLuc - yeuCauLuc);
    const doLech = gioChu === null ? 0 : gioChu + doTre - nhanLuc;
    let boHen,
      daDung = false;
    function dung() {
      daDung = true;
      if (boHen !== undefined) huyHenGio(boHen);
    }
    function lamMoi() {
      if (daDung) return false;
      const soGiay = Math.max(0, Math.ceil((hanChot - bayGio() - doLech) / 1000));
      khiDemNguoc(
        `${String(Math.floor(soGiay / 60)).padStart(2, "0")}:${String(soGiay % 60).padStart(2, "0")}`,
      );
      if (!soGiay) {
        dung();
        khiHetHan();
        return false;
      }
      return true;
    }
    if (lamMoi()) boHen = henGio(lamMoi);
    return { refresh: lamMoi, isActive: lamMoi, stop: dung };
  }
  function theoDoiDon(duongDan, khiDoiTrangThai) {
    let boHen,
      daDung = false;
    function dung() {
      daDung = true;
      clearTimeout(boHen);
    }
    async function kiemTra() {
      let trangThai;
      try {
        if (!document.hidden) trangThai = (await CineSnackApi.goi(duongDan)).order.status;
      } catch (loi) {
        if ([401, 403, 404].includes(loi.status)) dung();
      }
      if (daDung) return;
      if (trangThai === "DA_THANH_TOAN" || trangThai === "HUY") {
        dung();
        khiDoiTrangThai(trangThai);
      } else {
        boHen = setTimeout(kiemTra, 3000);
      }
    }
    boHen = setTimeout(kiemTra, 3000);
    return dung;
  }
  const giaoDien = { start: batDau, watchOrder: theoDoiDon };
  if (typeof module !== "undefined" && module.exports) module.exports = giaoDien;
  if (goc) goc.CineSnackHanThanhToan = giaoDien;
})(typeof window !== "undefined" ? window : null);
