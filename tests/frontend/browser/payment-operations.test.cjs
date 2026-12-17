const kiemThu = require("node:test");
const kiemTra = require("node:assert/strict");
const { chuanBi } = require("./helpers.cjs");
kiemThu("staff searches orders and retries only a failed invoice email", async (t) => {
  const ungDungTest = await chuanBi(t);
  const trang = await ungDungTest.trangMoi();
  const customer = await ungDungTest.trangMoi();
  const csrf = await (
    await customer.request.get(new URL("/api/csrf", ungDungTest.goc).href)
  ).json();
  const orderResponse = await customer.request.post(
    new URL("/api/guest/orders", ungDungTest.goc).href,
    {
      headers: {
        [csrf.headerName]: csrf.token,
      },
      data: {
        email: "invoice@example.test",
        showTimeId: null,
        seatIds: [],
        snacks: [],
        combos: [
          {
            comboId: 21,
            quantity: 1,
          },
        ],
      },
    },
  );
  kiemTra.equal(orderResponse.status(), 201);
  const donHang = await orderResponse.json();
  ungDungTest.orders.get(donHang.code).order.status = "DA_THANH_TOAN";
  const ngay = new Date().toISOString();
  let attempts = [
    {
      id: 1,
      staffId: null,
      status: "FAILED",
      updatedAt: ngay,
    },
  ];
  let retryCount = 0;
  await trang.route(`**/api/orders/${donHang.code}/payments`, (route) =>
    route.fulfill({
      json: [
        {
          method: "TIEN_MAT",
          transactionCode: "TM001",
          cashierId: 2,
          amount: 59000,
          amountReceived: 100000,
          change: 41000,
        },
      ],
    }),
  );
  await trang.route(`**/api/admin/orders/${donHang.code}/invoice-email`, (route) =>
    route.fulfill({
      json: attempts,
    }),
  );
  await trang.route(`**/api/admin/orders/${donHang.code}/invoice-email/retry`, (route) => {
    kiemTra.deepEqual(route.request().postDataJSON(), {
      attemptId: 1,
    });
    retryCount++;
    attempts = [
      {
        id: 2,
        staffId: 2,
        status: "UNKNOWN",
        updatedAt: ngay,
      },
      ...attempts,
    ];
    return route.fulfill({
      status: 204,
    });
  });
  await ungDungTest.dangNhap(trang, "nhanvien@example.test", "admin.html");
  await trang.locator("#quan-tri-don-tim").waitFor();
  kiemTra.equal(await trang.locator("#tra-don-form, #don-doi-soat").count(), 0);
  await trang.locator("#quan-tri-don-tim").fill(donHang.code);
  await trang
    .getByRole("button", {
      name: "Tìm kiếm",
    })
    .click();
  await trang
    .getByRole("row")
    .filter({
      hasText: donHang.code,
    })
    .getByRole("button", {
      name: "Xem đơn",
    })
    .click();
  const hopThoai = trang.locator("#don-hop");
  const thuDienTu = hopThoai.locator(".invoice-email");
  await hopThoai
    .locator("#trang-thai-don")
    .filter({
      hasText: "Đã thanh toán",
    })
    .waitFor();
  await hopThoai
    .getByRole("button", {
      name: "Xem giao dịch thanh toán",
    })
    .click();
  await hopThoai
    .locator(".payment-history")
    .getByText(/TM001.*Nhân viên #2/)
    .waitFor();
  kiemTra.match(await hopThoai.locator(".payment-history").textContent(), /Tiền khách đưa/);
  await thuDienTu
    .getByText("Gửi thất bại", {
      exact: true,
    })
    .waitFor();
  await thuDienTu
    .getByRole("button", {
      name: "Gửi lại hóa đơn",
    })
    .click();
  await thuDienTu
    .getByRole("status")
    .filter({
      hasText: "Chưa rõ kết quả",
    })
    .waitFor();
  kiemTra.equal(
    await thuDienTu
      .getByRole("button", {
        name: "Gửi lại hóa đơn",
      })
      .isVisible(),
    false,
  );
  await thuDienTu.getByText("Lịch sử gửi hóa đơn").click();
  kiemTra.equal(await thuDienTu.locator("li").count(), 2);
  kiemTra.equal(retryCount, 1);
  kiemTra.deepEqual(ungDungTest.loi, []);
});
