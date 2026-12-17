const kiemThu = require("node:test");
const kiemTra = require("node:assert/strict");
const goc = process.env.CINESNACK_LIVE_URL;
const duLieuTest = process.env.CINESNACK_FIXTURE_FILE
  ? JSON.parse(require("node:fs").readFileSync(process.env.CINESNACK_FIXTURE_FILE, "utf8"))
  : null;
const movies = [
  ["Dune: Hành tinh cát – Phần hai", "dune.jpg", "DANG_CHIEU"],
  ["Những mảnh ghép cảm xúc 2", "inside-out.jpg", "DANG_CHIEU"],
  ["Kung Fu Panda 4", "kung-fu-panda.jpg", "DANG_CHIEU"],
  ["Godzilla x Kong: Đế chế mới", "godzilla.jpg", "DANG_CHIEU"],
  ["Người Nhện: Du hành vũ trụ nhện", "spider-man.jpg", "SAP_CHIEU"],
  ["Interstellar: Hố đen tử thần", "interstellar.jpg", "SAP_CHIEU"],
];
kiemThu(
  "SQL Server thật: bốn phim có suất tương lai và sơ đồ 60 ghế cùng phòng",
  {
    skip: !goc,
  },
  async () => {
    const phanHoi = await fetch(goc + "/api/showtimes");
    kiemTra.equal(phanHoi.status, 200);
    const cacSuat = await phanHoi.json();
    const cacPhongDaKiemTra = [];
    for (const [ten, , trangThai] of movies) {
      if (trangThai !== "DANG_CHIEU") continue;
      const show = cacSuat.find(
        (dong) => dong.movieName === ten && (!duLieuTest || duLieuTest.shows.includes(dong.id)),
      );
      kiemTra.ok(show, ten + " thiếu suất chiếu");
      cacPhongDaKiemTra.push(show.roomId);
      kiemTra.ok(Date.parse(show.startsAt) > Date.now());
      kiemTra.equal(Number(show.price), 75000);
      const seatsResponse = await fetch(goc + "/api/showtimes/" + show.id + "/seats");
      kiemTra.equal(seatsResponse.status, 200);
      const cacGhe = await seatsResponse.json();
      kiemTra.equal(cacGhe.length, 60);
      kiemTra.equal(new Set(cacGhe.map((dong) => dong.id)).size, 60);
      kiemTra.ok(cacGhe.some((dong) => dong.code === "A1"));
      kiemTra.ok(cacGhe.some((dong) => dong.code === "F10"));
      kiemTra.ok(cacGhe.every((dong) => Number(dong.price) === 75000));
    }
    kiemTra.equal(new Set(cacPhongDaKiemTra).size, 1);
    if (duLieuTest) kiemTra.equal(cacPhongDaKiemTra[0], duLieuTest.roomId);
  },
);
kiemThu(
  "SQL Server thật: phim FE cũ có ID, trạng thái và ảnh truy cập được",
  {
    skip: !goc,
  },
  async () => {
    const phanHoi = await fetch(goc + "/api/movies?size=100");
    kiemTra.equal(phanHoi.status, 200);
    const cacDong = await phanHoi.json();
    for (const [ten, image, trangThai] of movies) {
      const found = cacDong.filter((dong) => dong.name === ten);
      kiemTra.equal(found.length, 1, ten);
      kiemTra.ok(Number.isInteger(found[0].id));
      kiemTra.equal(found[0].status, trangThai);
      kiemTra.equal(found[0].posterUrl, "/assets/images/movies/" + image);
      const poster = await fetch(new URL(found[0].posterUrl, goc));
      kiemTra.equal(poster.status, 200, image);
      kiemTra.match(poster.headers.get("content-type"), /^image\//);
    }
  },
);
kiemThu(
  "SQL Server thật: hai combo FE cũ xuất hiện một lần với giá gốc",
  {
    skip: !goc,
  },
  async () => {
    const phanHoi = await fetch(goc + "/api/snacks");
    kiemTra.equal(phanHoi.status, 200);
    const { combos: cacCombo } = await phanHoi.json();
    for (const [ten, gia] of [
      ["Combo Một Mình Vui", 59000],
      ["Combo Hẹn Hò", 99000],
    ]) {
      const found = cacCombo.filter((dong) => dong.name === ten);
      kiemTra.equal(found.length, 1, ten);
      kiemTra.ok(Number.isInteger(found[0].id));
      kiemTra.equal(Number(found[0].price), gia);
    }
  },
);
