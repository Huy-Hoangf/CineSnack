"use strict";
window.CineSnackAdmin = window.CineSnackAdmin || {};
window.CineSnackAdmin.discounts = (context) => {
  const { layPhanTu, taoPhanTu, error, notice, button, badge, isAdmin } = context;
  const discountForm = layPhanTu("discount-create");
  const discountFields = discountForm.elements;
  function updateDiscountType() {
    const percent = discountFields.type.value === "PHAN_TRAM";
    layPhanTu("discount-value-label").textContent = percent
      ? "Mức giảm (%)"
      : "Mức giảm (đồng)";
    discountFields.value.step = percent ? "0.01" : "1";
    discountFields.value.min = percent ? "0.01" : "1";
    if (percent) discountFields.value.max = "100";
    else discountFields.value.removeAttribute("max");
  }
  discountFields.type.addEventListener("change", updateDiscountType);
  for (const input of [discountFields.startsAt, discountFields.endsAt]) {
    input.addEventListener("input", () =>
      discountFields.endsAt.setCustomValidity(""),
    );
  }
  discountForm.addEventListener("submit", async (event) => {
    event.preventDefault();
    if (!isAdmin()) return;
    const submit = discountForm.querySelector('[type="submit"]');
    if (submit.disabled) return;
    if (discountFields.endsAt.value <= discountFields.startsAt.value) {
      discountFields.endsAt.setCustomValidity(
        "Thời điểm kết thúc phải sau thời điểm bắt đầu.",
      );
      discountFields.endsAt.reportValidity();
      return;
    }
    submit.disabled = true;
    try {
      const code = discountFields.code.value.trim().toUpperCase();
      await CineSnackApi.goi("/api/admin/discounts", {
        method: "POST",
        body: {
          code,
          type: discountFields.type.value,
          value: discountFields.value.valueAsNumber,
          minimum: 0,
          cap: null,
          startsAt: discountFields.startsAt.value,
          endsAt: discountFields.endsAt.value,
          usageLimit: discountFields.usageLimit.valueAsNumber,
        },
      });
      notice("Đã tạo mã " + code + ".");
      discountForm.reset();
      updateDiscountType();
      await loadDiscounts();
    } catch (err) {
      error(err);
    } finally {
      submit.disabled = false;
    }
  });
  async function loadDiscounts() {
    const data = await CineSnackApi.goi("/api/admin/discounts");
    const list = layPhanTu("discount-list");
    list.replaceChildren();
    if (!data.length) list.append(taoPhanTu("p", "Chưa có mã giảm giá."));
    const money = CineSnack.dinhDangTien;
    for (const item of data) {
      const row = taoPhanTu("article", undefined, "ops-person");
      const details = taoPhanTu("div");
      const amount =
        item.type === "PHAN_TRAM" ? item.value + "%" : money(item.value);
      const limit = item.cap == null ? "" : ", tối đa " + money(item.cap);
      const minimum = item.minimum > 0 ? " · Đơn từ " + money(item.minimum) : "";
      const start = CineSnack.dinhDangSuat(item.startsAt + "+07:00");
      const end = CineSnack.dinhDangSuat(item.endsAt + "+07:00");
      details.append(
        taoPhanTu("strong", item.code),
        taoPhanTu(
          "small",
          "Giảm " + amount + limit + minimum,
        ),
        taoPhanTu("small", start + " – " + end),
      );
      row.append(
        details,
        taoPhanTu("span", "Đã dùng " + item.used + "/" + item.usageLimit),
        badge(
          item.active ? "Đã bật" : "Đã tạm dừng",
          item.active ? "paid" : "closed",
        ),
      );
      if (item.active)
        row.append(
          button("Tạm dừng", async () => {
            if (!confirm("Tạm dừng mã " + item.code + "?")) return;
            await CineSnackApi.goi(
              `/api/admin/discounts/${encodeURIComponent(item.code)}/pause`,
              { method: "POST" },
            );
            notice("Đã tạm dừng mã " + item.code + ".");
            await loadDiscounts();
          }),
        );
      list.append(row);
    }
  }
  return { loadDiscounts };
};
