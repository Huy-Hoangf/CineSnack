const kiemThu = require("node:test");
const kiemTra = require("node:assert/strict");
const { chuanBi } = require("./helpers.cjs");
kiemThu("admin creates both discount types and pauses a code on mobile", async (t) => {
  const ungDungTest = await chuanBi(t);
  const trang = await ungDungTest.trangMoi();
  await trang.setViewportSize({
    width: 375,
    height: 812,
  });
  const discounts = [];
  await trang.route("**/api/admin/discounts", (route) => {
    if (route.request().method() === "POST") {
      discounts.push({
        ...route.request().postDataJSON(),
        active: true,
        used: 0,
      });
      return route.fulfill({
        status: 204,
      });
    }
    return route.fulfill({
      json: discounts,
    });
  });
  await trang.route("**/api/admin/discounts/GIAM10/pause", (route) => {
    kiemTra.equal(route.request().method(), "POST");
    discounts[0].active = false;
    return route.fulfill({
      status: 204,
    });
  });
  await ungDungTest.dangNhap(trang, "admin@example.test", "admin.html");
  await trang.locator("#nut-trinh-don").click();
  await trang.locator("[data-muc=giamgia]").click();
  await trang.getByText("Chưa có mã giảm giá.").waitFor();
  await trang
    .getByText("Tạo mã giảm giá", {
      exact: true,
    })
    .click();
  const bieuMau = trang.locator("#discount-create");
  kiemTra.equal(await bieuMau.locator("[name=cap], [name=minimum]").count(), 2);
  for (const [ma, loai, giaTri] of [
    ["GIAM10", "PHAN_TRAM", "10"],
    ["TIEN", "SO_TIEN", "10000"],
  ]) {
    await bieuMau.locator("[name=code]").fill(ma.toLowerCase());
    await bieuMau.locator("[name=type]").selectOption(loai);
    await bieuMau.locator("[name=value]").fill(giaTri);
    await bieuMau.locator("[name=usageLimit]").fill("9");
    await bieuMau.locator("[name=startsAt]").fill("2027-01-01T08:00");
    await bieuMau.locator("[name=endsAt]").fill("2027-02-01T08:00");
    await bieuMau
      .getByRole("button", {
        name: "Tạo mã",
      })
      .click();
    await trang
      .getByText(ma, {
        exact: true,
      })
      .waitFor();
    kiemTra.deepEqual(discounts.at(-1), {
      code: ma,
      type: loai,
      value: Number(giaTri),
      cap: null,
      minimum: 0,
      usageLimit: 9,
      startsAt: "2027-01-01T08:00",
      endsAt: "2027-02-01T08:00",
      active: true,
      used: 0,
      tenChuongTrinh: null,
      hangToiThieu: null,
      gioiHanMoiNguoi: null,
      guiThongBao: false,
    });
  }
  const dong = trang.locator("#discount-list article").filter({
    hasText: "GIAM10",
  });
  kiemTra.equal(
    await dong
      .getByText("Giảm 10%", {
        exact: true,
      })
      .count(),
    1,
  );
  trang.once("dialog", (hopThoai) => hopThoai.accept());
  await dong
    .getByRole("button", {
      name: "Tạm dừng",
    })
    .click();
  await dong.getByText("Đã tạm dừng").waitFor();
  kiemTra.equal(await dong.getByRole("button").count(), 0);
  kiemTra.equal(
    await trang.evaluate(() => document.documentElement.scrollWidth <= innerWidth),
    true,
  );
  kiemTra.deepEqual(ungDungTest.loi, []);
});
