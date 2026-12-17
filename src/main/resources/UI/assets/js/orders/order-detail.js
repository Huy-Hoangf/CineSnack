"use strict";
window.CineSnackOrderModules = window.CineSnackOrderModules || {};
window.CineSnackOrderModules.detail = (nguCanh) => {
  const { nhan, taoPhanTu, taoThongTinDon, themVeVaBapNuoc, themHoaDon } = nguCanh;
  window.addEventListener("pageshow", (suKien) => {
    if (suKien.persisted) location.reload();
  });
  const lanTaiChiTiet = new WeakMap();
  const maQrDangMo = new WeakMap();
  function lanMoi(khung) {
    const lan = (lanTaiChiTiet.get(khung) || 0) + 1;
    lanTaiChiTiet.set(khung, lan);
    return lan;
  }
  async function taiChiTietDon(ma, nguoiDung, maKhach) {
    const tienTo = nguoiDung ? "/api/orders" : "/api/guest/orders";
    const tieuDeTruyCap = !nguoiDung && maKhach ? { "X-Guest-Access-Token": maKhach } : {};
    const duLieu = await CineSnackApi.goi(tienTo + "/" + encodeURIComponent(ma), {
      extraHeaders: tieuDeTruyCap,
    });
    return { data: duLieu, prefix: tienTo, accessHeaders: tieuDeTruyCap };
  }

  async function hienChiTiet(
    khung,
    ma,
    nguoiDung,
    thayDoi = async () => {},
    hopLe = () => true,
    maKhach = null,
  ) {
    if (!hopLe()) return;
    const lan = lanMoi(khung);
    const {
      data: duLieu,
      prefix: tienTo,
      accessHeaders: tieuDeTruyCap,
    } = await taiChiTietDon(ma, nguoiDung, maKhach);
    const donHang = duLieu.order;
    const goc = taoThongTinDon(duLieu);
    for (const thongBao of duLieu.orderNotifications || []) {
      const khungThongBao = taoPhanTu("section", undefined, "workspace-notice");
      khungThongBao.append(taoPhanTu("h3", thongBao.tieuDe), taoPhanTu("p", thongBao.noiDung));
      goc.append(khungThongBao);
    }
    if (duLieu.salesSource && ["NHAN_VIEN", "QUAN_TRI"].includes(nguoiDung?.role)) {
      const nguon = duLieu.salesSource;
      const kenhBan = { ONLINE: "Trực tuyến", TAI_QUAY: "Tại quầy" };
      goc.append(
        taoPhanTu("p", `Kênh bán: ${kenhBan[nguon.kenhBan] || "Chưa xác định (dữ liệu cũ)"}`),
      );
      if (nguon.nhanVienTaoId != null) {
        goc.append(taoPhanTu("p", `Nhân viên tạo đơn: #${nguon.nhanVienTaoId}`));
      }
    }
    if (duLieu.paymentReview) {
      const nhanDoiSoat = {
        CHO_XU_LY: "Đang đối soát giao dịch chuyển khoản",
        DA_XU_LY: "Giao dịch chuyển khoản đã được đối soát",
        DA_HOAN_TIEN: "Đã ghi nhận hoàn giao dịch chuyển khoản bất thường",
      };
      goc.append(
        taoPhanTu(
          "p",
          `${nhanDoiSoat[duLieu.paymentReview] || "Giao dịch cần đối soát"}. Khi cần hỗ trợ, hãy liên hệ rạp và cung cấp mã đơn ${donHang.code}.`,
          "order-status",
        ),
      );
    }
    if (donHang.status === "DA_THANH_TOAN" && ["NHAN_VIEN", "QUAN_TRI"].includes(nguoiDung?.role)) {
      const lichSu = taoPhanTu("section", undefined, "payment-history");
      const nutTai = taoPhanTu("button", "Xem giao dịch thanh toán", "nut phu");
      nutTai.type = "button";
      const noiDung = taoPhanTu("div");
      noiDung.setAttribute("role", "status");
      nutTai.addEventListener("click", async () => {
        nutTai.disabled = true;
        noiDung.textContent = "Đang tải giao dịch…";
        try {
          const giaoDich = await CineSnackApi.goi(`/api/orders/${encodeURIComponent(ma)}/payments`);
          if (!hopLe() || lanTaiChiTiet.get(khung) !== lan) return;
          noiDung.replaceChildren();
          if (!giaoDich.length) noiDung.textContent = "Chưa có giao dịch thanh toán.";
          for (const muc of giaoDich) {
            const doan = taoPhanTu(
              "p",
              `${muc.transactionCode} · ${muc.method === "TIEN_MAT" ? "Tiền mặt" : "Chuyển khoản"} · ${CineSnack.dinhDangTien(muc.amount)}`,
            );
            if (muc.method === "TIEN_MAT") {
              doan.append(
                taoPhanTu(
                  "span",
                  muc.cashierId != null
                    ? ` · Nhân viên #${muc.cashierId}`
                    : " · Chưa có thông tin nhân viên (dữ liệu cũ)",
                ),
              );
              if (muc.amountReceived != null && muc.change != null) {
                doan.append(
                  taoPhanTu(
                    "span",
                    ` · Tiền khách đưa: ${CineSnack.dinhDangTien(muc.amountReceived)} · Tiền thừa: ${CineSnack.dinhDangTien(muc.change)}`,
                  ),
                );
              }
            }
            noiDung.append(doan);
          }
          if (nguoiDung?.role === "QUAN_TRI") {
            try {
              const bangChung = await CineSnackApi.goi(
                `/api/admin/payment-evidence/order/${encodeURIComponent(ma)}`,
              );
              if (!hopLe() || lanTaiChiTiet.get(khung) !== lan) return;
              for (const muc of bangChung) {
                const dong = taoPhanTu(
                  "p",
                  `Tham chiếu ngân hàng: ${muc.maThamChieu} · ${muc.nguon === "THU_CONG" ? "Admin xác minh thủ công" : "SePay tự động"}`,
                );
                if (muc.nguoiXacMinhId != null)
                  dong.append(
                    taoPhanTu(
                      "span",
                      ` · Admin #${muc.nguoiXacMinhId} · ${muc.xacMinhLuc} · ${muc.ghiChu}`,
                    ),
                  );
                if (muc.chungTuId) {
                  const tai = taoPhanTu("a", "Tải chứng từ", "account-button");
                  tai.href = "/api/admin/payment-evidence/" + encodeURIComponent(muc.chungTuId);
                  tai.download = "";
                  dong.append(tai);
                }
                noiDung.append(dong);
              }
            } catch (loi) {
              noiDung.append(taoPhanTu("p", "Chưa tải được bằng chứng ngân hàng: " + loi.message));
            }
          }
        } catch (suCo) {
          noiDung.textContent = suCo.message;
        } finally {
          nutTai.disabled = false;
        }
      });
      lichSu.append(nutTai, noiDung);
      goc.append(lichSu);
    }
    themVeVaBapNuoc(goc, duLieu, nguoiDung, thucHien, async (maMuc) => {
      await CineSnackApi.goi(
        `/api/admin/orders/${encodeURIComponent(ma)}/snacks/${maMuc}/deliver`,
        { method: "POST" },
      );
      await hienChiTiet(khung, ma, nguoiDung, thayDoi, hopLe, maKhach);
      await thayDoi();
    });
    function thucHien(...doiSo) {
      return apiHanhDong.run(...doiSo);
    }
    const apiHanhDong = CineSnackOrderModules.actions({
      box: khung,
      code: ma,
      user: nguoiDung,
      thayDoi,
      hopLe,
      guestToken: maKhach,
      donHang,
      root: goc,
      prefix: tienTo,
      nguonTaoDon: duLieu.salesSource,
      taoPhanTu,
      nhan,
      lanMoi,
      hienChiTiet,
      getPaymentQr: () => maQrThanhToan,
    });
    const { cancel: huy, message: thongDiep, expire: hetHan } = apiHanhDong;
    const maQrThanhToan =
      donHang.status === "CHO_THANH_TOAN"
        ? CineSnackOrderQr.create(
            donHang,
            tienTo,
            () => {
              hetHan();
            },
            async (trangThai) => {
              if (!hopLe() || lanTaiChiTiet.get(khung) !== lan) return;
              if (trangThai === "DA_THANH_TOAN" && khung.id === "chi-tiet-don") {
                maQrThanhToan.dispose();
                maQrThanhToan.node.remove();
                huy.disabled = true;
                CineSnackOrderQr.showSuccess({
                  hasEmail: Boolean(donHang.email?.trim()),
                  hasTickets: duLieu.tickets.length > 0,
                });
              }
              try {
                await hienChiTiet(khung, ma, nguoiDung, thayDoi, hopLe, maKhach);
                await thayDoi();
              } catch (suCo) {
                thongDiep.textContent = suCo.message;
              }
            },
          )
        : null;
    if (maQrThanhToan) goc.append(maQrThanhToan.node);
    await themHoaDon(
      goc,
      donHang,
      `${tienTo}/${encodeURIComponent(ma)}/invoices`,
      tieuDeTruyCap,
      duLieu.tickets,
      nguoiDung,
      thucHien,
    );
    const guiEmail =
      donHang.status === "DA_THANH_TOAN" &&
      ["NHAN_VIEN", "QUAN_TRI"].includes(nguoiDung?.role) &&
      window.CineSnackInvoiceEmail
        ? CineSnackInvoiceEmail.create(donHang, () => hopLe() && lanTaiChiTiet.get(khung) === lan)
        : null;
    if (guiEmail) goc.append(guiEmail.root);
    if (hopLe() && lanTaiChiTiet.get(khung) === lan) {
      maQrDangMo.get(khung)?.dispose();
      khung.replaceChildren(goc);
      guiEmail?.load();
      if (maQrThanhToan) {
        maQrDangMo.set(khung, maQrThanhToan);
        maQrThanhToan.activate();
      } else maQrDangMo.delete(khung);
    } else maQrThanhToan?.dispose();
  }
  return { hienChiTiet };
};
