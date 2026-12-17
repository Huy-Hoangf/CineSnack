const test = require("node:test");
const assert = require("node:assert/strict");
const { chuanBi } = require("./helpers.cjs");

test("admin reviews an abnormal transfer and records a confirmed external refund", async t => {
  const app = await chuanBi(t), page = await app.trangMoi();
  let traitement = null;
  await page.route("**/api/admin/payment-evidence", route => route.fulfill({ status: 201, json: { id: "123e4567-e89b-12d3-a456-426614174000" } }));
  await page.route("**/api/admin/sepay-review?*", route => route.fulfill({ json: [{
    transactionId: "123", orderCode: "DH01", amount: 100000, expectedAmount: 90000,
    difference: 10000, reason: "SAI_SO_TIEN", receivedAt: "2026-12-11 10:00:00",
    status: traitement ? "DA_HOAN_TIEN" : "CHO_XU_LY", staffId: traitement ? 1 : null,
    processedAt: traitement ? "2026-12-11 10:05:00" : null,
    note: traitement?.note, reference: traitement?.reference, refundAmount: traitement?.amount,
  }] }));
  await page.route("**/api/admin/sepay-review/123", route => {
    traitement = route.request().postDataJSON(); return route.fulfill({ status: 204 });
  });
  await app.dangNhap(page, "admin@example.test", "admin.html?muc=doisoat");
  await page.getByRole("button", { name: "Ghi nhận kết quả", exact: true }).click();
  const hop = page.locator("#doi-soat-hop");
  await hop.locator('[name="status"]').selectOption("DA_HOAN_TIEN");
  await hop.locator('[name="note"]').fill("Đã đối chiếu hoàn giao dịch sai tiền");
  await hop.locator('[name="amount"]').fill("100000");
  await hop.locator('[name="reference"]').fill("REF-TEST");
  await hop.locator('input[type="file"]').setInputFiles({ name: "hoan.pdf", mimeType: "application/pdf", buffer: Buffer.from("%PDF-1.4\nTest") });
  await hop.locator('[name="confirmed"]').check();
  await hop.getByRole("button", { name: "Ghi nhận", exact: true }).click();
  await page.locator("#doi-soat-danh-sach").getByText("Đã hoàn tiền", { exact: true }).waitFor();
  assert.equal(traitement.confirmed, true);
  assert.equal(traitement.amount, 100000);
  assert.equal(traitement.reference, "REF-TEST");
  assert.deepEqual(app.loi, []);
});
