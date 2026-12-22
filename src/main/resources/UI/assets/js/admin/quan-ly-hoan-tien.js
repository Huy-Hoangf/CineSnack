"use strict";

window.CineSnackQuanTri = window.CineSnackQuanTri || {};
window.CineSnackQuanTri.hoanTien = (nguCanh) => {
  const { layPhanTu, taoPhanTu, button: nut, cell: o } = nguCanh;
  const nhan = {
    CHO_XU_LY: "Chờ hoàn tiền mặt",
    DA_HOAN_TIEN: "Đã hoàn tiền",
    KHONG_CAN_HOAN: "Không phát sinh tiền hoàn",
  };
  let trang = 0,
    lanTai = 0;
  async function tai() {
    if (!nguCanh.laQuanTri()) return;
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
      hop = taoPhanTu("dialog", undefined, "hop-thao-tac");
    hop.setAttribute("aria-label", "Đối chiếu hoàn tiền đơn " + yeuCau.maDon);
    hop.classList.add("hop-hoan-tien");

    if (!document.getElementById("giao-dien-hoan-tien")) {
      const css = document.createElement("style");
      css.id = "giao-dien-hoan-tien";

      css.textContent = `
        .hop-hoan-tien {
          width: min(560px, calc(100vw - 32px));
          max-height: 88vh;
          padding: 28px;
          border: 1px solid #e2e8f0;
          border-radius: 16px;
          background: #ffffff;
          color: #1e293b;
          box-shadow: 0 20px 60px rgba(15,23,42,.18);
          box-sizing: border-box;
          overflow-y: auto;
        }

        .hop-hoan-tien::backdrop {
          background: rgba(15,23,42,.48);
          backdrop-filter: blur(3px);
        }

        .hop-hoan-tien h2 {
          margin: 0 0 8px;
          font-size: 22px;
          font-weight: 700;
          letter-spacing: -.4px;
          color: #0f172a;
        }

        .hop-hoan-tien p {
          margin: 8px 0;
          font-size: 13px;
          line-height: 1.6;
          color: #64748b;
        }

        .hop-hoan-tien section {
          margin: 18px 0;
          padding: 16px;
          background: #f8fafc;
          border: 1px solid #e2e8f0;
          border-radius: 10px;
        }

        .hop-hoan-tien h3 {
          margin: 0 0 10px;
          font-size: 14px;
          font-weight: 600;
        }

        .hop-hoan-tien ul {
          margin: 0;
          padding-left: 18px;
          max-height: 150px;
          overflow-y: auto;
        }

        .hop-hoan-tien li {
          padding: 5px 0;
          font-size: 13px;
          line-height: 1.6;
          color: #475569;
        }

        .hop-hoan-tien > strong {
          display: block;
          padding: 18px;
          margin: 16px 0;
          border-radius: 10px;
          border: 1px solid #d1fae5;
          background: #f0fdf4;
          color: #15803d;
          font-size: 19px;
          font-weight: 700;
        }

        .hop-hoan-tien .mau-nhap-lieu {
          display: flex;
          flex-direction: column;
          gap: 14px;
          margin-top: 20px;
        }

        .hop-hoan-tien form label {
          display: flex;
          flex-direction: column;
          gap: 8px;
          font-size: 13px;
          font-weight: 600;
          color: #334155;
        }

        .hop-hoan-tien input[type="text"] {
          width: 100%;
          height: 44px;
          padding: 0 13px;
          border: 1px solid #cbd5e1;
          border-radius: 8px;
          background: #fff;
          color: #0f172a;
          font-size: 14px;
          box-sizing: border-box;
          outline: none;
          transition: border-color .15s, box-shadow .15s;
        }

        .hop-hoan-tien input[type="text"]:focus {
          border-color: #334155;
          box-shadow: 0 0 0 3px rgba(51,65,85,.1);
        }

        .hop-hoan-tien label:has(input[type="checkbox"]) {
          display: flex;
          flex-direction: row-reverse;
          justify-content: flex-end;
          align-items: center;
          gap: 10px;
          padding: 12px;
          border: 1px solid #e2e8f0;
          border-radius: 8px;
          background: #f8fafc;
          cursor: pointer;
          font-weight: 500;
        }

        .hop-hoan-tien input[type="checkbox"] {
          appearance: auto;
          width: 17px !important;
          height: 17px !important;
          min-width: 17px;
          flex: 0 0 17px;
          margin: 0;
          accent-color: #172554;
          cursor: pointer;
        }

        .hop-hoan-tien button {
          min-height: 42px;
          border-radius: 8px;
          font-size: 13px;
          font-weight: 600;
          cursor: pointer;
        }

        .hop-hoan-tien button[type="submit"] {
          width: 100%;
          background: #172554;
          border: 1px solid #172554;
          color: #fff;
          transition: background .15s;
        }

        .hop-hoan-tien button[type="submit"]:hover:not(:disabled) {
          background: #1e3a8a;
        }

        .hop-hoan-tien button[type="submit"]:disabled {
          background: #e2e8f0;
          border-color: #e2e8f0;
          color: #94a3b8;
          cursor: not-allowed;
        }

        .hop-hoan-tien > button {
          width: 100%;
          margin-top: 10px;
          background: #fff;
          color: #475569;
          border: 1px solid #cbd5e1;
        }

        .hop-hoan-tien > button:hover {
          background: #f1f5f9;
        }

        .hop-hoan-tien .loi {
          color: #dc2626;
          font-size: 13px;
        }

        .hop-hoan-tien .loi:empty {
          display: none;
        }

        @media (max-width: 600px) {
          .hop-hoan-tien {
            padding: 20px;
          }

          .hop-hoan-tien h2 {
            font-size: 19px;
          }
        }
      `;

      document.head.append(css);
    }
    hop.append(
      taoPhanTu("h2", `Hoàn tiền mặt đơn ${yeuCau.maDon}`),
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
    const chiTietGia = taoPhanTu("section");
    chiTietGia.append(taoPhanTu("h3", "Chi tiết vé, bắp nước và ưu đãi"), danhSach);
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
      const bieuMau = taoPhanTu(
        "form", undefined, "mau-nhap-lieu"
      );

      function truong(nhan, ten, loai) {
        const khung = taoPhanTu("label", nhan);
        const nhap = taoPhanTu("input");

        nhap.name = ten;
        nhap.type = loai;
        nhap.required = true;

        khung.append(nhap);
        bieuMau.append(khung);

        return nhap;
      }

      const maDon = truong(
        "Nhập lại mã đơn hàng để xác nhận",
        "orderCode",
        "text"
      );

      maDon.maxLength = 30;
      maDon.autocomplete = "off";
      maDon.placeholder = "Nhập mã đơn hàng";

      const phamVi = yeuCau.doiSoatRieng && truong(
        "Tôi đã đối chiếu đúng phạm vi dịch vụ",
        "reviewedScope",
        "checkbox"
      );

      const xacMinh = truong(
        "Tôi xác nhận đã giao đủ tiền mặt cho khách",
        "confirmed",
        "checkbox"
      );

      const loi = taoPhanTu("p", "", "loi");
      loi.setAttribute("role", "alert");

      const luu = taoPhanTu(
        "button", "Xác nhận hoàn tiền mặt", "nut"
      );

      luu.type = "submit";
      luu.disabled = true;

      function capNhatNut() {
        luu.disabled =
          maDon.value.trim().toUpperCase() !==
            String(yeuCau.maDon).toUpperCase() ||
          !xacMinh.checked ||
          (phamVi && !phamVi.checked);
      }

      maDon.addEventListener("input", capNhatNut);
      xacMinh.addEventListener("change", capNhatNut);

      if (phamVi) {
        phamVi.addEventListener("change", capNhatNut);
      }

      bieuMau.append(
        taoPhanTu(
          "p",
          "Mọi đơn hàng đều hoàn bằng tiền mặt tại quầy. Không cần tải ảnh chứng từ."
        ),
        loi,
        luu
      );

      let dangXuLy = false;

      bieuMau.addEventListener("submit", async (suKien) => {
        suKien.preventDefault();

        if (dangXuLy || luu.disabled) return;

        dangXuLy = true;
        luu.disabled = true;
        loi.textContent = "";

        try {
          await CineSnackApi.goi(
            `/api/admin/refunds/${yeuCau.ma}/confirm-cash`,
            {
              method: "POST",
              body: {
                orderCode: maDon.value.trim(),
                confirmed: xacMinh.checked,
                reviewedScope: phamVi
                  ? phamVi.checked
                  : xacMinh.checked,
              },
            }
          );

          hop.close();
          await tai();

        } catch (suCo) {
          loi.textContent = suCo.message;

        } finally {
          dangXuLy = false;
          capNhatNut();
        }
      });

      hop.append(bieuMau);
    } else if (yeuCau.chungTu) {
      const tai = taoPhanTu("a", "Tải phiếu hoàn tiền", "nut-tai-khoan");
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
