const test = require("node:test");
const assert = require("node:assert/strict");
const { chuanBi } = require("./helpers.cjs");

test("staff searches orders and retries only a failed invoice email", async t => {
  const app = await chuanBi(t);
  const page = await app.trangMoi();
  const customer = await app.trangMoi();
  const csrf = await (await customer.request.get(new URL("/api/csrf", app.goc).href)).json();
  const orderResponse = await customer.request.post(new URL("/api/guest/orders", app.goc).href, {
    headers: { [csrf.headerName]: csrf.token },
    data: { email: "invoice@example.test", showTimeId: null, seatIds: [], snacks: [], combos: [{ comboId: 21, quantity: 1 }] },
  });
  assert.equal(orderResponse.status(), 201);
  const order = await orderResponse.json();
  app.orders.get(order.code).order.status = "DA_THANH_TOAN";
  const date = new Date().toISOString();
  let attempts = [{ id: 1, staffId: null, status: "FAILED", updatedAt: date }];
  let retryCount = 0;
  await page.route(`**/api/orders/${order.code}/payments`, route => route.fulfill({ json: [{
    method: "TIEN_MAT", transactionCode: "TM001", cashierId: 2,
    amount: 59000, amountReceived: 100000, change: 41000,
  }] }));
  await page.route(`**/api/admin/orders/${order.code}/invoice-email`, route =>
    route.fulfill({ json: attempts }));
  await page.route(`**/api/admin/orders/${order.code}/invoice-email/retry`, route => {
    assert.deepEqual(route.request().postDataJSON(), { attemptId: 1 });
    retryCount++;
    attempts = [{ id: 2, staffId: 2, status: "UNKNOWN", updatedAt: date }, ...attempts];
    return route.fulfill({ status: 204 });
  });

  await app.dangNhap(page, "nhanvien@example.test", "admin.html");
  await page.locator("#quan-tri-don-tim").waitFor();
  assert.equal(await page.locator("#tra-don-form, #don-doi-soat").count(), 0);
  await page.locator("#quan-tri-don-tim").fill(order.code);
  await page.getByRole("button", { name: "Tìm kiếm" }).click();
  await page.getByRole("row").filter({ hasText: order.code })
    .getByRole("button", { name: "Xem đơn" }).click();
  const dialog = page.locator("#don-hop");
  const email = dialog.locator(".invoice-email");
  await dialog.locator("#trang-thai-don").filter({ hasText: "Đã thanh toán" }).waitFor();
  await dialog.getByRole("button", { name: "Xem giao dịch thanh toán" }).click();
  await dialog.locator(".payment-history").getByText(/TM001.*Nhân viên #2/).waitFor();
  assert.match(await dialog.locator(".payment-history").textContent(), /Tiền khách đưa/);
  await email.getByText("Gửi thất bại", { exact: true }).waitFor();
  await email.getByRole("button", { name: "Gửi lại hóa đơn" }).click();
  await email.getByRole("status").filter({ hasText: "Chưa rõ kết quả" }).waitFor();
  assert.equal(await email.getByRole("button", { name: "Gửi lại hóa đơn" }).isVisible(), false);
  await email.getByText("Lịch sử gửi hóa đơn").click();
  assert.equal(await email.locator("li").count(), 2);
  assert.equal(retryCount, 1);
  assert.deepEqual(app.loi, []);
});
