const kiemThu = require("node:test");
const kiemTra = require("node:assert/strict");
const { chuanBi } = require("./helpers.cjs");
async function loginDefault(m, p, thuDienTu, next) {
  await m.mo(p, "authentication.html" + (next ? "?next=" + encodeURIComponent(next) : ""));
  await p.locator("#email").fill(thuDienTu);
  await p.locator("#mat-khau").fill("MoPhong123!");
  await p.locator("#gui-tai-khoan").click();
  const dich = next ?? (thuDienTu === "khach@example.test" ? "orders.html" : "admin.html");
  await p.waitForURL(new URL(dich, m.goc).href, {
    waitUntil: "domcontentloaded",
    timeout: 15_000,
  });
}
async function csrf(m, p) {
  return (await p.request.get(new URL("/api/csrf", m.goc).href)).json();
}
async function taoDon(m, p, duongDan = "/api/orders", ghe = 11) {
  const token = await csrf(m, p);
  const res = await p.request.post(new URL(duongDan, m.goc).href, {
    headers: {
      [token.headerName]: token.token,
    },
    data: {
      email: "buyer@example.test",
      showTimeId: ghe === null ? null : 101,
      seatIds: ghe === null ? [] : [ghe],
      snacks: [],
      combos:
        ghe === null
          ? [
              {
                comboId: 21,
                quantity: 1,
              },
            ]
          : [],
    },
  });
  kiemTra.equal(res.status(), 201);
  return res.json();
}
kiemThu("Khách đã đăng nhập chỉ xem lịch sử đơn của tài khoản", async (t) => {
  const m = await chuanBi(t),
    trang = await m.trangMoi();
  const guest = await taoDon(m, trang, "/api/guest/orders", null);
  await loginDefault(m, trang, "khach@example.test");
  const own = await taoDon(m, trang, "/api/orders", 12);
  let guestRequests = 0;
  trang.on("request", (yeuCau) => {
    if (new URL(yeuCau.url()).pathname.startsWith("/api/guest/orders")) guestRequests++;
  });
  await m.mo(trang, "orders.html?code=" + guest.code + "&guest=1");
  await trang
    .locator("#ma-don")
    .filter({
      hasText: own.code,
    })
    .waitFor();
  kiemTra.equal(await trang.locator("#orders-scope").count(), 0);
  kiemTra.equal(await trang.locator("#tai-lai-don").count(), 0);
  kiemTra.equal(await trang.locator("#danh-sach-don").getByText(guest.code).count(), 0);
  await m.mo(trang, "orders.html?code=" + guest.code);
  await trang
    .locator("#don-loi")
    .filter({
      hasText: /\S/,
    })
    .waitFor();
  kiemTra.equal(await trang.locator("#ma-don").count(), 0);
  kiemTra.equal(guestRequests, 0);
  kiemTra.deepEqual(m.loi, []);
});
kiemThu(
  "4 role: default login, customer next, styled header and privileged navigation",
  async (t) => {
    const m = await chuanBi(t);
    for (const [thuDienTu, vaiTro, dich] of [
      ["khach@example.test", "User", "orders.html"],
      ["nhanvien@example.test", "Staff", "admin.html"],
      ["admin@example.test", "Admin", "admin.html"],
    ]) {
      const p = await m.trangMoi();
      await loginDefault(m, p, thuDienTu);
      kiemTra.ok(p.url().endsWith(dich), `${vaiTro} must enter ${dich}`);
      if (vaiTro !== "User") {
        await p
          .locator("#admin-role")
          .filter({
            hasText: vaiTro === "Admin" ? "Quản trị viên" : "Nhân viên quầy",
          })
          .waitFor({
            timeout: 5000,
          });
        kiemTra.equal(await p.locator('[data-muc="don"]').isVisible(), true);
        await p.locator('[data-muc="don"]').click();
        kiemTra.equal(await p.locator('[data-loc-don="DA_THANH_TOAN"]').isVisible(), true);
        kiemTra.equal(await p.locator('[data-muc="phim"]').isVisible(), vaiTro === "Admin");
        kiemTra.equal(await p.locator('[data-muc="suat"]').isVisible(), vaiTro === "Admin");
        kiemTra.equal(await p.locator('[data-muc="ghe"]').count(), 0);
        const logoutStyle = await p.locator("#admin-logout").evaluate((nut) => {
          const style = getComputedStyle(nut);
          return {
            border: parseFloat(style.borderTopWidth),
            height: nut.offsetHeight,
          };
        });
        kiemTra.ok(logoutStyle.border >= 1, "Logout must have a visible button border");
        kiemTra.ok(logoutStyle.height >= 44, "Logout must have an accessible touch target");
        await p.locator("#admin-logout").click();
        await p.waitForURL("**/index.html", {
          timeout: 5000,
        });
        kiemTra.equal((await p.request.get(new URL("/api/auth/me", m.goc).href)).status(), 401);
      }
      await m.mo(p, "index.html");
      await p.locator(".thao-tac-tai-khoan .nut-tai-khoan").first().waitFor({
        timeout: 5000,
      });
      kiemTra.equal(
        await p
          .locator(
            ".thao-tac-tai-khoan > a:not(.nut-tai-khoan), .thao-tac-tai-khoan > button:not(.nut-tai-khoan)",
          )
          .count(),
        0,
      );
    }
    const customer = await m.trangMoi();
    await loginDefault(m, customer, "khach@example.test", "checkout.html");
    kiemTra.ok(customer.url().endsWith("checkout.html"));
    kiemTra.deepEqual(m.loi, []);
  },
);
kiemThu(
  "Guest checkout requires email; own-session orders/invoices, cross-session denied; staff queue has both buyers",
  async (t) => {
    const m = await chuanBi(t),
      guest = await m.trangMoi(),
      other = await m.trangMoi(),
      nhanVien = await m.trangMoi();
    await m.mo(guest, "booking.html?phim=1");
    await guest.locator('#chon-gio label:has(input[value="101"])').click();
    await guest.locator('[data-ghe-id="11"]').click();
    await guest.locator("#tiep-dat-ve").click();
    await guest.waitForURL("**/checkout.html");
    await guest.locator("#mau-dong-y").check();
    await guest.locator("#thanh-toan-bieu-mau button[type=submit]").click();
    kiemTra.equal(m.orders.size, 0, "Browser required email must prevent guest creation");
    await guest.locator("#khach-email").fill("guest@example.test");
    let sent;
    guest.on("request", (r) => {
      if (r.method() === "POST" && new URL(r.url()).pathname === "/api/guest/orders")
        sent = r.postDataJSON();
    });
    await guest.locator("#thanh-toan-bieu-mau button[type=submit]").click();
    await guest.locator("#checkout-order-link").click();
    await guest.waitForURL("**/orders.html?code=*", {
      timeout: 5000,
    });
    await guest.locator("#ma-don").waitFor({
      timeout: 5000,
    });
    const ma = await guest.locator("#ma-don").textContent();
    kiemTra.deepEqual(sent.seatIds, [11]);
    kiemTra.equal(sent.userId, undefined);
    kiemTra.equal(m.orders.get(ma).order.userId, null);
    kiemTra.match(await guest.locator(".suat-trong-don").textContent(), /Chuyến phiêu lưu CineSnack/);
    kiemTra.match(await guest.locator(".suat-trong-don").textContent(), /Phòng 01/);
    kiemTra.match(await guest.locator(".suat-trong-don").textContent(), /Ghế A1/);
    kiemTra.equal(await guest.locator("#mau-tien-mat").count(), 0);
    await csrf(m, other);
    for (const suffix of ["", "/invoices"]) {
      const res = await other.request.get(new URL(`/api/guest/orders/${ma}${suffix}`, m.goc).href);
      kiemTra.equal(
        res.status(),
        403,
        "Another browser cannot access guest order using known code",
      );
    }
    const otherToken = await csrf(m, other);
    const forbiddenCancel = await other.request.post(
      new URL(`/api/guest/orders/${ma}/cancel`, m.goc).href,
      {
        headers: {
          [otherToken.headerName]: otherToken.token,
        },
      },
    );
    kiemTra.equal(forbiddenCancel.status(), 403);
    await m.dangNhap(other, "khach@example.test");
    const userOrder = await taoDon(m, other, "/api/orders", 12);
    await loginDefault(m, nhanVien, "nhanvien@example.test");
    await nhanVien.locator(`[data-don="${ma}"]`).first().waitFor();
    await nhanVien.locator(`[data-don="${userOrder.code}"]`).first().waitFor();
    await nhanVien.locator(`[data-don="${ma}"]`).first().click();
    await nhanVien.locator("#tien-khach-dua").fill("100000");
    await nhanVien.locator("#nhan-tien").click();
    await nhanVien
      .locator("#trang-thai-don")
      .filter({
        hasText: "Đã thanh toán",
      })
      .waitFor();
    await guest
      .locator("#danh-sach-don button")
      .filter({
        hasText: ma,
      })
      .click();
    await guest.locator("#hoa-don article").waitFor({
      timeout: 5000,
    });
    kiemTra.equal(await guest.locator("#huy-don").isEnabled(), false);
    const sau = await taoDon(m, guest, "/api/guest/orders", 13);
    const ownToken = await csrf(m, guest);
    const canceled = await guest.request.post(
      new URL(`/api/guest/orders/${sau.code}/cancel`, m.goc).href,
      {
        headers: {
          [ownToken.headerName]: ownToken.token,
        },
      },
    );
    kiemTra.equal(canceled.status(), 200);
    kiemTra.equal((await canceled.json()).status, "HUY");
    kiemTra.deepEqual(m.loi, []);
  },
);
kiemThu(
  "Admin movie/show CRUD through forms; staff API cannot mutate, no seat map editor",
  async (t) => {
    const m = await chuanBi(t),
      quanTri = await m.trangMoi(),
      nhanVien = await m.trangMoi();
    quanTri.on("dialog", (d) => d.accept());
    await loginDefault(m, quanTri, "admin@example.test");
    await quanTri.locator('[data-muc="phim"]').click();
    await quanTri.locator("#them-phim").click();
    const bieuMau = quanTri.locator("#phim-form");
    for (const [ten, giaTri] of Object.entries({
      name: "Phim mới <script>bad()</script>",
      genre: "Hành động",
      duration: "95",
    }))
      await bieuMau.locator(`[name="${ten}"]`).fill(giaTri);
    await bieuMau.locator('[name="ageRating"]').selectOption("T13");
    await bieuMau.locator('[name="format"]').selectOption("2D");
    await bieuMau.locator('[name="status"]').selectOption("DANG_CHIEU");
    await bieuMau.locator('button[type="submit"]').click();
    await quanTri.locator('[data-sua-phim="2"]').waitFor({
      timeout: 5000,
    });
    await quanTri.locator('[data-sua-phim="2"]').click();
    await bieuMau.locator('[name="name"]').fill("Phim đã sửa");
    await bieuMau.locator('button[type="submit"]').click();
    await quanTri
      .locator("#quan-tri-phim")
      .filter({
        hasText: "Phim đã sửa",
      })
      .waitFor();
    await quanTri.locator('[data-muc="suat"]').click();
    await quanTri
      .getByRole("button", {
        name: "Danh sách",
        exact: true,
      })
      .click();
    await quanTri.route("**/api/admin/showtimes/availability?*", (route) => {
      const ngay = new URL(route.request().url()).searchParams.get("date");
      return route.fulfill({
        json: [
          {
            somNhat: ngay + "T09:00",
            muonNhat: ngay + "T20:00",
          },
        ],
      });
    });
    await quanTri.route("**/api/admin/showtimes/batch", async (route) => {
      const [suat] = route.request().postDataJSON().dsSuat;
      const duongDan = new URL(route.request().url());
      duongDan.pathname = "/api/admin/showtimes";
      const phanHoi = await route.fetch({
        url: duongDan.href,
        postData: suat,
      });
      await route.fulfill({
        status: phanHoi.status(),
        json: [await phanHoi.json()],
      });
    });
    await quanTri.locator("#them-suat").click();
    const formThem = quanTri.locator("#nhieu-suat-form");
    await formThem.locator("#nhieu-suat-phim").selectOption("2");
    await formThem.locator('[data-truong="phong"]').selectOption("1");
    const ngayChieu = new Date(Date.now() + 86400000).toISOString().slice(0, 10);
    await formThem.locator('[data-truong="ngay"]').fill(ngayChieu);
    await formThem.locator('[data-truong="gio"]').selectOption(ngayChieu + "T09:00:00");
    const taoSuat = quanTri.waitForRequest("**/api/admin/showtimes/batch");
    await formThem
      .getByRole("button", {
        name: "Lưu suất chiếu",
        exact: true,
      })
      .click();
    const [noiDungSuat] = (await taoSuat).postDataJSON().dsSuat;
    kiemTra.equal(noiDungSuat.pricingMode, "POLICY");
    kiemTra.equal(noiDungSuat.status, "SAP_CHIEU");
    kiemTra.equal(noiDungSuat.price, undefined);
    await quanTri.locator('[data-edit-show="102"]').waitFor({
      timeout: 5000,
    });
    await quanTri.locator('[data-edit-show="102"]').click();
    const show = quanTri.locator("#suat-form");
    kiemTra.equal(await show.locator('select[name="status"]').count(), 0);
    await show.locator('[name="pricingMode"]').selectOption("MANUAL");
    await show.locator('[name="price"]').fill("0");
    kiemTra.equal(await show.evaluate((form) => form.checkValidity()), false);
    await show.locator('[name="price"]').fill("85000");
    await show.locator('button[type="submit"]').click();
    await quanTri.locator('[data-delete-show="102"]').click();
    await quanTri.locator("#confirm-delete").click();
    await quanTri.locator('[data-edit-show="102"]').waitFor({
      state: "detached",
      timeout: 5000,
    });
    await quanTri.locator('[data-muc="phim"]').click();
    await quanTri.locator('[data-delete-movie="2"]').click();
    await quanTri.locator("#confirm-delete").click();
    await quanTri.locator('[data-sua-phim="2"]').waitFor({
      state: "detached",
      timeout: 5000,
    });
    await loginDefault(m, nhanVien, "nhanvien@example.test");
    const token = await csrf(m, nhanVien);
    for (const resource of ["movies", "showtimes"])
      for (const phuongThuc of ["POST", "PUT", "DELETE"]) {
        const phanHoi = await nhanVien.request.fetch(
          new URL(`/api/admin/${resource}${phuongThuc === "POST" ? "" : "/1"}`, m.goc).href,
          {
            method: phuongThuc,
            headers: {
              [token.headerName]: token.token,
            },
            ...(phuongThuc === "DELETE"
              ? {}
              : {
                  data: {},
                }),
          },
        );
        kiemTra.equal(phanHoi.status(), 403);
      }
    kiemTra.equal(await quanTri.locator('[data-muc="ghe"]').count(), 0);
    kiemTra.deepEqual(m.loi, []);
  },
);
kiemThu("Staff tìm mã đơn Guest ở ngoài trang hiện tại bằng truy vấn toàn rạp", async (t) => {
  const m = await chuanBi(t),
    guest = await m.trangMoi(),
    nhanVien = await m.trangMoi();
  const oldOrder = await taoDon(m, guest, "/api/guest/orders", null);
  await m.dangNhap(nhanVien, "nhanvien@example.test", "admin.html");
  for (let i = 0; i < 21; i++) await taoDon(m, nhanVien, "/api/orders", null);
  await m.mo(nhanVien, "admin.html");
  await nhanVien.locator("#quan-tri-don tr").first().waitFor();
  kiemTra.equal(await nhanVien.locator(`[data-don="${oldOrder.code}"]`).count(), 0);
  await nhanVien.locator('[data-muc="don"]').click();
  await nhanVien.locator("#quan-tri-don-tim").fill(oldOrder.code);
  await nhanVien.locator(`#quan-tri-don [data-don="${oldOrder.code}"]`).waitFor({
    timeout: 5000,
  });
  kiemTra.deepEqual(m.loi, []);
});
