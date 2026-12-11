const test = require("node:test");
const assert = require("node:assert/strict");
const { chuanBi } = require("./helpers.cjs");

test("admin creates both discount types and pauses a code on mobile", async t => {
  const app = await chuanBi(t);
  const page = await app.trangMoi();
  await page.setViewportSize({ width: 375, height: 812 });
  const discounts = [];
  await page.route("**/api/admin/discounts", route => {
    if (route.request().method() === "POST") {
      discounts.push({ ...route.request().postDataJSON(), active: true, used: 0 });
      return route.fulfill({ status: 204 });
    }
    return route.fulfill({ json: discounts });
  });
  await page.route("**/api/admin/discounts/GIAM10/pause", route => {
    assert.equal(route.request().method(), "POST");
    discounts[0].active = false;
    return route.fulfill({ status: 204 });
  });
  await app.dangNhap(page, "admin@example.test", "admin.html");
  await page.locator("#ops-menu").click();
  await page.locator("[data-muc=giamgia]").click();
  await page.getByText("Chưa có mã giảm giá.").waitFor();
  await page.getByText("Tạo mã giảm giá", { exact: true }).click();
  const form = page.locator("#discount-create");
  assert.equal(await form.locator("[name=cap], [name=minimum]").count(), 2);
  for (const [code, type, value] of [
    ["GIAM10", "PHAN_TRAM", "10"], ["TIEN", "SO_TIEN", "10000"],
  ]) {
    await form.locator("[name=code]").fill(code.toLowerCase());
    await form.locator("[name=type]").selectOption(type);
    await form.locator("[name=value]").fill(value);
    await form.locator("[name=usageLimit]").fill("9");
    await form.locator("[name=startsAt]").fill("2027-01-01T08:00");
    await form.locator("[name=endsAt]").fill("2027-02-01T08:00");
    await form.getByRole("button", { name: "Tạo mã" }).click();
    await page.getByText(code, { exact: true }).waitFor();
    assert.deepEqual(discounts.at(-1), {
      code, type, value: Number(value), cap: null,
      minimum: 0, usageLimit: 9, startsAt: "2027-01-01T08:00", endsAt: "2027-02-01T08:00",
      active: true, used: 0, tenChuongTrinh: null, hangToiThieu: null,
      gioiHanMoiNguoi: null, guiThongBao: false,
    });
  }
  const row = page.locator("#discount-list article").filter({ hasText: "GIAM10" });
  assert.equal(await row.getByText("Giảm 10%", { exact: true }).count(), 1);
  page.once("dialog", dialog => dialog.accept());
  await row.getByRole("button", { name: "Tạm dừng" }).click();
  await row.getByText("Đã tạm dừng").waitFor();
  assert.equal(await row.getByRole("button").count(), 0);
  assert.equal(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth), true);
  assert.deepEqual(app.loi, []);
});
