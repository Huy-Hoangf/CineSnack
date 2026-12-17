const test = require("node:test");
const assert = require("node:assert/strict");
const { chuanBi } = require("./helpers.cjs");

test("admin previews cancellation and explicitly records pending manual refunds", async t => {
  const app = await chuanBi(t), page = await app.trangMoi();
  let soLanHuy = 0;
  await page.route("**/api/admin/showtimes/101/cancellation", route => {
    if (route.request().method() === "POST") {
      assert.deepEqual(route.request().postDataJSON(), { reason: "Mất điện phòng chiếu", confirmed: true });
      soLanHuy++;
      return route.fulfill({ json: { refunds: [{ orderCode: "DH01", status: "CHO_XU_LY" }] } });
    }
    return route.fulfill({ json: { paidOrders: 1, paidTickets: 2, heldTickets: 1,
      checkedTickets: 0, paidAmount: 160000, snackQuantity: 1, cancellationRecorded: false, refunds: [] } });
  });
  await app.dangNhap(page, "admin@example.test", "admin.html");
  await page.locator("[data-muc=suat]").click();
  await page.locator("#showtime-timeline").waitFor();
  await page.locator("#showtime-timeline").getByRole("button", { name: "Danh sách", exact: true }).click();
  await page.locator("[data-cancel-show='101']").click();
  const hop = page.getByRole("dialog", { name: "Hủy suất chiếu", exact: true });
  await hop.getByText(/1 đơn đã trả tiền, 2 vé đã trả tiền, 1 vé đang giữ/).waitFor();
  await hop.getByLabel("Lý do hủy suất").fill("Mất điện phòng chiếu");
  await hop.getByRole("checkbox").check();
  await hop.getByRole("button", { name: "Xác nhận hủy suất", exact: true }).click();
  await hop.waitFor({ state: "detached" });
  assert.equal(soLanHuy, 1);
  assert.deepEqual(app.loi, []);
});
