"use strict";

window.CineSnackAdmin = window.CineSnackAdmin || {};
window.CineSnackAdmin.sepayReview = (nguCanh) => {
  const { layPhanTu, taoPhanTu, cell: o, button: nut } = nguCanh;
  let trang = 0,
    lanTai = 0;
  const nhan = {
    CHO_XU_LY: "Chờ xử lý",
    DA_XU_LY: "Đã xử lý",
    DA_HOAN_TIEN: "Đã xử lý",
  };
  const lyDo = {
    KHONG_TIM_THAY_DON: "Không tìm thấy đơn",
    DON_DA_THANH_TOAN: "Đơn đã thanh toán",
    HET_HAN: "Đơn hết hạn",
    DON_KHONG_CHO_THANH_TOAN: "Đơn không chờ thanh toán",
    SAI_SO_TIEN: "Số tiền không khớp",
    CHI_TIET_KHONG_KHOP: "Chi tiết đơn không khớp",
    SAI_TAI_KHOAN: "Sai tài khoản nhận",
    SAI_NOI_DUNG: "Không xác định được mã đơn từ nội dung",
  };
  const bieuMau = layPhanTu("doi-soat-xu-ly");
  let maChungTu = null;
  function capNhatTruongHoan() {
    const hoan = bieuMau.elements.status.value === "DA_HOAN_TIEN";
    for (const ten of ["amount", "reference", "evidence"]) {
      bieuMau.elements[ten].closest("label").hidden = !hoan;
      bieuMau.elements[ten].disabled = !hoan;
      bieuMau.elements[ten].required = hoan;
    }
  }
  bieuMau.elements.status.addEventListener("change", capNhatTruongHoan);
  bieuMau.elements.evidence.addEventListener("change", () => {
    maChungTu = null;
  });
  capNhatTruongHoan();
  async function tai() {
    if (!nguCanh.isAdmin()) return;
    const lan = ++lanTai;
    const thanBang = layPhanTu("doi-soat-danh-sach");
    layPhanTu("doi-soat-thong-bao").textContent = "Đang tải đối soát…";
    const thamSo = new URLSearchParams({
      page: trang,
      size: 20,
      q: layPhanTu("doi-soat-tim").value.trim(),
      status: layPhanTu("doi-soat-trang-thai").value,
      reason: layPhanTu("doi-soat-ly-do").value,
    });
    try {
      const ds = await CineSnackApi.goi("/api/admin/sepay-review?" + thamSo);
      if (lan !== lanTai) return;
      thanBang.replaceChildren();
      for (const dong of ds) {
        const hang = taoPhanTu("tr");
        o(hang, dong.transactionId);
        o(hang, dong.orderCode);
        o(hang, CineSnack.dinhDangTien(dong.amountExact ?? dong.amount));
        o(
          hang,
          dong.expectedAmount == null ? "Chưa có đơn" : CineSnack.dinhDangTien(dong.expectedAmountExact ?? dong.expectedAmount),
        );
        o(hang, dong.difference == null ? "—" : CineSnack.dinhDangTien(dong.differenceExact ?? dong.difference));
        o(hang, dong.receivedAt);
        o(hang, lyDo[dong.reason] || dong.reason);
        o(hang, nhan[dong.status] || dong.status);
        o(
          hang,
          dong.processedAt
            ? `Người xử lý #${dong.staffId} · ${dong.processedAt} · ${dong.note}${dong.reference ? " · Đã hoàn · " + dong.reference + " · " + CineSnack.dinhDangTien(dong.refundAmountExact ?? dong.refundAmount) : ""}`
            : "Chưa xử lý",
        );
        o(hang).append(
          nut("Xem bằng chứng và liên kết", async () => {
            const hop = taoPhanTu("dialog", undefined, "workspace-dialog");
            const trangThai = taoPhanTu("p", "Đang tải chi tiết…");
            const dong = nut("Đóng", () => hop.close());
            hop.append(taoPhanTu("h2", "Chi tiết đối soát"), trangThai, dong);
            hop.addEventListener("close", () => hop.remove(), {
              once: true,
            });
            document.body.append(hop);
            hop.showModal();
            try {
              const chiTiet = await CineSnackApi.goi(
                "/api/admin/sepay-review/" + hang.dataset.maDoiSoat,
              );
              const noiDung = taoPhanTu("section");
              const lienKet = chiTiet.lienKet || {};
              const giaoDich = chiTiet.giaoDich;
              noiDung.append(
                taoPhanTu("p", `Giao dịch #${giaoDich.transactionId} · Đơn ${giaoDich.orderCode}`),
                taoPhanTu(
                  "p",
                  `Đã nhận: ${CineSnack.dinhDangTien(giaoDich.amountExact ?? giaoDich.amount)} · Tiền đơn: ${giaoDich.expectedAmount == null ? "Chưa xác định" : CineSnack.dinhDangTien(giaoDich.expectedAmountExact ?? giaoDich.expectedAmount)}`,
                ),
                taoPhanTu(
                  "p",
                  `Trạng thái: ${nhan[giaoDich.status] || giaoDich.status} · ${lyDo[giaoDich.reason] || giaoDich.reason}`,
                ),
                taoPhanTu(
                  "p",
                  lienKet.thanh_toan_id
                    ? `Liên kết thanh toán #${lienKet.thanh_toan_id} · Tham chiếu ngân hàng: ${lienKet.ma_tham_chieu || "Chưa có"}`
                    : "Chưa liên kết thanh toán thành công.",
                ),
              );
              if (lienKet.chung_tu_id) {
                const taiChungTu = taoPhanTu("a", "Tải chứng từ đã xác minh", "account-button");
                taiChungTu.href =
                  "/api/admin/payment-evidence/" + encodeURIComponent(lienKet.chung_tu_id);
                taiChungTu.download = "";
                noiDung.append(taiChungTu);
              }
              for (const hoan of chiTiet.yeuCauHoan || [])
                noiDung.append(
                  taoPhanTu(
                    "p",
                    `Yêu cầu hoàn #${hoan.yeu_cau_id} · ${hoan.trang_thai} · Trần xét duyệt ${CineSnack.dinhDangTien(hoan.gioi_han_so_tien)}`,
                  ),
                );
              for (const nhatKy of chiTiet.nhatKy || [])
                noiDung.append(
                  taoPhanTu(
                    "p",
                    `Admin #${nhatKy.nguoi_thuc_hien_id} · ${nhatKy.thuc_hien_luc} · ${nhatKy.noi_dung}`,
                  ),
                );
              const bangChung = taoPhanTu("details");
              const duLieuGoc = taoPhanTu(
                "pre",
                chiTiet.webhook?.noi_dung || "Chưa có bản lưu webhook gốc (dữ liệu cũ).",
              );
              duLieuGoc.style.whiteSpace = "pre-wrap";
              duLieuGoc.style.overflowWrap = "anywhere";
              bangChung.append(
                taoPhanTu("summary", "Bằng chứng webhook gốc đã xác thực"),
                duLieuGoc,
              );
              noiDung.append(bangChung);
              trangThai.replaceWith(noiDung);
            } catch (loi) {
              trangThai.textContent = loi.message;
            }
          }),
        );
        hang.dataset.maDoiSoat = dong.transactionId;
        if (dong.status === "CHO_XU_LY")
          o(hang).append(
            nut("Xử lý", () => {
              bieuMau.reset();
              maChungTu = null;
              capNhatTruongHoan();
              bieuMau.elements.id.value = dong.transactionId;
              bieuMau.elements.amount.value = dong.amountExact ?? dong.amount;
              const phaiThu = dong.expectedAmount == null ? "Chưa xác định" :
                CineSnack.dinhDangTien(dong.expectedAmountExact ?? dong.expectedAmount);
              layPhanTu("doi-soat-tom-tat").textContent =
                `Đơn ${dong.orderCode} · ${lyDo[dong.reason] || dong.reason} · Phải thu ${phaiThu} · Đã nhận ${CineSnack.dinhDangTien(dong.amountExact ?? dong.amount)}`;
              layPhanTu("doi-soat-xu-ly-loi").textContent = "";
              layPhanTu("doi-soat-hop").showModal();
            }),
          );
        else o(hang, "Đã chốt");
        thanBang.append(hang);
      }
      layPhanTu("doi-soat-thong-bao").textContent =
        `Trang ${trang + 1} · ${ds.length ? ds.length + " giao dịch" : "Không có giao dịch phù hợp"}`;
      layPhanTu("doi-soat-truoc").disabled = trang === 0;
      layPhanTu("doi-soat-sau").disabled = ds.length < 20;
    } catch (loi) {
      if (lan === lanTai)
        layPhanTu("doi-soat-thong-bao").textContent = loi.message + " Bấm Tải lại để thử lại.";
    }
  }
  layPhanTu("doi-soat-loc").addEventListener("submit", (suKien) => {
    suKien.preventDefault();
    trang = 0;
    tai();
  });
  layPhanTu("doi-soat-tai").addEventListener("click", tai);
  for (const [maSo, buoc] of [
    ["doi-soat-truoc", -1],
    ["doi-soat-sau", 1],
  ])
    layPhanTu(maSo).addEventListener("click", () => {
      trang = Math.max(0, trang + buoc);
      tai();
    });
  layPhanTu("doi-soat-dong").addEventListener("click", () => layPhanTu("doi-soat-hop").close());
  bieuMau.addEventListener("submit", async (suKien) => {
    suKien.preventDefault();
    const nutLuu = bieuMau.querySelector('[type="submit"]');
    if (nutLuu.disabled) return;
    nutLuu.disabled = true;
    const duLieu = new FormData(bieuMau),
      hoan = duLieu.get("status") === "DA_HOAN_TIEN";
    try {
      if (hoan && !maChungTu) {
        const tep = bieuMau.elements.evidence.files?.[0];
        if (!tep || tep.size > 5 * 1024 * 1024)
          throw new Error("Chọn chứng từ hoàn thực tế, tối đa 5 MB.");
        const duLieuTep = new FormData();
        duLieuTep.append("file", tep);
        maChungTu = (
          await CineSnackApi.goi("/api/admin/payment-evidence", {
            method: "POST",
            body: duLieuTep,
          })
        ).id;
      }
      await CineSnackApi.goi("/api/admin/sepay-review/" + duLieu.get("id"), {
        method: "POST",
        body: {
          status: duLieu.get("status"),
          note: duLieu.get("note"),
          confirmed: duLieu.get("confirmed") === "on",
          evidenceId: hoan ? maChungTu : null,
          amount: hoan ? (Number.isSafeInteger(Number(duLieu.get("amount"))) ? Number(duLieu.get("amount")) : duLieu.get("amount")) : null,
          reference: hoan ? duLieu.get("reference") : null,
        },
      });
      layPhanTu("doi-soat-hop").close();
      await tai();
    } catch (loi) {
      layPhanTu("doi-soat-xu-ly-loi").textContent = loi.message;
    } finally {
      nutLuu.disabled = false;
    }
  });
  return {
    loadReviews: tai,
  };
};
