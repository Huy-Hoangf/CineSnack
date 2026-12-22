"use strict";
window.CineSnackThanhToan = window.CineSnackThanhToan || {};
CineSnackThanhToan.ganThanhVienTaiQuay = ({ trangThai, gio, nut, oEmail, uuDai }) => {
  const khung = document.querySelector("#thanh-vien-thanh-toan");
  const loai = document.querySelector("#loai-khach-tai-quay");
  const hanhDong = document.querySelector("#thao-tac-thanh-vien");
  const traCuu = document.querySelector("#tra-cuu-thanh-vien");
  const thongBao = document.querySelector("#trang-thai-thanh-vien");
  const goiY = document.querySelector("#khach-email-help");
  const nhanEmail = document.querySelector("#khach-email-label");
  let phienBan = 0;
  const daKhoa = () => trangThai.gui || trangThai.maDaTao || trangThai.khongRo;
  trangThai.khoaThanhVien = (khoa) => {
    loai.disabled = khoa;
    traCuu.disabled = khoa;
  };
  function datLai() {
    phienBan++;
    trangThai.maThanhVien = null;
    trangThai.thanhVienBatBuoc = loai.value === "thanh-vien";
    uuDai.datLaiUuDai("");
    oEmail.required = trangThai.thanhVienBatBuoc;
    hanhDong.hidden = !trangThai.thanhVienBatBuoc;
    nhanEmail.textContent = trangThai.thanhVienBatBuoc ? "Email tài khoản thành viên" : "Email khách (không bắt buộc)";
    goiY.textContent = trangThai.thanhVienBatBuoc
      ? "Nhập email khách xác nhận, sau đó tra cứu để áp dụng quyền lợi."
      : "Không tích lũy chi tiêu. Có thể để trống email nhận thông tin đơn.";
    thongBao.textContent = trangThai.thanhVienBatBuoc ? "Chưa xác nhận thành viên." : "";
    traCuu.disabled = false;
    nut.disabled = trangThai.thanhVienBatBuoc;
  }
  loai.addEventListener("change", () => { if (!daKhoa()) datLai(); });
  oEmail.addEventListener("input", () => {
    if (!daKhoa() && trangThai.thanhVienBatBuoc) datLai();
  });
  traCuu.addEventListener("click", async () => {
    if (daKhoa() || !trangThai.thanhVienBatBuoc) return;
    datLai();
    if (!oEmail.reportValidity()) return;
    const lan = ++phienBan;
    const email = oEmail.value.trim();
    trangThai.previewing = true;
    traCuu.disabled = true;
    thongBao.textContent = "Đang tra cứu…";
    try {
      const ketQua = await CineSnackApi.goi("/api/admin/orders/member-preview", {
        method: "POST", body: CineSnack.taoYeuCau(gio, email),
      });
      if (lan !== phienBan || daKhoa()) return;
      if (!/^\d+$/.test(String(ketQua.memberId)) || !ketQua.baoGia || !ketQua.email)
        throw new Error("Phản hồi tra cứu không hợp lệ.");
      oEmail.value = ketQua.email;
      trangThai.maThanhVien = String(ketQua.memberId);
      uuDai.hienUuDai("", ketQua.baoGia);
      thongBao.textContent = "Đã xác nhận " + ketQua.email + " · Hạng " + ketQua.tenHang +
        ". Chi tiêu được tích lũy sau khi thanh toán.";
      nut.disabled = false;
    } catch (loi) {
      if (lan === phienBan && !daKhoa()) {
        trangThai.maThanhVien = null;
        uuDai.datLaiUuDai("");
        nut.disabled = true;
        thongBao.textContent = loi.message + " Hãy tra cứu lại hoặc chọn khách vãng lai.";
      }
    } finally {
      if (lan === phienBan && !daKhoa()) {
        trangThai.previewing = false;
        traCuu.disabled = false;
      }
    }
  });
  oEmail.addEventListener("keydown", (suKien) => {
    if (trangThai.thanhVienBatBuoc && !trangThai.maThanhVien && suKien.key === "Enter") {
      suKien.preventDefault();
      if (!traCuu.disabled) traCuu.click();
    }
  });
  khung.hidden = false;
  datLai();
};
