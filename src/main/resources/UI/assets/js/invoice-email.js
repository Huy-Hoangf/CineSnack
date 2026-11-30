"use strict";
window.CineSnackInvoiceEmail = (() => {
  const labels = {
    PENDING: "Chờ gửi",
    SENDING: "Đang gửi",
    SENT: "Đã gửi",
    FAILED: "Gửi thất bại",
    UNKNOWN: "Chưa rõ kết quả",
  };
  function create(order, active) {
    const node = CineSnackOrders.taoPhanTu;
    const root = node("section", undefined, "invoice invoice-email");
    const status = node("p", "Đang tải trạng thái gửi…");
    status.setAttribute("role", "status");
    const message = node("p");
    message.setAttribute("role", "status");
    const refresh = node("button", "Cập nhật trạng thái gửi", "nut phu");
    refresh.type = "button";
    const retry = node("button", "Gửi lại hóa đơn", "nut");
    retry.type = "button";
    retry.hidden = true;
    const actions = node("div", undefined, "workspace-row-actions");
    actions.append(refresh, retry);
    const history = node("details");
    const list = node("ul");
    history.append(node("summary", "Lịch sử gửi hóa đơn"), list);
    history.hidden = true;
    root.append(node("h3", "Email hóa đơn"), status, message);
    if (!order.email) {
      status.textContent = "Đơn chưa có email nhận hóa đơn.";
      return { root, load: () => {} };
    }
    root.append(node("p", order.email), actions, history);
    const endpoint = "/api/admin/orders/" + encodeURIComponent(order.code) + "/invoice-email";
    let last;
    let busy = false;
    function setBusy(value) {
      busy = value;
      refresh.disabled = value;
      retry.disabled = value;
    }
    async function read() {
      try {
        const attempts = await CineSnackApi.goi(endpoint);
        if (!root.isConnected || !active()) return;
        last = attempts[0];
        status.textContent = last ? labels[last.status] : "Chưa có dữ liệu gửi";
        if (last?.status === "UNKNOWN") {
          status.textContent += ". Kiểm tra Gmail trước khi gửi thêm.";
        }
        retry.hidden = last?.status !== "FAILED";
        history.hidden = attempts.length === 0;
        list.replaceChildren(...attempts.map(attempt => node("li",
          labels[attempt.status] + " · " + CineSnack.dinhDangSuat(attempt.updatedAt) +
          (attempt.staffId == null ? " · Tự động" : " · Nhân viên #" + attempt.staffId))));
      } catch {
        last = null;
        retry.hidden = true;
        status.textContent = "Không tải được trạng thái gửi hóa đơn. Hãy cập nhật lại.";
      }
    }
    async function load() {
      if (busy) return;
      setBusy(true);
      message.textContent = "";
      try { await read(); } finally { setBusy(false); }
    }
    refresh.addEventListener("click", load);
    retry.addEventListener("click", async () => {
      if (busy || !active() || last?.status !== "FAILED") return;
      setBusy(true);
      message.textContent = "Đang xử lý lần gửi lại…";
      try {
        await CineSnackApi.goi(endpoint + "/retry", {
          method: "POST", body: { attemptId: last.id },
        });
        message.textContent = "";
      } catch (error) {
        message.textContent = error.status === 409
          ? "Trạng thái gửi đã thay đổi. Đang kiểm tra lại."
          : "Chưa xác nhận được yêu cầu gửi lại. Hãy kiểm tra trạng thái gửi.";
      } finally {
        await read();
        setBusy(false);
      }
    });
    return { root, load };
  }
  return { create };
})();
