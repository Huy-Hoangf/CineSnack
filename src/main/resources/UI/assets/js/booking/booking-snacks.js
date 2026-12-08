"use strict";
CineSnackBooking.createSnacks = ({ state, o, viewOnly, capNhat }) => {
  const { g } = state;
  function hienFood() {
    o("chon-combo").replaceChildren();
    if (viewOnly) return;
    if (!state.food.combos.length && !state.food.products.length) {
      const empty = document.createElement("p");
      empty.className = "goi-y";
      empty.textContent = "Rạp chưa có bắp nước để đặt.";
      o("chon-combo").append(empty);
      return;
    }
    for (const [key, idKey, ds] of [
      ["combos", "comboId", state.food.combos],
      ["snacks", "productId", state.food.products],
    ])
      for (const h of ds) {
        const row = document.createElement("article");
        row.className = "combo-hang";
        const info = document.createElement("div");
        info.className = "combo-mo-ta";
        const name = document.createElement("h3");
        name.textContent = h.name;
        const price = document.createElement("strong");
        price.textContent = CineSnack.dinhDangTien(h.price);
        info.append(name, price);
        const group = document.createElement("div");
        group.className = "chon-luong";
        group.setAttribute("role", "group");
        group.setAttribute("aria-label", "Số lượng " + h.name);
        const output = document.createElement("output");
        const daLuu = g[key].find((v) => v[idKey] === h.id)?.quantity || 0;
        output.textContent = daLuu;
        output.id = `luong-${key}-${h.id}`;
        output.setAttribute("aria-live", "polite");
        const thayDoi = (n) => {
          const old = g[key].find((v) => v[idKey] === h.id);
          const q = (old?.quantity || 0) + n;
          if (q < 0 || q > 10) return;
          g[key] = g[key].filter((v) => v[idKey] !== h.id);
          if (q)
            g[key].push({
              [idKey]: h.id,
              name: h.name,
              quantity: q,
              unitPrice: h.price,
            });
          output.textContent = q;
          tru.disabled = q === 0;
          cong.disabled = q === 10;
          capNhat();
        };
        const tru = document.createElement("button");
        tru.type = "button";
        tru.textContent = "−";
        tru.disabled = daLuu === 0;
        tru.setAttribute("aria-label", "Giảm " + h.name);
        tru.addEventListener("click", () => thayDoi(-1));
        const cong = document.createElement("button");
        cong.type = "button";
        cong.textContent = "+";
        cong.disabled = daLuu === 10;
        cong.dataset.combo = h.id;
        cong.dataset.loai = key;
        cong.dataset.doi = "1";
        cong.setAttribute("aria-label", "Tăng " + h.name);
        cong.addEventListener("click", () => thayDoi(1));
        group.append(tru, output, cong);
        row.append(info, group);
        o("chon-combo").append(row);
      }
  }

  return { hienFood };
};
