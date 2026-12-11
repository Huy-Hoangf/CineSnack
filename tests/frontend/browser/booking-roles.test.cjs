const test = require("node:test");
const assert = require("node:assert/strict");
const { chuanBi } = require("./helpers.cjs");

test("admin and staff browse schedules and available seats without starting online orders", async (t) => {
  const app = await chuanBi(t);
  for (const email of ["admin@example.test", "nhanvien@example.test"]) {
    const page = await app.trangMoi();
    await app.dangNhap(page, email, "booking.html?phim=1");
    await page.locator("#booking-view-note").waitFor({ timeout: 5000 });
    assert.match(page.url(), /booking\.html\?phim=1$/);
    await page.locator('#chon-gio label').first().click();
    const seat = page.locator('[data-ghe-id="11"]');
    await seat.waitFor();
    assert.equal(await seat.getAttribute("aria-disabled"), "true");
    assert.match(await seat.getAttribute("aria-label"), /còn trống/);
    await seat.evaluate(el => el.click());
    assert.equal(await seat.getAttribute("aria-pressed"), "false");
    assert.equal(await page.locator("#tiep-dat-ve").isVisible(), false);
    assert.equal(await page.locator("#combo").isVisible(), false);
    assert.equal(await page.locator("#counter-booking-link").isVisible(), email.startsWith("nhanvien"));
    if (email.startsWith("nhanvien")) {
      await page.locator("#counter-booking-link").click();
      // Select a show on the dedicated counter page before selecting a seat.
      await page.locator('#chon-gio label').first().click();
      await page.locator('[data-ghe-id="11"]').click();
      await page.locator("#tiep-dat-ve").click();
      await page.waitForURL("**/checkout.html?mode=counter");
      await page.locator("#checkout-payment-title").filter({ hasText: "Tạo đơn tại quầy" }).waitFor();
      assert.equal(await page.locator("#khach-email").getAttribute("required"), null);
      assert.equal(await page.locator("#checkout-discount").isVisible(), false);
    } else {
      await app.mo(page, "booking.html?mode=counter&phim=1");
      await page.locator("#booking-view-note").waitFor();
      assert.equal(await page.locator("#counter-booking-link").isVisible(), false);
    }
  }
  assert.deepEqual(app.loi, []);
});

test("customers and guests can select seats in the online booking flow", async (t) => {
  const app = await chuanBi(t);
  for (const email of [null, "khach@example.test"]) {
    const page = await app.trangMoi();
    if (email) await app.dangNhap(page, email, "booking.html?phim=1");
    else await app.mo(page, "booking.html?phim=1");
    await page.locator("#chon-gio label").first().click();
    await page.locator('[data-ghe-id="11"]').click();
    assert.equal(await page.locator('[data-ghe-id="11"]').getAttribute("aria-pressed"), "true");
    await page.locator("#tiep-dat-ve").click();
    await page.waitForURL("**/checkout.html");
    await page.locator("#thanh-toan-bieu-mau button[type=submit]:enabled").waitFor();
    assert.equal(await page.locator("#checkout-discount").isVisible(), true);
  }
  assert.deepEqual(app.loi, []);
});

test("Couple is selected and priced together while available seat types remain distinguishable", async (t) => {
  const app = await chuanBi(t);
  const page = await app.trangMoi();
  await page.setViewportSize({ width: 390, height: 844 });
  await page.route("**/api/showtimes/*/seats", (route) => route.fulfill({ json: [
    { id: 11, code: "A1", type: "THUONG", available: true, price: 80000 },
    { id: 12, code: "A2", type: "VIP", available: true, price: 100000 },
    { id: 13, code: "A3", type: "COUPLE", partnerId: 14, available: true, price: 100000 },
    { id: 14, code: "A4", type: "COUPLE", partnerId: 13, available: true, price: 100000 },
    { id: 15, code: "A5", type: "COUPLE", partnerId: 16, available: false, price: 100000 },
    { id: 16, code: "A6", type: "COUPLE", partnerId: 15, available: false, price: 100000 },
  ] }));
  await app.mo(page, "booking.html?phim=1");
  await page.locator("#chon-gio label").first().click();
  const couple = page.getByRole("button", { name: /Ghế Couple A3 và A4/ });
  assert.match(await page.locator(".ghe-chu-thich").innerText(), /Thường[\s\S]+VIP[\s\S]+Couple/);
  assert.equal(await page.getByRole("button", { name: /Ghế Couple A5 và A6/ }).isDisabled(), true);
  assert.match(await page.getByRole("button", { name: /Ghế VIP A2/ }).innerText(), /VIP/);
  await couple.click();
  assert.equal(await couple.getAttribute("aria-pressed"), "true");
  assert.equal(await page.locator("#tom-tat-ghe").innerText(), "A3, A4");
  assert.match(await page.locator("#tom-tat-tienVe").innerText(), /200\.000/);
  await couple.click();
  assert.equal(await page.locator("#tom-tat-ghe").innerText(), "Chưa chọn ghế");
  await couple.click();
  await page.locator("#di-dong-tiep").click();
  await page.waitForURL("**/checkout.html");
  assert.match(await page.locator("#tom-tat-ghe").innerText(), /A3, A4/);
  assert.match(await page.locator("#tom-tat-tienVe").innerText(), /200\.000/);
  assert.deepEqual(app.loi, []);
});
