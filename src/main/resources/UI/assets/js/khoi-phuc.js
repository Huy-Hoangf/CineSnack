"use strict";

(() => {
  const lay = (ma) => document.getElementById(ma);
  const thamSo = new URLSearchParams(location.hash.slice(1));
  const token = thamSo.get("token");
  const loaiToken = thamSo.get("loai");
  if (location.hash) history.replaceState(null, "", location.pathname + location.search);
  const ketQua = lay("ket-qua-khoi-phuc");
  const formYeuCau = lay("yeu-cau-khoi-phuc");
  const formXacMinh = lay("xac-minh-khoi-phuc");
  const loai = lay("loai-khoi-phuc");
  if (new URLSearchParams(location.search).get("loai") === "DON_KHACH") loai.value = "DON_KHACH";
  function doiLoai() {
    const laDon = loai.value === "DON_KHACH";
    lay("ma-don-boc").hidden = !laDon;
    lay("ma-don-khoi-phuc").required = laDon;
  }
  loai.addEventListener("change", doiLoai);
  doiLoai();
  if (token) {
    formYeuCau.hidden = true;
    if (!/^[A-Za-z0-9_-]{43}$/.test(token) || !["MAT_KHAU", "DON_KHACH"].includes(loaiToken)) {
      ketQua.textContent = "Liên kết không hợp lệ. Vui lòng yêu cầu liên kết mới.";
    } else {
      formXacMinh.hidden = false;
      const laMatKhau = loaiToken === "MAT_KHAU";
      lay("tieu-de").textContent = laMatKhau ? "Đặt lại mật khẩu" : "Khôi phục đơn khách";
      lay("huong-dan").textContent = laMatKhau
        ? "Nhập mật khẩu mới cho tài khoản khách hàng."
        : "Xác minh để xem lại đơn của bạn. Thời hạn giữ ghế của đơn được giữ nguyên.";
      lay("mat-khau-boc").hidden = !laMatKhau;
      lay("mat-khau-moi").required = lay("nhap-lai-mat-khau").required = laMatKhau;
      lay("nut-xac-minh").textContent = laMatKhau ? "Lưu mật khẩu mới" : "Xác minh và xem đơn";
    }
  }
  async function gui(bieuMau, thaoTac) {
    if (bieuMau.dataset.dangGui === "1") return;
    const nut = bieuMau.querySelector("button[type=submit]");
    bieuMau.dataset.dangGui = "1";
    nut.disabled = true;
    bieuMau.setAttribute("aria-busy", "true");
    ketQua.textContent = "Đang xử lý…";
    try {
      await thaoTac();
    } catch (loi) {
      ketQua.textContent = loi.message || "Không thể xử lý yêu cầu. Vui lòng thử lại.";
    } finally {
      delete bieuMau.dataset.dangGui;
      nut.disabled = false;
      bieuMau.removeAttribute("aria-busy");
      ketQua.focus();
    }
  }
  formYeuCau.addEventListener("submit", (suKien) => {
    suKien.preventDefault();
    gui(formYeuCau, async () => {
      const phanHoi = await CineSnackApi.goi(
        "/api/recovery/" + (loai.value === "MAT_KHAU" ? "password" : "guest"),
        {
          method: "POST",
          body: {
            email: lay("email-khoi-phuc").value.trim(),
            orderCode: loai.value === "DON_KHACH" ? lay("ma-don-khoi-phuc").value.trim() : null,
          },
        },
      );
      ketQua.textContent = phanHoi.message;
    });
  });
  formXacMinh.addEventListener("submit", (suKien) => {
    suKien.preventDefault();
    gui(formXacMinh, async () => {
      const matKhau = lay("mat-khau-moi").value;
      if (
        loaiToken === "MAT_KHAU" &&
        (matKhau !== lay("nhap-lai-mat-khau").value ||
          new TextEncoder().encode(matKhau).length > 72)
      )
        throw new Error("Mật khẩu xác nhận phải trùng khớp và mật khẩu tối đa 72 byte UTF-8.");
      const phanHoi = await CineSnackApi.goi(
        "/api/recovery/" + (loaiToken === "MAT_KHAU" ? "password" : "guest") + "/confirm",
        {
          method: "POST",
          body: {
            token,
            password: loaiToken === "MAT_KHAU" ? matKhau : null,
          },
        },
      );
      formXacMinh.hidden = true;
      lay("mat-khau-moi").value = lay("nhap-lai-mat-khau").value = "";
      if (loaiToken === "DON_KHACH") {
        try {
          const daLuu=JSON.parse(sessionStorage.getItem("cinesnack-checkout-request") || "null");
          if(daLuu?.phamVi==="GUEST" && daLuu.maYeuCau===phanHoi.requestId && phanHoi.checkoutScope) {
            daLuu.phamViCheckout=phanHoi.checkoutScope;
            sessionStorage.setItem("cinesnack-checkout-request",JSON.stringify(daLuu));
          }
        } catch { /* Không thay đổi giỏ nếu dữ liệu lưu trong trình duyệt không hợp lệ. */ }
        location.assign("orders.html?code=" + encodeURIComponent(phanHoi.orderCode));
      }
      else ketQua.textContent = "Đã đặt lại mật khẩu. Bạn có thể đăng nhập bằng mật khẩu mới.";
    });
  });
})();
