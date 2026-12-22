"use strict";
window.CineSnackQrDonHang = (() => {
  function taoPhanTu(the, vanBan) {
    const phanTu = document.createElement(the);
    if (vanBan !== undefined) phanTu.textContent = vanBan;
    return phanTu;
  }
  function hienThanhCong({ hasEmail: coEmail, hasTickets: coVe, orderUrl: duongDanDon }) {
    const hopThoai = taoPhanTu("dialog");
    hopThoai.id = "payment-success-dialog";
    hopThoai.className = "hop-chao-mung";
    hopThoai.setAttribute("aria-labelledby", "payment-success-title");
    hopThoai.setAttribute("aria-describedby", "payment-success-message");

    const tieuDe = taoPhanTu("h2", "Bạn đã thanh toán thành công");
    tieuDe.id = "payment-success-title";
    const thongDiep = taoPhanTu(
      "p",
      coEmail
        ? coVe
          ? "Vui lòng kiểm tra email để nhận thông tin vé."
          : "Vui lòng kiểm tra email để nhận thông tin đơn hàng."
        : "Bạn có thể xem thông tin đơn hàng ngay.",
    );
    thongDiep.id = "payment-success-message";

    const hanhDong = taoPhanTu("form");
    hanhDong.method = "dialog";
    hanhDong.className = "thao-tac-chao-mung";
    const khungXem = taoPhanTu(duongDanDon ? "a" : "button", "Xem đơn");
    khungXem.className = "nut";
    if (duongDanDon) khungXem.href = duongDanDon;
    else khungXem.type = "submit";
    khungXem.setAttribute("autofocus", "");
    hanhDong.append(khungXem);
    if (duongDanDon) {
      const nutDong = taoPhanTu("button", "Đóng");
      nutDong.type = "submit";
      nutDong.className = "nut phu";
      hanhDong.append(nutDong);
    }
    hopThoai.append(tieuDe, thongDiep, hanhDong);
    hopThoai.addEventListener("close", () => hopThoai.remove(), { once: true });
    document.body.append(hopThoai);
    hopThoai.showModal();
  }
  function tao(donHang, tienTo, khiHetHan = () => {}, khiDoiTrangThai) {
    const phanTu = taoPhanTu("section");
    phanTu.className = "invoice order-payment-qr";
    const demNguoc = taoPhanTu("output");
    demNguoc.setAttribute("role", "timer");
    const thoiGian = taoPhanTu("p", "Thời gian giữ chỗ còn lại: ");
    thoiGian.append(demNguoc);
    const noiDung = taoPhanTu("div");
    phanTu.append(taoPhanTu("h3", "QR chuyển khoản đúng tổng tiền"), thoiGian, noiDung);
    let hanChot,
      daDong = false,
      duongDanPng = null,
      dungTheoDoiThanhToan;
    function dong() {
      daDong = true;
      hanChot?.stop();
      dungTheoDoiThanhToan?.();
      noiDung.replaceChildren();
      if (duongDanPng) URL.revokeObjectURL(duongDanPng);
      duongDanPng = null;
      window.removeEventListener("pagehide", dong);
      document.removeEventListener("visibilitychange", nutLamMoi);
    }
    function nutLamMoi() {
      if (!document.hidden) hanChot?.refresh();
    }
    function batDau(lucHetHan, gioMayChu, lucYeuCau) {
      hanChot?.stop();
      hanChot = CineSnackHanThanhToan.start({
        expiresAt: lucHetHan,
        serverTime: gioMayChu,
        requestedAt: lucYeuCau,
        onTick(vanBan) {
          demNguoc.textContent = vanBan;
          if (!phanTu.isConnected) dong();
        },
        onExpire() {
          dungTheoDoiThanhToan?.();
          if (duongDanPng) URL.revokeObjectURL(duongDanPng);
          duongDanPng = null;
          noiDung.replaceChildren(
            taoPhanTu(
              "p",
              "Đã hết thời gian giữ chỗ. Không chuyển tiền cho đơn này. Mở lại đơn để xem trạng thái.",
            ),
          );
          khiHetHan();
        },
      });
      if (daDong) hanChot.stop();
    }
    function dangHoatDong() {
      return !daDong && phanTu.isConnected && hanChot?.isActive();
    }
    async function kichHoat() {
      window.addEventListener("pagehide", dong);
      document.addEventListener("visibilitychange", nutLamMoi);
      try {
        demNguoc.textContent = "Đang kiểm tra thời hạn…";
        const lucYeuCau = Date.now();
        const maQr = await CineSnackApi.goi(
          `${tienTo}/${encodeURIComponent(donHang.code)}/payment-qr`,
        );
        if (daDong || !phanTu.isConnected) return;
        batDau(maQr.expiresAt || donHang.expiresAt, maQr.serverTime, lucYeuCau);
        if (!dangHoatDong()) return;
        const hinhAnh = taoPhanTu("img");
        Object.assign(hinhAnh, {
          width: 260,
          height: 260,
          crossOrigin: "anonymous",
          alt: `QR chuyển khoản ${CineSnack.dinhDangTien(maQr.amount)}, nội dung ${maQr.content}`,
        });
        const taiXuong = taoPhanTu("a", "Tải ảnh QR (PNG)");
        taiXuong.className = "nut phu";
        taiXuong.hidden = true;
        hinhAnh.addEventListener("load", async () => {
          if (!dangHoatDong()) return;
          try {
            const duongDan = await CineSnack.qrPngUrl(hinhAnh);
            if (!dangHoatDong()) {
              URL.revokeObjectURL(duongDan);
              return;
            }
            duongDanPng = duongDan;
            taiXuong.href = duongDan;
            taiXuong.download = `CineSnack-${donHang.code}.png`;
            taiXuong.hidden = false;
          } catch {
            if (dangHoatDong())
              noiDung.append(taoPhanTu("p", "Không tạo được ảnh PNG. Bạn vẫn có thể quét QR."));
          }
        });
        hinhAnh.addEventListener("error", () => {
          if (!dangHoatDong()) return;
          hinhAnh.remove();
          noiDung.append(taoPhanTu("p", "Không tải được QR. Mở lại đơn để thử lại."));
        });
        hinhAnh.src = maQr.imageUrl;
        noiDung.replaceChildren(
          hinhAnh,
          taoPhanTu(
            "p",
            `${maQr.bankName || "Ngân hàng"} · ${maQr.accountNo} · ${maQr.accountName || ""}`,
          ),
          taoPhanTu(
            "p",
            `Số tiền: ${CineSnack.dinhDangTien(maQr.amount)} · Nội dung: ${maQr.content}`,
          ),
          taoPhanTu(
            "p",
            maQr.autoConfirm
              ? "CineSnack sẽ tự cập nhật khi nhận được giao dịch."
              : "Sau khi chuyển tiền, chờ nhân viên đối chiếu và xác nhận.",
          ),
          taiXuong,
        );
        if (maQr.autoConfirm && khiDoiTrangThai) {
          dungTheoDoiThanhToan = CineSnackHanThanhToan.watchOrder(
            `${tienTo}/${encodeURIComponent(donHang.code)}`,
            khiDoiTrangThai,
          );
        }
      } catch (suCo) {
        if (daDong || !phanTu.isConnected) return;
        if (!hanChot) {
          try {
            batDau(donHang.expiresAt);
          } catch {
            noiDung.replaceChildren(
              taoPhanTu("p", "Không xác định được thời hạn. Mở lại đơn để kiểm tra."),
            );
            return;
          }
        }
        if (!hanChot.isActive()) return;
        noiDung.replaceChildren(taoPhanTu("p", suCo.message));
      }
    }
    return { node: phanTu, activate: kichHoat, dispose: dong };
  }
  return { create: tao, showSuccess: hienThanhCong };
})();
