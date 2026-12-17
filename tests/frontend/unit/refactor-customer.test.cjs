const test = require("node:test");
const assert = require("node:assert/strict");
const fs = require("node:fs");
const path = require("node:path");
const vm = require("node:vm");

function taoPhanTu() {
  const listeners = {};
  const attributes = {};
  return {
    listeners, children: [], dataset: {}, value: "", textContent: "", hidden: false,
    classList: { add() {}, toggle() {} },
    addEventListener(type, callback) { listeners[type] = callback; },
    append(...children) { this.children.push(...children); },
    replaceChildren(...children) { this.children = children; },
    setAttribute(key, value) { attributes[key] = value; },
    getAttribute(key) { return attributes[key]; },
    removeAttribute(key) { delete attributes[key]; },
    querySelectorAll() { return []; },
    contains() { return false; },
    focus() {}, reportValidity() { return true; },
  };
}
function chuanBi(files, extra = {}) {
  const nodes = new Map();
  const o = id => {
    if (!nodes.has(id)) nodes.set(id, taoPhanTu());
    return nodes.get(id);
  };
  const context = vm.createContext({
    console, URLSearchParams, location: {}, history: { replaceState() {} },
    sessionStorage: { getItem() { return null; }, setItem() {}, removeItem() {} },
    document: {
      getElementById: o, querySelector: o, createElement: taoPhanTu,
      addEventListener(type, callback) { o("document").addEventListener(type, callback); },
    },
    addEventListener(type, callback) { o("window").addEventListener(type, callback); },
    CineSnack: { dinhDangTien: String, gioSuat: String, gioHopLe: () => true },
    ...extra,
  });
  context.window = context;
  for (const file of files)
    vm.runInContext(fs.readFileSync(path.join(__dirname, "../../../src/main/resources/UI/assets/js", file), "utf8"), context);
  return { context, o };
}
const taoHenPhanHoi = () => {
  let resolve, reject;
  const promise = new Promise((yes, no) => { resolve = yes; reject = no; });
  return { promise, resolve, reject };
};

test("booking shares generation across seat requests and selects Couple seats together", async () => {
  const requests = [];
  const { context, o } = chuanBi(["booking/booking-state.js", "booking/booking-seats.js"], {
    CineSnackApi: { goi() { const request = taoHenPhanHoi(); requests.push(request); return request.promise; } },
  });
  const state = context.CineSnackBooking.taoTrangThai();
  const seats = context.CineSnackBooking.taoGhe({ state, o, loi() {}, worker: false, viewOnly: false, capNhat() {} });
  const first = seats.chonSuat({ id: 1 });
  const second = seats.chonSuat({ id: 2 });
  const pair = [
    { id: 20, code: "A1", type: "COUPLE", partnerId: 21, available: true, price: 50000 },
    { id: 21, code: "A2", type: "COUPLE", partnerId: 20, available: true, price: 50000 },
  ];
  requests[1].resolve(pair);
  await second;
  requests[0].resolve([{ id: 10, code: "A1", available: true }]);
  await first;
  assert.equal(state.g.maSuatChieu, 2);
  assert.equal(state.ghe, pair);
  assert.equal(state.dangTai, false);
  const button = o("hang-ghe").children[0].children[1];
  button.listeners.click();
  assert.deepEqual(Array.from(state.g.ghe, s => s.id), [20, 21]);
  button.listeners.click();
  assert.equal(state.g.ghe.length, 0);
  state.g.ghe = Array.from({ length: 9 }, (_, id) => ({ id }));
  button.listeners.click();
  assert.equal(state.g.ghe.length, 9);
  assert.equal(o("ghe-loi").textContent, "Tối đa 10 ghế mỗi đơn.");
});

test("booking summary shows selected seats after local state rename", () => {
  const { context, o } = chuanBi(["booking/booking-state.js"]);
  context.CineSnack.hienTomTat = () => {};
  context.CineSnack.tinhTien = () => ({ tong: 50000 });
  const trangThai = context.CineSnackBooking.taoTrangThai();
  trangThai.g.phim = { name: "Phim" };
  trangThai.g.ghe = [{ id: 1 }];
  trangThai.g.suat = { roomName: "Phòng 1" };
  trangThai.dangTai = false;
  o("chon-phim").value = "1";
  context.CineSnackBooking.taoTomTat({ state: trangThai, o, viewOnly: false }).capNhat();
  assert.equal(o("di-dong-so-ghe").textContent, "1 ghế đã chọn");
});

test("checkout prevents concurrent submission and blocks retry after unknown network result", async () => {
  const response = taoHenPhanHoi();
  let calls = 0;
  const { context } = chuanBi(["checkout/checkout-payment.js"], {
    CineSnackApi: { goi() { calls++; return response.promise; } },
  });
  context.CineSnack.taoYeuCau = () => ({ seatIds: [1] });
  const state = { gui: false, previewing: false, khongRo: false, appliedCode: "" };
  const form = taoPhanTu(), nut = taoPhanTu(), email = taoPhanTu(), loi = taoPhanTu();
  email.value = "guest@example.com";
  const payment = context.CineSnackCheckout.taoThanhToan({
    state, g: {}, loi, form, nut, email, voucher: taoPhanTu(), codeInput: taoPhanTu(),
    status: taoPhanTu(), openQr: taoPhanTu(), watchDeadline() {}, hienQr() {},
  });
  payment.ganSuKien();
  const first = form.listeners.submit({ preventDefault() {} });
  await form.listeners.submit({ preventDefault() {} });
  assert.equal(calls, 1);
  response.reject(new Error("Network error"));
  await first;
  assert.equal(state.khongRo, true);
  assert.equal(nut.disabled, true);
  assert.equal(email.readOnly, true);
  await form.listeners.submit({ preventDefault() {} });
  assert.equal(calls, 1);
});

test("discount ignores a late preview when email invalidates its generation", async () => {
  const response = taoHenPhanHoi();
  const { context } = chuanBi(["checkout/checkout-discount.js"], {
    CineSnackApi: { goi: () => response.promise },
  });
  context.CineSnack.tinhTien = () => ({ tong: 100000 });
  const state = { appliedCode: "", previewVersion: 0, previewing: false };
  const email = taoPhanTu(), apply = taoPhanTu(), codeInput = taoPhanTu(), status = taoPhanTu(), nut = taoPhanTu();
  codeInput.value = "SAVE";
  context.CineSnackCheckout.taoUuDai({
    state, g: {}, nut, email, voucher: taoPhanTu(), codeInput, apply, remove: taoPhanTu(),
    status, hienNutThanhToan() {}, orderBody: () => ({}),
  });
  const pending = apply.listeners.click();
  email.listeners.input();
  response.resolve({ subtotal: 100000, discount: 10000, total: 90000 });
  await pending;
  assert.equal(state.appliedCode, "");
  assert.equal(state.previewing, false);
  assert.equal(nut.disabled, false);
  assert.equal(status.textContent, "Email đã thay đổi. Hãy áp dụng lại mã.");
});

test("member preview uses server discount while keeping the order request contract", async () => {
  const yeuCau = [];
  const { context, o } = chuanBi(["checkout/checkout-discount.js"], {
    CineSnackApi: { goi: async (duongDan, tuyChon) => {
      yeuCau.push({ duongDan, tuyChon });
      return { subtotal: 100000, discount: 10000, total: 90000,
        nguonUuDai: "THANH_VIEN", hangThanhVien: "VANG" };
    } },
  });
  context.CineSnack.tinhTien = () => ({ tong: 100000 });
  const trangThai = { user: { role: "KHACH_HANG" }, appliedCode: "", previewVersion: 0, previewing: false };
  const nut = taoPhanTu();
  const uuDai = context.CineSnackCheckout.taoUuDai({
    state: trangThai, g: {}, nut, email: taoPhanTu(), voucher: taoPhanTu(),
    codeInput: taoPhanTu(), apply: taoPhanTu(), remove: taoPhanTu(), status: taoPhanTu(),
    hienNutThanhToan() {}, orderBody: ma => ({ discountCode: ma }),
  });
  await uuDai.lamMoiUuDaiThanhVien();
  assert.equal(yeuCau.length, 1);
  assert.equal(yeuCau[0].duongDan, "/api/discounts/preview");
  assert.equal(yeuCau[0].tuyChon.body.discountCode, "");
  assert.equal(o("#tom-tat-tong").textContent, "90000");
  assert.match(o("#discount-source").textContent, /thành viên VANG/);
  assert.equal(trangThai.previewing, false);
});

test("member notifications show unread count and mark a message read", async () => {
  const khungTaiKhoan = taoPhanTu();
  const cacYeuCau = [];
  let daDoc = false;
  const taiLieu = {
    querySelector: () => khungTaiKhoan,
    querySelectorAll: boChon => boChon === ".account-actions" ? [khungTaiKhoan] : [],
    createElement: () => taoPhanTu(),
    addEventListener() {},
  };
  const { context } = chuanBi(["account-header.js"], {
    document: taiLieu, location: { pathname: "/html/index.html", search: "" },
    sessionStorage: { getItem: () => null, setItem() {} },
    setInterval() {},
    CineSnackApi: {
      taiKhoan: async () => ({ role: "KHACH_HANG", email: "member@example.test" }),
      goi: async (duongDan, tuyChon) => {
        cacYeuCau.push({ duongDan, tuyChon });
        if (duongDan === "/api/membership/me")
          return { maHang: "VANG", phanTramGiam: 10, tongChiTieu: 500000 };
        if (duongDan.endsWith("/read")) { daDoc = true; return {}; }
        return [{ maGiamGia: "SAVE", tieuDe: "Khuyến mãi", daDoc,
          loaiGiam: "PHAN_TRAM", giaTri: 10, donToiThieu: 0,
          giamToiDa: null, ketThuc: "2026-12-31T23:59:59" }];
      },
    },
    CineSnack: { dinhDangTien: String, dinhDangSuat: String },
  });
  await context.CineSnackAccountHeader.khoiTao();
  await new Promise(setImmediate);
  const thongBao = khungTaiKhoan.children[1];
  const huyHieu = thongBao.children[0].children[0];
  assert.equal(huyHieu.textContent, "1");
  const danhDau = thongBao.children[1].children[2].children[0].children[4];
  await danhDau.listeners.click();
  assert.equal(huyHieu.hidden, true);
  assert.equal(cacYeuCau.at(-2).duongDan, "/api/notifications/SAVE/read");
  assert.equal(cacYeuCau.at(-2).tuyChon.method, "POST");
});

test("QR lifecycle refreshes on visible and stops deadline on pagehide", () => {
  let stopped = 0, refreshed = 0;
  const { context, o } = chuanBi(["checkout/checkout-qr-dialog.js"], {
    CineSnackDeadline: { start: () => ({ stop() { stopped++; }, refresh() { refreshed++; } }) },
  });
  const qr = context.CineSnackCheckout.taoHopQr({
    state: {}, g: {}, loi: taoPhanTu(), email: taoPhanTu(), qrDialog: taoPhanTu(),
    openQr: taoPhanTu(), downloadQr: taoPhanTu(), qrStatus: taoPhanTu(),
  });
  qr.theoDoiHan("expiry", "server", 0);
  o("document").listeners.visibilitychange();
  o("window").listeners.pagehide();
  assert.equal(refreshed, 1);
  assert.equal(stopped, 1);
});
