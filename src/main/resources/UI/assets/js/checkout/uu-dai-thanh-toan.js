"use strict";
window.CineSnackThanhToan = window.CineSnackThanhToan || {};
CineSnackThanhToan.taoUuDai = ({
  state: trangThai,
  g: gio,
  nut,
  email: oEmail,
  voucher: khungUuDai,
  codeInput: oNhapMa,
  apply: nutApDung,
  remove: nutGoMa,
  status: trangThaiUuDai,
  hienNutThanhToan,
  orderBody: taoNoiDungDon,
}) => {
  function hienUuDai(maGiamGia, baoGia) {
    trangThai.tongXemTruoc = Number(baoGia?.total ?? CineSnack.tinhTien(gio).tong);
    trangThai.appliedCode = maGiamGia;
    oNhapMa.readOnly = Boolean(maGiamGia);
    nutApDung.hidden = Boolean(maGiamGia);
    nutGoMa.hidden = !maGiamGia;
    document.querySelector("#subtotal-row").hidden = !baoGia;
    document.querySelector("#discount-row").hidden = !baoGia || !(Number(baoGia.discount) > 0);
    if (baoGia) {
      document.querySelector("#discount-subtotal").textContent = CineSnack.dinhDangTien(
        baoGia.subtotal,
      );
      document.querySelector("#discount-source").textContent =
        baoGia.nguonUuDai === "THANH_VIEN"
          ? "Ưu đãi thành viên " + baoGia.hangThanhVien
          : "Giảm giá";
      document.querySelector("#discount-amount").textContent =
        "−" + CineSnack.dinhDangTien(baoGia.discount);
    }
    const tongTien = CineSnack.dinhDangTien(baoGia?.total ?? CineSnack.tinhTien(gio).tong);
    document.querySelector("#tom-tat-tong").textContent = tongTien;
    document.querySelector("#xac-nhan-tong").textContent = tongTien;
    hienNutThanhToan(tongTien);
  }
  function datLaiUuDai(thongBao) {
    trangThai.previewVersion++;
    trangThai.previewing = false;
    nutApDung.disabled = false;
    nut.disabled = false;
    hienUuDai("", null);
    trangThaiUuDai.textContent = thongBao;
  }
  async function lamMoiUuDaiThanhVien() {
    if (trangThai.user?.role !== "KHACH_HANG") return;
    const phienBan = ++trangThai.previewVersion;
    trangThai.previewing = true;
    nutApDung.disabled = true;
    nut.disabled = true;
    try {
      const baoGia = await CineSnackApi.goi("/api/discounts/preview", {
        method: "POST",
        body: taoNoiDungDon(""),
      });
      if (phienBan !== trangThai.previewVersion) return;
      hienUuDai("", baoGia);
      trangThaiUuDai.textContent =
        Number(baoGia.discount) > 0 ? "Đã áp dụng ưu đãi thành viên." : "";
    } catch (loi) {
      if (phienBan === trangThai.previewVersion)
        trangThaiUuDai.textContent = loi.message + " Hãy tải lại trang để xem đúng giá.";
      throw loi;
    } finally {
      if (phienBan === trangThai.previewVersion) {
        trangThai.previewing = false;
        nutApDung.disabled = false;
      }
    }
  }
  function khoiPhucUuDaiThanhVien(thongBao) {
    datLaiUuDai(thongBao);
    if (trangThai.user?.role === "KHACH_HANG") {
      lamMoiUuDaiThanhVien()
        .then(() => {
          if (!trangThai.previewing) nut.disabled = false;
        })
        .catch(() => {});
    }
  }
  oNhapMa.addEventListener("input", () => {
    // Ma dang nhap chua duoc ap dung; giu bao gia thanh vien hien tai.
    if (trangThai.appliedCode || trangThai.previewing) khoiPhucUuDaiThanhVien("");
  });
  oEmail.addEventListener("input", () => {
    if (trangThai.previewing || trangThai.appliedCode)
      khoiPhucUuDaiThanhVien("Email đã thay đổi. Hãy áp dụng lại mã.");
  });
  nutGoMa.addEventListener("click", () => {
    oNhapMa.value = "";
    khoiPhucUuDaiThanhVien("Đã gỡ mã giảm giá.");
    oNhapMa.focus();
  });
  nutApDung.addEventListener("click", async () => {
    const maGiamGia = oNhapMa.value.trim();
    if (!maGiamGia) {
      trangThaiUuDai.textContent = "Vui lòng nhập mã giảm giá.";
      oNhapMa.focus();
      return;
    }
    if (!oEmail.reportValidity()) return;
    const phienBan = ++trangThai.previewVersion;
    trangThai.previewing = true;
    nutApDung.disabled = true;
    nut.disabled = true;
    trangThaiUuDai.textContent = "Đang kiểm tra mã…";
    try {
      const baoGia = await CineSnackApi.goi("/api/discounts/preview", {
        method: "POST",
        body: taoNoiDungDon(maGiamGia),
      });
      if (phienBan !== trangThai.previewVersion) return;
      oNhapMa.value = maGiamGia;
      hienUuDai(maGiamGia, baoGia);
      trangThaiUuDai.textContent =
        baoGia.nguonUuDai === "THANH_VIEN"
          ? "Ưu đãi thành viên có lợi hơn; không sử dụng lượt voucher."
          : "Đã áp dụng mã " + maGiamGia + ".";
      nutGoMa.focus();
    } catch (loi) {
      if (phienBan === trangThai.previewVersion) trangThaiUuDai.textContent = loi.message;
    } finally {
      if (phienBan === trangThai.previewVersion) {
        trangThai.previewing = false;
        nutApDung.disabled = false;
        nut.disabled = false;
      }
    }
  });
  oNhapMa.addEventListener("keydown", (suKien) => {
    if (suKien.key === "Enter" && !trangThai.appliedCode) {
      suKien.preventDefault();
      nutApDung.click();
    }
  });

  return { hienUuDai, datLaiUuDai, lamMoiUuDaiThanhVien };
};
