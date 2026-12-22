"use strict";

window.CineSnackApi = (() => {
  let csrf;
  let bieuMauDangGui;
  let soLoiTruong = 0;
  function xoaLoiTruong(oNhap) {
    const ma = oNhap.dataset?.loiMayChu;
    if (!ma) return;
    document.getElementById(ma)?.remove();
    const cacMoTa = (oNhap.getAttribute("aria-describedby") || "").split(/\s+/).filter(ten => ten && ten !== ma);
    if (cacMoTa.length) oNhap.setAttribute("aria-describedby", cacMoTa.join(" "));
    else oNhap.removeAttribute("aria-describedby");
    oNhap.removeAttribute("aria-invalid");
    delete oNhap.dataset.loiMayChu;
  }
  function hienThiLoiTheoTruong(bieuMau, cacLoi) {
    if (!bieuMau || !cacLoi) return;
    let dauTien;
    for (const [ten, thongBao] of Object.entries(cacLoi)) {
      const oNhap = [...bieuMau.elements].find(o => o.name === ten || o.dataset?.truongApi === ten);
      if (!oNhap || oNhap.type === "hidden" || oNhap.disabled) continue;
      xoaLoiTruong(oNhap);
      const loi = document.createElement("small");
      loi.id = "loi-truong-" + ++soLoiTruong;
      loi.className = "loi-theo-truong";
      loi.setAttribute("role", "alert");
      loi.textContent = String(thongBao);
      oNhap.insertAdjacentElement("afterend", loi);
      oNhap.dataset.loiMayChu = loi.id;
      oNhap.setAttribute("aria-invalid", "true");
      oNhap.setAttribute("aria-describedby", [oNhap.getAttribute("aria-describedby"), loi.id].filter(Boolean).join(" "));
      dauTien ||= oNhap;
    }
    dauTien?.focus();
  }
  if (typeof document !== "undefined") {
    document.addEventListener("submit", suKien => {
      bieuMauDangGui = suKien.target;
      for (const oNhap of bieuMauDangGui.elements || []) xoaLoiTruong(oNhap);
    }, true);
    document.addEventListener("input", suKien => xoaLoiTruong(suKien.target));
    document.addEventListener("change", suKien => xoaLoiTruong(suKien.target));
  }
  async function guiYeuCauCoThoiHan(duongDan, tuyChon) {
    const boHuy = typeof AbortController === "function" ? new AbortController() : null;
    const henGio =
      boHuy && typeof setTimeout === "function" ? setTimeout(() => boHuy.abort(), 20000) : null;
    try {
      const phanHoi = await fetch(duongDan, { ...tuyChon, signal: boHuy?.signal });
      if (boHuy?.signal.aborted) throw new Error("Yêu cầu đã hết hạn.");
      let duLieu = null;
      if (phanHoi.status !== 204) {
        try {
          duLieu = await phanHoi.json();
        } catch (loi) {
          if (boHuy?.signal.aborted || loi?.name === "AbortError") throw loi;
        }
      }
      if (boHuy?.signal.aborted) throw new Error("Yêu cầu đã hết hạn.");
      return { phanHoi, duLieu };
    } catch (loi) {
      throw new Error(
        boHuy?.signal.aborted || loi?.name === "AbortError"
          ? "Yêu cầu quá thời gian chờ. Nếu đang tạo đơn, hãy kiểm tra Đơn của tôi hoặc thử lại với cùng giỏ hàng."
          : "Mất kết nối. Nếu đang tạo đơn, hãy kiểm tra Đơn của tôi trước khi đặt lại.",
      );
    } finally {
      if (henGio != null) clearTimeout(henGio);
    }
  }
  async function layCsrf() {
    const { phanHoi, duLieu } = await guiYeuCauCoThoiHan("/api/csrf", {
      credentials: "same-origin",
      headers: { Accept: "application/json" },
    });
    if (!phanHoi.ok || !duLieu?.headerName || !duLieu?.token) {
      throw new Error("Không thể lấy token phiên. Vui lòng thử lại.");
    }
    csrf = duLieu;
    return csrf;
  }
  async function goi(
    duongDan,
    {
      method: phuongThuc = "GET",
      body: noiDung,
      form: dangBieuMau = false,
      extraHeaders: tieuDeBoSung = {},
    } = {},
  ) {
    if (!/^\/api\//.test(duongDan)) throw new Error("Đường dẫn API không hợp lệ.");
    const bieuMauGui = bieuMauDangGui;
    const tieuDe = {
      Accept: "application/json",
    };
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
    const { phanHoi, duLieu } = await guiYeuCauCoThoiHan(duongDan, {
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
    if (!phanHoi.ok) {
      if (!["GET", "HEAD", "OPTIONS"].includes(phuongThuc)) hienThiLoiTheoTruong(bieuMauGui, duLieu?.errors);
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
        {
          status: phanHoi.status,
          errors: duLieu?.errors || {},
        },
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
  async function dangNhap(thuDienTu, matKhau) {
    await goi("/api/auth/login", {
      method: "POST",
      form: true,
      body: {
        username: thuDienTu,
        password: matKhau,
      },
    });
    csrf = undefined;
    await layCsrf();
    return taiKhoan();
  }
  async function dangXuat() {
    await goi("/api/auth/logout", {
      method: "POST",
    });
    csrf = undefined;
  }
  async function dangKy(noiDung) {
    return goi("/api/auth/register", {
      method: "POST",
      body: noiDung,
    });
  }
  async function layPhamViThanhToan() {
    return (csrf || (await layCsrf())).checkoutScope;
  }
  return {
    goi,
    taiKhoan,
    dangNhap,
    dangXuat,
    dangKy,
    layPhamViThanhToan,
    hienThiLoiTheoTruong,
  };
})();
