"use strict";
window.CineSnackOrderModules = window.CineSnackOrderModules || {};
window.CineSnackOrderModules.invoices = (context) => {
  const { taoPhanTu } = context;
  async function themHoaDon(root, donHang, invoiceUrl, accessHeaders, tickets, user, run) {
    const invoices = taoPhanTu("div");
    invoices.id = "hoa-don";
    root.append(taoPhanTu("h3", "Hóa đơn đã thanh toán"), invoices);
    if (donHang.status === "DA_THANH_TOAN") {
      try {
        const ds = await CineSnackApi.goi(invoiceUrl, {
          extraHeaders: accessHeaders,
        });
        for (const h of ds) {
          const card = taoPhanTu("article", undefined, "invoice");
          card.append(
            taoPhanTu(
              "h3",
              h.type === "VE" ? "Hóa đơn vé" : "Hóa đơn bắp nước",
            ),
            taoPhanTu("p", h.code + " · " + CineSnack.dinhDangTien(h.total)),
          );
          const lines = taoPhanTu("ul");
          for (const l of h.lines)
            lines.append(
              taoPhanTu(
                "li",
                `${l.quantity} × ${l.description} — ${CineSnack.dinhDangTien(l.quantity * l.unitPrice)}`,
              ),
            );
          card.append(lines);
          if (window.CineSnackPrint) {
            if (h.type !== "VE") card.append(CineSnackPrint.invoiceButton(h));
            else if (user?.role === "NHAN_VIEN")
              card.append(CineSnackPrint.ticketsButton(tickets, run));
          }
          invoices.append(card);
        }
      } catch (error) {
        invoices.append(
          taoPhanTu(
            "p",
            "Đơn đã thanh toán. Chưa tải được hóa đơn: " + error.message,
            "loi",
          ),
        );
      }
    } else
      invoices.append(
        taoPhanTu("p", "Đơn chưa thanh toán, chưa có hóa đơn được phát hành."),
      );
  }

  return { themHoaDon };
};
