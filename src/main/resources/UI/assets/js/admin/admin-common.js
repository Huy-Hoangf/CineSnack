"use strict";
window.CineSnackAdmin = window.CineSnackAdmin || {};
window.CineSnackAdmin.common = () => {
  const layPhanTu = (id) => document.getElementById(id),
    taoPhanTu = CineSnackOrders.taoPhanTu;
  const nhan = {
    ...CineSnackOrders.nhan,
    DANG_CHIEU: "Đang chiếu",
    SAP_CHIEU: "Sắp chiếu",
    NGUNG_CHIEU: "Ngừng chiếu",
    DA_CHIEU: "Đã chiếu",
  };
  function error(err) {
    layPhanTu("admin-loi").textContent = err.message;
    layPhanTu("admin-loi").focus();
  }
  function notice(text) {
    layPhanTu("admin-status").textContent = text;
    layPhanTu("admin-status").hidden = !text;
  }
  function button(text, action, attrs = {}) {
    const b = taoPhanTu("button", text, "account-button");
    b.type = "button";
    Object.assign(b.dataset, attrs);
    b.addEventListener("click", async () => {
      if (b.disabled) return;
      b.disabled = true;
      try {
        await action();
      } catch (err) {
        error(err);
      } finally {
        b.disabled = false;
      }
    });
    return b;
  }
  function cell(row, text) {
    const td = taoPhanTu("td", text);
    row.append(td);
    return td;
  }
  function badge(text, tone = "pending") {
    return taoPhanTu("span", text, "workspace-badge " + tone);
  }
  function field(form, name) {
    return form.elements.namedItem(name);
  }
  function confirmDelete(message, action) {
    layPhanTu("confirm-message").textContent = message;
    layPhanTu("confirm-error").textContent = "";
    layPhanTu("confirm-delete").onclick = async () => {
      const b = layPhanTu("confirm-delete");
      b.disabled = true;
      try {
        await action();
        layPhanTu("confirm-hop").close();
      } catch (err) {
        layPhanTu("confirm-error").textContent = err.message;
      } finally {
        b.disabled = false;
      }
    };
    layPhanTu("confirm-hop").showModal();
  }
  layPhanTu("confirm-cancel").addEventListener("click", () =>
    layPhanTu("confirm-hop").close(),
  );
  return {
    layPhanTu, taoPhanTu, nhan, error, notice, button, cell, badge, field, confirmDelete,
  };
};
