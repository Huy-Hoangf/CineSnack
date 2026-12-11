"use strict";
window.CineSnackOrderModules = window.CineSnackOrderModules || {};
window.CineSnackOrderModules.actions = (nguCanh) => {
  const {
    box: khung, code: ma, user: nguoiDung, thayDoi, hopLe, guestToken: maKhach, donHang, root: goc, prefix: tienTo, taoPhanTu, nhan,
    lanMoi, hienChiTiet, getPaymentQr: layMaQrThanhToan,
  } = nguCanh;
  let dangThuTien = false, daHetHanThanhToan = false;
  const thongDiep = taoPhanTu("p", "", "loi");
  thongDiep.setAttribute("role", "alert");
  thongDiep.tabIndex = -1;
  async function thucHien(nut, ham) {
    if (nut.disabled) return;
    nut.disabled = true;
    nut.setAttribute("aria-busy", "true");
    try {
      await ham();
    } catch (suCo) {
      thongDiep.textContent = suCo.message;
      thongDiep.focus();
    } finally {
      nut.disabled = dangThuTien || (daHetHanThanhToan && nut.type === "submit") ||
        (nut === huy && donHang.status !== "CHO_THANH_TOAN");
      nut.removeAttribute("aria-busy");
    }
  }
  const hanhDong = taoPhanTu("div", undefined, "order-actions");
  const huy = taoPhanTu("button", "Hủy đơn", "nut phu");
  huy.type = "button";
  huy.id = "huy-don";
  huy.disabled = donHang.status !== "CHO_THANH_TOAN";
  huy.addEventListener("click", () =>
    thucHien(huy, async () => {
      await CineSnackApi.goi(`${tienTo}/${encodeURIComponent(ma)}/cancel`, {
        method: "POST",
      });
      donHang.status = "HUY";
      layMaQrThanhToan()?.dispose();
      layMaQrThanhToan()?.node.remove();
      goc.querySelector("#trang-thai-don").textContent = nhan.HUY;
      goc.querySelectorAll(".cash-form").forEach((bieuMau) => bieuMau.hidden = true);
      await hienChiTiet(khung, ma, nguoiDung, thayDoi, hopLe, maKhach);
      await thayDoi();
    }),
  );
  hanhDong.append(huy);
  goc.append(hanhDong, thongDiep);
  if (
    ["NHAN_VIEN", "QUAN_TRI"].includes(nguoiDung?.role) &&
    donHang.status === "CHO_THANH_TOAN"
  ) {
    const bieuMau = taoPhanTu("form", undefined, "cash-form");
    bieuMau.id = "cash-form";
    const nhan = taoPhanTu("label", "Số tiền khách đưa (VND)");
    nhan.htmlFor = "tien-khach-dua";
    const oNhap = taoPhanTu("input");
    Object.assign(oNhap, {
      id: "tien-khach-dua",
      type: "number",
      min: String(donHang.total),
      max: "999999999999",
      step: "1",
      required: true,
      inputMode: "numeric",
    });
    const nutGui = taoPhanTu("button", "Xác nhận đã nhận tiền", "nut");
    nutGui.type = "submit";
    nutGui.id = "nhan-tien";
    const soTienCanTra = "Cần thu " + CineSnack.dinhDangTien(donHang.total);
    bieuMau.append(taoPhanTu("h3", "Thanh toán tiền mặt"), taoPhanTu("strong", soTienCanTra, "ops-amount"), nhan, oNhap, nutGui);
    bieuMau.addEventListener("submit", (suKien) => {
      suKien.preventDefault();
      thucHien(nutGui, async () => {
        dangThuTien = true;
        huy.disabled = true;
        lanMoi(khung);
        let bienNhan;
        try {
          bienNhan = await CineSnackApi.goi(
            `/api/orders/${encodeURIComponent(ma)}/payments/cash`,
            { method: "POST", body: { amountReceived: Number(oNhap.value) } },
          );
        } catch (suCo) {
          dangThuTien = false;
          huy.disabled = donHang.status !== "CHO_THANH_TOAN";
          throw suCo;
        }
        dangThuTien = false;
        layMaQrThanhToan()?.dispose();
        layMaQrThanhToan()?.node.remove();
        donHang.status = "DA_THANH_TOAN";
        goc.querySelector("#trang-thai-don").textContent =
          nhan[donHang.status];
        huy.disabled = true;
        bieuMau.hidden = true;
        const doan = taoPhanTu(
          "p",
          "Tiền thừa phải trả khách: " +
            CineSnack.dinhDangTien(bienNhan.change),
          "thong-bao",
        );
        doan.id = "tien-thua";
        if (hopLe()) khung.prepend(doan);
        try {
          await hienChiTiet(khung, ma, nguoiDung, thayDoi, hopLe);
        } finally {
          if (hopLe()) khung.prepend(doan);
        }
        await thayDoi();
      });
    });
    goc.append(bieuMau);
    const chuyenKhoan = taoPhanTu("form", undefined, "cash-form");
    const nhanChuyenKhoan = taoPhanTu(
      "label",
      "Mã giao dịch đã đối chiếu trên tài khoản ngân hàng",
    );
    const maChuyenKhoan = taoPhanTu("input");
    maChuyenKhoan.required = true;
    maChuyenKhoan.minLength = 4;
    maChuyenKhoan.maxLength = 100;
    maChuyenKhoan.pattern = "[A-Za-z0-9_-]{4,100}";
    nhanChuyenKhoan.append(maChuyenKhoan);
    const nhanSoTien = taoPhanTu("label", "Số tiền thực nhận (VND)");
    const oNhapSoTien = taoPhanTu("input");
    oNhapSoTien.type = "number";
    oNhapSoTien.min = "1";
    oNhapSoTien.step = "1";
    oNhapSoTien.required = true;
    oNhapSoTien.inputMode = "numeric";
    nhanSoTien.append(oNhapSoTien);
    const xacNhanChuyenKhoan = taoPhanTu(
      "button",
      "Xác nhận chuyển khoản",
      "nut",
    );
    xacNhanChuyenKhoan.type = "submit";
    chuyenKhoan.append(
      taoPhanTu("h3", "Đối chiếu chuyển khoản"),
      taoPhanTu("strong", soTienCanTra, "ops-amount"),
      taoPhanTu(
        "p",
        "Chỉ xác nhận sau khi kiểm tra đúng số tiền và mã đơn trong tài khoản nhận tiền.",
      ),
      nhanChuyenKhoan,
      nhanSoTien,
      xacNhanChuyenKhoan,
    );
    chuyenKhoan.addEventListener("submit", (suKien) => {
      suKien.preventDefault();
      thucHien(xacNhanChuyenKhoan, async () => {
        await CineSnackApi.goi(
          `/api/orders/${encodeURIComponent(ma)}/payments/transfer`,
          {
            method: "POST",
            body: {
              transactionCode: maChuyenKhoan.value.trim(),
              amountReceived: Number(oNhapSoTien.value),
            },
          },
        );
        layMaQrThanhToan()?.dispose();
        layMaQrThanhToan()?.node.remove();
        donHang.status = "DA_THANH_TOAN";
        chuyenKhoan.hidden = true;
        bieuMau.hidden = true;
        await hienChiTiet(khung, ma, nguoiDung, thayDoi, hopLe, maKhach);
        await thayDoi();
      });
    });
    goc.append(chuyenKhoan);
  }
  function hetHan() {
    daHetHanThanhToan = true;
    goc.querySelectorAll('.cash-form button[type="submit"]').forEach((nut) => nut.disabled = true);
  }
  return { run: thucHien, cancel: huy, message: thongDiep, expire: hetHan };
};
