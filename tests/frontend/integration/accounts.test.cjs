const kiemThu = require("node:test");
const kiemTra = require("node:assert/strict");
const goc = process.env.CINESNACK_LIVE_URL;
for (const [ten, vaiTro] of [
  ["admin", "QUAN_TRI"],
  ["user", "KHACH_HANG"],
  ["staff", "NHAN_VIEN"],
]) {
  kiemThu(
    `Tài khoản SQL thật ${ten}: đăng nhập, vai trò, phân quyền và logout`,
    {
      skip: !goc,
    },
    async () => {
      const jar = new Map();
      async function yeuCau(duongDan, tuyChon = {}) {
        const phanHoi = await fetch(goc + duongDan, {
          ...tuyChon,
          redirect: "manual",
          headers: {
            ...tuyChon.headers,
            Cookie: [...jar].map(([k, v]) => `${k}=${v}`).join("; "),
          },
        });
        for (const cookie of phanHoi.headers.getSetCookie()) {
          const pair = cookie.split(";")[0],
            at = pair.indexOf("=");
          jar.set(pair.slice(0, at), pair.slice(at + 1));
        }
        return phanHoi;
      }
      let csrf = await (await yeuCau("/api/csrf")).json();
      const tenBien = {
        admin: "ADMIN",
        user: "CUSTOMER",
        staff: "STAFF",
      }[ten];
      const thuDienTu = process.env[`CINESNACK_E2E_${tenBien}_EMAIL`] || `${ten}@cinesnack.local`;
      const login = await yeuCau("/api/auth/login", {
        method: "POST",
        headers: {
          [csrf.headerName]: csrf.token,
          "Content-Type": "application/x-www-form-urlencoded",
        },
        body: new URLSearchParams({
          username: thuDienTu,
          password: process.env.CINESNACK_E2E_PASSWORD || "CineSnack@123",
        }),
      });
      kiemTra.equal(login.status, 204);
      const me = await yeuCau("/api/auth/me");
      kiemTra.equal(me.status, 200);
      const account = await me.json();
      kiemTra.equal(account.email, thuDienTu);
      kiemTra.equal(account.role, vaiTro);
      kiemTra.equal(Object.hasOwn(account, "password"), false);
      const quanTri = await yeuCau("/api/admin/orders");
      kiemTra.equal(quanTri.status, ten === "user" ? 403 : 200);
      csrf = await (await yeuCau("/api/csrf")).json();
      const cash = await yeuCau("/api/orders/DHNOTEXIST/payments/cash", {
        method: "POST",
        headers: {
          [csrf.headerName]: csrf.token,
          "Content-Type": "application/json",
        },
        body: JSON.stringify({
          amountReceived: 100000,
        }),
      });
      kiemTra.equal(cash.status, ten === "user" ? 403 : 404);
      const logout = await yeuCau("/api/auth/logout", {
        method: "POST",
        headers: {
          [csrf.headerName]: csrf.token,
        },
      });
      kiemTra.equal(logout.status, 204);
      kiemTra.equal((await yeuCau("/api/auth/me")).status, 401);
    },
  );
}
