const thu = require("node:test");
const kt = require("node:assert/strict");
const { chuanBi } = require("./helpers.cjs");
thu("Staff không có nút xác nhận chuyển khoản; Admin phải tải chứng từ và xác minh", async (t) => {
  const ungDungTest = await chuanBi(t),
    khach = await ungDungTest.trangMoi();
  const csrf = await (await khach.request.get(new URL("/api/csrf", ungDungTest.goc).href)).json();
  const phanHoi = await khach.request.post(new URL("/api/guest/orders", ungDungTest.goc).href, {
    headers: {
      [csrf.headerName]: csrf.token,
    },
    data: {
      email: "manual@example.test",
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
  });
  kt.equal(phanHoi.status(), 201);
  const don = await phanHoi.json();
  for (const thuDienTu of ["nhanvien@example.test", "admin@example.test"]) {
    const trang = await ungDungTest.trangMoi();
    let daTai = false,
      yeuCau;
    await trang.route("**/api/admin/payment-evidence", (r) => {
      kt.equal(r.request().method(), "POST");
      daTai = true;
      return r.fulfill({
        status: 201,
        json: {
          id: "123e4567-e89b-12d3-a456-426614174000",
        },
      });
    });
    await trang.route(`**/api/orders/${don.code}/payments/transfer`, (r) => {
      yeuCau = r.request().postDataJSON();
      kt.equal(daTai, true);
      ungDungTest.orders.get(don.code).order.status = "DA_THANH_TOAN";
      return r.fulfill({
        json: {
          status: "THANH_CONG",
          method: "CHUYEN_KHOAN",
        },
      });
    });
    await ungDungTest.dangNhap(trang, thuDienTu, "admin.html?muc=don");
    await trang.locator("#quan-tri-don-tim").fill(don.code);
    await trang
      .getByRole("button", {
        name: "Tìm kiếm",
        exact: true,
      })
      .click();
    await trang
      .getByRole("row")
      .filter({
        hasText: don.code,
      })
      .getByRole("button", {
        name: "Xem đơn",
        exact: true,
      })
      .click();
    const hop = trang.locator("#don-hop");
    const nut = hop.getByRole("button", {
      name: "Xác nhận chuyển khoản",
      exact: true,
    });
    if (thuDienTu.startsWith("nhanvien")) {
      kt.equal(await nut.isVisible(), false);
      continue;
    }
    await hop.getByRole("heading", { name: "Xác minh chuyển khoản thủ công", exact: true }).waitFor();
    kt.equal(await nut.isVisible(), true);
    const bieuMau = nut.locator("..");
    kt.ok(await bieuMau.locator('input[type="checkbox"]').evaluate(el => el.getBoundingClientRect().width <= 24));
    await bieuMau
      .getByLabel("Mã giao dịch đã đối chiếu trên tài khoản ngân hàng")
      .fill("BANK-TEST-001");
    await bieuMau.getByLabel("Số tiền thực nhận (VND)").fill(String(don.total));
    await bieuMau.getByLabel("Tài khoản nhận đã kiểm tra trên ngân hàng").fill("0000000001");
    await bieuMau.getByLabel("Thời điểm chuyển tiền (giờ Việt Nam)").fill("2026-12-17T11:00:00");
    await bieuMau.locator('input[type="file"]').setInputFiles({
      name: "sao-ke.pdf",
      mimeType: "application/pdf",
      buffer: Buffer.from("%PDF-1.4\nTest"),
    });
    await bieuMau
      .getByLabel("Nội dung Admin đã xác minh thực tế")
      .fill("Đã kiểm tra đúng giao dịch trong sao kê");
    await bieuMau.locator('input[type="checkbox"]').check();
    await nut.click();
    await hop
      .locator("#trang-thai-don")
      .filter({
        hasText: "Đã thanh toán",
      })
      .waitFor();
    kt.equal(yeuCau.evidenceId, "123e4567-e89b-12d3-a456-426614174000");
    kt.equal(yeuCau.confirmed, true);
    kt.equal(yeuCau.accountNumber, "0000000001");
  }
  kt.deepEqual(ungDungTest.loi, []);
});
