"use strict";

const kiemTra = require("node:assert/strict");
const { randomUUID: taoMa } = require("node:crypto");
const goc = process.env.CINESNACK_LIVE_URL;
kiemTra.match(process.env.CINESNACK_TEST_FIXTURE_DATABASE || "", /^CineSnack_Test_[A-Za-z0-9_]+$/);
kiemTra.ok(["127.0.0.1", "localhost"].includes(new URL(goc).hostname));
(async () => {
  const cookie = new Map();
  let csrf;
  async function goi(duongDan, phuongThuc = "GET", noiDung, dangForm = false) {
    const tieuDe = {
      Cookie: [...cookie].map(([k, v]) => `${k}=${v}`).join("; "),
    };
    if (phuongThuc !== "GET") {
      tieuDe[csrf.headerName] = csrf.token;
      tieuDe["Content-Type"] = dangForm ? "application/x-www-form-urlencoded" : "application/json";
    }
    const phanHoi = await fetch(goc + duongDan, {
      method: phuongThuc,
      headers: tieuDe,
      redirect: "manual",
      body:
        noiDung == null
          ? undefined
          : dangForm
            ? new URLSearchParams(noiDung)
            : JSON.stringify(noiDung),
    });
    for (const muc of phanHoi.headers.getSetCookie()) {
      const mucToiDa = muc.split(";")[0],
        viTri = mucToiDa.indexOf("=");
      cookie.set(mucToiDa.slice(0, viTri), mucToiDa.slice(viTri + 1));
    }
    kiemTra.ok(phanHoi.ok, `${phuongThuc} ${duongDan}: HTTP ${phanHoi.status}`);
    return phanHoi.status === 204 ? null : phanHoi.json();
  }
  csrf = await goi("/api/csrf");
  await goi(
    "/api/auth/login",
    "POST",
    {
      username: process.env.CINESNACK_E2E_ADMIN_EMAIL,
      password: process.env.CINESNACK_E2E_PASSWORD,
    },
    true,
  );
  csrf = await goi("/api/csrf");
  const phong = await goi("/api/admin/rooms", "POST", {
    name: "Frontend test " + taoMa(),
    type: "2D",
    status: "HOAT_DONG",
  });
  await goi(`/api/admin/rooms/${phong.id}/seats/setup`, "POST", {
    rows: 6,
    columns: 10,
    type: "THUONG",
  });
  const danhSachPhim = await goi("/api/movies?size=100");
  const cacPhim = [
    ["Dune: Hành tinh cát – Phần hai", "dune.jpg", "DANG_CHIEU"],
    ["Những mảnh ghép cảm xúc 2", "inside-out.jpg", "DANG_CHIEU"],
    ["Kung Fu Panda 4", "kung-fu-panda.jpg", "DANG_CHIEU"],
    ["Godzilla x Kong: Đế chế mới", "godzilla.jpg", "DANG_CHIEU"],
    ["Người Nhện: Du hành vũ trụ nhện", "spider-man.jpg", "SAP_CHIEU"],
    ["Interstellar: Hố đen tử thần", "interstellar.jpg", "SAP_CHIEU"],
  ];
  const homNay = new Intl.DateTimeFormat("en-CA", {
    timeZone: "Asia/Ho_Chi_Minh",
  }).format(new Date());
  let ngay = new Date(homNay + "T09:00:00+07:00");
  const cacSuat = [];
  for (const [ten, anh, trangThai] of cacPhim) {
    let phim = danhSachPhim.find((p) => p.name === ten);
    if (!phim)
      phim = await goi("/api/admin/movies", "POST", {
        name: ten,
        genre: "Kiểm thử",
        description: "Dữ liệu thử nghiệm riêng",
        actors: "Kiểm thử",
        duration: 90,
        ageRating: "P",
        posterUrl: "/assets/images/movies/" + anh,
        status: trangThai,
        format: "2D",
      });
    if (trangThai !== "DANG_CHIEU") continue;
    ngay = new Date(ngay.getTime() + 86400000);
    const suat = await goi("/api/admin/showtimes", "POST", {
      movieId: phim.id,
      roomId: phong.id,
      startsAt: ngay.toISOString(),
      price: 75000,
      vipSurcharge: 0,
      status: "SAP_CHIEU",
      pricingMode: "MANUAL",
    });
    cacSuat.push(suat.id);
  }
  const matHang = await goi("/api/admin/snacks");
  let bap = matHang.find((m) => m.kind === "PRODUCT" && m.status === "HOAT_DONG");
  if (!bap)
    bap = await goi("/api/admin/snacks/products", "POST", {
      name: "Bắp test riêng",
      productType: "BAP",
      price: 30000,
      status: "HOAT_DONG",
    });
  for (const [ten, gia] of [
    ["Combo Một Mình Vui", 59000],
    ["Combo Hẹn Hò", 99000],
  ]) {
    let combo = matHang.find((m) => m.kind === "COMBO" && m.name === ten);
    if (!combo)
      combo = await goi("/api/admin/snacks/combos", "POST", {
        name: ten,
        price: gia,
        status: "NGUNG_HOAT_DONG",
      });
    const thanhPhan = await goi(`/api/admin/snacks/combos/${combo.id}/components`);
    if (!thanhPhan.length)
      await goi(`/api/admin/snacks/combos/${combo.id}/components`, "PUT", [
        {
          productId: bap.id,
          quantity: 1,
        },
      ]);
    if (combo.status !== "HOAT_DONG")
      await goi(`/api/admin/snacks/combos/${combo.id}`, "PUT", {
        price: gia,
        status: "HOAT_DONG",
      });
  }
  require("node:fs").writeFileSync(
    process.env.CINESNACK_FIXTURE_FILE,
    JSON.stringify({
      roomId: phong.id,
      shows: cacSuat,
    }),
  );
  console.log(
    "Đã chuẩn bị dữ liệu frontend trên database test riêng; không gửi email hoặc giao dịch ngân hàng.",
  );
})().catch((loi) => {
  console.error(loi.message);
  process.exitCode = 1;
});
