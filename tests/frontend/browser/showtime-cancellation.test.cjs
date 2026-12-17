const kiemThu = require("node:test");
const kiemTra = require("node:assert/strict");
const { chuanBi } = require("./helpers.cjs");
kiemThu("admin previews cancellation and explicitly records pending manual refunds", async (t) => {
  const ungDungTest = await chuanBi(t),
    trang = await ungDungTest.trangMoi();
  let soLanHuy = 0;
  await trang.route("**/api/admin/showtimes/101/cancellation", (route) => {
    if (route.request().method() === "POST") {
      kiemTra.deepEqual(route.request().postDataJSON(), {
        reason: "Mất điện phòng chiếu",
        confirmed: true,
      });
      soLanHuy++;
      return route.fulfill({
        json: {
          refunds: [
            {
              orderCode: "DH01",
              status: "CHO_XU_LY",
            },
          ],
        },
      });
    }
    return route.fulfill({
      json: {
        paidOrders: 1,
        paidTickets: 2,
        heldTickets: 1,
        checkedTickets: 0,
        paidAmount: 160000,
        snackQuantity: 1,
        cancellationRecorded: false,
        refunds: [],
      },
    });
  });
  await ungDungTest.dangNhap(trang, "admin@example.test", "admin.html");
  await trang.locator("[data-muc=suat]").click();
  await trang.locator("#showtime-timeline").waitFor();
  await trang
    .locator("#showtime-timeline")
    .getByRole("button", {
      name: "Danh sách",
      exact: true,
    })
    .click();
  await trang.locator("[data-cancel-show='101']").click();
  const hop = trang.getByRole("dialog", {
    name: "Hủy suất chiếu",
    exact: true,
  });
  await hop.getByText(/1 đơn đã trả tiền, 2 vé đã trả tiền, 1 vé đang giữ/).waitFor();
  await hop.getByLabel("Lý do hủy suất").fill("Mất điện phòng chiếu");
  await hop.getByRole("checkbox").check();
  await hop
    .getByRole("button", {
      name: "Xác nhận hủy suất",
      exact: true,
    })
    .click();
  await hop.waitFor({
    state: "detached",
  });
  kiemTra.equal(soLanHuy, 1);
  kiemTra.deepEqual(ungDungTest.loi, []);
});
