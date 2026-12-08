"use strict";
window.CineSnackCheckout = window.CineSnackCheckout || {};
CineSnackCheckout.createDiscount = ({ state, g, nut, email, voucher, codeInput, apply, remove, status, hienNutThanhToan, orderBody }) => {
  function renderDiscount(code, quote) {
    state.appliedCode = code;
    codeInput.readOnly = Boolean(code);
    apply.hidden = Boolean(code);
    remove.hidden = !code;
    document.querySelector("#subtotal-row").hidden = !quote;
    document.querySelector("#discount-row").hidden = !quote;
    if (quote) {
      document.querySelector("#discount-subtotal").textContent =
        CineSnack.dinhDangTien(quote.subtotal);
      document.querySelector("#discount-amount").textContent =
        "−" + CineSnack.dinhDangTien(quote.discount);
    }
    const total = CineSnack.dinhDangTien(
      quote?.total ?? CineSnack.tinhTien(g).tong,
    );
    document.querySelector("#tom-tat-tong").textContent = total;
    document.querySelector("#xac-nhan-tong").textContent = total;
    hienNutThanhToan(total);
  }
  function resetDiscount(message) {
    state.previewVersion++;
    state.previewing = false;
    apply.disabled = false;
    nut.disabled = false;
    renderDiscount("", null);
    status.textContent = message;
  }
  codeInput.addEventListener("input", () => resetDiscount(""));
  email.addEventListener("input", () => {
    if (state.previewing || state.appliedCode)
      resetDiscount("Email đã thay đổi. Hãy áp dụng lại mã.");
  });
  remove.addEventListener("click", () => {
    codeInput.value = "";
    resetDiscount("Đã gỡ mã giảm giá.");
    codeInput.focus();
  });
  apply.addEventListener("click", async () => {
    const code = codeInput.value.trim();
    if (!code) {
      status.textContent = "Vui lòng nhập mã giảm giá.";
      codeInput.focus();
      return;
    }
    if (!email.reportValidity()) return;
    const version = ++state.previewVersion;
    state.previewing = true;
    apply.disabled = true;
    nut.disabled = true;
    status.textContent = "Đang kiểm tra mã…";
    try {
      const quote = await CineSnackApi.goi("/api/discounts/preview", {
        method: "POST",
        body: orderBody(code),
      });
      if (version !== state.previewVersion) return;
      codeInput.value = code;
      renderDiscount(code, quote);
      status.textContent = "Đã áp dụng mã " + code + ".";
      remove.focus();
    } catch (error) {
      if (version === state.previewVersion) status.textContent = error.message;
    } finally {
      if (version === state.previewVersion) {
        state.previewing = false;
        apply.disabled = false;
        nut.disabled = false;
      }
    }
  });
  codeInput.addEventListener("keydown", (event) => {
    if (event.key === "Enter" && !state.appliedCode) {
      event.preventDefault();
      apply.click();
    }
  });

  return { renderDiscount, resetDiscount };
};
