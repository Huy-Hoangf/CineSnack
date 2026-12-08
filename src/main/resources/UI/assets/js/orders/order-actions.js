"use strict";
window.CineSnackOrderModules = window.CineSnackOrderModules || {};
window.CineSnackOrderModules.actions = (context) => {
  const {
    box, code, user, thayDoi, hopLe, guestToken, donHang, root, prefix, taoPhanTu, nhan,
    lanMoi, hienChiTiet, getPaymentQr,
  } = context;
  let dangThuTien = false, paymentExpired = false;
  const message = taoPhanTu("p", "", "loi");
  message.setAttribute("role", "alert");
  message.tabIndex = -1;
  async function run(b, fn) {
    if (b.disabled) return;
    b.disabled = true;
    b.setAttribute("aria-busy", "true");
    try {
      await fn();
    } catch (error) {
      message.textContent = error.message;
      message.focus();
    } finally {
      b.disabled = dangThuTien || (paymentExpired && b.type === "submit") ||
        (b === cancel && donHang.status !== "CHO_THANH_TOAN");
      b.removeAttribute("aria-busy");
    }
  }
  const actions = taoPhanTu("div", undefined, "order-actions");
  const cancel = taoPhanTu("button", "Hủy đơn", "nut phu");
  cancel.type = "button";
  cancel.id = "huy-don";
  cancel.disabled = donHang.status !== "CHO_THANH_TOAN";
  cancel.addEventListener("click", () =>
    run(cancel, async () => {
      await CineSnackApi.goi(`${prefix}/${encodeURIComponent(code)}/cancel`, {
        method: "POST",
      });
      donHang.status = "HUY";
      getPaymentQr()?.dispose();
      getPaymentQr()?.node.remove();
      root.querySelector("#trang-thai-don").textContent = nhan.HUY;
      root.querySelectorAll(".cash-form").forEach((form) => form.hidden = true);
      await hienChiTiet(box, code, user, thayDoi, hopLe, guestToken);
      await thayDoi();
    }),
  );
  actions.append(cancel);
  root.append(actions, message);
  if (
    ["NHAN_VIEN", "QUAN_TRI"].includes(user?.role) &&
    donHang.status === "CHO_THANH_TOAN"
  ) {
    const form = taoPhanTu("form", undefined, "cash-form");
    form.id = "cash-form";
    const label = taoPhanTu("label", "Số tiền khách đưa (VND)");
    label.htmlFor = "tien-khach-dua";
    const input = taoPhanTu("input");
    Object.assign(input, {
      id: "tien-khach-dua",
      type: "number",
      min: String(donHang.total),
      max: "999999999999",
      step: "1",
      required: true,
      inputMode: "numeric",
    });
    const submit = taoPhanTu("button", "Xác nhận đã nhận tiền", "nut");
    submit.type = "submit";
    submit.id = "nhan-tien";
    const amountDue = "Cần thu " + CineSnack.dinhDangTien(donHang.total);
    form.append(taoPhanTu("h3", "Thanh toán tiền mặt"), taoPhanTu("strong", amountDue, "ops-amount"), label, input, submit);
    form.addEventListener("submit", (event) => {
      event.preventDefault();
      run(submit, async () => {
        dangThuTien = true;
        cancel.disabled = true;
        lanMoi(box);
        let receipt;
        try {
          receipt = await CineSnackApi.goi(
            `/api/orders/${encodeURIComponent(code)}/payments/cash`,
            { method: "POST", body: { amountReceived: Number(input.value) } },
          );
        } catch (error) {
          dangThuTien = false;
          cancel.disabled = donHang.status !== "CHO_THANH_TOAN";
          throw error;
        }
        dangThuTien = false;
        getPaymentQr()?.dispose();
        getPaymentQr()?.node.remove();
        donHang.status = "DA_THANH_TOAN";
        root.querySelector("#trang-thai-don").textContent =
          nhan[donHang.status];
        cancel.disabled = true;
        form.hidden = true;
        const p = taoPhanTu(
          "p",
          "Tiền thừa phải trả khách: " +
            CineSnack.dinhDangTien(receipt.change),
          "thong-bao",
        );
        p.id = "tien-thua";
        if (hopLe()) box.prepend(p);
        try {
          await hienChiTiet(box, code, user, thayDoi, hopLe);
        } finally {
          if (hopLe()) box.prepend(p);
        }
        await thayDoi();
      });
    });
    root.append(form);
    const transfer = taoPhanTu("form", undefined, "cash-form");
    const transferLabel = taoPhanTu(
      "label",
      "Mã giao dịch đã đối chiếu trên tài khoản ngân hàng",
    );
    const transferCode = taoPhanTu("input");
    transferCode.required = true;
    transferCode.minLength = 4;
    transferCode.maxLength = 100;
    transferCode.pattern = "[A-Za-z0-9_-]{4,100}";
    transferLabel.append(transferCode);
    const amountLabel = taoPhanTu("label", "Số tiền thực nhận (VND)");
    const amountInput = taoPhanTu("input");
    amountInput.type = "number";
    amountInput.min = "1";
    amountInput.step = "1";
    amountInput.required = true;
    amountInput.inputMode = "numeric";
    amountLabel.append(amountInput);
    const confirmTransfer = taoPhanTu(
      "button",
      "Xác nhận chuyển khoản",
      "nut",
    );
    confirmTransfer.type = "submit";
    transfer.append(
      taoPhanTu("h3", "Đối chiếu chuyển khoản"),
      taoPhanTu("strong", amountDue, "ops-amount"),
      taoPhanTu(
        "p",
        "Chỉ xác nhận sau khi kiểm tra đúng số tiền và mã đơn trong tài khoản nhận tiền.",
      ),
      transferLabel,
      amountLabel,
      confirmTransfer,
    );
    transfer.addEventListener("submit", (event) => {
      event.preventDefault();
      run(confirmTransfer, async () => {
        await CineSnackApi.goi(
          `/api/orders/${encodeURIComponent(code)}/payments/transfer`,
          {
            method: "POST",
            body: {
              transactionCode: transferCode.value.trim(),
              amountReceived: Number(amountInput.value),
            },
          },
        );
        getPaymentQr()?.dispose();
        getPaymentQr()?.node.remove();
        donHang.status = "DA_THANH_TOAN";
        transfer.hidden = true;
        form.hidden = true;
        await hienChiTiet(box, code, user, thayDoi, hopLe, guestToken);
        await thayDoi();
      });
    });
    root.append(transfer);
  }
  function expire() {
    paymentExpired = true;
    root.querySelectorAll('.cash-form button[type="submit"]').forEach((b) => b.disabled = true);
  }
  return { run, cancel, message, expire };
};
