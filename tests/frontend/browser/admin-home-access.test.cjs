const kiemThu = require("node:test");
const kiemTra = require("node:assert/strict");
const { chuanBi } = require("./helpers.cjs");
kiemThu(
  "report upgrade bypasses the old cached admin script and opens the workspace after reload",
  async (t) => {
    const ungDungTest = await chuanBi(t),
      trang = await ungDungTest.trangMoi();
    let oldScriptRequested = false;
    await trang.route("**/assets/js/admin.js?v=5", (route) => {
      oldScriptRequested = true;
      return route.fulfill({
        contentType: "text/javascript",
        body: 'document.getElementById("baocao-form").elements.namedItem("date").value = "2026-11-19";',
      });
    });
    await ungDungTest.dangNhap(trang, "admin@example.test", "admin.html");
    await trang.locator("#admin-workspace").waitFor();
    await trang.reload();
    await trang.locator("#admin-workspace").waitFor();
    kiemTra.equal(oldScriptRequested, false);
    kiemTra.deepEqual(ungDungTest.loi, []);
  },
);
kiemThu(
  "admin has no public-home or schedule link and homepage redirects to workspace",
  async (t) => {
    const ungDungTest = await chuanBi(t);
    const trang = await ungDungTest.trangMoi();
    await ungDungTest.dangNhap(trang, "admin@example.test", "index.html");
    await trang.locator("#admin-workspace").waitFor();
    kiemTra.match(trang.url(), /admin\.html$/);
    kiemTra.equal(
      await trang.locator('.workspace-sidebar a[href="booking.html"]').isVisible(),
      false,
    );
    kiemTra.equal(await trang.locator(".workspace-back").count(), 0);
    await ungDungTest.mo(trang, "index.html");
    await trang.waitForURL("**/admin.html");
    kiemTra.deepEqual(ungDungTest.loi, []);
  },
);
kiemThu(
  "staff cannot open homepage but retains schedule viewing and counter sale links",
  async (t) => {
    const ungDungTest = await chuanBi(t);
    const trang = await ungDungTest.trangMoi();
    await ungDungTest.dangNhap(trang, "nhanvien@example.test", "admin.html");
    await trang.locator("#admin-workspace").waitFor();
    kiemTra.equal(
      await trang.locator('.workspace-sidebar a[href="booking.html"]').isVisible(),
      true,
    );
    kiemTra.equal(await trang.locator('a[href="booking.html?mode=counter"]').isVisible(), true);
    kiemTra.equal(await trang.locator(".workspace-back").count(), 0);
    await ungDungTest.mo(trang, "index.html");
    await trang.waitForURL("**/admin.html");
    await trang.locator('a[href="booking.html?mode=counter"]').click();
    await trang.locator("#chon-phim").selectOption("1");
    await trang.locator("#chon-gio label").first().click();
    await trang.locator('[data-ghe-id="11"]').click();
    await trang.locator("#tiep-dat-ve").click();
    await trang.waitForURL("**/checkout.html?mode=counter");
    await trang
      .locator("#checkout-payment-title")
      .filter({
        hasText: "Tạo đơn tại quầy",
      })
      .waitFor();
    kiemTra.deepEqual(ungDungTest.loi, []);
  },
);
kiemThu("mobile workspace opens the authorized menu and fits the daily report", async (t) => {
  const ungDungTest = await chuanBi(t),
    trang = await ungDungTest.trangMoi();
  await trang.setViewportSize({
    width: 375,
    height: 812,
  });
  await trang.route("**/api/admin/reports/upcoming", (route) =>
    route.fulfill({
      json: Array.from(
        {
          length: 7,
        },
        (_, i) => ({
          date: "2026-11-" + (20 + i),
          orders: 1,
          totalRevenue: 200000,
        }),
      ),
    }),
  );
  await trang.route("**/api/admin/reports/range?*", (route) =>
    route.fulfill({
      json: [
        {
          date: "2026-11-19",
          orders: 27,
          tickets: 41,
          snacks: 33,
          ticketRevenue: 3100000,
          snackRevenue: 1400000,
          discountTotal: 500000,
          totalRevenue: 4000000,
        },
      ],
    }),
  );
  await ungDungTest.dangNhap(trang, "admin@example.test", "admin.html");
  const menu = trang.locator("#ops-menu");
  await menu.click();
  await trang.locator("[data-muc=baocao]").click();
  await trang.locator("#baocao-result article").first().waitFor();
  const upcoming = trang.locator("#upcoming-revenue");
  await upcoming.locator("summary").click();
  await upcoming.locator("tbody tr").last().waitFor({
    timeout: 3000,
  });
  kiemTra.equal(await upcoming.locator("tbody tr").count(), 7);
  kiemTra.match(await upcoming.innerText(), /1\.400\.000/);
  await trang.locator('[data-report-days="1"]').click();
  await trang.locator("#baocao-result article").first().waitFor();
  kiemTra.equal(await upcoming.locator("tbody tr").count(), 7);
  kiemTra.equal(await menu.getAttribute("aria-expanded"), "false");
  kiemTra.match(
    await trang.locator("#baocao-result article").first().innerText(),
    /Tiền đã thu sau giảm/,
  );
  kiemTra.match(await trang.locator("#baocao-result").innerText(), /Tiền đã hoàn/);
  kiemTra.match(await trang.locator("#baocao-result").innerText(), /Doanh thu thuần/);
  const report = trang.locator("#baocao-result");
  kiemTra.match(
    await report.locator(".report-day-detail").innerText(),
    /Tiền giảm 500\.000.*Thực thu 4\.000\.000/,
  );
  kiemTra.equal(
    await report
      .locator(".report-segment.tickets")
      .evaluate((el) => parseFloat(el.style.height).toFixed(1)),
    "68.9",
  );
  kiemTra.equal(
    await report
      .locator(".report-composition .tickets")
      .evaluate((el) => parseFloat(el.style.width).toFixed(1)),
    "68.9",
  );
  kiemTra.equal(
    await trang.evaluate(() => document.documentElement.scrollWidth <= innerWidth),
    true,
  );
  await trang.setViewportSize({
    width: 1440,
    height: 900,
  });
  kiemTra.equal(await trang.locator("#ops-navigation").isVisible(), true);
});
