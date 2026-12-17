const kiemThu = require("node:test");
const kiemTra = require("node:assert/strict");
const { chuanBi } = require("./helpers.cjs");
async function checkout(t) {
  const ungDungTest = await chuanBi(t);
  const trang = await ungDungTest.trangMoi();
  trang.setDefaultTimeout(5000);
  await ungDungTest.mo(trang, "index.html");
  await trang.evaluate(() =>
    sessionStorage.setItem(
      "cinesnack-gio-v2",
      JSON.stringify({
        version: 2,
        maSuatChieu: null,
        phim: null,
        suat: null,
        ghe: [],
        combos: [],
        snacks: [
          {
            productId: 31,
            name: "Nước",
            quantity: 1,
            unitPrice: 30000,
          },
        ],
      }),
    ),
  );
  await ungDungTest.mo(trang, "checkout.html");
  await trang.locator("#khach-email").fill("buyer@example.test");
  await trang.locator("#mau-dong-y").check();
  await trang.locator("#xac-nhan-tieu-de").click();
  return trang;
}
kiemThu(
  "customer can remove and reapply a preview before submitting the same order body",
  async (t) => {
    const trang = await checkout(t);
    let previewBody;
    await trang.route("**/api/discounts/preview", (route) => {
      previewBody = route.request().postDataJSON();
      return route.fulfill({
        json: {
          subtotal: 30000,
          discount: 5000,
          total: 25000,
        },
      });
    });
    const oNhap = trang.locator("#discount-code");
    const xoa = trang.locator("#discount-remove");
    await oNhap.fill("SAVE");
    await oNhap.press("Enter");
    await xoa.waitFor();
    kiemTra.match(await trang.locator("#tom-tat-tong").innerText(), /25.000/);
    await xoa.click();
    kiemTra.match(await trang.locator("#xac-nhan-tong").innerText(), /30.000/);
    await oNhap.fill("SAVE");
    await trang.locator("#discount-apply").click();
    await xoa.waitFor();
    await trang.route("**/api/guest/orders", (route) =>
      route.fulfill({
        status: 409,
        json: {
          message: "Mã đã hết lượt sử dụng.",
        },
      }),
    );
    const yeuCau = trang.waitForRequest("**/api/guest/orders");
    await trang.locator("#thanh-toan-bieu-mau button[type=submit]").click();
    const { requestId: maYeuCau, ...noiDungDon } = (await yeuCau).postDataJSON();
    kiemTra.match(
      maYeuCau,
      /^[0-9a-f]{8}-[0-9a-f]{4}-4[0-9a-f]{3}-[89ab][0-9a-f]{3}-[0-9a-f]{12}$/i,
    );
    kiemTra.deepEqual(noiDungDon, previewBody);
    kiemTra.equal(previewBody.discountCode, "SAVE");
    await trang
      .getByRole("alert")
      .filter({
        hasText: "hết lượt",
      })
      .waitFor();
    await xoa.click();
    kiemTra.equal(await oNhap.inputValue(), "");
  },
);
kiemThu(
  "editing a pending code discards its late preview and errors keep the original total",
  async (t) => {
    const trang = await checkout(t);
    const oNhap = trang.locator("#discount-code");
    let release;
    const gate = new Promise((resolve) => {
      release = resolve;
    });
    await trang.route("**/api/discounts/preview", async (route) => {
      if (route.request().postDataJSON().discountCode === "OLD") {
        await gate;
        return route.fulfill({
          json: {
            subtotal: 30000,
            discount: 5000,
            total: 25000,
          },
        });
      }
      return route.fulfill({
        status: 400,
        json: {
          message: "Mã không hợp lệ.",
        },
      });
    });
    await oNhap.fill("OLD");
    const requested = trang.waitForRequest("**/api/discounts/preview");
    await oNhap.press("Enter");
    await requested;
    kiemTra.ok(await trang.locator("#thanh-toan-bieu-mau button[type=submit]").isDisabled());
    await oNhap.fill("INVALID");
    await oNhap.press("Enter");
    await trang
      .locator("#discount-status")
      .filter({
        hasText: "không hợp lệ",
      })
      .waitFor();
    const phanHoi = trang.waitForResponse("**/api/discounts/preview");
    release();
    await (await phanHoi).finished();
    kiemTra.equal(await trang.locator("#discount-remove").isVisible(), false);
    kiemTra.match(await trang.locator("#xac-nhan-tong").innerText(), /30.000/);
    kiemTra.match(await trang.locator("#discount-status").innerText(), /không hợp lệ/);
  },
);
