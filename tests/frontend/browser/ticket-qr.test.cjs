const test = require("node:test");
const assert = require("node:assert/strict");
const { chuanBi } = require("./helpers.cjs");

test("paid electronic tickets render readable CODE128 barcodes until checked in", async (t) => {
  const app = await chuanBi(t);
  const context = await app.browser.newContext({
    viewport: { width: 390, height: 844 },
    deviceScaleFactor: 2,
  });
  const page = await context.newPage();
  page.on("pageerror", (error) => app.loi.push(error.message));
  const data = {
    order: { code: "DHVE", status: "DA_THANH_TOAN", total: 160000, email: "buyer@example.test", createdAt: new Date().toISOString() },
    snacks: [],
    tickets: [
      { code: "VEa83a59b6b32cb43ebf091fc12adf", seatCode: "A1", status: "DA_THANH_TOAN", unitPrice: 80000 },
      { code: "VE2", seatCode: "A2", status: "DA_THANH_TOAN", unitPrice: 80000 },
    ],
  };
  await page.route("**/api/guest/orders?*", (r) => r.fulfill({ json: [data.order] }));
  await page.route("**/api/guest/orders/DHVE", (r) => r.fulfill({ json: data }));
  await page.route("**/api/guest/orders/DHVE/invoices", (r) => r.fulfill({ json: [] }));
  await app.mo(page, "orders.html?guest=1&code=DHVE");

  const tickets = page.locator(".ticket-codes");
  await tickets.locator("summary").click();
  const symbols = tickets.getByRole("img");
  assert.equal(await symbols.count(), 2);
  const decoded = [];
  for (const barcode of await symbols.all()) {
    const png = await barcode.screenshot();
    decoded.push(await page.evaluate(async (source) => {
      const result = await new ZXingBrowser.BrowserMultiFormatReader().decodeFromImageUrl(source);
      return [ZXingBrowser.BarcodeFormat[result.getBarcodeFormat()], result.getText()];
    }, "data:image/png;base64," + png.toString("base64")));
  }
  assert.deepEqual(decoded, [["CODE_128", "VEa83a59b6b32cb43ebf091fc12adf"], ["CODE_128", "VE2"]]);

  data.tickets[1].status = "DA_SOAT";
  await page.reload();
  await tickets.locator("summary").click();
  const used = tickets.locator("li").filter({ hasText: "Vé đã soát" });
  assert.match(await used.innerText(), /VE2/);
  assert.equal(await used.getByRole("img").count(), 0);
  assert.equal(await symbols.count(), 1);

  await page.route("**/JsBarcode.code128-3.11.6.min.js", (r) => r.fulfill({ body: "" }));
  await page.reload();
  await tickets.locator("summary").click();
  const first = tickets.locator("li").first();
  assert.match(await first.innerText(), /VEa83a59b6b32cb43ebf091fc12adf/);
  assert.match(await first.innerText(), /dùng mã văn bản/);
  assert.equal(await symbols.count(), 0);
  assert.deepEqual(app.loi, []);
});
