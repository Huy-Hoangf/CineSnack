const kiemThu = require("node:test");
const kiemTra = require("node:assert/strict");
const { chuanBi } = require("./helpers.cjs");
kiemThu("Camera điền mã cho hai bước và không tự sử dụng lượt in hoặc soát vé", async (t) => {
  const ungDungTest = await chuanBi(t);
  const trang = await ungDungTest.trangMoi();
  trang.setDefaultTimeout(5000);
  await trang.route("**/assets/vendor/zxing-browser-0.2.1.min.js", (route) =>
    route.fulfill({
      contentType: "text/javascript",
      body: `window.ZXingBrowser = {
        BarcodeFormat: { QR_CODE: 11, CODE_128: 4 },
        BrowserMultiFormatReader: class {
          set possibleFormats(value) { window.cameraFormats = value; }
          async decodeFromVideoDevice(device, video, callback) {
            const controls = { stop() { window.cameraStopped = true; } };
            window.fakeCameraScan = (code) => callback({ getText: () => code }, null, controls);
            return controls;
          }
        }
      };`,
    }),
  );
  let issueCount = 0;
  let scanCount = 0;
  await trang.route("**/api/staff/tickets/issue", (route) => {
    issueCount++;
    return route.fulfill({
      json: {},
    });
  });
  await trang.route("**/api/staff/tickets/scan", (route) => {
    scanCount++;
    return route.fulfill({
      json: {
        ticket: {
          code: "VE456",
          seatCode: "A1",
          movieName: "Phim thử",
          roomName: "Phòng 01",
          startsAt: "2026-11-05T19:00:00+07:00",
        },
        checkedAt: "2026-11-05T18:45:00+07:00",
      },
    });
  });
  await ungDungTest.dangNhap(trang, "nhanvien@example.test", "theater.html");
  await trang.locator("#issue-camera-start").click();
  await trang.evaluate(() => window.fakeCameraScan("VE123"));
  kiemTra.equal(await trang.locator("#issue-code").inputValue(), "VE123");
  kiemTra.equal(issueCount, 0);
  kiemTra.deepEqual(await trang.evaluate(() => window.cameraFormats), [11, 4]);
  kiemTra.equal(await trang.evaluate(() => window.cameraStopped), true);
  await trang.locator("#choose-scan").click();
  await trang.locator("#checkin-camera-start").click();
  await trang.evaluate(() => window.fakeCameraScan("VE456"));
  kiemTra.equal(await trang.locator("#ticket-code").inputValue(), "VE456");
  kiemTra.equal(scanCount, 0);
  await trang.locator('#checkin-form button[type="submit"]').click();
  await trang.getByText("Đã soát vé · Ghế A1").waitFor();
  kiemTra.equal(scanCount, 1);
  kiemTra.deepEqual(ungDungTest.loi, []);
});
kiemThu("Thư viện đọc được mã CODE128 đang in trên vé", async (t) => {
  const ungDungTest = await chuanBi(t);
  const trang = await ungDungTest.trangMoi();
  await ungDungTest.mo(trang, "theater.html");
  const decoded = await trang.evaluate(async () => {
    const svg = document.createElementNS("http://www.w3.org/2000/svg", "svg");
    JsBarcode(svg, "VE123", {
      format: "CODE128",
      width: 3,
      height: 100,
      margin: 20,
      displayValue: false,
    });
    const image = new Image();
    const duongDan = URL.createObjectURL(
      new Blob([new XMLSerializer().serializeToString(svg)], {
        type: "image/svg+xml",
      }),
    );
    try {
      image.src = duongDan;
      await image.decode();
      const reader = new ZXingBrowser.BrowserMultiFormatOneDReader();
      return (await reader.decodeFromImageElement(image)).getText();
    } finally {
      URL.revokeObjectURL(duongDan);
    }
  });
  kiemTra.equal(decoded, "VE123");
});
