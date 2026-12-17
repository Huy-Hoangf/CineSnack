const kiemThu = require("node:test");
const kiemTra = require("node:assert/strict");
const { chuanBi } = require("./helpers.cjs");
async function checkout(t, delayed = false, autoConfirm = false) {
  const ungDungTest = await chuanBi(t),
    trang = await ungDungTest.trangMoi();
  const hienTai = Date.now();
  await trang.clock.install({
    time: new Date(hienTai),
  });
  await ungDungTest.mo(trang, "index.html");
  await trang.evaluate(
    ({ now }) =>
      sessionStorage.setItem(
        "cinesnack-gio-v2",
        JSON.stringify({
          version: 2,
          maSuatChieu: null,
          phim: null,
          suat: null,
          ghe: [],
          snacks: [
            {
              productId: 31,
              name: "Nước",
              quantity: 1,
              unitPrice: 30000,
            },
          ],
          combos: [],
        }),
      ),
    {
      now: hienTai,
    },
  );
  const donHang = {
    code: "DHTIMER",
    total: 30000,
    status: "CHO_THANH_TOAN",
    createdAt: new Date(hienTai).toISOString(),
    expiresAt: new Date(hienTai + 5000).toISOString(),
  };
  await trang.route("**/api/guest/orders", (r) =>
    r.fulfill({
      status: 201,
      json: donHang,
    }),
  );
  let release;
  const gate = new Promise((r) => (release = r));
  let requested;
  const pending = new Promise((r) => (requested = r));
  await trang.route("**/api/guest/orders/DHTIMER/payment-qr", async (r) => {
    requested();
    if (delayed) await gate;
    await r.fulfill({
      json: {
        autoConfirm,
        amount: 30000,
        content: donHang.code,
        accountNo: "12345678",
        bankName: "Demo",
        accountName: "CineSnack",
        imageUrl:
          'data:image/svg+xml,%3Csvg xmlns="http://www.w3.org/2000/svg" width="20" height="20"%3E%3Crect width="20" height="20"/%3E%3C/svg%3E',
        serverTime: donHang.createdAt,
        expiresAt: donHang.expiresAt,
      },
    });
  });
  await ungDungTest.mo(trang, "checkout.html");
  await trang.locator("#khach-email").fill("buyer@example.test");
  await trang.locator("#mau-dong-y").check();
  return {
    app: ungDungTest,
    page: trang,
    pending,
    release,
    order: donHang,
  };
}
kiemThu("checkout removes QR and shows paid order after SePay confirmation", async (t) => {
  const { app: ungDungTest, page: trang, order: donHang } = await checkout(t, false, true);
  await trang.route("**/api/guest/orders/DHTIMER", (r) =>
    r.fulfill({
      json: {
        order: {
          ...donHang,
          status: "DA_THANH_TOAN",
        },
        tickets: [],
        snacks: [],
      },
    }),
  );
  await trang.locator("#thanh-toan-bieu-mau button[type=submit]").click();
  await trang.locator("#checkout-qr-image img").waitFor();
  await trang.clock.fastForward(3100);
  const thanhCong = trang.getByRole("dialog", {
    name: "Bạn đã thanh toán thành công",
  });
  await thanhCong.getByText("Vui lòng kiểm tra email để nhận thông tin đơn hàng.").waitFor();
  kiemTra.equal(await trang.locator("#checkout-qr-dialog").isVisible(), false);
  kiemTra.equal(await trang.locator("#checkout-qr-image img").count(), 0);
  kiemTra.equal(
    await thanhCong
      .getByRole("link", {
        name: "Xem đơn",
      })
      .getAttribute("href"),
    "orders.html?code=DHTIMER&guest=1",
  );
  await thanhCong
    .getByRole("button", {
      name: "Đóng",
    })
    .click();
  await thanhCong.waitFor({
    state: "detached",
  });
  kiemTra.equal(await trang.locator("#checkout-open-qr").textContent(), "Xem đơn đã thanh toán");
  kiemTra.deepEqual(ungDungTest.loi, []);
});
kiemThu("checkout counts down and removes QR, download and copy actions at expiry", async (t) => {
  const { app: ungDungTest, page: trang } = await checkout(t);
  await trang.locator("#thanh-toan-bieu-mau button[type=submit]").click();
  await trang.locator("#checkout-qr-image img").waitFor();
  kiemTra.match(await trang.locator("#checkout-countdown").textContent(), /00:0[1-5]/);
  await trang.clock.fastForward(6000);
  kiemTra.equal(await trang.locator("#checkout-qr-image img").count(), 0);
  kiemTra.equal(await trang.locator("#checkout-download-qr").isVisible(), false);
  kiemTra.equal(await trang.locator("#checkout-copy-content").isDisabled(), true);
  kiemTra.match(await trang.locator("#checkout-qr-error").textContent(), /hết/);
  kiemTra.deepEqual(ungDungTest.loi, []);
});
kiemThu("a late QR response cannot restore expired payment actions", async (t) => {
  const { app: ungDungTest, page: trang, pending, release } = await checkout(t, true);
  await trang.locator("#thanh-toan-bieu-mau button[type=submit]").click();
  await pending;
  await trang.clock.fastForward(6000);
  release();
  await trang.waitForTimeout(100);
  kiemTra.equal(await trang.locator("#checkout-qr-image img").count(), 0);
  kiemTra.equal(await trang.locator("#checkout-open-qr").isDisabled(), true);
  kiemTra.deepEqual(ungDungTest.loi, []);
});
kiemThu("a QR response arriving before expiry cannot extend the checkout deadline", async (t) => {
  const { app: ungDungTest, page: trang, pending, release } = await checkout(t, true);
  await trang.locator("#thanh-toan-bieu-mau button[type=submit]").click();
  await pending;
  await trang.clock.fastForward(2000);
  release();
  await trang.locator("#checkout-qr-image img").waitFor();
  await trang.clock.fastForward(3500);
  kiemTra.equal(await trang.locator("#checkout-qr-image img").count(), 0);
  kiemTra.deepEqual(ungDungTest.loi, []);
});
kiemThu("a delayed order response does not extend the hold when QR is unavailable", async (t) => {
  const { app: ungDungTest, page: trang, order: donHang } = await checkout(t);
  let release, requested;
  const gate = new Promise((r) => (release = r)),
    pending = new Promise((r) => (requested = r));
  await trang.route("**/api/guest/orders", async (r) => {
    requested();
    await gate;
    await r.fulfill({
      status: 201,
      json: donHang,
    });
  });
  await trang.route("**/api/guest/orders/DHTIMER/payment-qr", (r) =>
    r.fulfill({
      status: 503,
      json: {
        message: "Chưa cấu hình QR",
      },
    }),
  );
  await trang.locator("#thanh-toan-bieu-mau button[type=submit]").click();
  await pending;
  await trang.clock.fastForward(2000);
  release();
  await trang
    .locator("#checkout-qr-error")
    .filter({
      hasText: "Chưa cấu hình QR",
    })
    .waitFor();
  await trang.clock.fastForward(3500);
  kiemTra.equal(await trang.locator("#checkout-countdown").textContent(), "00:00");
  kiemTra.equal(await trang.locator("#checkout-open-qr").isDisabled(), true);
  kiemTra.deepEqual(ungDungTest.loi, []);
});
kiemThu("a PNG finishing after expiry is revoked without restoring download", async (t) => {
  const { app: ungDungTest, page: trang } = await checkout(t);
  await trang.evaluate(() => {
    window.revoked = [];
    URL.revokeObjectURL = (duongDan) => window.revoked.push(duongDan);
    CineSnack.qrPngUrl = () => new Promise((resolve) => (window.finishPng = resolve));
  });
  await trang.locator("#thanh-toan-bieu-mau button[type=submit]").click();
  await trang.waitForFunction(() => typeof window.finishPng === "function");
  await trang.clock.fastForward(6000);
  await trang.evaluate(() => window.finishPng("blob:late-qr"));
  await trang.waitForFunction(() => window.revoked.includes("blob:late-qr"));
  kiemTra.equal(await trang.locator("#checkout-download-qr").isVisible(), false);
  kiemTra.deepEqual(ungDungTest.loi, []);
});
kiemThu(
  "order details count down even when QR API is unavailable and retire expired controls",
  async (t) => {
    const ungDungTest = await chuanBi(t),
      trang = await ungDungTest.trangMoi();
    const hienTai = Date.now();
    await trang.clock.install({
      time: new Date(hienTai),
    });
    const donHang = {
      code: "DHTIMER",
      status: "CHO_THANH_TOAN",
      total: 30000,
      email: "buyer@example.test",
      createdAt: new Date(hienTai).toISOString(),
      expiresAt: new Date(hienTai + 5000).toISOString(),
    };
    await trang.route("**/api/guest/orders?*", (r) =>
      r.fulfill({
        json: [donHang],
      }),
    );
    await trang.route("**/api/guest/orders/DHTIMER", (r) =>
      r.fulfill({
        json: {
          order: donHang,
          tickets: [],
          snacks: [],
        },
      }),
    );
    await trang.route("**/api/guest/orders/DHTIMER/payment-qr", (r) =>
      r.fulfill({
        status: 503,
        json: {
          message: "Chưa cấu hình QR",
        },
      }),
    );
    await ungDungTest.mo(trang, "orders.html?guest=1&code=DHTIMER");
    await trang.locator(".order-payment-qr output").waitFor();
    await trang.clock.fastForward(6000);
    kiemTra.match(await trang.locator(".order-payment-qr").textContent(), /hết thời gian/);
    kiemTra.equal(await trang.locator(".order-payment-qr img").count(), 0);
    kiemTra.deepEqual(ungDungTest.loi, []);
  },
);
kiemThu("returning to a cached checkout revalidates through the order page", async (t) => {
  const { app: ungDungTest, page: trang, order: donHang } = await checkout(t);
  const chiTiet = {
    order: {
      ...donHang,
      status: "CHO_THANH_TOAN",
      total: 30000,
      email: "buyer@example.test",
    },
    tickets: [],
    snacks: [],
  };
  await trang.route("**/api/guest/orders?*", (r) =>
    r.fulfill({
      json: [chiTiet.order],
    }),
  );
  await trang.route("**/api/guest/orders/DHTIMER", (r) =>
    r.fulfill({
      json: chiTiet,
    }),
  );
  await trang.locator("#thanh-toan-bieu-mau button[type=submit]").click();
  await trang.locator("#checkout-qr-image img").waitFor();
  await trang.evaluate(() =>
    window.dispatchEvent(
      new PageTransitionEvent("pageshow", {
        persisted: true,
      }),
    ),
  );
  await trang.waitForURL("**/orders.html?code=DHTIMER&guest=1");
  await trang.locator(".order-payment-qr").waitFor();
  kiemTra.deepEqual(ungDungTest.loi, []);
});
async function orderPage(t, skew = 0) {
  const ungDungTest = await chuanBi(t),
    trang = await ungDungTest.trangMoi();
  trang.setDefaultTimeout(5000);
  const hienTai = Date.now();
  await trang.clock.install({
    time: new Date(hienTai + skew),
  });
  const donHang = {
    code: "DHORDER",
    status: "CHO_THANH_TOAN",
    total: 30000,
    email: "buyer@example.test",
    createdAt: new Date(hienTai).toISOString(),
    expiresAt: new Date(hienTai + 5000).toISOString(),
  };
  const trangThai = {
    details: 0,
    qr: 0,
    failDetails: false,
  };
  await trang.route("**/api/guest/orders?*", (r) =>
    r.fulfill({
      json: [donHang],
    }),
  );
  await trang.route("**/api/guest/orders/DHORDER", (r) => {
    trangThai.details++;
    return trangThai.failDetails
      ? r.fulfill({
          status: 503,
          json: {
            message: "Không tải được đơn",
          },
        })
      : r.fulfill({
          json: {
            order: donHang,
            tickets: [],
            snacks: [],
          },
        });
  });
  await trang.route("**/api/guest/orders/DHORDER/payment-qr", (r) => {
    trangThai.qr++;
    return r.fulfill({
      json: {
        expiresAt: donHang.expiresAt,
        serverTime: new Date(hienTai).toISOString(),
        amount: 30000,
        content: donHang.code,
        accountNo: "12345678",
        imageUrl:
          'data:image/svg+xml,%3Csvg xmlns="http://www.w3.org/2000/svg" width="20" height="20"%3E%3Crect width="20" height="20"/%3E%3C/svg%3E',
      },
    });
  });
  await ungDungTest.mo(trang, "orders.html?guest=1&code=DHORDER");
  return {
    app: ungDungTest,
    page: trang,
    order: donHang,
    state: trangThai,
  };
}
kiemThu(
  "order QR requests authoritative server time before applying an ahead client clock",
  async (t) => {
    const { app: ungDungTest, page: trang, state: trangThai } = await orderPage(t, 7 * 60000);
    await trang.locator(".order-payment-qr img").waitFor();
    kiemTra.equal(trangThai.qr, 1);
    kiemTra.match(await trang.locator(".order-payment-qr output").textContent(), /00:0[1-5]/);
    await trang.clock.fastForward(6000);
    kiemTra.equal(await trang.locator(".order-payment-qr img").count(), 0);
    kiemTra.deepEqual(ungDungTest.loi, []);
  },
);
kiemThu(
  "cached order pages reload current state instead of preserving an expired QR",
  async (t) => {
    const { app: ungDungTest, page: trang, order: donHang, state: trangThai } = await orderPage(t);
    await trang.locator(".order-payment-qr img").waitFor();
    await trang.evaluate(() =>
      window.dispatchEvent(
        new PageTransitionEvent("pagehide", {
          persisted: true,
        }),
      ),
    );
    kiemTra.equal(await trang.locator(".order-payment-qr img").count(), 0);
    donHang.status = "HUY";
    await trang.clock.fastForward(6000);
    await trang.evaluate(() =>
      window.dispatchEvent(
        new PageTransitionEvent("pageshow", {
          persisted: true,
        }),
      ),
    );
    await trang
      .locator("#trang-thai-don")
      .filter({
        hasText: "Đã hủy",
      })
      .waitFor();
    kiemTra.ok(trangThai.details >= 2);
    kiemTra.equal(await trang.locator(".order-payment-qr img").count(), 0);
    kiemTra.deepEqual(ungDungTest.loi, []);
  },
);
kiemThu(
  "cancel success removes payment QR even when subsequent detail refresh fails",
  async (t) => {
    const { app: ungDungTest, page: trang, order: donHang, state: trangThai } = await orderPage(t);
    await trang.locator(".order-payment-qr img").waitFor();
    await trang.route("**/api/guest/orders/DHORDER/cancel", (r) => {
      trangThai.failDetails = true;
      return r.fulfill({
        json: {
          ...donHang,
          status: "HUY",
        },
      });
    });
    await trang.locator("#huy-don").click();
    await trang
      .getByText("Không tải được đơn", {
        exact: true,
      })
      .waitFor();
    kiemTra.equal(await trang.locator(".order-payment-qr img").count(), 0);
    kiemTra.equal(await trang.locator("#huy-don").isDisabled(), true);
    kiemTra.match(await trang.locator("#trang-thai-don").textContent(), /Đã hủy/);
    kiemTra.deepEqual(ungDungTest.loi, []);
  },
);
