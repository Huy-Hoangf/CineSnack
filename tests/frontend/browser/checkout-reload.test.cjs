const kiemThu = require("node:test");
const kiemTra = require("node:assert/strict");
const { chuanBi } = require("./helpers.cjs");
for (const thuDienTu of [null, "khach@example.test", "nhanvien@example.test"]) {
  kiemThu(
    `${thuDienTu || "guest"} reloads the created QR order without creating another order`,
    async (t) => {
      const ungDungTest = await chuanBi(t);
      const trang = await ungDungTest.trangMoi();
      const nhanVien = thuDienTu === "nhanvien@example.test";
      if (thuDienTu) await ungDungTest.dangNhap(trang, thuDienTu);
      else await ungDungTest.mo(trang, "index.html");
      await trang.evaluate(() =>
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
                name: "Nước ngọt",
                quantity: 1,
                unitPrice: 30000,
              },
            ],
            combos: [],
          }),
        ),
      );
      // The in-memory fixture shares its creation handler at /api/orders.
      if (nhanVien)
        await trang.route("**/api/admin/orders", async (route) => {
          if (route.request().method() !== "POST") return route.continue();
          const phanHoi = await route.fetch({
            url: new URL("/api/orders", ungDungTest.goc).href,
          });
          await route.fulfill({
            response: phanHoi,
          });
        });
      await trang.route("**/payment-qr", (route) => {
        const order = [...ungDungTest.orders.values()][0].order;
        return route.fulfill({
          json: {
            amount: order.total,
            content: order.code,
            bankName: "MB",
            accountNo: "12345678",
            accountName: "Test",
            expiresAt: order.expiresAt,
            serverTime: new Date().toISOString(),
            imageUrl:
              'data:image/svg+xml,%3Csvg xmlns="http://www.w3.org/2000/svg" width="20" height="20"/%3E',
          },
        });
      });
      await ungDungTest.mo(trang, "checkout.html" + (nhanVien ? "?mode=counter" : ""));
      await trang.locator("#thanh-toan-bieu-mau button[type=submit]:enabled").waitFor();
      await trang.locator("#khach-email").fill(thuDienTu || "buyer@example.test");
      if (nhanVien) await trang.locator('input[name="paymentMethod"][value="transfer"]').check();
      await trang.locator("#mau-dong-y").check();
      await trang.locator("#thanh-toan-bieu-mau button[type=submit]").click();
      await trang.locator("#checkout-qr-image img").waitFor();
      const chiTiet = [...ungDungTest.orders.values()][0];
      const donHang = chiTiet.order;
      kiemTra.equal(await trang.evaluate(() => sessionStorage.getItem("cinesnack-gio-v2")), null);
      kiemTra.equal(new URL(trang.url()).searchParams.get("code"), donHang.code);
      kiemTra.equal(
        new URL(trang.url()).pathname,
        "/html/" + (nhanVien ? "admin.html" : "orders.html"),
      );
      const root = trang.locator(nhanVien ? "#don-chi-tiet" : "#chi-tiet-don");
      await trang.reload();
      await root.locator(".order-payment-qr img").waitFor();
      kiemTra.equal(await root.locator("#tai-lai-don").count(), 0);
      kiemTra.ok((await root.textContent()).includes(donHang.code));
      kiemTra.equal(ungDungTest.orders.size, 1);
      chiTiet.order.status = "DA_THANH_TOAN";
      chiTiet.invoices.forEach((invoice) => (invoice.status = "DA_THANH_TOAN"));
      await trang.reload();
      await root
        .locator("#trang-thai-don")
        .filter({
          hasText: "Đã thanh toán",
        })
        .waitFor();
      kiemTra.equal(await root.locator("#tai-lai-don").count(), 0);
      kiemTra.equal(await root.locator(".order-payment-qr").count(), 0);
      chiTiet.order.status = "HUY";
      await trang.reload();
      await root
        .locator("#trang-thai-don")
        .filter({
          hasText: "Đã hủy",
        })
        .waitFor();
      kiemTra.equal(await root.locator("#tai-lai-don").count(), 0);
      kiemTra.equal(await root.locator(".order-payment-qr").count(), 0);
      kiemTra.equal(ungDungTest.orders.size, 1);
      kiemTra.deepEqual(ungDungTest.loi, []);
    },
  );
}
