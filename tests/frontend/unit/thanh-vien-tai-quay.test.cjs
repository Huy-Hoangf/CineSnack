const kiemThu = require("node:test");
const kiemTra = require("node:assert/strict");
const fs = require("node:fs");
const vm = require("node:vm");
const path = require("node:path");

kiemThu("Tra cứu thành viên tại quầy loại phản hồi cũ, gửi ID đã xác nhận và cho phép khách vãng lai", async () => {
  const cacNut = new Map();
  const lay = (id) => {
    if (!cacNut.has(id)) cacNut.set(id, {
      value: "", textContent: "", disabled: false,
      addEventListener(ten, ham) { this[ten] = ham; },
      reportValidity() { return Boolean(this.value); },
    });
    return cacNut.get(id);
  };
  const trangThai = { user: { role: "NHAN_VIEN", id: 2 } };
  const oEmail = lay("#khach-email"), nut = lay("submit");
  const loai = lay("#loai-khach-tai-quay"), traCuu = lay("#tra-cuu-thanh-vien");
  const baoGia = [];
  let hoanTat;
  const nguCanh = vm.createContext({
    document: { querySelector: lay },
    CineSnack: { taoYeuCau: (_, email) => ({ email }) },
    CineSnackApi: { goi: (_, { body }) => new Promise(resolve => {
      hoanTat = () => resolve({ memberId: "123", email: body.email, tenHang: "Bạc", baoGia: { total: 97000 } });
    }) },
  });
  nguCanh.window = nguCanh;
  for (const tep of ["thanh-toan-thanh-vien.js", "xu-ly-thanh-toan.js"])
    vm.runInContext(fs.readFileSync(path.join(__dirname,
      "../../../src/main/resources/UI/assets/js/checkout", tep), "utf8"), nguCanh);
  const checkout = nguCanh.CineSnackThanhToan;
  loai.value = "vang-lai";
  checkout.ganThanhVienTaiQuay({
    trangThai, gio: {}, nut, oEmail, uuDai: {
      datLaiUuDai() { trangThai.previewing = false; nut.disabled = false; },
      hienUuDai(_, gia) { baoGia.push(gia.total); },
    },
  });
  const thanhToan = checkout.taoThanhToan({ state: trangThai, g: {}, email: oEmail });
  kiemTra.equal(nut.disabled, false);
  loai.value = "thanh-vien"; loai.change();
  kiemTra.equal(nut.disabled, true);
  oEmail.value = "cu@example.test"; oEmail.input();
  const cu = traCuu.click();
  oEmail.value = "moi@example.test"; oEmail.input();
  hoanTat(); await cu;
  kiemTra.equal(trangThai.maThanhVien, null);
  kiemTra.deepEqual(baoGia, []);
  kiemTra.equal(nut.disabled, true);
  const moi = traCuu.click(); hoanTat(); await moi;
  kiemTra.equal(nut.disabled, false);
  kiemTra.equal(thanhToan.taoNoiDungDon("").memberId, "123");
  kiemTra.equal(thanhToan.taoNoiDungDon("").email, "moi@example.test");
  kiemTra.deepEqual(baoGia, [97000]);
  loai.value = "vang-lai"; loai.change();
  kiemTra.equal(nut.disabled, false);
  kiemTra.equal(thanhToan.taoNoiDungDon("").memberId, undefined);
});
