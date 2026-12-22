"use strict";

window.CineSnackAdmin = window.CineSnackAdmin || {};
window.CineSnackAdmin.hoanTien = (nguCanh) => {
  const { layPhanTu, taoPhanTu, button: nut, cell: o } = nguCanh;
  const nhan = {
    CHO_XU_LY: "Chờ hoàn",
    DA_HOAN_TIEN: "Đã hoàn tiền",
    KHONG_CAN_HOAN: "Không phát sinh tiền hoàn",
  };
  let trang = 0,
    lanTai = 0;
  async function tai() {
    if (!nguCanh.isAdmin()) return;
    const lan = ++lanTai,
      bang = layPhanTu("hoan-tien-danh-sach"),
      thongBao = layPhanTu("hoan-tien-thong-bao");
    bang.replaceChildren();
    thongBao.textContent = "Đang tải yêu cầu hoàn…";
    try {
      const thamSo = new URLSearchParams({
        page: trang,
        size: 20,
        q: layPhanTu("hoan-tien-tim").value.trim(),
        status: layPhanTu("hoan-tien-trang-thai").value,
      });
      const ds = await CineSnackApi.goi("/api/admin/refunds?" + thamSo);
      if (lan !== lanTai) return;
      for (const dong of ds) {
        const hang = taoPhanTu("tr");
        const canChuanBi = dong.trangThai === "CHO_XU_LY" && !dong.chuanBiLuc;
        o(hang, dong.maDon);
        o(hang, dong.hoTen || dong.email || "Khách lẻ");
        o(hang, dong.lyDo || "Hủy suất chiếu");
        o(
          hang,
          dong.doiSoatRieng
            ? "Đối soát riêng phần dịch vụ bị hủy"
            : "Toàn bộ đơn",
        );
        o(hang, dong.canHoan == null ? "Cần đối chiếu" : CineSnack.dinhDangTien(dong.canHoan));
        o(hang, nhan[dong.trangThai] || dong.trangThai);
        o(hang).append(
          nut(
            dong.trangThai !== "CHO_XU_LY" ? "Xem chi tiết hoàn" :
              dong.doiSoatRieng ? "Đối chiếu phạm vi hoàn" : "Xác nhận hoàn",
            async () => {
              const chiTiet = await CineSnackApi.goi(
                `/api/admin/refunds/${dong.ma}${canChuanBi ? "/prepare" : ""}`,
                canChuanBi
                  ? {
                      method: "POST",
                      body: {},
                    }
                  : {},
              );
              hienChiTiet(chiTiet);
            },
          ),
        );
        bang.append(hang);
      }
      thongBao.textContent = ds.length
        ? `Trang ${trang + 1} · ${ds.length} yêu cầu`
        : "Không có yêu cầu phù hợp.";
      layPhanTu("hoan-tien-truoc").disabled = trang === 0;
      layPhanTu("hoan-tien-sau").disabled = ds.length < 20;
    } catch (loi) {
      if (lan === lanTai) thongBao.textContent = loi.message + " Bấm Tải lại để thử lại.";
    }
  }
  function hienChiTiet(chiTiet) {
    const yeuCau = chiTiet.yeuCau,
      hop = taoPhanTu("dialog", undefined, "workspace-dialog");
    hop.setAttribute("aria-label", "Đối chiếu hoàn tiền đơn " + yeuCau.maDon);
    hop.append(
      taoPhanTu("h2", `Hoàn tiền đơn ${yeuCau.maDon}`),
      taoPhanTu("p", nhan[yeuCau.trangThai] || yeuCau.trangThai),
      taoPhanTu("p", [yeuCau.hoTen || "Khách lẻ", yeuCau.email, yeuCau.lyDo].filter(Boolean).join(" · ")),
    );
    if (yeuCau.doiSoatRieng)
      hop.append(
        taoPhanTu(
          "p",
          "Đơn có dịch vụ ngoài phạm vi hủy hoặc đã sử dụng. Chỉ hoàn các dòng bên dưới, không hoàn toàn bộ đơn.",
        ),
      );
    const danhSach = taoPhanTu("ul");
    for (const dong of chiTiet.dichVu)
      danhSach.append(
        taoPhanTu(
          "li",
          `${dong.loai === "VE" ? "Vé" : "Bắp nước"} #${dong.maDichVu} · Đơn vị ${dong.thuTu}: giá gốc ${CineSnack.dinhDangTien(dong.giaGoc)}, ưu đãi phân bổ ${CineSnack.dinhDangTien(dong.tienGiam)}, hoàn ${CineSnack.dinhDangTien(dong.soTienHoan)}`,
        ),
      );
    const chiTietGia = taoPhanTu("details");
    chiTietGia.open = yeuCau.doiSoatRieng;
    chiTietGia.append(taoPhanTu("summary", "Chi tiết vé, bắp nước và ưu đãi"), danhSach);
    hop.append(
      chiTietGia,
      taoPhanTu(
        "strong",
        `Số tiền đã đối chiếu cần hoàn: ${CineSnack.dinhDangTien(yeuCau.canHoan || 0)}`,
      ),
    );
    const dong = nut("Đóng", () => hop.close());
    hop.addEventListener("close", () => hop.remove(), {
      once: true,
    });
    if (yeuCau.trangThai === "CHO_XU_LY" && Number(yeuCau.canHoan) > 0) {
      const bieuMau = taoPhanTu("form", undefined, "workspace-form");
      let maChungTu = null;
      function truong(nhan, ten, loai, thuocTinh = {}) {
        const khung = taoPhanTu("label", nhan),
          nhap = taoPhanTu("input");
        Object.assign(
          nhap,
          {
            name: ten,
            type: loai,
            required: true,
          },
          thuocTinh,
        );
        khung.append(nhap);
        bieuMau.append(khung);
        return nhap;
      }
      const thamChieu = truong("Mã chứng từ hoàn tiền ngân hàng", "reference", "text", {
        minLength: 4,
        maxLength: 100,
        pattern: "[A-Za-z0-9_\\-]{4,100}",
      });
      const tep = truong(
        "Chứng từ hoàn thực tế (PNG, JPEG, PDF; tối đa 5 MB)",
        "evidence",
        "file",
        {
          accept: "image/png,image/jpeg,application/pdf",
        },
      );
      const ghiChu = yeuCau.doiSoatRieng && truong("Ghi chú xác minh", "note", "text", {
        minLength: 10,
        maxLength: 500,
      });
      const phamVi = yeuCau.doiSoatRieng && truong(
        "Tôi đã đối chiếu đúng phạm vi dịch vụ và phần ưu đãi được phân bổ",
        "reviewedScope",
        "checkbox",
      );
      const xacMinh = truong(
        yeuCau.doiSoatRieng ? "Tôi đã xác minh giao dịch hoàn tiền thực tế với đúng số tiền nêu trên"
          : "Tôi đã kiểm tra toàn bộ đơn và đã hoàn đúng số tiền trên cho khách",
        "confirmed",
        "checkbox",
      );
      const loi = taoPhanTu("p", "", "loi");
      loi.setAttribute("role", "alert");
      const luu = taoPhanTu("button", "Ghi nhận đã hoàn tiền", "nut");
      luu.type = "submit";
      tep.addEventListener("change", () => {
        maChungTu = null;
      });
      bieuMau.append(
        taoPhanTu(
          "p",
          "Thao tác này chỉ ghi nhận kết quả sau khi Admin đã chuyển tiền thực tế. Hệ thống không chuyển tiền ngân hàng.",
        ),
        loi,
        luu,
      );
      bieuMau.addEventListener("submit", async (suKien) => {
        suKien.preventDefault();
        if (luu.disabled) return;
        luu.disabled = true;
        loi.textContent = "";
        try {
          if (!maChungTu) {
            const taiLen = tep.files?.[0];
            if (!taiLen || taiLen.size > 5 * 1024 * 1024)
              throw new Error("Chọn chứng từ hợp lệ, tối đa 5 MB.");
            const duLieu = new FormData();
            duLieu.append("file", taiLen);
            maChungTu = (
              await CineSnackApi.goi("/api/admin/payment-evidence", {
                method: "POST",
                body: duLieu,
              })
            ).id;
          }
          await CineSnackApi.goi(`/api/admin/refunds/${yeuCau.ma}/confirm`, {
            method: "POST",
            body: {
              evidenceId: maChungTu,
              reference: thamChieu.value.trim(),
              amount: yeuCau.canHoan,
              note: ghiChu ? ghiChu.value.trim() : "Đã kiểm tra toàn bộ đơn và hoàn đúng số tiền thực thu.",
              confirmed: xacMinh.checked,
              reviewedScope: phamVi ? phamVi.checked : xacMinh.checked,
            },
          });
          hop.close();
          await tai();
        } catch (suCo) {
          loi.textContent = suCo.message;
        } finally {
          luu.disabled = false;
        }
      });
      hop.append(bieuMau);
    } else if (yeuCau.chungTu) {
      const tai = taoPhanTu("a", "Tải chứng từ hoàn", "account-button");
      tai.href = "/api/admin/payment-evidence/" + encodeURIComponent(yeuCau.chungTu);
      tai.download = "";
      hop.append(
        taoPhanTu(
          "p",
          `Admin #${yeuCau.nguoiXuLy} · ${yeuCau.xuLyLuc} · ${yeuCau.ghiChu} · Tham chiếu ${yeuCau.thamChieu}`,
        ),
        tai,
      );
    }
    hop.append(dong);
    document.body.append(hop);
    hop.showModal();
  }
  layPhanTu("hoan-tien-loc").addEventListener("submit", (suKien) => {
    suKien.preventDefault();
    trang = 0;
    tai();
  });
  layPhanTu("hoan-tien-tai").addEventListener("click", tai);
  for (const [ma, buoc] of [
    ["hoan-tien-truoc", -1],
    ["hoan-tien-sau", 1],
  ])
    layPhanTu(ma).addEventListener("click", () => {
      trang = Math.max(0, trang + buoc);
      tai();
    });
  return {
    taiHoanTien: tai,
  };
};
