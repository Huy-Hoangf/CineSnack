const test = require("node:test");
const assert = require("node:assert/strict");
const { chuanBi } = require("./helpers.cjs");

test("report upgrade bypasses the old cached admin script and opens the workspace after reload", async t => {
  const app = await chuanBi(t), page = await app.trangMoi();
  let oldScriptRequested = false;
  await page.route("**/assets/js/admin.js?v=5", route => {
    oldScriptRequested = true;
    return route.fulfill({
      contentType: "text/javascript",
      body: 'document.getElementById("baocao-form").elements.namedItem("date").value = "2026-11-19";',
    });
  });
  await app.dangNhap(page, "admin@example.test", "admin.html");
  await page.locator("#admin-workspace").waitFor();
  await page.reload();
  await page.locator("#admin-workspace").waitFor();
  assert.equal(oldScriptRequested, false);
  assert.deepEqual(app.loi, []);
});

test("admin has no public-home or schedule link and homepage redirects to workspace", async (t) => {
  const app = await chuanBi(t);
  const page = await app.trangMoi();
  await app.dangNhap(page, "admin@example.test", "index.html");
  await page.locator("#admin-workspace").waitFor();
  assert.match(page.url(), /admin\.html$/);
  assert.equal(await page.locator('.workspace-sidebar a[href="booking.html"]').isVisible(), false);
  assert.equal(await page.locator(".workspace-back").count(), 0);
  await app.mo(page, "index.html");
  await page.waitForURL("**/admin.html");
  assert.deepEqual(app.loi, []);
});

test("staff cannot open homepage but retains schedule viewing and counter sale links", async (t) => {
  const app = await chuanBi(t);
  const page = await app.trangMoi();
  await app.dangNhap(page, "nhanvien@example.test", "admin.html");
  await page.locator("#admin-workspace").waitFor();
  assert.equal(await page.locator('.workspace-sidebar a[href="booking.html"]').isVisible(), true);
  assert.equal(await page.locator('a[href="booking.html?mode=counter"]').isVisible(), true);
  assert.equal(await page.locator(".workspace-back").count(), 0);
  await app.mo(page, "index.html");
  await page.waitForURL("**/admin.html");
  await page.locator('a[href="booking.html?mode=counter"]').click();
  await page.locator("#chon-phim").selectOption("1");
  await page.locator("#chon-gio label").first().click();
  await page.locator('[data-ghe-id="11"]').click();
  await page.locator("#tiep-dat-ve").click();
  await page.waitForURL("**/checkout.html?mode=counter");
  await page.locator("#checkout-payment-title").filter({ hasText: "Tạo đơn tại quầy" }).waitFor();
  assert.deepEqual(app.loi, []);
});
test("mobile workspace opens the authorized menu and fits the daily report", async t => {
  const app = await chuanBi(t), page = await app.trangMoi();
  await page.setViewportSize({ width: 375, height: 812 });
  await page.route("**/api/admin/reports/upcoming", route => route.fulfill({ json:
    Array.from({ length: 7 }, (_, i) => ({
      date: "2026-11-" + (20 + i), orders: 1, totalRevenue: 200000,
    })),
  }));
  await page.route("**/api/admin/reports/range?*", route => route.fulfill({ json: [{ date: "2026-11-19",
    orders: 27, tickets: 41, snacks: 33, ticketRevenue: 3100000,
    snackRevenue: 1400000, discountTotal: 500000, totalRevenue: 4000000,
  }] }));
  await app.dangNhap(page, "admin@example.test", "admin.html");
  const menu = page.locator("#ops-menu");
  await menu.click();
  await page.locator("[data-muc=baocao]").click();
  await page.locator("#baocao-result article").first().waitFor();
  const upcoming = page.locator("#upcoming-revenue");
  await upcoming.locator("summary").click();
  await upcoming.locator("tbody tr").last().waitFor({ timeout: 3000 });
  assert.equal(await upcoming.locator("tbody tr").count(), 7);
  assert.match(await upcoming.innerText(), /1\.400\.000/);
  await page.locator('[data-report-days="1"]').click();
  await page.locator("#baocao-result article").first().waitFor();
  assert.equal(await upcoming.locator("tbody tr").count(), 7);
  assert.equal(await menu.getAttribute("aria-expanded"), "false");
  assert.match(await page.locator("#baocao-result article").first().innerText(), /Tiền đã thu sau giảm/);
  assert.match(await page.locator("#baocao-result").innerText(), /Tiền đã hoàn/);
  assert.match(await page.locator("#baocao-result").innerText(), /Doanh thu thuần/);
  const report = page.locator("#baocao-result");
  assert.match(await report.locator(".report-day-detail").innerText(), /Tiền giảm 500\.000.*Thực thu 4\.000\.000/);
  assert.equal(await report.locator(".report-segment.tickets").evaluate(el => parseFloat(el.style.height).toFixed(1)), "68.9");
  assert.equal(await report.locator(".report-composition .tickets").evaluate(el => parseFloat(el.style.width).toFixed(1)), "68.9");
  assert.equal(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth), true);
  await page.setViewportSize({ width: 1440, height: 900 });
  assert.equal(await page.locator("#ops-navigation").isVisible(), true);
});
