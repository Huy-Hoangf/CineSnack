"use strict";
window.CineSnackOrders = (() => {
  const render = CineSnackOrderModules.render();
  const { themHoaDon } = CineSnackOrderModules.invoices(render);
  const { hienChiTiet } = CineSnackOrderModules.detail({ ...render, themHoaDon });
  return { nhan: render.nhan, taoPhanTu: render.taoPhanTu, hienChiTiet };
})();
(async () => {
  const list = document.querySelector("#danh-sach-don");
  if (!list) return;
  const layPhanTu = (id) => document.getElementById(id);
  const danhSach = list.closest("section");
  const chiTietKhung = layPhanTu("don-chi-tiet-khung");
  const chiTietNoiDung = layPhanTu("chi-tiet-don");
  const manHinhNho = matchMedia("(max-width: 760px)");
  function dongBoThuTuDon() {
    const chiTietTruoc =
      manHinhNho.matches && chiTietNoiDung.querySelector(".order-success");
    const [dau, sau] = chiTietTruoc ? [chiTietKhung, danhSach] : [danhSach, chiTietKhung];
    if (dau.nextElementSibling === sau) return;
    if (dau.contains(document.activeElement)) dau.after(sau);
    else sau.before(dau);
  }
  new MutationObserver(dongBoThuTuDon).observe(chiTietNoiDung, { childList: true });
  manHinhNho.addEventListener("change", dongBoThuTuDon);
  let user,
    guestToken,
    trang = 0,
    lan = 0,
    lanDanhSach = 0;
  const params = new URLSearchParams(location.search);
  const linkedCode = params.get("code");
  function loi(error) {
    layPhanTu("don-loi").textContent = error.message;
    layPhanTu("don-loi").focus();
  }
  async function chiTiet(code, fromList = false) {
    const n = ++lan;
    try {
      await CineSnackOrders.hienChiTiet(
        layPhanTu("chi-tiet-don"),
        code,
        user,
        taiDanhSach,
        () => n === lan,
        code === linkedCode ? guestToken : null,
      );
      if (n !== lan) return;
      layPhanTu("don-chi-tiet-khung").hidden = false;
      if (fromList && manHinhNho.matches)
        layPhanTu("order-details-title").focus();
      if (n === lan)
        history.replaceState(
          null,
          "",
          "orders.html?code=" +
            encodeURIComponent(code) +
            (!user ? "&guest=1" : "") +
            (!user && code === linkedCode ? location.hash : ""),
        );
    } catch (e) {
      if (n === lan) loi(e);
    }
  }
  async function taiDanhSach() {
    const n = ++lanDanhSach;
    const ds = await CineSnackApi.goi(
      `${user ? "/api/orders" : "/api/guest/orders"}?page=${trang}&size=20`,
    );
    if (n !== lanDanhSach) return;
    list.replaceChildren();
    const rongTrangDau = ds.length === 0 && trang === 0;
    layPhanTu("don-trong").hidden =
      !rongTrangDau || Boolean(guestToken && linkedCode);
    const hasOpenOrder = Boolean(
      layPhanTu("chi-tiet-don").querySelector("#ma-don"),
    );
    layPhanTu("don-chi-tiet-khung").hidden =
      rongTrangDau && !guestToken && !hasOpenOrder;
    layPhanTu("don-phan-trang").hidden = rongTrangDau;
    if (!ds.length && trang > 0)
      list.append(
        CineSnackOrders.taoPhanTu(
          "li",
          user
            ? "Chưa có đơn trên trang này. Bạn có thể chọn phim để đặt vé mới."
            : "Phiên trình duyệt này chưa có đơn. Hãy đặt vé bằng email hoặc đăng nhập để xem đơn tài khoản.",
        ),
      );
    if (rongTrangDau && guestToken && linkedCode)
      list.append(
        CineSnackOrders.taoPhanTu(
          "li",
          "Đang xem đơn từ liên kết trong email.",
        ),
      );
    for (const donHang of ds) {
      const li = document.createElement("li"),
        b = CineSnackOrders.taoPhanTu(
          "button",
          undefined,
          "chu-nut order-card-button",
        );
      b.append(
        CineSnackOrders.taoPhanTu(
          "strong",
          CineSnackOrders.nhan[donHang.status],
        ),
        CineSnackOrders.taoPhanTu(
          "span",
          CineSnack.dinhDangTien(donHang.total),
        ),
        CineSnackOrders.taoPhanTu("small", donHang.code),
        CineSnackOrders.taoPhanTu(
          "small",
          CineSnack.dinhDangSuat(donHang.createdAt),
        ),
      );
      b.type = "button";
      b.addEventListener("click", () => chiTiet(donHang.code, true));
      li.append(b);
      list.append(li);
    }
    layPhanTu("don-truoc").disabled = trang === 0;
    layPhanTu("don-sau").disabled = ds.length < 20;
    return ds;
  }
  for (const [id, change] of [
    ["don-truoc", -1],
    ["don-sau", 1],
  ])
    layPhanTu(id).addEventListener("click", async () => {
      trang = Math.max(0, trang + change);
      try {
        await taiDanhSach();
      } catch (e) {
        loi(e);
      }
    });
  layPhanTu("tai-danh-sach").addEventListener("click", () =>
    taiDanhSach().catch(loi),
  );
  try {
    user = await CineSnackApi.taiKhoan();
    if (!user) guestToken = new URLSearchParams(location.hash.slice(1)).get("access");
    if (!user) {
      layPhanTu("orders-login").hidden = false;
      layPhanTu("orders-login").href =
        "authentication.html?next=" +
        encodeURIComponent("orders.html" + location.search);
      layPhanTu("guest-order-note").hidden = false;
    }
    layPhanTu("orders-content").hidden = false;
    const ds = await taiDanhSach();
    const code = user && params.get("guest") === "1" ? null : linkedCode;
    if (code) await chiTiet(code);
    else if (ds?.length) await chiTiet(ds[0].code);
  } catch (e) {
    loi(e);
  }
})();
