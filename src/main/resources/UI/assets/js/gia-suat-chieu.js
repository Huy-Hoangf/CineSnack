"use strict";
window.CineSnackGiaSuat = (() => {
  function datCheDo(bieuMau, cheDo) {
    bieuMau.elements.namedItem("pricingMode").value = cheDo || "MANUAL";
    const thuCong = bieuMau.elements.namedItem("pricingMode").value === "MANUAL";
    const cap = bieuMau.elements.namedItem("couplePrice");
    cap.disabled = !thuCong;
    cap.closest("label").hidden = !thuCong;
    for (const ten of ["price", "vipSurcharge"]) {
      const oNhap = bieuMau.elements.namedItem(ten);
      oNhap.required = thuCong;
      oNhap.disabled = !thuCong;
    }
  }
  function taoYeuCau(bieuMau) {
    const cheDoGia = bieuMau.elements.namedItem("pricingMode").value;
    const giaCap = bieuMau.elements.namedItem("couplePrice").value;
    const giaGheDoi = giaCap === "" ? null : Number(giaCap);
    return cheDoGia === "POLICY"
      ? { pricingMode: cheDoGia }
      : {
          pricingMode: cheDoGia,
          couplePrice: giaGheDoi,
          price: Number(bieuMau.elements.namedItem("price").value),
          vipSurcharge: Number(bieuMau.elements.namedItem("vipSurcharge").value),
        };
  }
  document
    .getElementById("suat-form")
    .elements.namedItem("pricingMode")
    .addEventListener("change", (suKien) => datCheDo(suKien.target.form, suKien.target.value));
  return { datCheDo, taoYeuCau };
})();
