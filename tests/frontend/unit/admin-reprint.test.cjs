const kiemThu = require("node:test");
const kiemTra = require("node:assert/strict");
const fs = require("node:fs");
const vm = require("node:vm");
const path = require("node:path");

function chuanBi() {
  const nodes = new Map(), goiApi = [];
  let admin = true, dangNhapLieu = false, hopKhac = false, polling;
  let ds = [{ id: 1, code: "VE1", staffId: 3, requestedAt: "2026-12-22T19:00:00", reason: "Mất vé", status: "CHO_DUYET" }];
  function taoPhanTu(the, text = "") {
    return { the, textContent: text, children: [], events: {}, open: false, value: "",
      append(...o) { this.children.push(...o); }, replaceChildren(...o) { this.children = o; },
      addEventListener(ten, fn) { this.events[ten] = fn; },
      showModal() { this.open = true; }, close() { this.open = false; this.events.close?.(); },
      focus() {}, reset() { this.elements.note.value = ""; }, querySelectorAll() { return []; },
    };
  }
  function layPhanTu(id) {
    if (!nodes.has(id)) nodes.set(id, taoPhanTu("div"));
    return nodes.get(id);
  }
  const hop = layPhanTu("duyet-in-lai-hop"), mau = layPhanTu("duyet-in-lai-mau");
  mau.elements = { note: taoPhanTu("textarea") };
  const menu = taoPhanTu("button");
  const document = { hidden: false, activeElement: { matches: () => dangNhapLieu },
    addEventListener() {}, querySelector(q) { return q === "dialog[open]" ? (hop.open || hopKhac ? {} : null) : menu; } };
  const window = { setInterval(fn) { polling = fn; return 1; }, clearInterval() {}, addEventListener() {} };
  const nguCanh = vm.createContext({ window, document, CineSnackApi: { async goi(url, opts) {
    goiApi.push({ url, opts });
    if (opts?.method === "POST") ds = ds.map(yc => ({ ...yc, status: opts.body.approved ? "DA_DUYET_IN_LAI" : "TU_CHOI_IN_LAI" }));
    else return ds;
  } } });
  vm.runInContext(fs.readFileSync(path.join(__dirname, "../../../src/main/resources/UI/assets/js/admin/duyet-in-lai-ve.js"), "utf8"), nguCanh);
  const chucNang = window.CineSnackQuanTri.duyetInLai({ layPhanTu, taoPhanTu, laQuanTri: () => admin,
    button(nhan, fn) { const o = taoPhanTu("button", nhan); o.click = fn; return o; } });
  return { ...chucNang, hop, mau, menu, goiApi, layPhanTu, setAdmin(v) { admin = v; },
    setNhap(v) { dangNhapLieu = v; }, setHopKhac(v) { hopKhac = v; }, setDs(v) { ds = v; }, poll: () => polling?.() };
}

kiemThu("Admin nhìn thấy số chờ duyệt và popup, chỉ gửi quyết định khi có ghi chú", async () => {
  const m = chuanBi();
  await m.taiYeuCau();
  kiemTra.equal(m.menu.textContent, "Duyệt in lại vé (1)");
  kiemTra.equal(m.hop.open, true);
  const suKien = { preventDefault() {}, submitter: { value: "approve" } };
  await m.mau.events.submit(suKien);
  kiemTra.equal(m.goiApi.filter(x => x.opts).length, 0);
  m.mau.elements.note.value = "Đã kiểm tra";
  await m.mau.events.submit(suKien);
  const post = m.goiApi.find(x => x.opts);
  kiemTra.equal(post.url, "/api/staff/tickets/reprint-requests/1/decision");
  kiemTra.equal(post.opts.body.approved, true);
  kiemTra.equal(m.menu.textContent, "Duyệt in lại vé");
  kiemTra.equal(m.hop.open, false);
});

kiemThu("Không chen hộp thoại đang mở; tải lại không mở lặp yêu cầu đã hoãn", async () => {
  const m = chuanBi();
  m.setHopKhac(true);
  await m.taiYeuCau();
  kiemTra.equal(m.hop.open, false);
  m.setHopKhac(false);
  m.setNhap(true);
  await m.taiYeuCau();
  kiemTra.equal(m.hop.open, false);
  m.setNhap(false);
  await m.taiYeuCau();
  kiemTra.equal(m.hop.open, true);
  m.hop.close();
  await m.taiYeuCau();
  kiemTra.equal(m.hop.open, false);
  kiemTra.equal(m.menu.textContent, "Duyệt in lại vé (1)");
});

kiemThu("Nhân viên không khởi chạy polling hoặc gọi API duyệt", async () => {
  const m = chuanBi();
  m.setAdmin(false);
  m.batDauTheoDoi();
  await m.taiYeuCau();
  kiemTra.equal(m.goiApi.length, 0);
});

kiemThu("Yêu cầu mới xuất hiện từ lần tải định kỳ và Admin có thể từ chối", async () => {
  const m = chuanBi();
  m.setDs([]);
  m.batDauTheoDoi();
  await m.taiYeuCau();
  kiemTra.equal(m.hop.open, false);
  m.setDs([{ id: 2, code: "VE2", staffId: 3, reason: "Hết giấy", status: "CHO_DUYET" }]);
  m.poll();
  await m.taiYeuCau();
  kiemTra.equal(m.hop.open, true);
  m.mau.elements.note.value = "Chưa kiểm tra được vé";
  await m.mau.events.submit({ preventDefault() {}, submitter: { value: "reject" } });
  kiemTra.equal(m.goiApi.find(x => x.opts).opts.body.approved, false);
  kiemTra.equal(m.menu.textContent, "Duyệt in lại vé");
});
