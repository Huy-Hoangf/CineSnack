"use strict";
// Công cụ định dạng nằm ngoài dependency chạy ứng dụng.
const { readdir, readFile, writeFile } = require("node:fs/promises");
const { join, extname, resolve, relative } = require("node:path");
const { tmpdir } = require("node:os");
const { pathToFileURL } = require("node:url");
const thuMucCongCu = process.env.CINESNACK_FORMAT_TOOLS || join(tmpdir(), "cinesnack-tools-gd2");
const prettier = require(join(thuMucCongCu, "node_modules/prettier"));
const cacDuoi = new Set([
  ".java",
  ".js",
  ".cjs",
  ".html",
  ".css",
  ".xml",
  ".json",
  ".md",
  ".yaml",
  ".yml",
]);
const goc = resolve(__dirname, "../..");
async function* cacTep(thuMuc) {
  for (const muc of await readdir(thuMuc, { withFileTypes: true })) {
    if (["vendor", "node_modules", "target", ".git", "images", "fonts"].includes(muc.name))
      continue;
    const duongDan = join(thuMuc, muc.name);
    if (muc.isDirectory()) yield* cacTep(duongDan);
    else if (cacDuoi.has(extname(muc.name)) && muc.name !== "AGENTS.md") yield duongDan;
  }
}
(async () => {
  const cacPlugin = [];
  for (const ten of ["prettier-plugin-java", "@prettier/plugin-xml"]) {
    const duongDan = require.resolve(ten, { paths: [thuMucCongCu] });
    const plugin = await import(pathToFileURL(duongDan).href);
    cacPlugin.push(plugin.default || plugin);
  }
  let soTep = 0,
    soDaDoi = 0;
  for await (const duongDan of cacTep(goc)) {
    const noiDung = await readFile(duongDan, "utf8");
    const cauHinh = await prettier.resolveConfig(duongDan);
    const moi = await prettier.format(noiDung, {
      ...cauHinh,
      filepath: duongDan,
      plugins: cacPlugin,
    });
    soTep++;
    if (moi !== noiDung) {
      soDaDoi++;
      if (!process.argv.includes("--check")) await writeFile(duongDan, moi, "utf8");
      else console.log(relative(goc, duongDan));
    }
  }
  console.log(JSON.stringify({ soTep, soDaDoi, chiKiemTra: process.argv.includes("--check") }));
  if (process.argv.includes("--check") && soDaDoi) process.exitCode = 1;
})().catch((loi) => {
  console.error(loi.message);
  process.exitCode = 1;
});
