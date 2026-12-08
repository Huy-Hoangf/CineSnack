"use strict";
window.CineSnackAdmin = window.CineSnackAdmin || {};
window.CineSnackAdmin.orders = (context) => {
  const { layPhanTu, taoPhanTu, nhan, error, button, cell, badge } = context;
  let page = 0, listGeneration = 0, detailGeneration = 0;
  async function showOrder(code) {
    const generation = ++detailGeneration;
    layPhanTu("admin-loi").textContent = "";
    await CineSnackOrders.hienChiTiet(
      layPhanTu("don-chi-tiet"),
      code,
      context.getUser(),
      loadOrders,
      () => generation === detailGeneration,
    );
    if (generation !== detailGeneration) return;
    layPhanTu("don-chi-tiet-tieu-de").textContent = "Đơn " + code;
    if (!layPhanTu("don-hop").open) layPhanTu("don-hop").showModal();
  }
  layPhanTu("don-hop").addEventListener("close", () => detailGeneration++);
  async function loadOrders() {
    const generation = ++listGeneration;
    const q = layPhanTu("quan-tri-don-tim").value.trim(),
      status = layPhanTu("don-trang-thai").value;
    const ds = await CineSnackApi.goi(
      `/api/admin/orders?page=${page}&size=20&q=${encodeURIComponent(q)}&status=${encodeURIComponent(status)}`,
    );
    if (generation !== listGeneration) return;
    const tbody = layPhanTu("quan-tri-don");
    const focusedCode = tbody.contains(document.activeElement)
      ? document.activeElement.dataset.don
      : null;
    tbody.replaceChildren();
    if (!ds.length) {
      const row = taoPhanTu("tr");
      cell(row, "Không có đơn phù hợp trên trang này.").colSpan = 5;
      tbody.append(row);
    }
    for (const d of ds) {
      const row = taoPhanTu("tr"),
        first = cell(row);
      first.append(
        taoPhanTu("strong", d.code),
        taoPhanTu("small", d.email),
        badge(d.userId == null ? "Guest" : "User", "neutral"),
      );
      cell(row, CineSnack.dinhDangSuat(d.createdAt));
      cell(row, CineSnack.dinhDangTien(d.total));
      cell(row).append(
        badge(
          nhan[d.status] || d.status,
          d.status === "DA_THANH_TOAN"
            ? "paid"
            : d.status === "CHO_THANH_TOAN"
              ? "pending"
              : "closed",
        ),
      );
      cell(row).append(
        button("Xem đơn", () => showOrder(d.code), {
          don: d.code,
        }),
      );
      tbody.append(row);
    }
    if (focusedCode) {
      const sameOrder = tbody.querySelector(
        `[data-don="${CSS.escape(focusedCode)}"]`,
      );
      (sameOrder ?? layPhanTu("quan-tri-don-tim")).focus({
        preventScroll: true,
      });
    }
    const pending = ds.filter(
      (order) => order.status === "CHO_THANH_TOAN",
    ).length;
    const paid = ds.filter((order) => order.status === "DA_THANH_TOAN").length;
    layPhanTu("don-so").textContent =
      `Trang ${page + 1} · ${ds.length} đơn · ${pending} chờ thanh toán · ${paid} đã thanh toán`;
    layPhanTu("admin-truoc").disabled = page === 0;
    layPhanTu("admin-sau").disabled = ds.length < 20;
  }
  layPhanTu("don-search-form").addEventListener("submit", (event) => {
    event.preventDefault();
    page = 0;
    loadOrders().catch(error);
  });
  let searchTimer;
  layPhanTu("quan-tri-don-tim").addEventListener("input", () => {
    clearTimeout(searchTimer);
    searchTimer = setTimeout(() => {
      page = 0;
      loadOrders().catch(error);
    }, 250);
  });
  layPhanTu("don-trang-thai").addEventListener("change", () => {
    page = 0;
    capNhatBoLocNhanh();
    loadOrders().catch(error);
  });
  function capNhatBoLocNhanh() {
    document.querySelectorAll("[data-loc-don]").forEach((button) => {
      button.setAttribute(
        "aria-pressed",
        String(button.dataset.locDon === layPhanTu("don-trang-thai").value),
      );
    });
  }
  document.querySelectorAll("[data-loc-don]").forEach((button) => {
    button.addEventListener("click", () => {
      layPhanTu("don-trang-thai").value = button.dataset.locDon;
      page = 0;
      capNhatBoLocNhanh();
      loadOrders().catch(error);
    });
  });
  layPhanTu("admin-refresh").addEventListener("click", () =>
    loadOrders().catch(error),
  );
  setInterval(() => {
    if (context.getSection() === "don" && !document.hidden && context.getUser())
      loadOrders().catch(error);
  }, 10000);
  for (const [id, delta] of [
    ["admin-truoc", -1],
    ["admin-sau", 1],
  ])
    layPhanTu(id).addEventListener("click", () => {
      page = Math.max(0, page + delta);
      loadOrders().catch(error);
    });
  return { showOrder, loadOrders };
};
