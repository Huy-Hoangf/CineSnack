const test = require("node:test");
const assert = require("node:assert/strict");
const { chuanBi } = require("./helpers.cjs");

async function setup(t, email) {
  const app = await chuanBi(t);
  const buyer = await app.trangMoi();
  const csrf = await (await buyer.request.get(new URL("/api/csrf", app.goc).href)).json();
  const response = await buyer.request.post(new URL("/api/guest/orders", app.goc).href, {
    headers: { [csrf.headerName]: csrf.token },
    data: { email: "buyer@example.test", showTimeId: 101, seatIds: [11], snacks: [], combos: [] },
  });
  assert.equal(response.status(), 201);
  const order = await response.json();
  const page = await app.trangMoi();
  await page.clock.install();
  await page.route(`**/api/orders/${order.code}/payment-qr`, route => route.fulfill({ json: {
    amount: order.total, content: order.code, accountNo: "12345678", bankName: "Demo",
    accountName: "CineSnack", autoConfirm: true, expiresAt: order.expiresAt,
    serverTime: new Date().toISOString(),
    imageUrl: 'data:image/svg+xml,%3Csvg xmlns="http://www.w3.org/2000/svg" width="20" height="20"/%3E',
  } }));
  await app.dangNhap(page, email, "admin.html?code=" + order.code);
  await page.locator("#don-hop #trang-thai-don").filter({ hasText: "Chờ thanh toán" }).waitFor();
  await page.locator("#don-hop .order-payment-qr img").waitFor();
  function pay() {
    const details = app.orders.get(order.code);
    details.order.status = "DA_THANH_TOAN";
    details.tickets.forEach(ticket => ticket.status = "DA_THANH_TOAN");
    details.invoices.forEach(invoice => {
      invoice.status = "DA_THANH_TOAN";
      invoice.issuedAt = new Date().toISOString();
    });
  }
  return { app, page, order, pay };
}

for (const email of ["nhanvien@example.test", "admin@example.test"]) {
  test(`${email} updates the open order after a payment in another session`, async t => {
    const { app, page, order, pay } = await setup(t, email);
    pay();
    await page.clock.fastForward(3500);
    await page.locator("#don-hop #trang-thai-don").filter({ hasText: "Đã thanh toán" }).waitFor({ timeout: 5000 });
    await page.locator("#quan-tri-don tr").filter({ hasText: order.code }).getByText("Đã thanh toán", { exact: true }).waitFor();
    assert.equal(await page.locator("#don-hop .order-payment-qr").count(), 0);
    assert.equal(await page.locator("#don-hop .cash-form").count(), 0);
    assert.deepEqual(app.loi, []);
  });

  test(`${email} refreshes the all-status list while the order dialog is closed`, async t => {
    const { app, page, order, pay } = await setup(t, email);
    await page.keyboard.press("Escape");
    assert.equal(await page.locator("#don-trang-thai").inputValue(), "");
    pay();
    await page.clock.fastForward(11000);
    await page.locator("#quan-tri-don tr").filter({ hasText: order.code }).getByText("Đã thanh toán", { exact: true }).waitFor({ timeout: 5000 });
    assert.equal(await page.locator("#don-hop").isVisible(), false);
    assert.deepEqual(app.loi, []);
  });
}
