"use strict";
// Opt-in against the running app and an isolated SQL Server test database.
// This script uses no API fixture, payment callback or mail delivery.
const assert = require("node:assert/strict");
const { randomUUID } = require("node:crypto");
process.env.BASE_URL = process.env.BASE_URL || process.env.CINESNACK_E2E_BASE_URL || "";

const batBuoc = ["BASE_URL", "CINESNACK_E2E_PASSWORD", "CINESNACK_E2E_CUSTOMER_EMAIL",
  "CINESNACK_E2E_STAFF_EMAIL", "CINESNACK_E2E_ADMIN_EMAIL"];
for (const ten of batBuoc) {
  if (!process.env[ten]) throw new Error(`NOT RUN: thiếu biến môi trường ${ten}`);
}
const goc = new URL(process.env.BASE_URL);
assert.ok(["localhost", "127.0.0.1", "[::1]"].includes(goc.hostname), "Chỉ chạy smoke trên app test loopback");
const { chromium } = require("playwright");

(async () => {
  const trinhDuyet = await chromium.launch({ headless: true, executablePath: process.env.TRINH_DUYET ||
    "C:/Program Files (x86)/Microsoft/Edge/Application/msedge.exe" });
  const loiTrang = [], loiMayChu = [], daKiemTra = [];
  const duongDan = path => new URL(path, goc).href;
  async function trangMoi() {
    const phien = await trinhDuyet.newContext();
    const trang = await phien.newPage();
    trang.on("pageerror", loi => loiTrang.push(loi.message));
    trang.on("response", ketQua => {
      if (ketQua.url().startsWith(goc.origin) && ketQua.status() >= 500)
        loiMayChu.push(`${ketQua.status()} ${new URL(ketQua.url()).pathname}`);
    });
    return trang;
  }
  async function mo(trang, path) {
    await trang.goto(duongDan(path), { waitUntil: "networkidle" });
    const khach = trang.locator("#tiep-tuc-khach");
    if (await khach.isVisible()) await khach.click();
  }
  async function gui(trang, path, data) {
    const phanHoiCsrf = await trang.request.get(duongDan("/api/csrf"));
    assert.equal(phanHoiCsrf.status(), 200);
    const csrf = await phanHoiCsrf.json();
    return trang.request.post(duongDan(path), { headers: { [csrf.headerName]: csrf.token }, data });
  }
  async function dangNhap(email, vaiTro, trangDich) {
    const trang = await trangMoi();
    await mo(trang, "/html/authentication.html?next=" + encodeURIComponent(trangDich));
    await trang.locator("#email").fill(email);
    await trang.locator("#mat-khau").fill(process.env.CINESNACK_E2E_PASSWORD);
    await trang.locator("#gui-tai-khoan").click();
    await trang.waitForURL(duongDan("/html/" + trangDich), { waitUntil: "networkidle", timeout: 20000 });
    const phanHoi = await trang.request.get(duongDan("/api/auth/me"));
    assert.equal(phanHoi.status(), 200);
    assert.equal((await phanHoi.json()).role, vaiTro);
    return trang;
  }
  try {
    const khach = await trangMoi();
    await mo(khach, "/html/movies.html");
    const phim = await khach.request.get(duongDan("/api/movies"));
    assert.equal(phim.status(), 200);
    assert.ok((await phim.json()).length > 0, "DB test cần phim demo");
    const bap = await khach.request.get(duongDan("/api/snacks"));
    assert.equal(bap.status(), 200);
    const danhMucBap = await bap.json();
    const sanPham = danhMucBap.products[0], combo = danhMucBap.combos[0];
    assert.ok(sanPham || combo, "DB test cần ít nhất một sản phẩm hoặc combo bán được");
    const gio = { email: "live-smoke@example.test", showTimeId: null, seatIds: [],
      snacks: sanPham ? [{ productId: sanPham.id, quantity: 1 }] : [],
      combos: sanPham ? [] : [{ comboId: combo.id, quantity: 1 }], requestId: randomUUID() };
    const lanDau = await gui(khach, "/api/guest/orders", gio);
    assert.equal(lanDau.status(), 201);
    const don = await lanDau.json();
    const lanLai = await gui(khach, "/api/guest/orders", gio);
    assert.equal(lanLai.status(), 201);
    assert.equal((await lanLai.json()).code, don.code);
    assert.equal((await khach.request.get(duongDan("/api/guest/orders/" + don.code))).status(), 200);
    const khachKhac = await trangMoi();
    assert.equal((await khachKhac.request.get(duongDan("/api/guest/orders/" + don.code))).status(), 403);
    assert.ok([401, 403].includes((await khach.request.get(duongDan("/api/admin/orders"))).status()));
    const huy = await gui(khach, "/api/guest/orders/" + don.code + "/cancel", {});
    assert.equal(huy.status(), 200);
    assert.equal((await huy.json()).status, "HUY");
    daKiemTra.push("Guest: UI phim, catalog thật, tạo/retry cùng đơn, sở hữu theo session, chặn admin, hủy đơn chờ");

    const thanhVien = await dangNhap(process.env.CINESNACK_E2E_CUSTOMER_EMAIL, "KHACH_HANG", "orders.html");
    assert.equal((await thanhVien.request.get(duongDan("/api/orders"))).status(), 200);
    assert.equal((await thanhVien.request.get(duongDan("/api/orders/" + don.code))).status(), 403);
    assert.equal((await thanhVien.request.get(duongDan("/api/admin/orders"))).status(), 403);
    daKiemTra.push("Customer: đăng nhập UI, lịch sử thật, chặn đơn guest và API admin");

    const nhanVien = await dangNhap(process.env.CINESNACK_E2E_STAFF_EMAIL, "NHAN_VIEN", "admin.html");
    await nhanVien.locator("#admin-role").filter({ hasText: "Nhân viên" }).waitFor();
    assert.equal((await nhanVien.request.get(duongDan("/api/admin/orders"))).status(), 200);
    assert.equal((await nhanVien.request.get(duongDan("/api/admin/reports/range?from=2026-01-01&to=2026-01-01"))).status(), 403);
    await mo(nhanVien, "/html/theater.html");
    await nhanVien.locator("#choose-scan").waitFor();
    daKiemTra.push("Staff: đăng nhập UI quầy, tra cứu đơn, màn hình soát vé, chặn báo cáo admin");

    const quanTri = await dangNhap(process.env.CINESNACK_E2E_ADMIN_EMAIL, "QUAN_TRI", "admin.html");
    await quanTri.locator("#admin-role").filter({ hasText: "Quản trị" }).waitFor();
    assert.equal((await quanTri.request.get(duongDan("/api/admin/reports/range?from=2026-01-01&to=2026-01-01"))).status(), 200);
    assert.equal((await quanTri.request.get(duongDan("/api/admin/orders/sepay-review"))).status(), 200);
    daKiemTra.push("Admin: đăng nhập UI quản trị, báo cáo SQL thật, danh sách đối soát");
    assert.deepEqual(loiTrang, [], "Không có pageerror");
    assert.deepEqual(loiMayChu, [], "Không có HTTP 5xx trên UI");
    console.log(JSON.stringify({ status: "PASS", checks: daKiemTra, pageErrors: 0, http5xx: 0 }, null, 2));
  } finally {
    await trinhDuyet.close();
  }
})().catch(loi => { console.error(loi.message); process.exitCode = 1; });
