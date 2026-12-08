"use strict";
window.CineSnackAdmin = window.CineSnackAdmin || {};
window.CineSnackAdmin.pickups = (context) => {
  const { layPhanTu, taoPhanTu, error, notice, button, badge } = context;
  layPhanTu("giao-scan-form").addEventListener("submit", async (event) => {
    event.preventDefault();
    const submit = event.currentTarget.querySelector('[type="submit"]');
    if (submit.disabled) return;
    submit.disabled = true;
    const result = layPhanTu("giao-scan-result");
    result.dataset.state = "pending";
    result.textContent = "Đang xác nhận hóa đơn…";
    try {
      const response = await CineSnackApi.goi(
        "/api/admin/orders/snack-pickups/scan",
        {
          method: "POST",
          body: { code: layPhanTu("giao-scan-code").value.trim() },
        },
      );
      result.dataset.state = "success";
      result.textContent = `Đã giao ${response.deliveredLines} dòng món còn chờ của hóa đơn.`;
      layPhanTu("giao-scan-code").value = "";
      try {
        await loadPickups();
      } catch (err) {
        result.textContent += " Chưa tải lại được hàng chờ: " + err.message;
      }
    } catch (err) {
      result.dataset.state = "error";
      result.textContent = err.message;
    } finally {
      submit.disabled = false;
      layPhanTu("giao-scan-code").focus();
    }
  });
  const pickupList = layPhanTu("giao-list");
  const pickupDialog = layPhanTu("pickup-dialog");
  const pickupSlip = document.querySelector(".pickup-slip");
  const narrowCounter = matchMedia("(max-width: 700px)");
  let pickupOrders = new Map(),
    selectedPickup = null,
    pickupGeneration = 0;

  pickupDialog.addEventListener("close", () => {
    layPhanTu("pickup-slip-slot").append(pickupSlip);
    const selected = pickupList.querySelector('[aria-pressed="true"]');
    (selected || layPhanTu("giao-refresh")).focus();
  });
  narrowCounter.addEventListener("change", () => {
    if (!narrowCounter.matches && pickupDialog.open) pickupDialog.close();
  });

  function renderPickupSlip() {
    const slip = layPhanTu("giao-phieu");
    slip.replaceChildren();
    const items = pickupOrders.get(selectedPickup);
    if (!items) {
      slip.append(taoPhanTu("p", "Chọn đơn trong hàng chờ để xem số lượng và xác nhận từng món.", "pickup-empty"));
      return;
    }
    const heading = taoPhanTu("div", undefined, "pickup-slip-heading");
    heading.append(taoPhanTu("strong", selectedPickup, "pickup-code"),
      badge("Còn " + items.length + " dòng món"));
    const email = items.find((item) => item.email)?.email;
    if (email) heading.append(taoPhanTu("small", email));
    slip.append(heading);
    const feedback = taoPhanTu("p");
    feedback.setAttribute("role", "status");
    for (const item of items) {
      const row = taoPhanTu("div", undefined, "pickup-line");
      const deliver = button("Giao món này", async () => {
        try {
          await CineSnackApi.goi(
            `/api/admin/orders/${encodeURIComponent(item.orderCode)}/snacks/${item.itemId}/deliver`,
            { method: "POST" },
          );
        } catch (err) {
          feedback.textContent = err.message;
          return;
        }
        const message = `Đã giao ${item.quantity} × ${item.name} của đơn ${item.orderCode}.`;
        notice(message);
        let result = message;
        try {
          await loadPickups();
        } catch (err) {
          const remaining = (pickupOrders.get(item.orderCode) || []).filter(
            (line) => line.itemId !== item.itemId,
          );
          if (remaining.length) pickupOrders.set(item.orderCode, remaining);
          else pickupOrders.delete(item.orderCode);
          renderPickupCounter();
          result += " Chưa tải lại được hàng chờ: " + err.message;
          notice(result);
        }
        if (pickupDialog.open && selectedPickup === item.orderCode)
          layPhanTu("giao-phieu").querySelector('[role="status"]').textContent =
            result;
      });
      deliver.setAttribute(
        "aria-label",
        `Giao món này ${item.quantity} × ${item.name}, đơn ${item.orderCode}`,
      );
      row.append(
        taoPhanTu("strong", item.quantity + " ×", "pickup-quantity"),
        taoPhanTu("span", item.name),
        deliver,
      );
      slip.append(row);
    }
    slip.append(feedback);
  }

  async function loadPickups() {
    const generation = ++pickupGeneration;
    const count = layPhanTu("pickup-count");
    count.textContent = "Đang tải hàng chờ…";
    try {
      const data = await CineSnackApi.goi("/api/admin/orders/snack-pickups");
      if (generation !== pickupGeneration) return;
      const orders = new Map();
      for (const item of data) {
        if (!orders.has(item.orderCode)) orders.set(item.orderCode, []);
        orders.get(item.orderCode).push(item);
      }
      pickupOrders = orders;
      renderPickupCounter();
    } catch (error) {
      if (generation !== pickupGeneration) return;
      count.textContent = "Không tải được hàng chờ. Hãy thử tải lại.";
      throw error;
    }

  }

  function renderPickupCounter() {
    const wasUsingSlip =
      pickupSlip.contains(document.activeElement) || pickupDialog.open;
    const focusedCode = document.activeElement.dataset.pickup;
    if (!pickupOrders.has(selectedPickup)) selectedPickup = null;
    layPhanTu("pickup-count").textContent = pickupOrders.size
      ? `Có ${pickupOrders.size} đơn trong hàng chờ` : "";
    pickupList.replaceChildren();
    for (const [code, items] of pickupOrders) {
      const choose = taoPhanTu("button", undefined, "pickup-order");
      choose.type = "button";
      choose.dataset.pickup = code;
      choose.setAttribute("aria-pressed", String(code === selectedPickup));
      choose.setAttribute("aria-controls", "giao-phieu");
      choose.append(
        taoPhanTu("strong", code),
        taoPhanTu("span", `${items.length} dòng món`),
        badge("Chờ nhận"),
      );
      choose.addEventListener("click", () => {
        pickupList
          .querySelector('[aria-pressed="true"]')
          ?.setAttribute("aria-pressed", "false");
        selectedPickup = code;
        choose.setAttribute("aria-pressed", "true");
        renderPickupSlip();
        if (narrowCounter.matches) {
          pickupDialog.append(pickupSlip);
          pickupDialog.showModal();
        }
        layPhanTu("pickup-slip-title").focus();
      });
      pickupList.append(choose);
    }
    if (!pickupOrders.size)
      pickupList.append(taoPhanTu("p", "Không có đơn chờ nhận.", "pickup-empty"));
    renderPickupSlip();
    if (!selectedPickup && pickupDialog.open) pickupDialog.close();
    else if (wasUsingSlip)
      (selectedPickup
        ? layPhanTu("pickup-slip-title")
        : layPhanTu("giao-refresh")
      ).focus();
    else if (focusedCode)
      (
        pickupList.querySelector(
          `[data-pickup="${CSS.escape(focusedCode)}"]`,
        ) || layPhanTu("giao-refresh")
      ).focus();
  }
  layPhanTu("giao-refresh").addEventListener("click", () =>
    loadPickups().catch(error),
  );
  return { loadPickups };
};
