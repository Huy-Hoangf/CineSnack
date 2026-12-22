const kiemThu = require("node:test");
const kiemTra = require("node:assert/strict");
const { chuanBi } = require("./helpers.cjs");
kiemThu("Refresh cũ cùng đơn không ghi đè biên nhận thu tiền", async (t) => {
  const m = await chuanBi(t),
    khach = await m.trangMoi(),
    nhanVien = await m.trangMoi();
  await m.dangNhap(khach, "khach@example.test", "orders.html");
  const csrf = await (await khach.request.get(new URL("/api/csrf", m.goc).href)).json();
  const daTao = await khach.request.post(new URL("/api/orders", m.goc).href, {
    headers: {
      [csrf.headerName]: csrf.token,
    },
    data: {
      email: "khach@example.test",
      showTimeId: 101,
      seatIds: [11],
      snacks: [],
      combos: [],
    },
  });
  const donHang = await daTao.json();
  await m.dangNhap(nhanVien, "nhanvien@example.test", "admin.html");
  await nhanVien.locator(`[data-don="${donHang.code}"]`).first().click();
  await nhanVien.locator("#mau-tien-mat").waitFor();
  let release,
    captured,
    delivered,
    once = false;
  const capture = new Promise((r) => {
    captured = r;
  });
  const done = new Promise((r) => {
    delivered = r;
  });
  await nhanVien.route("**/api/orders/" + donHang.code, async (route) => {
    if (once) return route.continue();
    once = true;
    const phanHoi = await route.fetch();
    captured();
    await new Promise((r) => {
      release = r;
    });
    await route.fulfill({
      response: phanHoi,
    });
    delivered();
  });
  await nhanVien.evaluate((ma) => {
    const box = document.querySelector("#don-chi-tiet");
    void CineSnackDonHang.hienChiTiet(box, ma, {
      role: "NHAN_VIEN",
    });
  }, donHang.code);
  await capture;
  await nhanVien.locator("#tien-khach-dua").fill("100000");
  await nhanVien.locator("#nhan-tien").click();
  await nhanVien.locator("#tien-thua").waitFor();
  release();
  await done;
  await nhanVien.waitForTimeout(150);
  kiemTra.match(await nhanVien.locator("#trang-thai-don").textContent(), /Đã thanh toán/);
  kiemTra.equal(await nhanVien.locator("#nhan-tien").isVisible(), false);
  kiemTra.match(await nhanVien.locator("#tien-thua").textContent(), /20.000/);
  kiemTra.equal(m.orders.get(donHang.code).payments.length, 1);
  kiemTra.deepEqual(m.loi, []);
});
kiemThu("Banner giữ ảnh và nút đặt vé của slide hiện tại khi ảnh kế tiếp tải chậm", async (t) => {
  const ungDungTest = await chuanBi(t);
  const trang = await ungDungTest.trangMoi();
  await trang.emulateMedia({
    reducedMotion: "reduce",
  });
  const dau = ungDungTest.catalog.movie;
  const next = {
    ...dau,
    id: dau.id + 1,
    name: "Phim kế tiếp",
    posterUrl: "/assets/images/movies/inside-out.jpg",
  };
  await trang.route("**/api/movies?**", (route) => {
    const trangThai = new URL(route.request().url()).searchParams.get("status");
    return route.fulfill({
      json: trangThai === "DANG_CHIEU" ? [dau, next] : [],
    });
  });
  let allowPoster;
  const posterCanLoad = new Promise((resolve) => {
    allowPoster = resolve;
  });
  await trang.route("**/assets/images/movies/inside-out.jpg", async (route) => {
    await posterCanLoad;
    await route.continue();
  });
  const title = trang.locator("#noi-bat-tieu-de");
  const link = trang.locator("#noi-bat-dat-ve");
  try {
    await trang.goto(ungDungTest.goc + "index.html", {
      waitUntil: "domcontentloaded",
    });
    await trang.waitForFunction(() => document.querySelector("#noi-bat-anh").naturalWidth > 0);
    await trang.locator("#banner-sau").click();
    kiemTra.equal(await title.textContent(), dau.name);
    kiemTra.equal(await link.getAttribute("href"), "booking.html?phim=" + dau.id);
    kiemTra.ok((await trang.locator("#noi-bat-anh").evaluate((img) => img.naturalWidth)) > 0);
  } finally {
    allowPoster();
  }
  await title
    .filter({
      hasText: next.name,
    })
    .waitFor();
  kiemTra.equal(await link.getAttribute("href"), "booking.html?phim=" + next.id);
  await trang.waitForFunction(() => {
    const img = document.querySelector("#noi-bat-anh");
    return img.naturalWidth > 0 && img.currentSrc.endsWith("/inside-out.jpg");
  });
  kiemTra.deepEqual(ungDungTest.loi, []);
});
kiemThu("Phim sắp chiếu từ trang chủ mở đúng ID và tab", async (t) => {
  const m = await chuanBi(t),
    p = await m.trangMoi();
  m.catalog.movie.status = "SAP_CHIEU";
  await p.route("**/api/movies/1", (r) =>
    r.fulfill({
      json: m.catalog.movie,
    }),
  );
  await m.mo(p, "index.html");
  const upcoming = p.locator(".chieu-luoi a.anh");
  await upcoming.waitFor({
    state: "visible",
  });
  kiemTra.equal(await upcoming.getAttribute("href"), "movies.html?phim=" + m.catalog.movie.id);
  await upcoming.click();
  await p.locator("#hop-phim[open]").waitFor({
    timeout: 5000,
  });
  kiemTra.equal(await p.locator("#chi-tiet-tieu-de").textContent(), m.catalog.movie.name);
  kiemTra.equal(
    await p.locator('[data-trang-thai="sap-chieu"]').getAttribute("aria-pressed"),
    "true",
  );
  kiemTra.deepEqual(m.loi, []);
});
kiemThu("Thu tiền thành công giữ trạng thái/tiền thừa khi tải hóa đơn lỗi", async (t) => {
  const m = await chuanBi(t),
    khach = await m.trangMoi(),
    nhanVien = await m.trangMoi();
  await m.dangNhap(khach, "khach@example.test", "orders.html");
  const csrf = await (await khach.request.get(new URL("/api/csrf", m.goc).href)).json();
  const daTao = await khach.request.post(new URL("/api/orders", m.goc).href, {
    headers: {
      [csrf.headerName]: csrf.token,
    },
    data: {
      email: "khach@example.test",
      showTimeId: 101,
      seatIds: [11],
      snacks: [],
      combos: [],
    },
  });
  kiemTra.equal(daTao.status(), 201);
  const donHang = await daTao.json();
  await m.dangNhap(nhanVien, "nhanvien@example.test", "admin.html");
  await nhanVien.locator(`[data-don="${donHang.code}"]`).first().click();
  await nhanVien.route("**/api/orders/*/invoices", (r) =>
    r.fulfill({
      status: 503,
      json: {
        message: "Hóa đơn tạm không tải được",
      },
    }),
  );
  await nhanVien.locator("#tien-khach-dua").fill("100000");
  await nhanVien.locator("#nhan-tien").click();
  await nhanVien
    .locator("#trang-thai-don")
    .filter({
      hasText: "Đã thanh toán",
    })
    .waitFor({
      timeout: 5000,
    });
  await nhanVien
    .locator("#tien-thua")
    .filter({
      hasText: "20.000",
    })
    .waitFor();
  kiemTra.equal(await nhanVien.locator("#nhan-tien").isVisible(), false);
  kiemTra.equal(m.orders.get(donHang.code).order.status, "DA_THANH_TOAN");
  kiemTra.match(await nhanVien.locator("#hoa-don").textContent(), /Chưa tải được hóa đơn/);
  kiemTra.deepEqual(m.loi, []);
});
