const kiemThu = require("node:test");
const kiemTra = require("node:assert/strict");
const { chuanBi } = require("./helpers.cjs");
kiemThu("Chưa có suất: giải thích ngay trong phần ghế, không hiện sơ đồ rỗng", async (t) => {
  const m = await chuanBi(t),
    trang = await m.trangMoi();
  await trang.route("**/api/showtimes?movieId=1", (route) =>
    route.fulfill({
      json: [],
    }),
  );
  await m.mo(trang, "booking.html?phim=1");
  await trang.waitForFunction(() =>
    document.querySelector("#ghe-trang-thai")?.textContent.includes("chưa có suất"),
  );
  kiemTra.equal(await trang.locator("#ghe-so-do-khung").isVisible(), false);
  kiemTra.equal(await trang.locator(".nut-ghe").count(), 0);
  await trang.locator("#chon-phim").selectOption("snacks");
  kiemTra.match(await trang.locator("#ghe-trang-thai").textContent(), /Chỉ mua bắp nước/);
  kiemTra.deepEqual(m.loi, []);
});
kiemThu("Suất chưa có ghế và lỗi API ghế có thông báo riêng", async (t) => {
  const m = await chuanBi(t),
    trang = await m.trangMoi();
  await trang.route("**/api/showtimes/101/seats", (route) =>
    route.fulfill({
      json: [],
    }),
  );
  await m.mo(trang, "booking.html?phim=1");
  await trang.locator('#chon-gio label:has(input[value="101"])').click();
  await trang.waitForFunction(() =>
    document.querySelector("#ghe-trang-thai")?.textContent.includes("chưa được cấu hình ghế"),
  );
  kiemTra.equal(await trang.locator("#ghe-so-do-khung").isVisible(), false);
  await trang.unroute("**/api/showtimes/101/seats");
  await trang.route("**/api/showtimes/101/seats", (route) =>
    route.fulfill({
      status: 503,
      json: {
        message: "Không thể tải ghế lúc này",
      },
    }),
  );
  await trang.reload();
  await trang.locator('#chon-gio label:has(input[value="101"])').click();
  await trang.waitForFunction(() =>
    document.querySelector("#ghe-trang-thai")?.textContent.includes("Không tải được ghế"),
  );
  kiemTra.equal(await trang.locator("#ghe-so-do-khung").isVisible(), false);
  kiemTra.deepEqual(m.loi, []);
});
kiemThu("Có ghế: hiện sơ đồ và chọn ghế đúng ID; mua chỉ bắp nước xóa lựa chọn ghế", async (t) => {
  const m = await chuanBi(t),
    trang = await m.trangMoi();
  await m.mo(trang, "booking.html?phim=1");
  await trang.locator('#chon-gio label:has(input[value="101"])').click();
  await trang.locator('[data-ghe-id="11"]').waitFor();
  kiemTra.equal(await trang.locator("#ghe-so-do-khung").isVisible(), true);
  await trang.locator('[data-ghe-id="11"]').click();
  kiemTra.equal(await trang.locator('[data-ghe-id="11"]').getAttribute("aria-pressed"), "true");
  await trang.locator("#chon-phim").selectOption("snacks");
  kiemTra.equal(await trang.locator(".nut-ghe").count(), 0);
  kiemTra.equal(await trang.locator("#ghe-so-do-khung").isVisible(), false);
  kiemTra.deepEqual(m.loi, []);
});
