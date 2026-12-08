"use strict";
window.CineSnackOrderModules = window.CineSnackOrderModules || {};
window.CineSnackOrderModules.detail = (context) => {
  const { nhan, taoPhanTu, taoThongTinDon, themVeVaBapNuoc, themHoaDon } = context;
  window.addEventListener("pageshow", (event) => {
    if (event.persisted) location.reload();
  });
  const lanTaiChiTiet = new WeakMap();
  const activePaymentQr = new WeakMap();
  function lanMoi(box) {
    const lan = (lanTaiChiTiet.get(box) || 0) + 1;
    lanTaiChiTiet.set(box, lan);
    return lan;
  }
  async function taiChiTietDon(code, user, guestToken) {
    const prefix = user ? "/api/orders" : "/api/guest/orders";
    const accessHeaders =
      !user && guestToken ? { "X-Guest-Access-Token": guestToken } : {};
    const data = await CineSnackApi.goi(prefix + "/" + encodeURIComponent(code), {
      extraHeaders: accessHeaders,
    });
    return { data, prefix, accessHeaders };
  }

  async function hienChiTiet(
    box,
    code,
    user,
    thayDoi = async () => {},
    hopLe = () => true,
    guestToken = null,
  ) {
    if (!hopLe()) return;
    const lan = lanMoi(box);
    const { data, prefix, accessHeaders } = await taiChiTietDon(
      code,
      user,
      guestToken,
    );
    const donHang = data.order;
    const root = taoThongTinDon(data);
    themVeVaBapNuoc(root, data, user, run, async (itemId) => {
      await CineSnackApi.goi(
        `/api/admin/orders/${encodeURIComponent(code)}/snacks/${itemId}/deliver`,
        { method: "POST" },
      );
      await hienChiTiet(box, code, user, thayDoi, hopLe, guestToken);
      await thayDoi();
    });
    function run(...args) { return actionApi.run(...args); }
    const actionApi = CineSnackOrderModules.actions({
      box, code, user, thayDoi, hopLe, guestToken, donHang, root, prefix,
      taoPhanTu, nhan, lanMoi, hienChiTiet, getPaymentQr: () => paymentQr,
    });
    const { cancel, message, expire } = actionApi;
    const paymentQr = donHang.status === "CHO_THANH_TOAN"
      ? CineSnackOrderQr.create(donHang, prefix, () => {
          expire();
        }, async (status) => {
          if (!hopLe() || lanTaiChiTiet.get(box) !== lan) return;
          if (status === "DA_THANH_TOAN" && box.id === "chi-tiet-don") {
            paymentQr.dispose();
            paymentQr.node.remove();
            cancel.disabled = true;
            CineSnackOrderQr.showSuccess({
              hasEmail: Boolean(donHang.email?.trim()),
              hasTickets: data.tickets.length > 0,
            });
          }
          try {
            await hienChiTiet(box, code, user, thayDoi, hopLe, guestToken);
            await thayDoi();
          } catch (error) {
            message.textContent = error.message;
          }
        })
      : null;
    if (paymentQr) root.append(paymentQr.node);
    await themHoaDon(
      root,
      donHang,
      `${prefix}/${encodeURIComponent(code)}/invoices`,
      accessHeaders,
      data.tickets,
      user,
      run,
    );
    const emailDelivery = donHang.status === "DA_THANH_TOAN"
      && ["NHAN_VIEN", "QUAN_TRI"].includes(user?.role) && window.CineSnackInvoiceEmail
      ? CineSnackInvoiceEmail.create(donHang, () => hopLe() && lanTaiChiTiet.get(box) === lan)
      : null;
    if (emailDelivery) root.append(emailDelivery.root);
    if (hopLe() && lanTaiChiTiet.get(box) === lan) {
      activePaymentQr.get(box)?.dispose();
      box.replaceChildren(root);
      emailDelivery?.load();
      if (paymentQr) {
        activePaymentQr.set(box, paymentQr);
        paymentQr.activate();
      } else activePaymentQr.delete(box);
    } else paymentQr?.dispose();
  }
  return { hienChiTiet };
};
