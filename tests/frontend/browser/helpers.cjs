const { chromium } = require("playwright");
const { taoMayChu } = require("../fixtures/api-server.cjs");
const { mkdir } = require("node:fs/promises");
const { join } = require("node:path");
async function chupNeuYeuCau(dich, ten, tuyChon) {
  const thuMuc = process.env.CINESNACK_SCREENSHOT_DIR;
  if (!thuMuc) return;
  await mkdir(thuMuc, {
    recursive: true,
  });
  await dich.screenshot({
    ...tuyChon,
    path: join(thuMuc, ten),
  });
}
async function chuanBi(t) {
  const duLieuMoPhong = taoMayChu();
  await new Promise((r) => duLieuMoPhong.server.listen(0, "127.0.0.1", r));
  const trinhDuyet = await chromium.launch({
    headless: true,
    executablePath:
      process.env.TRINH_DUYET || "C:/Program Files (x86)/Microsoft/Edge/Application/msedge.exe",
  });
  t.after(async () => {
    await trinhDuyet.close();
    duLieuMoPhong.server.closeAllConnections();
    await new Promise((r) => duLieuMoPhong.server.close(r));
  });
  const goc = `http://127.0.0.1:${duLieuMoPhong.server.address().port}/html/`,
    loi = [];
  async function trangMoi() {
    const ctx = await trinhDuyet.newContext();
    const trang = await ctx.newPage();
    trang.on("pageerror", (e) => loi.push(e.message));
    return trang;
  }
  async function mo(trang, file) {
    await trang.goto(goc + file);
    const popup = trang.locator("#lua-chon-tai-khoan[open]");
    await trang.waitForTimeout(100);
    if (await popup.isVisible()) await trang.locator("#tiep-tuc-khach").click();
  }
  async function dangNhap(trang, thuDienTu, next = "orders.html") {
    await mo(trang, "authentication.html?next=" + encodeURIComponent(next));
    await trang.locator("#email").fill(thuDienTu);
    await trang.locator("#mat-khau").fill("MoPhong123!");
    await trang.locator("#gui-tai-khoan").click();
    await trang.waitForURL((duongDan) => !duongDan.pathname.endsWith("authentication.html"));
  }
  return {
    ...duLieuMoPhong,
    browser: trinhDuyet,
    goc,
    loi,
    trangMoi,
    mo,
    dangNhap,
  };
}
module.exports = {
  chuanBi,
  chupNeuYeuCau,
};
