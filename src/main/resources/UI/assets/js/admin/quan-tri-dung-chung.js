"use strict";
window.CineSnackQuanTri = window.CineSnackQuanTri || {};
window.CineSnackQuanTri.dungChung = () => {
  const layPhanTu = (ma) => document.getElementById(ma),
    taoPhanTu = CineSnackDonHang.taoPhanTu;
  const nhan = {
    ...CineSnackDonHang.nhan,
    DANG_CHIEU: "Đang chiếu",
    SAP_CHIEU: "Sắp chiếu",
    NGUNG_CHIEU: "Ngừng chiếu",
    DA_CHIEU: "Đã chiếu",
  };
  function loi(suCo) {
    layPhanTu("admin-loi").textContent = suCo.message;
    layPhanTu("admin-loi").focus();
  }
  function thongBao(vanBan) {
    layPhanTu("admin-status").textContent = vanBan;
    layPhanTu("admin-status").hidden = !vanBan;
  }
  function nut(vanBan, hanhDong, thuocTinh = {}) {
    const nut = taoPhanTu("button", vanBan, "nut-tai-khoan");
    nut.type = "button";
    Object.assign(nut.dataset, thuocTinh);
    nut.addEventListener("click", async () => {
      if (nut.disabled) return;
      nut.disabled = true;
      try {
        await hanhDong();
      } catch (suCo) {
        loi(suCo);
      } finally {
        nut.disabled = false;
      }
    });
    return nut;
  }
  function o(hang, vanBan) {
    const o = taoPhanTu("td", vanBan);
    hang.append(o);
    return o;
  }
  function nhanTrangThai(vanBan, sacThai = "pending") {
    return taoPhanTu("span", vanBan, "nhan-van-hanh " + sacThai);
  }
  function truong(bieuMau, ten) {
    return bieuMau.elements.namedItem(ten);
  }
  function xacNhanXoa(thongDiep, hanhDong) {
    layPhanTu("confirm-message").textContent = thongDiep;
    layPhanTu("confirm-error").textContent = "";
    layPhanTu("confirm-delete").onclick = async () => {
      const nut = layPhanTu("confirm-delete");
      nut.disabled = true;
      try {
        await hanhDong();
        layPhanTu("confirm-hop").close();
      } catch (suCo) {
        layPhanTu("confirm-error").textContent = suCo.message;
      } finally {
        nut.disabled = false;
      }
    };
    layPhanTu("confirm-hop").showModal();
  }
  layPhanTu("confirm-cancel").addEventListener("click", () => layPhanTu("confirm-hop").close());
  return {
    layPhanTu,
    taoPhanTu,
    nhan,
    error: loi,
    notice: thongBao,
    button: nut,
    cell: o,
    badge: nhanTrangThai,
    field: truong,
    confirmDelete: xacNhanXoa,
  };
};
