const kiemThu = require("node:test");
const kiemTra = require("node:assert/strict");
const { chuanBi } = require("./helpers.cjs");
kiemThu("admin can view seats; staff can only use counter booking", async (t) => {
  const ungDungTest = await chuanBi(t);
  const admin = await ungDungTest.trangMoi();
  await ungDungTest.dangNhap(admin, "admin@example.test", "booking.html?phim=1");
  await admin.locator("#booking-view-note").waitFor();
  await admin.locator("#chon-gio label").first().click();
  const ghe = admin.locator('[data-ghe-id="11"]');
  await ghe.waitFor();
  kiemTra.equal(await ghe.getAttribute("aria-disabled"), "true");
  kiemTra.match(await ghe.getAttribute("aria-label"), /còn trống/);
  await ghe.evaluate((el) => el.click());
  kiemTra.equal(await ghe.getAttribute("aria-pressed"), "false");
  kiemTra.equal(await admin.locator("#tiep-dat-ve").isVisible(), false);
  kiemTra.equal(await admin.locator("#combo").isVisible(), false);
  await ungDungTest.mo(admin, "booking.html?mode=counter&phim=1");
  await admin.locator("#booking-view-note").waitFor();
  kiemTra.equal(await admin.locator("#counter-booking-link").isVisible(), false);
  const staff = await ungDungTest.trangMoi();
  await ungDungTest.dangNhap(staff, "nhanvien@example.test", "booking.html?phim=1");
  await staff.waitForURL("**/admin.html");
  await ungDungTest.mo(staff, "booking.html?phim=1");
  await staff.waitForURL("**/admin.html");
  await ungDungTest.mo(staff, "booking.html?mode=counter&phim=1");
  await staff.locator("#chon-gio label").first().click();
  await staff.locator('[data-ghe-id="11"]').click();
  await staff.locator("#tiep-dat-ve").click();
  await staff.waitForURL("**/checkout.html?mode=counter");
  await staff.locator("#checkout-payment-title").filter({ hasText: "Tạo đơn tại quầy" }).waitFor();
  kiemTra.equal(await staff.locator("#khach-email").getAttribute("required"), null);
  kiemTra.equal(await staff.locator("#giam-gia-thanh-toan").isVisible(), false);
  kiemTra.deepEqual(ungDungTest.loi, []);
});
kiemThu("customers and guests can select seats in the online booking flow", async (t) => {
  const ungDungTest = await chuanBi(t);
  for (const thuDienTu of [null, "khach@example.test"]) {
    const trang = await ungDungTest.trangMoi();
    if (thuDienTu) await ungDungTest.dangNhap(trang, thuDienTu, "booking.html?phim=1");
    else await ungDungTest.mo(trang, "booking.html?phim=1");
    await trang.locator("#chon-gio label").first().click();
    await trang.locator('[data-ghe-id="11"]').click();
    kiemTra.equal(await trang.locator('[data-ghe-id="11"]').getAttribute("aria-pressed"), "true");
    await trang.locator("#tiep-dat-ve").click();
    await trang.waitForURL("**/checkout.html");
    await trang.locator("#thanh-toan-bieu-mau button[type=submit]:enabled").waitFor();
    kiemTra.equal(await trang.locator("#giam-gia-thanh-toan").isVisible(), true);
  }
  kiemTra.deepEqual(ungDungTest.loi, []);
});
kiemThu(
  "Couple is selected and priced together while available seat types remain distinguishable",
  async (t) => {
    const ungDungTest = await chuanBi(t);
    const trang = await ungDungTest.trangMoi();
    await trang.setViewportSize({
      width: 390,
      height: 844,
    });
    await trang.route("**/api/showtimes/*/seats", (route) =>
      route.fulfill({
        json: [
          {
            id: 11,
            code: "A1",
            type: "THUONG",
            available: true,
            price: 80000,
          },
          {
            id: 12,
            code: "A2",
            type: "VIP",
            available: true,
            price: 100000,
          },
          {
            id: 13,
            code: "A3",
            type: "COUPLE",
            partnerId: 14,
            available: true,
            price: 100000,
          },
          {
            id: 14,
            code: "A4",
            type: "COUPLE",
            partnerId: 13,
            available: true,
            price: 100000,
          },
          {
            id: 15,
            code: "A5",
            type: "COUPLE",
            partnerId: 16,
            available: false,
            price: 100000,
          },
          {
            id: 16,
            code: "A6",
            type: "COUPLE",
            partnerId: 15,
            available: false,
            price: 100000,
          },
        ],
      }),
    );
    await ungDungTest.mo(trang, "booking.html?phim=1");
    await trang.locator("#chon-gio label").first().click();
    const couple = trang.getByRole("button", {
      name: /Ghế Couple A3 và A4/,
    });
    kiemTra.match(
      await trang.locator(".ghe-chu-thich").innerText(),
      /Thường[\s\S]+VIP[\s\S]+Couple/,
    );
    kiemTra.equal(
      await trang
        .getByRole("button", {
          name: /Ghế Couple A5 và A6/,
        })
        .isDisabled(),
      true,
    );
    kiemTra.match(
      await trang
        .getByRole("button", {
          name: /Ghế VIP A2/,
        })
        .innerText(),
      /VIP/,
    );
    await couple.click();
    kiemTra.equal(await couple.getAttribute("aria-pressed"), "true");
    kiemTra.equal(await trang.locator("#tom-tat-ghe").innerText(), "A3, A4");
    kiemTra.match(await trang.locator("#tom-tat-tienVe").innerText(), /200\.000/);
    await couple.click();
    kiemTra.equal(await trang.locator("#tom-tat-ghe").innerText(), "Chưa chọn ghế");
    await couple.click();
    await trang.locator("#di-dong-tiep").click();
    await trang.waitForURL("**/checkout.html");
    kiemTra.match(await trang.locator("#tom-tat-ghe").innerText(), /A3, A4/);
    kiemTra.match(await trang.locator("#tom-tat-tienVe").innerText(), /200\.000/);
    kiemTra.deepEqual(ungDungTest.loi, []);
  },
);
