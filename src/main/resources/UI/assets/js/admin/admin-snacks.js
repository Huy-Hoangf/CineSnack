"use strict";
window.CineSnackAdmin = window.CineSnackAdmin || {};
window.CineSnackAdmin.snacks = (context) => {
  const { layPhanTu, taoPhanTu, error, notice, button } = context;
  async function loadSnacks() {
    const data = await CineSnackApi.goi("/api/admin/snacks");
    const list = layPhanTu("bap-list");
    list.replaceChildren();
    if (!data.length) list.append(taoPhanTu("p", "Chưa có bắp nước."));
    for (const item of data) {
      const form = taoPhanTu("form", undefined, "workspace-form");
      const title = taoPhanTu(
        "strong",
        item.name + (item.kind === "COMBO" ? " · Combo" : " · Sản phẩm"),
      );
      const name = taoPhanTu("input");
      name.value = item.name;
      name.maxLength = 100;
      name.required = true;
      name.setAttribute("aria-label", "Tên " + item.name);
      const type = taoPhanTu("select");
      type.setAttribute("aria-label", "Loại món " + item.name);
      for (const [value, label] of [
        ["BAP", "Bắp"],
        ["NUOC", "Nước"],
        ["KHAC", "Khác"],
      ]) {
        const option = taoPhanTu("option", label);
        option.value = value;
        type.append(option);
      }
      type.value = item.productType || "KHAC";
      const price = taoPhanTu("input");
      price.type = "number";
      price.min = "0";
      price.step = "1";
      price.value = item.price;
      price.required = true;
      price.setAttribute("aria-label", "Giá " + item.name);
      const status = taoPhanTu("select");
      status.setAttribute("aria-label", "Tình trạng bán " + item.name);
      for (const [value, label] of [
        ["HOAT_DONG", "Đang bán"],
        ["NGUNG_HOAT_DONG", "Ngừng bán"],
      ]) {
        const option = taoPhanTu("option", label);
        option.value = value;
        status.append(option);
      }
      status.value = item.status;
      const save = taoPhanTu("button", "Lưu", "nut");
      save.type = "submit";
      const row = taoPhanTu("div", undefined, "ops-snack");
      const heading = taoPhanTu("div", undefined, "ops-snack-row");
      form.id = "snack-edit-" + item.kind + "-" + item.id;
      form.hidden = true;
      const edit = taoPhanTu("button", "Sửa", "account-button");
      edit.type = "button";
      edit.dataset.formToggle = "";
      edit.setAttribute("aria-label", "Sửa " + item.name);
      edit.setAttribute("aria-controls", form.id);
      edit.setAttribute("aria-expanded", "false");
      heading.append(
        title,
        taoPhanTu("span", CineSnack.dinhDangTien(item.price)),
        taoPhanTu(
          "small",
          status.selectedOptions[0]?.textContent || item.status,
        ),
        edit,
      );
      row.append(heading, form);
      for (const [label, input] of [
        ["Tên món", name],
        ["Loại món", type],
        ["Giá bán (đồng)", price],
        ["Tình trạng", status],
      ]) {
        if (input === type && item.kind !== "PRODUCT") continue;
        const fieldLabel = taoPhanTu("label", label);
        fieldLabel.append(input);
        form.append(fieldLabel);
      }
      form.append(save);
      form.addEventListener("submit", async (event) => {
        event.preventDefault();
        save.disabled = true;
        try {
          const body = { price: Number(price.value), status: status.value };
          if (name.value.trim() !== item.name) body.name = name.value.trim();
          if (item.kind === "PRODUCT" && type.value !== item.productType)
            body.productType = type.value;
          await CineSnackApi.goi(
            `/api/admin/snacks/${item.kind === "COMBO" ? "combos" : "products"}/${item.id}`,
            { method: "PUT", body },
          );
          notice("Đã cập nhật giá và tình trạng bán " + item.name + ".");
          await loadSnacks();
        } catch (err) {
          error(err);
        } finally {
          save.disabled = false;
        }
      });
      form.append(
        button("Xóa " + item.name, async () => {
          if (!confirm(`Xóa ${item.name} khỏi danh mục?`)) return;
          await CineSnackApi.goi(
            `/api/admin/snacks/${item.kind === "COMBO" ? "combos" : "products"}/${item.id}`,
            { method: "DELETE" },
          );
          notice("Đã xóa " + item.name + ".");
          await loadSnacks();
        }),
      );
      list.append(row);
    }
  }
  const snackCreate = layPhanTu("snack-create");
  function updateSnackTypeField() {
    const product = snackCreate.elements.kind.value === "products";
    layPhanTu("snack-product-type-row").hidden = !product;
    snackCreate.elements.productType.disabled = !product;
  }
  snackCreate.elements.kind.addEventListener("change", updateSnackTypeField);
  updateSnackTypeField();
  snackCreate.addEventListener("submit", async (event) => {
    event.preventDefault();
    const form = event.currentTarget;
    const submit = form.querySelector('[type="submit"]');
    submit.disabled = true;
    try {
      const kind = form.elements.kind.value;
      await CineSnackApi.goi(`/api/admin/snacks/${kind}`, {
        method: "POST",
        body: {
          name: form.elements.name.value.trim(),
          productType:
            kind === "products" ? form.elements.productType.value : null,
          price: Number(form.elements.price.value),
          status: form.elements.status.value,
        },
      });
      notice("Đã thêm vào danh mục bắp nước.");
      form.reset();
      updateSnackTypeField();
      await loadSnacks();
    } catch (err) {
      error(err);
    } finally {
      submit.disabled = false;
    }
  });
  return { loadSnacks };
};
