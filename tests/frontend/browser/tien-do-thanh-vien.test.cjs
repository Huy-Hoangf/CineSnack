const thu = require("node:test");
const kt = require("node:assert/strict");
const { chuanBi } = require("./helpers.cjs");

thu("Tiến độ thành viên dùng số liệu backend và hiển thị được trên điện thoại", async (t) => {
  const ungDung = await chuanBi(t);
  const trang = await ungDung.trangMoi();
  await trang.setViewportSize({ width: 390, height: 844 });
  await trang.route("**/api/membership/me", (yeuCau) =>
    yeuCau.fulfill({
      json: {
        maHang: "BAC",
        tenHang: "Bạc",
        tongChiTieu: 600,
        phanTramGiam: 3,
        giamToiDa: 50,
        maHangTiepTheo: "VANG",
        tenHangTiepTheo: "Vàng",
        conThieu: 400,
        tienDo: 33.33,
      },
    }),
  );
  await ungDung.dangNhap(trang, "khach@example.test", "orders.html");
  const tienDo = trang.getByRole("progressbar", { name: "Tiến độ hạng thành viên" }).first();
  await tienDo.waitFor();
  kt.equal(await tienDo.getAttribute("value"), "33.33");
  kt.match(await trang.locator(".thanh-vien-tien-do").textContent(), /400.*Vàng/);
  kt.ok(await trang.evaluate(() => document.documentElement.scrollWidth <= window.innerWidth + 1));
  kt.deepEqual(ungDung.loi, []);
});
