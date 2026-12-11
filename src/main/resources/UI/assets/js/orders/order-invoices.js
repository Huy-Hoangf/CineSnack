"use strict";
window.CineSnackOrderModules = window.CineSnackOrderModules || {};
window.CineSnackOrderModules.invoices = (nguCanh) => {
  const { taoPhanTu } = nguCanh;
  async function themHoaDon(goc, donHang, duongDanHoaDon, tieuDeTruyCap, ve, nguoiDung, thucHien) {
    const hoaDon = taoPhanTu("div");
    hoaDon.id = "hoa-don";
    goc.append(taoPhanTu("h3", "Hóa đơn đã thanh toán"), hoaDon);
    if (donHang.status === "DA_THANH_TOAN") {
      try {
        const ds = await CineSnackApi.goi(duongDanHoaDon, {
          extraHeaders: tieuDeTruyCap,
        });
        for (const tieuDe of ds) {
          const thePhim = taoPhanTu("article", undefined, "invoice");
          thePhim.append(
            taoPhanTu(
              "h3",
              tieuDe.type === "VE" ? "Hóa đơn vé" : "Hóa đơn bắp nước",
            ),
            taoPhanTu("p", tieuDe.code + " · " + CineSnack.dinhDangTien(tieuDe.total)),
          );
          const cacDong = taoPhanTu("ul");
          for (const dong of tieuDe.lines)
            cacDong.append(
              taoPhanTu(
                "li",
                `${dong.quantity} × ${dong.description} — ${CineSnack.dinhDangTien(dong.quantity * dong.unitPrice)}`,
              ),
            );
          thePhim.append(cacDong);
          if (window.CineSnackPrint) {
            if (tieuDe.type !== "VE") thePhim.append(CineSnackPrint.invoiceButton(tieuDe));
            else if (nguoiDung?.role === "NHAN_VIEN")
              thePhim.append(CineSnackPrint.ticketsButton(ve, thucHien));
          }
          hoaDon.append(thePhim);
        }
      } catch (suCo) {
        hoaDon.append(
          taoPhanTu(
            "p",
            "Đơn đã thanh toán. Chưa tải được hóa đơn: " + suCo.message,
            "loi",
          ),
        );
      }
    } else
      hoaDon.append(
        taoPhanTu("p", "Đơn chưa thanh toán, chưa có hóa đơn được phát hành."),
      );
  }

  return { themHoaDon };
};
