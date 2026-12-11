"use strict";
window.CineSnackOrders = (() => {
  const hienThi = CineSnackOrderModules.render();
  const { themHoaDon } = CineSnackOrderModules.invoices(hienThi);
  const { hienChiTiet } = CineSnackOrderModules.detail({ ...hienThi, themHoaDon });
  return { nhan: hienThi.nhan, taoPhanTu: hienThi.taoPhanTu, hienChiTiet };
})();
(async () => {
  const phanTuDanhSach = document.querySelector("#danh-sach-don");
  if (!phanTuDanhSach) return;
  const layPhanTu = (ma) => document.getElementById(ma);
  const danhSach = phanTuDanhSach.closest("section");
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
  let nguoiDung,
    maKhach,
    trang = 0,
    lan = 0,
    lanDanhSach = 0;
  const thamSo = new URLSearchParams(location.search);
  const maLienKet = thamSo.get("code");
  function loi(suCo) {
    layPhanTu("don-loi").textContent = suCo.message;
    layPhanTu("don-loi").focus();
  }
  async function chiTiet(ma, tuDanhSach = false) {
    const so = ++lan;
    try {
      await CineSnackOrders.hienChiTiet(
        layPhanTu("chi-tiet-don"),
        ma,
        nguoiDung,
        taiDanhSach,
        () => so === lan,
        ma === maLienKet ? maKhach : null,
      );
      if (so !== lan) return;
      layPhanTu("don-chi-tiet-khung").hidden = false;
      if (tuDanhSach && manHinhNho.matches)
        layPhanTu("order-details-title").focus();
      if (so === lan)
        history.replaceState(
          null,
          "",
          "orders.html?code=" +
            encodeURIComponent(ma) +
            (!nguoiDung ? "&guest=1" : "") +
            (!nguoiDung && ma === maLienKet ? location.hash : ""),
        );
    } catch (suCo) {
      if (so === lan) loi(suCo);
    }
  }
  async function taiDanhSach() {
    const so = ++lanDanhSach;
    const ds = await CineSnackApi.goi(
      `${nguoiDung ? "/api/orders" : "/api/guest/orders"}?page=${trang}&size=20`,
    );
    if (so !== lanDanhSach) return;
    phanTuDanhSach.replaceChildren();
    const rongTrangDau = ds.length === 0 && trang === 0;
    layPhanTu("don-trong").hidden =
      !rongTrangDau || Boolean(maKhach && maLienKet);
    const coDonDangMo = Boolean(
      layPhanTu("chi-tiet-don").querySelector("#ma-don"),
    );
    layPhanTu("don-chi-tiet-khung").hidden =
      rongTrangDau && !maKhach && !coDonDangMo;
    layPhanTu("don-phan-trang").hidden = rongTrangDau;
    if (!ds.length && trang > 0)
      phanTuDanhSach.append(
        CineSnackOrders.taoPhanTu(
          "li",
          nguoiDung
            ? "Chưa có đơn trên trang này. Bạn có thể chọn phim để đặt vé mới."
            : "Phiên trình duyệt này chưa có đơn. Hãy đặt vé bằng email hoặc đăng nhập để xem đơn tài khoản.",
        ),
      );
    if (rongTrangDau && maKhach && maLienKet)
      phanTuDanhSach.append(
        CineSnackOrders.taoPhanTu(
          "li",
          "Đang xem đơn từ liên kết trong email.",
        ),
      );
    for (const [viTri, donHang] of ds.entries()) {
      const li = document.createElement("li"),
        nut = CineSnackOrders.taoPhanTu(
          "button",
          undefined,
          "chu-nut order-card-button",
        );
      nut.append(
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
      nut.type = "button";
      nut.addEventListener("click", () => chiTiet(donHang.code, true));
      li.append(CineSnackOrders.taoPhanTu("span", String(trang * 20 + viTri + 1) + ". "), nut);
      phanTuDanhSach.append(li);
    }
    layPhanTu("don-truoc").disabled = trang === 0;
    layPhanTu("don-sau").disabled = ds.length < 20;
    return ds;
  }
  for (const [ma, thayDoi] of [
    ["don-truoc", -1],
    ["don-sau", 1],
  ])
    layPhanTu(ma).addEventListener("click", async () => {
      trang = Math.max(0, trang + thayDoi);
      try {
        await taiDanhSach();
      } catch (suCo) {
        loi(suCo);
      }
    });
  layPhanTu("tai-danh-sach").addEventListener("click", () =>
    taiDanhSach().catch(loi),
  );
  try {
    nguoiDung = await CineSnackApi.taiKhoan();
    if (!nguoiDung) maKhach = new URLSearchParams(location.hash.slice(1)).get("access");
    if (!nguoiDung) {
      layPhanTu("orders-login").hidden = false;
      layPhanTu("orders-login").href =
        "authentication.html?next=" +
        encodeURIComponent("orders.html" + location.search);
      layPhanTu("guest-order-note").hidden = false;
    }
    layPhanTu("orders-content").hidden = false;
    const ds = await taiDanhSach();
    const ma = nguoiDung && thamSo.get("guest") === "1" ? null : maLienKet;
    if (ma) await chiTiet(ma);
    else if (ds?.length) await chiTiet(ds[0].code);
  } catch (suCo) {
    loi(suCo);
  }
})();
