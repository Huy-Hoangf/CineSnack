"use strict";
window.CineSnackInvoiceEmail = (() => {
  const nhan = {
    PENDING: "Chờ gửi",
    SENDING: "Đang gửi",
    SENT: "Đã gửi",
    FAILED: "Gửi thất bại",
    UNKNOWN: "Chưa rõ kết quả",
  };
  function tao(donHang, dangHoatDong) {
    const phanTu = CineSnackOrders.taoPhanTu;
    const goc = phanTu("section", undefined, "invoice invoice-email");
    const trangThai = phanTu("p", "Đang tải trạng thái gửi…");
    trangThai.setAttribute("role", "status");
    const thongDiep = phanTu("p");
    thongDiep.setAttribute("role", "status");
    const nutLamMoi = phanTu("button", "Cập nhật trạng thái gửi", "nut phu");
    nutLamMoi.type = "button";
    const nutThuLai = phanTu("button", "Gửi lại hóa đơn", "nut");
    nutThuLai.type = "button";
    nutThuLai.hidden = true;
    const hanhDong = phanTu("div", undefined, "workspace-row-actions");
    hanhDong.append(nutLamMoi, nutThuLai);
    const lichSu = phanTu("details");
    const danhSach = phanTu("ul");
    lichSu.append(phanTu("summary", "Lịch sử gửi hóa đơn"), danhSach);
    lichSu.hidden = true;
    goc.append(phanTu("h3", "Email hóa đơn"), trangThai, thongDiep);
    if (!donHang.email) {
      trangThai.textContent = "Đơn chưa có email nhận hóa đơn.";
      return { root: goc, load: () => {} };
    }
    goc.append(phanTu("p", donHang.email), hanhDong, lichSu);
    const duongDanApi = "/api/admin/orders/" + encodeURIComponent(donHang.code) + "/invoice-email";
    let lanCuoi;
    let dangBan = false;
    function datTrangThaiBan(giaTri) {
      dangBan = giaTri;
      nutLamMoi.disabled = giaTri;
      nutThuLai.disabled = giaTri;
    }
    async function doc() {
      try {
        const cacLanGui = await CineSnackApi.goi(duongDanApi);
        if (!goc.isConnected || !dangHoatDong()) return;
        lanCuoi = cacLanGui[0];
        trangThai.textContent = lanCuoi ? nhan[lanCuoi.status] : "Chưa có dữ liệu gửi";
        if (lanCuoi?.status === "UNKNOWN") {
          trangThai.textContent += ". Kiểm tra Gmail trước khi gửi thêm.";
        }
        nutThuLai.hidden = lanCuoi?.status !== "FAILED";
        lichSu.hidden = cacLanGui.length === 0;
        danhSach.replaceChildren(
          ...cacLanGui.map((lanGui) =>
            phanTu(
              "li",
              nhan[lanGui.status] +
                " · " +
                CineSnack.dinhDangSuat(lanGui.updatedAt) +
                (lanGui.staffId == null ? " · Tự động" : " · Nhân viên #" + lanGui.staffId),
            ),
          ),
        );
      } catch {
        lanCuoi = null;
        nutThuLai.hidden = true;
        trangThai.textContent = "Không tải được trạng thái gửi hóa đơn. Hãy cập nhật lại.";
      }
    }
    async function tai() {
      if (dangBan) return;
      datTrangThaiBan(true);
      thongDiep.textContent = "";
      try {
        await doc();
      } finally {
        datTrangThaiBan(false);
      }
    }
    nutLamMoi.addEventListener("click", tai);
    nutThuLai.addEventListener("click", async () => {
      if (dangBan || !dangHoatDong() || lanCuoi?.status !== "FAILED") return;
      datTrangThaiBan(true);
      thongDiep.textContent = "Đang xử lý lần gửi lại…";
      try {
        await CineSnackApi.goi(duongDanApi + "/retry", {
          method: "POST",
          body: { attemptId: lanCuoi.id },
        });
        thongDiep.textContent = "";
      } catch (suCo) {
        thongDiep.textContent =
          suCo.status === 409
            ? "Trạng thái gửi đã thay đổi. Đang kiểm tra lại."
            : "Chưa xác nhận được yêu cầu gửi lại. Hãy kiểm tra trạng thái gửi.";
      } finally {
        await doc();
        datTrangThaiBan(false);
      }
    });
    return { root: goc, load: tai };
  }
  return { create: tao };
})();
