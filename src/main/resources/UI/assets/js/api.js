"use strict";
window.CineSnackApi = (() => {
  let csrf;
  async function layCsrf() {
    const phanHoi = await fetch("/api/csrf", {
      credentials: "same-origin",
      headers: { Accept: "application/json" },
    });
    if (!phanHoi.ok) throw new Error("Không thể lấy token phiên. Vui lòng thử lại.");
    csrf = await phanHoi.json();
    return csrf;
  }
  async function goi(
    duongDan,
    { method: phuongThuc = "GET", body: noiDung, form: dangBieuMau = false, extraHeaders: tieuDeBoSung = {} } = {},
  ) {
    if (!/^\/api\//.test(duongDan)) throw new Error("Đường dẫn API không hợp lệ.");
    const tieuDe = { Accept: "application/json" };
    if (!["GET", "HEAD", "OPTIONS"].includes(phuongThuc)) {
      const maPhien = csrf || (await layCsrf());
      tieuDe[maPhien.headerName] = maPhien.token;
    }
    const laFormData = noiDung instanceof FormData;
    if (noiDung !== undefined && !laFormData)
      tieuDe["Content-Type"] = dangBieuMau
        ? "application/x-www-form-urlencoded"
        : "application/json";
    Object.assign(tieuDe, tieuDeBoSung);
    let phanHoi;
    try {
      phanHoi = await fetch(duongDan, {
        method: phuongThuc,
        headers: tieuDe,
        credentials: "same-origin",
        body:
          noiDung === undefined
            ? undefined
            : laFormData
              ? noiDung
              : dangBieuMau
                ? new URLSearchParams(noiDung)
                : JSON.stringify(noiDung),
      });
    } catch {
      throw new Error(
        "Mất kết nối. Nếu đang tạo đơn, hãy kiểm tra Đơn của tôi trước khi đặt lại.",
      );
    }
    const duLieu = phanHoi.status === 204 ? null : await phanHoi.json().catch(() => null);
    if (!phanHoi.ok) {
      const macDinh = {
        401: "Bạn cần đăng nhập.",
        403: "Bạn không có quyền hoặc phiên xác thực đã thay đổi. Tải lại trang để thử lại.",
        404: "Không tìm thấy dữ liệu.",
        409: "Dữ liệu đã thay đổi. Vui lòng kiểm tra lại lựa chọn.",
      };
      throw Object.assign(
        new Error(
          duLieu?.message ||
            macDinh[phanHoi.status] ||
            "Không thể xử lý yêu cầu. Vui lòng thử lại.",
        ),
        { status: phanHoi.status },
      );
    }
    return duLieu;
  }
  async function taiKhoan() {
    try {
      return await goi("/api/auth/me");
    } catch (loi) {
      if (loi.status === 401) return null;
      throw loi;
    }
  }
  async function dangNhap(email, matKhau) {
    await goi("/api/auth/login", {
      method: "POST",
      form: true,
      body: { username: email, password: matKhau },
    });
    csrf = undefined;
    await layCsrf();
    return taiKhoan();
  }
  async function dangXuat() {
    await goi("/api/auth/logout", { method: "POST" });
    csrf = undefined;
  }
  async function dangKy(noiDung) {
    return goi("/api/auth/register", { method: "POST", body: noiDung });
  }
  return { goi, taiKhoan, dangNhap, dangXuat, dangKy };
})();
