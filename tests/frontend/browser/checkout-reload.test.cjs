const test = require("node:test");
const assert = require("node:assert/strict");
const { chuanBi } = require("./helpers.cjs");

for (const email of [null, "khach@example.test", "nhanvien@example.test"]) {
  test(`${email || "guest"} reloads the created QR order without creating another order`, async t => {
    const app = await chuanBi(t);
    const page = await app.trangMoi();
    const staff = email === "nhanvien@example.test";
    if (email) await app.dangNhap(page, email);
    else await app.mo(page, "index.html");
    await page.evaluate(() => sessionStorage.setItem("cinesnack-gio-v2", JSON.stringify({
      version: 2, maSuatChieu: null, phim: null, suat: null, ghe: [],
      snacks: [{ productId: 31, name: "Nước ngọt", quantity: 1, unitPrice: 30000 }], combos: [],
    })));
    // The in-memory fixture shares its creation handler at /api/orders.
    if (staff) await page.route("**/api/admin/orders", async route => {
      if (route.request().method() !== "POST") return route.continue();
      const response = await route.fetch({ url: new URL("/api/orders", app.goc).href });
      await route.fulfill({ response });
    });
    await page.route("**/payment-qr", route => {
      const order = [...app.orders.values()][0].order;
      return route.fulfill({ json: {
        amount: order.total, content: order.code, bankName: "MB", accountNo: "12345678",
        accountName: "Test", expiresAt: order.expiresAt, serverTime: new Date().toISOString(),
        imageUrl: 'data:image/svg+xml,%3Csvg xmlns="http://www.w3.org/2000/svg" width="20" height="20"/%3E',
      } });
    });
    await app.mo(page, "checkout.html" + (staff ? "?mode=counter" : ""));
    await page.locator("#thanh-toan-bieu-mau button[type=submit]:enabled").waitFor();
    await page.locator("#khach-email").fill(email || "buyer@example.test");
    if (staff) await page.locator('input[name="paymentMethod"][value="transfer"]').check();
    await page.locator("#mau-dong-y").check();
    await page.locator("#thanh-toan-bieu-mau button[type=submit]").click();
    await page.locator("#checkout-qr-image img").waitFor();
    const details = [...app.orders.values()][0];
    const order = details.order;
    assert.equal(await page.evaluate(() => sessionStorage.getItem("cinesnack-gio-v2")), null);
    assert.equal(new URL(page.url()).searchParams.get("code"), order.code);
    assert.equal(new URL(page.url()).pathname, "/html/" + (staff ? "admin.html" : "orders.html"));
    const root = page.locator(staff ? "#don-chi-tiet" : "#chi-tiet-don");
    await page.reload();
    await root.locator(".order-payment-qr img").waitFor();
    assert.equal(await root.locator("#tai-lai-don").count(), 0);
    assert.ok((await root.textContent()).includes(order.code));
    assert.equal(app.orders.size, 1);
    details.order.status = "DA_THANH_TOAN";
    details.invoices.forEach(invoice => invoice.status = "DA_THANH_TOAN");
    await page.reload();
    await root.locator("#trang-thai-don").filter({ hasText: "Đã thanh toán" }).waitFor();
    assert.equal(await root.locator("#tai-lai-don").count(), 0);
    assert.equal(await root.locator(".order-payment-qr").count(), 0);
    details.order.status = "HUY";
    await page.reload();
    await root.locator("#trang-thai-don").filter({ hasText: "Đã hủy" }).waitFor();
    assert.equal(await root.locator("#tai-lai-don").count(), 0);
    assert.equal(await root.locator(".order-payment-qr").count(), 0);
    assert.equal(app.orders.size, 1);
    assert.deepEqual(app.loi, []);
  });
}
