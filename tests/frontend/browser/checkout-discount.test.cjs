const test = require("node:test");
const assert = require("node:assert/strict");
const { chuanBi } = require("./helpers.cjs");

async function checkout(t) {
  const app = await chuanBi(t);
  const page = await app.trangMoi();
  page.setDefaultTimeout(5000);
  await app.mo(page, "index.html");
  await page.evaluate(() => sessionStorage.setItem("cinesnack-gio-v2", JSON.stringify({
    version: 2, maSuatChieu: null, phim: null, suat: null, ghe: [], combos: [],
    snacks: [{productId: 31, name: "Nước", quantity: 1, unitPrice: 30000}],
  })));
  await app.mo(page, "checkout.html");
  await page.locator("#khach-email").fill("buyer@example.test");
  await page.locator("#mau-dong-y").check();
  await page.locator("#xac-nhan-tieu-de").click();
  return page;
}

test("customer can remove and reapply a preview before submitting the same order body", async t => {
  const page = await checkout(t);
  let previewBody;
  await page.route("**/api/discounts/preview", route => {
    previewBody = route.request().postDataJSON();
    return route.fulfill({json: {subtotal: 30000, discount: 5000, total: 25000}});
  });
  const input = page.locator("#discount-code");
  const remove = page.locator("#discount-remove");
  await input.fill("SAVE");
  await input.press("Enter");
  await remove.waitFor();
  assert.match(await page.locator("#tom-tat-tong").innerText(), /25.000/);
  await remove.click();
  assert.match(await page.locator("#xac-nhan-tong").innerText(), /30.000/);
  await input.fill("SAVE");
  await page.locator("#discount-apply").click();
  await remove.waitFor();
  await page.route("**/api/guest/orders", route => route.fulfill({
    status: 409, json: {message: "Mã đã hết lượt sử dụng."},
  }));
  const request = page.waitForRequest("**/api/guest/orders");
  await page.locator("#thanh-toan-bieu-mau button[type=submit]").click();
  const { requestId, ...noiDungDon } = (await request).postDataJSON();
  assert.match(requestId, /^[0-9a-f]{8}-[0-9a-f]{4}-4[0-9a-f]{3}-[89ab][0-9a-f]{3}-[0-9a-f]{12}$/i);
  assert.deepEqual(noiDungDon, previewBody);
  assert.equal(previewBody.discountCode, "SAVE");
  await page.getByRole("alert").filter({hasText: "hết lượt"}).waitFor();
  await remove.click();
  assert.equal(await input.inputValue(), "");
});

test("editing a pending code discards its late preview and errors keep the original total", async t => {
  const page = await checkout(t);
  const input = page.locator("#discount-code");
  let release;
  const gate = new Promise(resolve => { release = resolve; });
  await page.route("**/api/discounts/preview", async route => {
    if (route.request().postDataJSON().discountCode === "OLD") {
      await gate;
      return route.fulfill({json: {subtotal: 30000, discount: 5000, total: 25000}});
    }
    return route.fulfill({status: 400, json: {message: "Mã không hợp lệ."}});
  });
  await input.fill("OLD");
  const requested = page.waitForRequest("**/api/discounts/preview");
  await input.press("Enter");
  await requested;
  assert.ok(await page.locator("#thanh-toan-bieu-mau button[type=submit]").isDisabled());
  await input.fill("INVALID");
  await input.press("Enter");
  await page.locator("#discount-status").filter({hasText: "không hợp lệ"}).waitFor();
  const response = page.waitForResponse("**/api/discounts/preview");
  release();
  await (await response).finished();
  assert.equal(await page.locator("#discount-remove").isVisible(), false);
  assert.match(await page.locator("#xac-nhan-tong").innerText(), /30.000/);
  assert.match(await page.locator("#discount-status").innerText(), /không hợp lệ/);
});
