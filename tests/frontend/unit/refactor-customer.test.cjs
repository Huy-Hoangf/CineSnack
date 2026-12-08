const test = require("node:test");
const assert = require("node:assert/strict");
const fs = require("node:fs");
const path = require("node:path");
const vm = require("node:vm");

function element() {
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
    focus() {}, reportValidity() { return true; },
  };
}
function setup(files, extra = {}) {
  const nodes = new Map();
  const o = id => {
    if (!nodes.has(id)) nodes.set(id, element());
    return nodes.get(id);
  };
  const context = vm.createContext({
    console, URLSearchParams, location: {}, history: { replaceState() {} },
    sessionStorage: { removeItem() {} },
    document: {
      getElementById: o, querySelector: o, createElement: element,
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
const deferred = () => {
  let resolve, reject;
  const promise = new Promise((yes, no) => { resolve = yes; reject = no; });
  return { promise, resolve, reject };
};

test("booking shares generation across seat requests and selects Couple seats together", async () => {
  const requests = [];
  const { context, o } = setup(["booking/booking-state.js", "booking/booking-seats.js"], {
    CineSnackApi: { goi() { const request = deferred(); requests.push(request); return request.promise; } },
  });
  const state = context.CineSnackBooking.createState();
  const seats = context.CineSnackBooking.createSeats({ state, o, loi() {}, worker: false, viewOnly: false, capNhat() {} });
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

test("checkout prevents concurrent submission and blocks retry after unknown network result", async () => {
  const response = deferred();
  let calls = 0;
  const { context } = setup(["checkout/checkout-payment.js"], {
    CineSnackApi: { goi() { calls++; return response.promise; } },
  });
  context.CineSnack.taoYeuCau = () => ({ seatIds: [1] });
  const state = { gui: false, previewing: false, khongRo: false, appliedCode: "" };
  const form = element(), nut = element(), email = element(), loi = element();
  email.value = "guest@example.com";
  const payment = context.CineSnackCheckout.createPayment({
    state, g: {}, loi, form, nut, email, voucher: element(), codeInput: element(),
    status: element(), openQr: element(), watchDeadline() {}, hienQr() {},
  });
  payment.attach();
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
  const response = deferred();
  const { context } = setup(["checkout/checkout-discount.js"], {
    CineSnackApi: { goi: () => response.promise },
  });
  context.CineSnack.tinhTien = () => ({ tong: 100000 });
  const state = { appliedCode: "", previewVersion: 0, previewing: false };
  const email = element(), apply = element(), codeInput = element(), status = element(), nut = element();
  codeInput.value = "SAVE";
  context.CineSnackCheckout.createDiscount({
    state, g: {}, nut, email, voucher: element(), codeInput, apply, remove: element(),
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

test("QR lifecycle refreshes on visible and stops deadline on pagehide", () => {
  let stopped = 0, refreshed = 0;
  const { context, o } = setup(["checkout/checkout-qr-dialog.js"], {
    CineSnackDeadline: { start: () => ({ stop() { stopped++; }, refresh() { refreshed++; } }) },
  });
  const qr = context.CineSnackCheckout.createQrDialog({
    state: {}, g: {}, loi: element(), email: element(), qrDialog: element(),
    openQr: element(), downloadQr: element(), qrStatus: element(),
  });
  qr.watchDeadline("expiry", "server", 0);
  o("document").listeners.visibilitychange();
  o("window").listeners.pagehide();
  assert.equal(refreshed, 1);
  assert.equal(stopped, 1);
});
