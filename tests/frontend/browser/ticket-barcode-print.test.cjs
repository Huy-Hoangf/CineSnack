const kiemThu = require("node:test");
const kiemTra = require("node:assert/strict");
const duongDan = require("node:path");
const { chuanBi } = require("./helpers.cjs");
kiemThu(
  "reprint requires a reason and preserves the request key across a lost response",
  async (t) => {
    const ungDungTest = await chuanBi(t),
      trang = await ungDungTest.trangMoi();
    await trang.setContent('<html lang="vi"><body></body></html>');
    await trang.addScriptTag({
      path: duongDan.resolve("src/main/resources/UI/assets/vendor/JsBarcode.code128-3.11.6.min.js"),
    });
    await trang.evaluate(() => {
      window.CineSnack = {
        dinhDangSuat: (x) => x,
        dinhDangTien: (x) => x,
      };
      window.requests = [];
      window.promptCount = 0;
      window.prompt = () => {
        window.promptCount++;
        return "Máy in hết giấy";
      };
      window.CineSnackApi = {
        goi: async (_, tuyChon) => {
          requests.push(structuredClone(tuyChon.body));
          throw new Error("Mất kết nối sau khi gửi yêu cầu");
        },
      };
    });
    await trang.addScriptTag({
      path: duongDan.resolve("src/main/resources/UI/assets/js/ticket-print.js"),
    });
    await trang.evaluate(() => {
      const nut = CineSnackPrint.ticketsButton(
        [
          {
            code: "VE1",
            seatCode: "A1",
            movieName: "Phim",
            roomName: "Phòng 1",
            unitPrice: 50000,
            startsAt: "2026-11-15T20:00:00+07:00",
            status: "DA_THANH_TOAN",
            printed: true,
          },
        ],
        async (_, action) => {
          try {
            await action();
          } catch (_) {}
        },
      );
      document.body.append(nut);
    });
    await trang
      .getByRole("button", {
        name: "In lại vé từng ghế",
      })
      .click();
    await trang
      .getByRole("button", {
        name: "In lại vé từng ghế",
      })
      .click();
    const requests = await trang.evaluate(() => window.requests);
    kiemTra.equal(requests.length, 2);
    kiemTra.deepEqual(requests[0], requests[1]);
    kiemTra.deepEqual(requests[0].codes, ["VE1"]);
    kiemTra.equal(requests[0].reason, "Máy in hết giấy");
    kiemTra.match(requests[0].requestId, /^[a-f0-9-]{36}$/);
    kiemTra.equal(await trang.evaluate(() => window.promptCount), 1);
    kiemTra.deepEqual(ungDungTest.loi, []);
  },
);
kiemThu("separate ticket pages and snack invoice contain decodable CODE128 barcodes", async (t) => {
  const ungDungTest = await chuanBi(t);
  const trang = await ungDungTest.trangMoi();
  await trang.setContent('<html lang="vi"><body></body></html>');
  for (const file of [
    "vendor/JsBarcode.code128-3.11.6.min.js",
    "vendor/zxing-browser-0.2.1.min.js",
  ])
    await trang.addScriptTag({
      path: duongDan.resolve("src/main/resources/UI/assets", file),
    });
  await trang.evaluate(() => {
    window.CineSnack = {
      dinhDangSuat: (x) => x,
      dinhDangTien: (x) => x + "đ",
    };
    window.tickets = ["VE12345678901234567890123456789", "VE22345678901234567890123456789"].map(
      (ma, i) => ({
        code: ma,
        movieName: "Dune: Hành tinh cát",
        roomName: "Phòng 08",
        seatCode: "D" + (i + 4),
        startsAt: "20:00 · 15/11/2026",
        status: "DA_THANH_TOAN",
        unitPrice: 75000,
      }),
    );
    window.CineSnackApi = {
      goi: async (url, tuyChon) => {
        window.claim = {
          url,
          codes: tuyChon.body.codes,
        };
        return tickets.map((ve) => ({
          ticket: ve,
        }));
      },
    };
  });
  await trang.addScriptTag({
    path: duongDan.resolve("src/main/resources/UI/assets/js/ticket-print.js"),
  });
  await trang.evaluate(async () => {
    const b = CineSnackPrint.ticketsButton(tickets, async (_, action) => {
      try {
        await action();
      } catch (e) {
        window.printError = e.message;
      }
    });
    document.body.append(b);
    b.click();
  });
  await trang.waitForFunction(
    () =>
      document.querySelector("#cinema-print-frame")?.contentDocument.querySelectorAll("article")
        .length === 2,
  );
  kiemTra.equal(await trang.evaluate(() => window.printError), undefined);
  kiemTra.deepEqual(
    await trang.evaluate(() => claim.codes),
    await trang.evaluate(() => tickets.map((t) => t.code)),
  );
  async function decode() {
    return trang.evaluate(async () => {
      const doc = document.querySelector("#cinema-print-frame").contentDocument;
      const values = [];
      for (const svg of doc.querySelectorAll("svg")) {
        const img = new Image();
        const url = URL.createObjectURL(
          new Blob([new XMLSerializer().serializeToString(svg)], {
            type: "image/svg+xml",
          }),
        );
        try {
          img.src = url;
          await img.decode();
          values.push(
            (
              await new ZXingBrowser.BrowserMultiFormatReader().decodeFromImageElement(img)
            ).getText(),
          );
        } finally {
          URL.revokeObjectURL(url);
        }
      }
      return values;
    });
  }
  kiemTra.deepEqual(await decode(), await trang.evaluate(() => tickets.map((t) => t.code)));
  const html = await trang.evaluate(
    () => document.querySelector("#cinema-print-frame").contentDocument.documentElement.outerHTML,
  );
  const preview = await ungDungTest.trangMoi();
  await preview.setContent(html);
  const pdf = await preview.pdf({
    preferCSSPageSize: true,
  });
  kiemTra.equal((pdf.toString("latin1").match(/\/Type\s*\/Page\b/g) || []).length, 2);
  await trang.evaluate(() => {
    const b = CineSnackPrint.invoiceButton({
      type: "BONG_NUOC",
      code: "HDB1234567890123456789012345678",
      issuedAt: "15/11/2026",
      total: 59000,
      lines: [
        {
          quantity: 1,
          description: "Combo bỏng nước",
          unitPrice: 59000,
        },
      ],
    });
    document.body.append(b);
    b.click();
  });
  await trang.waitForFunction(() =>
    document.querySelector("#cinema-print-frame")?.contentDocument.querySelector(".cinema-invoice"),
  );
  kiemTra.deepEqual(await decode(), ["HDB1234567890123456789012345678"]);
  kiemTra.deepEqual(ungDungTest.loi, []);
});
kiemThu("snack counter accepts barcode Enter and displays a reused-code rejection", async (t) => {
  const ungDungTest = await chuanBi(t);
  const trang = await ungDungTest.trangMoi();
  let scans = 0;
  await trang.route("**/api/admin/orders/snack-pickups", (r) =>
    r.fulfill({
      json: [],
    }),
  );
  await trang.route("**/api/admin/orders/snack-pickups/scan", (r) => {
    kiemTra.equal(r.request().postDataJSON().code, "HDB1");
    scans++;
    return scans === 1
      ? r.fulfill({
          json: {
            deliveredLines: 2,
          },
        })
      : r.fulfill({
          status: 409,
          json: {
            message: "Hóa đơn đã nhận hết",
          },
        });
  });
  await ungDungTest.dangNhap(trang, "nhanvien@example.test", "admin.html");
  await trang.locator('[data-muc="giao"]').click();
  await trang.locator("#giao-scan-code").fill("HDB1");
  await trang.locator("#giao-scan-code").press("Enter");
  await trang
    .locator("#giao-scan-result")
    .filter({
      hasText: "Đã giao 2",
    })
    .waitFor();
  kiemTra.equal(await trang.locator("#giao-scan-code").inputValue(), "");
  await trang.locator("#giao-scan-code").fill("HDB1");
  await trang.locator("#giao-scan-code").press("Enter");
  await trang
    .locator("#giao-scan-result")
    .filter({
      hasText: "Hóa đơn đã nhận hết",
    })
    .waitFor();
  kiemTra.equal(scans, 2);
  kiemTra.deepEqual(ungDungTest.loi, []);
});
kiemThu("pickup groups orders, keeps pending lines and restores the mobile queue", async (t) => {
  const ungDungTest = await chuanBi(t),
    trang = await ungDungTest.trangMoi();
  let cacDongChiTiet = [
    {
      orderCode: "CS01",
      itemId: 12,
      name: "Bắp",
      quantity: 2,
      email: "buyer@example.test",
    },
    {
      orderCode: "CS01",
      itemId: 13,
      name: "Nước",
      quantity: 1,
    },
    {
      orderCode: "CS02",
      itemId: 14,
      name: "Combo",
      quantity: 1,
    },
  ];
  await trang.route("**/api/admin/orders/snack-pickups", (r) =>
    r.fulfill({
      json: cacDongChiTiet,
    }),
  );
  await trang.route("**/api/admin/orders/CS01/snacks/*/deliver", (r) => {
    kiemTra.equal(r.request().method(), "POST");
    const maSo = Number(r.request().url().split("/").at(-2));
    cacDongChiTiet = cacDongChiTiet.filter((matHang) => matHang.itemId !== maSo);
    return r.fulfill({
      json: {},
    });
  });
  await ungDungTest.dangNhap(trang, "nhanvien@example.test", "admin.html");
  await trang.locator('[data-muc="giao"]').click();
  const donHang = trang.getByRole("button", {
    name: /CS01.*Chờ nhận/,
  });
  await donHang.click();
  kiemTra.equal(await trang.locator(".pickup-order").count(), 2);
  await trang
    .getByRole("button", {
      name: "Giao món này 2 × Bắp, đơn CS01",
    })
    .click();
  await donHang
    .filter({
      hasText: "1 dòng món",
    })
    .waitFor();
  await trang.setViewportSize({
    width: 390,
    height: 844,
  });
  await donHang.click();
  await trang.locator("#pickup-dialog[open]").waitFor();
  await trang
    .getByRole("button", {
      name: "← Hàng chờ",
    })
    .click();
  await trang.waitForFunction(() => document.activeElement?.classList.contains("pickup-order"));
  await donHang.click();
  await trang
    .getByRole("button", {
      name: "Giao món này 1 × Nước, đơn CS01",
    })
    .click();
  await trang.locator("#pickup-dialog").waitFor({
    state: "hidden",
  });
  await trang
    .getByRole("button", {
      name: /CS02.*Chờ nhận/,
    })
    .waitFor();
  kiemTra.equal(await donHang.count(), 0);
  kiemTra.deepEqual(ungDungTest.loi, []);
});
