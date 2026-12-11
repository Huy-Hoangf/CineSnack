"use strict";
window.CineSnackOrderModules = window.CineSnackOrderModules || {};
window.CineSnackOrderModules.detail = (nguCanh) => {
  const { nhan, taoPhanTu, taoThongTinDon, themVeVaBapNuoc, themHoaDon } = nguCanh;
  window.addEventListener("pageshow", (suKien) => {
    if (suKien.persisted) location.reload();
  });
  const lanTaiChiTiet = new WeakMap();
  const maQrDangMo = new WeakMap();
  function lanMoi(khung) {
    const lan = (lanTaiChiTiet.get(khung) || 0) + 1;
    lanTaiChiTiet.set(khung, lan);
    return lan;
  }
  async function taiChiTietDon(ma, nguoiDung, maKhach) {
    const tienTo = nguoiDung ? "/api/orders" : "/api/guest/orders";
    const tieuDeTruyCap =
      !nguoiDung && maKhach ? { "X-Guest-Access-Token": maKhach } : {};
    const duLieu = await CineSnackApi.goi(tienTo + "/" + encodeURIComponent(ma), {
      extraHeaders: tieuDeTruyCap,
    });
    return { data: duLieu, prefix: tienTo, accessHeaders: tieuDeTruyCap };
  }

  async function hienChiTiet(
    khung,
    ma,
    nguoiDung,
    thayDoi = async () => {},
    hopLe = () => true,
    maKhach = null,
  ) {
    if (!hopLe()) return;
    const lan = lanMoi(khung);
    const { data: duLieu, prefix: tienTo, accessHeaders: tieuDeTruyCap } = await taiChiTietDon(
      ma,
      nguoiDung,
      maKhach,
    );
    const donHang = duLieu.order;
    const goc = taoThongTinDon(duLieu);
    themVeVaBapNuoc(goc, duLieu, nguoiDung, thucHien, async (maMuc) => {
      await CineSnackApi.goi(
        `/api/admin/orders/${encodeURIComponent(ma)}/snacks/${maMuc}/deliver`,
        { method: "POST" },
      );
      await hienChiTiet(khung, ma, nguoiDung, thayDoi, hopLe, maKhach);
      await thayDoi();
    });
    function thucHien(...doiSo) { return apiHanhDong.run(...doiSo); }
    const apiHanhDong = CineSnackOrderModules.actions({
      box: khung, code: ma, user: nguoiDung, thayDoi, hopLe, guestToken: maKhach, donHang, root: goc, prefix: tienTo,
      taoPhanTu, nhan, lanMoi, hienChiTiet, getPaymentQr: () => maQrThanhToan,
    });
    const { cancel: huy, message: thongDiep, expire: hetHan } = apiHanhDong;
    const maQrThanhToan = donHang.status === "CHO_THANH_TOAN"
      ? CineSnackOrderQr.create(donHang, tienTo, () => {
          hetHan();
        }, async (trangThai) => {
          if (!hopLe() || lanTaiChiTiet.get(khung) !== lan) return;
          if (trangThai === "DA_THANH_TOAN" && khung.id === "chi-tiet-don") {
            maQrThanhToan.dispose();
            maQrThanhToan.node.remove();
            huy.disabled = true;
            CineSnackOrderQr.showSuccess({
              hasEmail: Boolean(donHang.email?.trim()),
              hasTickets: duLieu.tickets.length > 0,
            });
          }
          try {
            await hienChiTiet(khung, ma, nguoiDung, thayDoi, hopLe, maKhach);
            await thayDoi();
          } catch (suCo) {
            thongDiep.textContent = suCo.message;
          }
        })
      : null;
    if (maQrThanhToan) goc.append(maQrThanhToan.node);
    await themHoaDon(
      goc,
      donHang,
      `${tienTo}/${encodeURIComponent(ma)}/invoices`,
      tieuDeTruyCap,
      duLieu.tickets,
      nguoiDung,
      thucHien,
    );
    const guiEmail = donHang.status === "DA_THANH_TOAN"
      && ["NHAN_VIEN", "QUAN_TRI"].includes(nguoiDung?.role) && window.CineSnackInvoiceEmail
      ? CineSnackInvoiceEmail.create(donHang, () => hopLe() && lanTaiChiTiet.get(khung) === lan)
      : null;
    if (guiEmail) goc.append(guiEmail.root);
    if (hopLe() && lanTaiChiTiet.get(khung) === lan) {
      maQrDangMo.get(khung)?.dispose();
      khung.replaceChildren(goc);
      guiEmail?.load();
      if (maQrThanhToan) {
        maQrDangMo.set(khung, maQrThanhToan);
        maQrThanhToan.activate();
      } else maQrDangMo.delete(khung);
    } else maQrThanhToan?.dispose();
  }
  return { hienChiTiet };
};
