const test = require("node:test");
const assert = require("node:assert/strict");
const { chuanBi } = require("./helpers.cjs");

async function loginDefault(m, p, email, next) {
  await m.mo(
    p,
    "authentication.html" + (next ? "?next=" + encodeURIComponent(next) : ""),
  );
  await p.locator("#email").fill(email);
  await p.locator("#mat-khau").fill("MoPhong123!");
  await p.locator("#gui-tai-khoan").click();
  const target = next ??
    (email === "khach@example.test" ? "orders.html" : "admin.html");
  await p.waitForURL(new URL(target, m.goc).href, {
    waitUntil: "domcontentloaded",
    timeout: 15_000,
  });
}
async function csrf(m, p) {
  return (await p.request.get(new URL("/api/csrf", m.goc).href)).json();
}
async function taoDon(m, p, path = "/api/orders", seat = 11) {
  const token = await csrf(m, p);
  const res = await p.request.post(new URL(path, m.goc).href, {
    headers: { [token.headerName]: token.token },
    data: {
      email: "buyer@example.test",
      showTimeId: seat === null ? null : 101,
      seatIds: seat === null ? [] : [seat],
      snacks: [],
      combos: seat === null ? [{ comboId: 21, quantity: 1 }] : [],
    },
  });
  assert.equal(res.status(), 201);
  return res.json();
}

test("Khách đã đăng nhập chỉ xem lịch sử đơn của tài khoản", async (t) => {
  const m = await chuanBi(t), page = await m.trangMoi();
  const guest = await taoDon(m, page, "/api/guest/orders", null);
  await loginDefault(m, page, "khach@example.test");
  const own = await taoDon(m, page, "/api/orders", 12);
  let guestRequests = 0;
  page.on("request", (request) => {
    if (new URL(request.url()).pathname.startsWith("/api/guest/orders")) guestRequests++;
  });
  await m.mo(page, "orders.html?code=" + guest.code + "&guest=1");
  await page.locator("#ma-don").filter({ hasText: own.code }).waitFor();
  assert.equal(await page.locator("#orders-scope").count(), 0);
  assert.equal(await page.locator("#tai-lai-don").count(), 0);
  assert.equal(await page.locator("#danh-sach-don").getByText(guest.code).count(), 0);
  await m.mo(page, "orders.html?code=" + guest.code);
  await page.locator("#don-loi").filter({ hasText: /\S/ }).waitFor();
  assert.equal(await page.locator("#ma-don").count(), 0);
  assert.equal(guestRequests, 0);
  assert.deepEqual(m.loi, []);
});

test("4 role: default login, customer next, styled header and privileged navigation", async (t) => {
  const m = await chuanBi(t);
  for (const [email, role, target] of [
    ["khach@example.test", "User", "orders.html"],
    ["nhanvien@example.test", "Staff", "admin.html"],
    ["admin@example.test", "Admin", "admin.html"],
  ]) {
    const p = await m.trangMoi();
    await loginDefault(m, p, email);
    assert.ok(p.url().endsWith(target), `${role} must enter ${target}`);
    if (role !== "User") {
      await p
        .locator("#admin-role")
        .filter({
          hasText: role === "Admin" ? "Quản trị viên" : "Nhân viên quầy",
        })
        .waitFor({ timeout: 5000 });
      assert.equal(await p.locator('[data-muc="don"]').isVisible(), true);
      await p.locator('[data-muc="don"]').click();
      assert.equal(
        await p.locator('[data-loc-don="DA_THANH_TOAN"]').isVisible(),
        true,
      );
      assert.equal(
        await p.locator('[data-muc="phim"]').isVisible(),
        role === "Admin",
      );
      assert.equal(
        await p.locator('[data-muc="suat"]').isVisible(),
        role === "Admin",
      );
      assert.equal(await p.locator('[data-muc="ghe"]').count(), 0);
      const logoutStyle = await p
        .locator("#admin-logout")
        .evaluate((button) => {
          const style = getComputedStyle(button);
          return {
            border: parseFloat(style.borderTopWidth),
            height: button.offsetHeight,
          };
        });
      assert.ok(
        logoutStyle.border >= 1,
        "Logout must have a visible button border",
      );
      assert.ok(
        logoutStyle.height >= 44,
        "Logout must have an accessible touch target",
      );
      await p.locator("#admin-logout").click();
      await p.waitForURL("**/index.html", { timeout: 5000 });
      assert.equal(
        (await p.request.get(new URL("/api/auth/me", m.goc).href)).status(),
        401,
      );
    }
    await m.mo(p, "index.html");
    await p
      .locator(".account-actions .account-button")
      .first()
      .waitFor({ timeout: 5000 });
    assert.equal(
      await p
        .locator(
          ".account-actions > a:not(.account-button), .account-actions > button:not(.account-button)",
        )
        .count(),
      0,
    );
  }
  const customer = await m.trangMoi();
  await loginDefault(m, customer, "khach@example.test", "checkout.html");
  assert.ok(customer.url().endsWith("checkout.html"));
  assert.deepEqual(m.loi, []);
});

test("Guest checkout requires email; own-session orders/invoices, cross-session denied; staff queue has both buyers", async (t) => {
  const m = await chuanBi(t),
    guest = await m.trangMoi(),
    other = await m.trangMoi(),
    staff = await m.trangMoi();
  await m.mo(guest, "booking.html?phim=1");
  await guest.locator('#chon-gio label:has(input[value="101"])').click();
  await guest.locator('[data-ghe-id="11"]').click();
  await guest.locator("#tiep-dat-ve").click();
  await guest.waitForURL("**/checkout.html");
  await guest.locator("#mau-dong-y").check();
  await guest.locator("#thanh-toan-bieu-mau button[type=submit]").click();
  assert.equal(
    m.orders.size,
    0,
    "Browser required email must prevent guest creation",
  );
  await guest.locator("#khach-email").fill("guest@example.test");
  let sent;
  guest.on("request", (r) => {
    if (
      r.method() === "POST" &&
      new URL(r.url()).pathname === "/api/guest/orders"
    )
      sent = r.postDataJSON();
  });
  await guest.locator("#thanh-toan-bieu-mau button[type=submit]").click();
  await guest.locator("#checkout-order-link").click();
  await guest.waitForURL("**/orders.html?code=*", { timeout: 5000 });
  await guest.locator("#ma-don").waitFor({ timeout: 5000 });
  const code = await guest.locator("#ma-don").textContent();
  assert.deepEqual(sent.seatIds, [11]);
  assert.equal(sent.userId, undefined);
  assert.equal(m.orders.get(code).order.userId, null);
  assert.match(
    await guest.locator(".order-show").textContent(),
    /Chuyến phiêu lưu CineSnack/,
  );
  assert.match(await guest.locator(".order-show").textContent(), /Phòng 01/);
  assert.match(await guest.locator(".order-show").textContent(), /Ghế A1/);
  assert.equal(await guest.locator("#cash-form").count(), 0);
  await csrf(m, other);
  for (const suffix of ["", "/invoices"]) {
    const res = await other.request.get(
      new URL(`/api/guest/orders/${code}${suffix}`, m.goc).href,
    );
    assert.equal(
      res.status(),
      403,
      "Another browser cannot access guest order using known code",
    );
  }
  const otherToken = await csrf(m, other);
  const forbiddenCancel = await other.request.post(
    new URL(`/api/guest/orders/${code}/cancel`, m.goc).href,
    { headers: { [otherToken.headerName]: otherToken.token } },
  );
  assert.equal(forbiddenCancel.status(), 403);
  await m.dangNhap(other, "khach@example.test");
  const userOrder = await taoDon(m, other, "/api/orders", 12);
  await loginDefault(m, staff, "nhanvien@example.test");
  await staff.locator(`[data-don="${code}"]`).first().waitFor();
  await staff.locator(`[data-don="${userOrder.code}"]`).first().waitFor();
  await staff.locator(`[data-don="${code}"]`).first().click();
  await staff.locator("#tien-khach-dua").fill("100000");
  await staff.locator("#nhan-tien").click();
  await staff
    .locator("#trang-thai-don")
    .filter({ hasText: "Đã thanh toán" })
    .waitFor();
  await guest.locator("#danh-sach-don button").filter({ hasText: code }).click();
  await guest.locator("#hoa-don article").waitFor({ timeout: 5000 });
  assert.equal(await guest.locator("#huy-don").isEnabled(), false);
  const second = await taoDon(m, guest, "/api/guest/orders", 13);
  const ownToken = await csrf(m, guest);
  const canceled = await guest.request.post(
    new URL(`/api/guest/orders/${second.code}/cancel`, m.goc).href,
    { headers: { [ownToken.headerName]: ownToken.token } },
  );
  assert.equal(canceled.status(), 200);
  assert.equal((await canceled.json()).status, "HUY");
  assert.deepEqual(m.loi, []);
});

test("Admin movie/show CRUD through forms; staff API cannot mutate, no seat map editor", async (t) => {
  const m = await chuanBi(t),
    admin = await m.trangMoi(),
    staff = await m.trangMoi();
  admin.on("dialog", (d) => d.accept());
  await loginDefault(m, admin, "admin@example.test");
  await admin.locator('[data-muc="phim"]').click();
  await admin.locator("#them-phim").click();
  const form = admin.locator("#phim-form");
  for (const [name, value] of Object.entries({
    name: "Phim mới <script>bad()</script>",
    genre: "Hành động",
    duration: "95",
  }))
    await form.locator(`[name="${name}"]`).fill(value);
  await form.locator('[name="ageRating"]').selectOption("T13");
  await form.locator('[name="format"]').selectOption("2D");
  await form.locator('[name="status"]').selectOption("DANG_CHIEU");
  await form.locator('button[type="submit"]').click();
  await admin.locator('[data-edit-movie="2"]').waitFor({ timeout: 5000 });
  await admin.locator('[data-edit-movie="2"]').click();
  await form.locator('[name="name"]').fill("Phim đã sửa");
  await form.locator('button[type="submit"]').click();
  await admin
    .locator("#quan-tri-phim")
    .filter({ hasText: "Phim đã sửa" })
    .waitFor();
  await admin.locator('[data-muc="suat"]').click();
  await admin.getByRole("button", { name: "Danh sách", exact: true }).click();
  await admin.route("**/api/admin/showtimes/availability?*", route => {
    const date = new URL(route.request().url()).searchParams.get("date");
    return route.fulfill({ json: [{ somNhat: date + "T09:00", muonNhat: date + "T20:00" }] });
  });
  await admin.route("**/api/admin/showtimes/batch", async route => {
    const [suat] = route.request().postDataJSON().dsSuat;
    const url = new URL(route.request().url());
    url.pathname = "/api/admin/showtimes";
    const response = await route.fetch({ url: url.href, postData: suat });
    await route.fulfill({ status: response.status(), json: [await response.json()] });
  });
  await admin.locator("#them-suat").click();
  const formThem = admin.locator("#nhieu-suat-form");
  await formThem.locator("#nhieu-suat-phim").selectOption("2");
  await formThem.locator('[data-truong="phong"]').selectOption("1");
  const ngayChieu = new Date(Date.now() + 86400000).toISOString().slice(0, 10);
  await formThem.locator('[data-truong="ngay"]').fill(ngayChieu);
  await formThem.locator('[data-truong="gio"]').selectOption(ngayChieu + "T09:00:00");
  const taoSuat = admin.waitForRequest("**/api/admin/showtimes/batch");
  await formThem.getByRole("button", { name: "Lưu suất chiếu", exact: true }).click();
  const [noiDungSuat] = (await taoSuat).postDataJSON().dsSuat;
  assert.equal(noiDungSuat.pricingMode, "POLICY");
  assert.equal(noiDungSuat.status, "SAP_CHIEU");
  assert.equal(noiDungSuat.price, undefined);
  await admin.locator('[data-edit-show="102"]').waitFor({ timeout: 5000 });
  await admin.locator('[data-edit-show="102"]').click();
  const show = admin.locator("#suat-form");
  await show.locator('[name="status"]').selectOption("HUY");
  await show.locator('button[type="submit"]').click();
  await admin.locator('[data-delete-show="102"]').click();
  await admin.locator("#confirm-delete").click();
  await admin
    .locator('[data-edit-show="102"]')
    .waitFor({ state: "detached", timeout: 5000 });
  await admin.locator('[data-muc="phim"]').click();
  await admin.locator('[data-delete-movie="2"]').click();
  await admin.locator("#confirm-delete").click();
  await admin
    .locator('[data-edit-movie="2"]')
    .waitFor({ state: "detached", timeout: 5000 });
  await loginDefault(m, staff, "nhanvien@example.test");
  const token = await csrf(m, staff);
  for (const resource of ["movies", "showtimes"])
    for (const method of ["POST", "PUT", "DELETE"]) {
      const response = await staff.request.fetch(
        new URL(`/api/admin/${resource}${method === "POST" ? "" : "/1"}`, m.goc)
          .href,
        {
          method,
          headers: { [token.headerName]: token.token },
          ...(method === "DELETE" ? {} : { data: {} }),
        },
      );
      assert.equal(response.status(), 403);
    }
  assert.equal(await admin.locator('[data-muc="ghe"]').count(), 0);
  assert.deepEqual(m.loi, []);
});

test("Staff tìm mã đơn Guest ở ngoài trang hiện tại bằng truy vấn toàn rạp", async (t) => {
  const m = await chuanBi(t),
    guest = await m.trangMoi(),
    staff = await m.trangMoi();
  const oldOrder = await taoDon(m, guest, "/api/guest/orders", null);
  await m.dangNhap(staff, "nhanvien@example.test", "admin.html");
  for (let i = 0; i < 21; i++) await taoDon(m, staff, "/api/orders", null);
  await m.mo(staff, "admin.html");
  await staff.locator("#quan-tri-don tr").first().waitFor();
  assert.equal(await staff.locator(`[data-don="${oldOrder.code}"]`).count(), 0);
  await staff.locator('[data-muc="don"]').click();
  await staff.locator("#quan-tri-don-tim").fill(oldOrder.code);
  await staff
    .locator(`#quan-tri-don [data-don="${oldOrder.code}"]`)
    .waitFor({ timeout: 5000 });
  assert.deepEqual(m.loi, []);
});
