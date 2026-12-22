const kiemThu = require("node:test");
const kiemTra = require("node:assert/strict");
const { chuanBi } = require("./helpers.cjs");
async function setup(t, thuDienTu) {
  const ungDungTest = await chuanBi(t);
  const buyer = await ungDungTest.trangMoi();
  const csrf = await (await buyer.request.get(new URL("/api/csrf", ungDungTest.goc).href)).json();
  const phanHoi = await buyer.request.post(new URL("/api/guest/orders", ungDungTest.goc).href, {
    headers: {
      [csrf.headerName]: csrf.token,
    },
    data: {
      email: "buyer@example.test",
      showTimeId: 101,
      seatIds: [11],
      snacks: [],
      combos: [],
    },
  });
  kiemTra.equal(phanHoi.status(), 201);
  const donHang = await phanHoi.json();
  const trang = await ungDungTest.trangMoi();
  await trang.clock.install();
  await trang.route(`**/api/orders/${donHang.code}/payment-qr`, (route) =>
    route.fulfill({
      json: {
        amount: donHang.total,
        content: donHang.code,
        accountNo: "12345678",
        bankName: "Demo",
        accountName: "CineSnack",
        autoConfirm: true,
        expiresAt: donHang.expiresAt,
        serverTime: new Date().toISOString(),
        imageUrl:
          'data:image/svg+xml,%3Csvg xmlns="http://www.w3.org/2000/svg" width="20" height="20"/%3E',
      },
    }),
  );
  await ungDungTest.dangNhap(trang, thuDienTu, "admin.html?code=" + donHang.code);
  await trang
    .locator("#don-hop #trang-thai-don")
    .filter({
      hasText: "Chờ thanh toán",
    })
    .waitFor();
  await trang.locator("#don-hop .order-payment-qr img").waitFor();
  function pay() {
    const chiTiet = ungDungTest.orders.get(donHang.code);
    chiTiet.order.status = "DA_THANH_TOAN";
    chiTiet.tickets.forEach((ve) => (ve.status = "DA_THANH_TOAN"));
    chiTiet.invoices.forEach((invoice) => {
      invoice.status = "DA_THANH_TOAN";
      invoice.issuedAt = new Date().toISOString();
    });
  }
  return {
    app: ungDungTest,
    page: trang,
    order: donHang,
    pay,
  };
}
for (const thuDienTu of ["nhanvien@example.test", "admin@example.test"]) {
  kiemThu(`${thuDienTu} updates the open order after a payment in another session`, async (t) => {
    const { app: ungDungTest, page: trang, order: donHang, pay } = await setup(t, thuDienTu);
    pay();
    await trang.clock.fastForward(3500);
    await trang
      .locator("#don-hop #trang-thai-don")
      .filter({
        hasText: "Đã thanh toán",
      })
      .waitFor({
        timeout: 5000,
      });
    await trang
      .locator("#quan-tri-don tr")
      .filter({
        hasText: donHang.code,
      })
      .getByText("Đã thanh toán", {
        exact: true,
      })
      .waitFor();
    kiemTra.equal(await trang.locator("#don-hop .order-payment-qr").count(), 0);
    kiemTra.equal(await trang.locator("#don-hop .mau-tien-mat").count(), 0);
    kiemTra.deepEqual(ungDungTest.loi, []);
  });
  kiemThu(
    `${thuDienTu} refreshes the all-status list while the order dialog is closed`,
    async (t) => {
      const { app: ungDungTest, page: trang, order: donHang, pay } = await setup(t, thuDienTu);
      await trang.keyboard.press("Escape");
      kiemTra.equal(await trang.locator("#don-trang-thai").inputValue(), "");
      pay();
      await trang.clock.fastForward(11000);
      await trang
        .locator("#quan-tri-don tr")
        .filter({
          hasText: donHang.code,
        })
        .getByText("Đã thanh toán", {
          exact: true,
        })
        .waitFor({
          timeout: 5000,
        });
      kiemTra.equal(await trang.locator("#don-hop").isVisible(), false);
      kiemTra.deepEqual(ungDungTest.loi, []);
    },
  );
}
