"use strict";
window.CineSnackOrderModules = window.CineSnackOrderModules || {};
window.CineSnackOrderModules.actions = (nguCanh) => {
  const {
    box: khung,
    code: ma,
    user: nguoiDung,
    thayDoi,
    hopLe,
    guestToken: maKhach,
    donHang,
    root: goc,
    prefix: tienTo,
    taoPhanTu,
    nhan,
    lanMoi,
    hienChiTiet,
    getPaymentQr: layMaQrThanhToan,
  } = nguCanh;
  let dangThuTien = false,
    daHetHanThanhToan = false;
  const thongDiep = taoPhanTu("p", "", "loi");
  thongDiep.setAttribute("role", "alert");
  thongDiep.tabIndex = -1;
  async function thucHien(nut, ham, noiBaoLoi = thongDiep) {
    if (nut.disabled) return;
    nut.disabled = true;
    noiBaoLoi.textContent = "";
    nut.setAttribute("aria-busy", "true");
    try {
      await ham();
    } catch (suCo) {
      noiBaoLoi.textContent = suCo.message;
      noiBaoLoi.focus();
    } finally {
      nut.disabled =
        dangThuTien ||
        (daHetHanThanhToan && nut.type === "submit") ||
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
      goc.querySelectorAll(".cash-form, .doi-chieu-chuyen-khoan").forEach((bieuMau) => (bieuMau.hidden = true));
      await hienChiTiet(khung, ma, nguoiDung, thayDoi, hopLe, maKhach);
      await thayDoi();
    }),
  );
  hanhDong.append(huy);
  goc.append(hanhDong, thongDiep);
  if (["NHAN_VIEN", "QUAN_TRI"].includes(nguoiDung?.role) && donHang.status === "CHO_THANH_TOAN") {
    const bieuMau = taoPhanTu("form", undefined, "cash-form");
    bieuMau.id = "cash-form";
    if (nguCanh.nguonTaoDon && nguCanh.nguonTaoDon.kenhBan !== "TAI_QUAY") {
      bieuMau.hidden = true;
      goc.append(
        taoPhanTu(
          "p",
          nguCanh.nguonTaoDon.kenhBan === "ONLINE"
            ? "Đơn trực tuyến thanh toán qua QR SePay."
            : "Đơn cũ chưa xác định kênh bán; cần quản trị viên kiểm tra trước khi thu tiền mặt.",
        ),
      );
    }
    const nhanTienKhachDua = taoPhanTu("label", "Số tiền khách đưa (VND)");
    nhanTienKhachDua.htmlFor = "tien-khach-dua";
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
    bieuMau.append(
      taoPhanTu("h3", "Thanh toán tiền mặt"),
      taoPhanTu("strong", soTienCanTra, "ops-amount"),
      nhanTienKhachDua,
      oNhap,
      nutGui,
    );
    bieuMau.addEventListener("submit", (suKien) => {
      suKien.preventDefault();
      thucHien(nutGui, async () => {
        dangThuTien = true;
        huy.disabled = true;
        lanMoi(khung);
        let bienNhan;
        try {
          bienNhan = await CineSnackApi.goi(`/api/orders/${encodeURIComponent(ma)}/payments/cash`, {
            method: "POST",
            body: { amountReceived: Number(oNhap.value) },
          });
        } catch (suCo) {
          dangThuTien = false;
          huy.disabled = donHang.status !== "CHO_THANH_TOAN";
          throw suCo;
        }
        dangThuTien = false;
        layMaQrThanhToan()?.dispose();
        layMaQrThanhToan()?.node.remove();
        donHang.status = "DA_THANH_TOAN";
        goc.querySelector("#trang-thai-don").textContent = nhan[donHang.status];
        huy.disabled = true;
        bieuMau.hidden = true;
        const doan = taoPhanTu(
          "p",
          "Tiền thừa phải trả khách: " + CineSnack.dinhDangTien(bienNhan.change),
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
    const khungChuyenKhoan = taoPhanTu("details", undefined, "doi-chieu-chuyen-khoan");
    khungChuyenKhoan.hidden = nguoiDung?.role !== "QUAN_TRI";
    const tieuDeChuyenKhoan = taoPhanTu("summary", "Xác minh chuyển khoản thủ công");
    const chuyenKhoan = taoPhanTu("form", undefined, "cash-form doi-chieu-bieu-mau");
    const baoLoiChuyenKhoan = taoPhanTu("p", "", "loi doi-chieu-loi");
    baoLoiChuyenKhoan.setAttribute("role", "alert");
    baoLoiChuyenKhoan.tabIndex = -1;
    const goiYTaiKhoan = taoPhanTu("p", "Nhập số tài khoản nhận đúng như giao dịch thực tế trên sao kê.", "doi-chieu-goi-y");
    khungChuyenKhoan.addEventListener("toggle", async () => {
      if (!khungChuyenKhoan.open || nguoiDung?.role !== "QUAN_TRI") return;
      try {
        const qr = await CineSnackApi.goi(`/api/orders/${encodeURIComponent(ma)}/payment-qr`);
        if (qr?.accountNo) goiYTaiKhoan.textContent = `Tài khoản nhận theo cấu hình: ${qr.bankName || "Ngân hàng"} · ${qr.accountNo}. Hãy đối chiếu với sao kê trước khi nhập.`;
      } catch {
        // Không chặn xác minh khi QR không khả dụng; backend vẫn kiểm tra tài khoản.
      }
    });
    chuyenKhoan.hidden = nguoiDung?.role !== "QUAN_TRI";
    let maChungTu = null;
    function themTruong(nhanTruong, loai, thuocTinh = {}) {
      const nhan = taoPhanTu("label", nhanTruong);
      const truong = taoPhanTu("input");
      Object.assign(truong, { type: loai, required: true }, thuocTinh);
      nhan.append(truong);
      return { nhan, truong };
    }
    const taiKhoanNhan = themTruong("Tài khoản nhận đã kiểm tra trên ngân hàng", "text", {
      maxLength: 100,
    });
    const thoiDiem = themTruong("Thời điểm chuyển tiền (giờ Việt Nam)", "datetime-local", {
      step: "1",
    });
    const tepChungTu = themTruong("Chứng từ ngân hàng (PNG, JPEG, PDF; tối đa 5 MB)", "file", {
      accept: "image/png,image/jpeg,application/pdf",
    });
    const ghiChu = themTruong("Nội dung Admin đã xác minh thực tế", "text", {
      minLength: 10,
      maxLength: 500,
    });
    const daXacMinh = themTruong(
      "Tôi đã mở chứng từ và đối chiếu tiền thực nhận, tài khoản, mã đơn, mã tham chiếu và thời điểm",
      "checkbox",
    );
    daXacMinh.nhan.className = "doi-chieu-xac-nhan";
    daXacMinh.nhan.prepend(daXacMinh.truong);
    tepChungTu.truong.addEventListener("change", () => {
      maChungTu = null;
    });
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
    const xacNhanChuyenKhoan = taoPhanTu("button", "Xác nhận chuyển khoản", "nut");
    xacNhanChuyenKhoan.type = "submit";
    chuyenKhoan.append(
      baoLoiChuyenKhoan,
      taoPhanTu("strong", soTienCanTra, "ops-amount"),
      taoPhanTu(
        "p",
        "Chỉ dùng khi SePay chưa xác nhận. Đối chiếu giao dịch và chứng từ ngân hàng trước khi ghi nhận.",
      ),
      nhanChuyenKhoan,
      nhanSoTien,
      taiKhoanNhan.nhan,
      thoiDiem.nhan,
      goiYTaiKhoan,
      tepChungTu.nhan,
      ghiChu.nhan,
      daXacMinh.nhan,
      xacNhanChuyenKhoan,
    );
    chuyenKhoan.addEventListener("submit", (suKien) => {
      suKien.preventDefault();
      thucHien(xacNhanChuyenKhoan, async () => {
        if (nguoiDung?.role !== "QUAN_TRI")
          throw new Error("Chỉ Admin được xác minh chuyển khoản thủ công.");
        if (!maChungTu) {
          const tep = tepChungTu.truong.files?.[0];
          if (!tep || tep.size > 5 * 1024 * 1024)
            throw new Error("Chọn chứng từ hợp lệ, tối đa 5 MB.");
          const noiDung = new FormData();
          noiDung.append("file", tep);
          maChungTu = (
            await CineSnackApi.goi("/api/admin/payment-evidence", { method: "POST", body: noiDung })
          ).id;
        }
        await CineSnackApi.goi(`/api/orders/${encodeURIComponent(ma)}/payments/transfer`, {
          method: "POST",
          body: {
            transactionCode: maChuyenKhoan.value.trim(),
            amountReceived: Number(oNhapSoTien.value),
            accountNumber: taiKhoanNhan.truong.value.trim(),
            transactionDate:
              thoiDiem.truong.value.length === 16
                ? thoiDiem.truong.value + ":00"
                : thoiDiem.truong.value,
            evidenceId: maChungTu,
            note: ghiChu.truong.value.trim(),
            confirmed: daXacMinh.truong.checked,
          },
        });
        layMaQrThanhToan()?.dispose();
        layMaQrThanhToan()?.node.remove();
        donHang.status = "DA_THANH_TOAN";
        khungChuyenKhoan.hidden = true;
        chuyenKhoan.hidden = true;
        bieuMau.hidden = true;
        await hienChiTiet(khung, ma, nguoiDung, thayDoi, hopLe, maKhach);
        await thayDoi();
      }, baoLoiChuyenKhoan);
    });
    khungChuyenKhoan.append(tieuDeChuyenKhoan, chuyenKhoan);
    goc.append(khungChuyenKhoan);
  }
  function hetHan() {
    daHetHanThanhToan = true;
    goc
      .querySelectorAll('.cash-form button[type="submit"]')
      .forEach((nut) => (nut.disabled = true));
  }
  return { run: thucHien, cancel: huy, message: thongDiep, expire: hetHan };
};
