const kiemThu = require("node:test");
const kiemTra = require("node:assert/strict");
const { chuanBi } = require("./helpers.cjs");
kiemThu("paid electronic tickets render readable CODE128 barcodes until checked in", async (t) => {
  const ungDungTest = await chuanBi(t);
  const nguCanh = await ungDungTest.browser.newContext({
    viewport: {
      width: 390,
      height: 844,
    },
    deviceScaleFactor: 2,
  });
  const trang = await nguCanh.newPage();
  trang.on("pageerror", (loi) => ungDungTest.loi.push(loi.message));
  const duLieu = {
    order: {
      code: "DHVE",
      status: "DA_THANH_TOAN",
      total: 160000,
      email: "buyer@example.test",
      createdAt: new Date().toISOString(),
    },
    snacks: [],
    tickets: [
      {
        code: "VEa83a59b6b32cb43ebf091fc12adf",
        seatCode: "A1",
        status: "DA_THANH_TOAN",
        unitPrice: 80000,
      },
      {
        code: "VE2",
        seatCode: "A2",
        status: "DA_THANH_TOAN",
        unitPrice: 80000,
      },
    ],
  };
  await trang.route("**/api/guest/orders?*", (r) =>
    r.fulfill({
      json: [duLieu.order],
    }),
  );
  await trang.route("**/api/guest/orders/DHVE", (r) =>
    r.fulfill({
      json: duLieu,
    }),
  );
  await trang.route("**/api/guest/orders/DHVE/invoices", (r) =>
    r.fulfill({
      json: [],
    }),
  );
  await ungDungTest.mo(trang, "orders.html?guest=1&code=DHVE");
  const cacVe = trang.locator(".ticket-codes");
  await cacVe.locator("summary").click();
  const symbols = cacVe.getByRole("img");
  kiemTra.equal(await symbols.count(), 2);
  const decoded = [];
  for (const barcode of await symbols.all()) {
    const png = await barcode.screenshot();
    decoded.push(
      await trang.evaluate(
        async (nguon) => {
          const ketQua = await new ZXingBrowser.BrowserMultiFormatReader().decodeFromImageUrl(
            nguon,
          );
          return [ZXingBrowser.BarcodeFormat[ketQua.getBarcodeFormat()], ketQua.getText()];
        },
        "data:image/png;base64," + png.toString("base64"),
      ),
    );
  }
  kiemTra.deepEqual(decoded, [
    ["CODE_128", "VEa83a59b6b32cb43ebf091fc12adf"],
    ["CODE_128", "VE2"],
  ]);
  duLieu.tickets[1].status = "DA_SOAT";
  await trang.reload();
  await cacVe.locator("summary").click();
  const daDung = cacVe.locator("li").filter({
    hasText: "Vé đã soát",
  });
  kiemTra.match(await daDung.innerText(), /VE2/);
  kiemTra.equal(await daDung.getByRole("img").count(), 0);
  kiemTra.equal(await symbols.count(), 1);
  await trang.route("**/JsBarcode.code128-3.11.6.min.js", (r) =>
    r.fulfill({
      body: "",
    }),
  );
  await trang.reload();
  await cacVe.locator("summary").click();
  const dau = cacVe.locator("li").first();
  kiemTra.match(await dau.innerText(), /VEa83a59b6b32cb43ebf091fc12adf/);
  kiemTra.match(await dau.innerText(), /dùng mã văn bản/);
  kiemTra.equal(await symbols.count(), 0);
  kiemTra.deepEqual(ungDungTest.loi, []);
});
