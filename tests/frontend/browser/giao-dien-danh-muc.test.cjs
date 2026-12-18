const thu = require("node:test");
const kt = require("node:assert/strict");
const { chuanBi } = require("./helpers.cjs");

thu("Danh sách phim: tìm kiếm căn giữa, ẩn phân trang một trang, điều hướng nhiều trang", async (t) => {
  const ungDung = await chuanBi(t);
  const trang = await ungDung.trangMoi();
  let soPhim = 4;
  await trang.route("**/api/movies?*", (r) => {
    const url = new URL(r.request().url());
    const chiSo = Number(url.searchParams.get("page") || 0);
    const kichThuoc = Number(url.searchParams.get("size") || 20);
    const ds = Array.from({ length: soPhim }, (_, i) => ({
      id: i + 1, name: `Phim ${i + 1}`, status: "DANG_CHIEU", duration: 90, ageRating: "P",
    }));
    return r.fulfill({ json: ds.slice(chiSo * kichThuoc, (chiSo + 1) * kichThuoc) });
  });
  await ungDung.mo(trang, "movies.html");
  await trang.locator("#so-phim").filter({ hasText: "4 phim" }).waitFor();
  kt.equal(await trang.locator(".phim-phan-trang").isVisible(), false);
  for (const width of [1440, 390]) {
    await trang.setViewportSize({ width, height: 844 });
    const oTim = await trang.locator("#tim-phim").boundingBox();
    kt.ok(Math.abs(oTim.x + oTim.width / 2 - width / 2) <= 3);
    kt.ok(await trang.evaluate(() => document.documentElement.scrollWidth <= innerWidth + 1));
  }
  soPhim = 20;
  await trang.reload();
  await trang.locator("#so-phim").filter({ hasText: "20 phim" }).waitFor();
  kt.equal(await trang.locator(".phim-phan-trang").isVisible(), false);
  soPhim = 21;
  await trang.reload();
  await trang.locator("#phim-sau:enabled").waitFor();
  kt.equal(await trang.locator("#phim-truoc").isDisabled(), true);
  await trang.locator("#phim-sau").click();
  await trang.locator("#so-phim").filter({ hasText: "Trang 2 · 1 phim" }).waitFor();
  kt.equal(await trang.locator("#phim-sau").isDisabled(), true);
  await trang.locator("#phim-truoc").click();
  await trang.locator("#so-phim").filter({ hasText: "Trang 1 · 20 phim" }).waitFor();
  kt.deepEqual(ungDung.loi, []);
});
