"use strict";
window.CineSnackQuanTri = window.CineSnackQuanTri || {};
window.CineSnackQuanTri.nhatKy = ({ layPhanTu, taoPhanTu }) => {
  const bieuMau = layPhanTu("nhat-ky-loc"), thongBao = layPhanTu("nhat-ky-trang-thai");
  let trang = 0, lanTai = 0;
  async function taiNhatKy() {
    const lan = ++lanTai;
    thongBao.textContent = "Đang tải nhật ký…";
    layPhanTu("nhat-ky-danh-sach").replaceChildren();
    try {
      const cacDong = await CineSnackApi.goi("/api/admin/audit-log?" + new URLSearchParams({ page: trang, size: 20, q: bieuMau.elements.q.value.trim(), action: bieuMau.elements.action.value.trim() }));
      if (lan !== lanTai) return;
      for (const dong of cacDong) {
        const hang = taoPhanTu("tr");
        for (const noiDung of [dong.thoiDiem, "#" + dong.nguoiThucHien, dong.hanhDong, dong.loaiDoiTuong + " #" + dong.maDoiTuong, dong.noiDung]) hang.append(taoPhanTu("td", noiDung));
        layPhanTu("nhat-ky-danh-sach").append(hang);
      }
      thongBao.textContent = cacDong.length ? "Nhật ký được sắp theo thời điểm mới nhất." : "Không có nhật ký phù hợp.";
      layPhanTu("nhat-ky-trang").textContent = "Trang " + (trang + 1);
      layPhanTu("nhat-ky-truoc").disabled = trang === 0;
      layPhanTu("nhat-ky-sau").disabled = cacDong.length < 20;
    } catch (loi) { if (lan === lanTai) thongBao.textContent = loi.message + " Bấm Tìm nhật ký để thử lại."; }
  }
  bieuMau.addEventListener("submit", suKien => { suKien.preventDefault(); trang = 0; taiNhatKy(); });
  layPhanTu("nhat-ky-truoc").addEventListener("click", () => { if (trang > 0) { trang--; taiNhatKy(); } });
  layPhanTu("nhat-ky-sau").addEventListener("click", () => { trang++; taiNhatKy(); });
  return { taiNhatKy };
};
