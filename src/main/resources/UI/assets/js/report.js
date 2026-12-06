"use strict";
window.CineSnackReport = (() => {
  const form = document.getElementById("baocao-form");
  const result = document.getElementById("baocao-result");
  const status = document.getElementById("report-status");
  const upcomingStatus = document.getElementById("upcoming-revenue-status");
  const upcomingResult = document.getElementById("upcoming-revenue-result");
  const money = (value) => CineSnack.dinhDangTien(value);
  const dateLabel = (date) => date.split("-").reverse().join("/");
  let generation = 0;
  function node(tag, text, className) {
    const el = document.createElement(tag);
    if (text != null) el.textContent = text;
    if (className) el.className = className;
    return el;
  }
  function period(days) {
    const today = new Intl.DateTimeFormat("en-CA", {
      timeZone: "Asia/Ho_Chi_Minh",
    }).format(new Date());
    form.elements.to.value = today;
    const start = new Date(today + "T00:00:00Z");
    start.setUTCDate(start.getUTCDate() - days + 1);
    form.elements.from.value = start.toISOString().slice(0, 10);
  }
  function netRevenueChart(days) {
    const panel = node("section", null, "workspace-card report-net");
    panel.append(node("h2", "Doanh thu sau giảm theo ngày"));
    const values = days.map((day) => Number(day.totalRevenue));
    const peak = Math.max(0, ...values);
    const low = Math.min(0, ...values);
    const ns = "http://www.w3.org/2000/svg";
    const svg = document.createElementNS(ns, "svg");
    svg.setAttribute("class", "report-net-graph");
    svg.setAttribute("viewBox", "0 0 640 180");
    svg.setAttribute("preserveAspectRatio", "none");
    svg.setAttribute("role", "img");
    svg.setAttribute("aria-label", "Đường doanh thu sau giảm. Số liệu từng ngày nằm trong bảng chi tiết.");
    const points = values.map((value, index) => [
      8 + 624 * index / (values.length - 1),
      171 - 162 * (value - low) / (peak - low || 1),
    ]);
    const series = points.map((point) => point.join(",")).join(" ");
    const baseline = 171 - 162 * (0 - low) / (peak - low || 1);
    const fill = document.createElementNS(ns, "polygon");
    fill.setAttribute("points", "8," + baseline + " " + series + " 632," + baseline);
    fill.setAttribute("fill", "var(--selected)");
    const line = document.createElementNS(ns, "polyline");
    line.setAttribute("points", series);
    line.setAttribute("fill", "none");
    line.setAttribute("stroke", "var(--brand)");
    line.setAttribute("stroke-width", "2.5");
    line.setAttribute("vector-effect", "non-scaling-stroke");
    svg.append(fill, line);
    const scale = node("div", null, "report-net-axis");
    scale.append(node("span", money(low)), node("span", "Mốc cao nhất " + money(peak)));
    const range = node("div", null, "report-net-range");
    range.append(node("span", dateLabel(days[0].date)), node("span", dateLabel(days[days.length - 1].date)));
    panel.append(scale, svg, range);
    return panel;
  }
  function render(days) {
    const total = {
      orders: 0,
      tickets: 0,
      snacks: 0,
      ticketRevenue: 0,
      snackRevenue: 0,
      discountTotal: 0,
      totalRevenue: 0,
    };
    for (const day of days)
      for (const key of Object.keys(total)) total[key] += Number(day[key]);
    const summary = node("div", null, "report-summary");
    const metrics = [
      ["Tổng doanh thu sau giảm", money(total.totalRevenue)],
      ["Tổng tiền giảm", money(total.discountTotal)],
      ["Đơn đã thanh toán", total.orders],
      ["Vé bán", total.tickets],
      ["Món bắp nước", total.snacks],
    ];
    if (total.orders)
      metrics.push([
        "Trung bình mỗi đơn",
        money(total.totalRevenue / total.orders),
      ]);
    for (const [label, value] of metrics) {
      const card = node("article", null, "workspace-stat");
      card.append(node("span", label), node("strong", String(value)));
      summary.append(card);
    }
    result.append(summary);
    if (!total.orders) {
      result.append(node("p", "Chưa có đơn đã thanh toán trong khoảng này."));
    }
    const overview = node("div", null, "report-overview");
    if (days.length > 1) overview.append(netRevenueChart(days));
    result.append(overview);
    const panel = node("section", null, "workspace-card report-panel");
    const legend = node("p", null, "report-legend");
    legend.append(
      node("span", "■ Vé", "tickets"),
      node("span", "■ Bắp nước", "snacks"),
    );
    panel.append(
      node("h2", "Doanh thu trước giảm theo ngày"),
      node(
        "p",
        "Tính theo ngày thanh toán tại Việt Nam. Chọn một cột để xem chi tiết.",
        "workspace-hint",
      ),
      legend,
    );
    const detail = node("p", "", "report-day-detail");
    detail.setAttribute("role", "status");
    const selectDay = (day) => {
      detail.textContent =
        dateLabel(day.date) +
        " · Vé " +
        money(day.ticketRevenue) +
        " · Bắp nước " +
        money(day.snackRevenue) +
        " · Tiền giảm " +
        money(day.discountTotal) +
        " · Thực thu " +
        money(day.totalRevenue) +
        " · " +
        day.orders +
        " đơn · " +
        day.tickets +
        " vé · " +
        day.snacks +
        " món";
    };
    const gross = (day) => Number(day.ticketRevenue) + Number(day.snackRevenue);
    const peak = Math.max(0, ...days.map(gross));
    panel.append(node("p", "Mốc cao nhất " + money(peak), "workspace-hint"));
    const scroll = node("div", null, "report-chart-scroll");
    scroll.tabIndex = 0;
    scroll.setAttribute("role", "region");
    scroll.setAttribute(
      "aria-label",
      "Biểu đồ doanh thu, cuộn ngang để xem các ngày",
    );
    const chart = node("div", null, "report-chart");
    for (const day of days) {
      const item = node("div", null, "report-chart-day");
      const button = node("button", null, "report-column");
      button.type = "button";
      button.setAttribute(
        "aria-label",
        dateLabel(day.date) +
          ", trước giảm " +
          money(gross(day)) +
          ", thực thu " +
          money(day.totalRevenue),
      );
      button.title = button.getAttribute("aria-label");
      for (const [type, value] of [
        ["tickets", day.ticketRevenue],
        ["snacks", day.snackRevenue],
      ]) {
        const segment = node("span", null, "report-segment " + type);
        segment.style.height = (peak ? (100 * Number(value)) / peak : 0) + "%";
        button.append(segment);
      }
      button.addEventListener("click", () => {
        chart
          .querySelector('[aria-pressed="true"]')
          ?.setAttribute("aria-pressed", "false");
        button.setAttribute("aria-pressed", "true");
        selectDay(day);
      });
      button.setAttribute("aria-pressed", "false");
      item.append(button, node("small", dateLabel(day.date).slice(0, 5)));
      chart.append(item);
    }
    scroll.append(chart);
    panel.append(scroll, detail);
    if (days.length) selectDay(days[days.length - 1]);
    result.append(panel);
    const composition = node("section", null, "workspace-card");
    composition.append(node("h2", "Cơ cấu doanh thu trước giảm"));
    const grossTotal = gross(total);
    if (grossTotal > 0) {
      const share = (100 * total.ticketRevenue) / grossTotal;
      const bar = node("div", null, "report-composition");
      const ticket = node("span", null, "tickets");
      ticket.style.width = share + "%";
      bar.append(ticket);
      bar.setAttribute("aria-hidden", "true");
      composition.append(
        bar,
        node(
          "p",
          "Vé " + share.toFixed(1) + "% · " + money(total.ticketRevenue),
        ),
        node(
          "p",
          "Bắp nước " +
            (100 - share).toFixed(1) +
            "% · " +
            money(total.snackRevenue),
        ),
      );
    } else
      composition.append(
        node(
          "p",
          "Vé " +
            money(total.ticketRevenue) +
            " · Bắp nước " +
            money(total.snackRevenue),
        ),
      );
    overview.append(composition);
    const tablePanel = node("section", null, "workspace-card");
    tablePanel.append(node("h2", "Chi tiết theo ngày"));
    const table = node("table", null, "workspace-table report-table");
    table.append(node("caption", "Doanh thu và số lượng theo ngày thanh toán"));
    const header = node("tr");
    const labels = [
      "Ngày",
      "Đơn",
      "Vé",
      "Món",
      "Vé trước giảm",
      "Bắp nước trước giảm",
      "Tiền giảm",
      "Thực thu",
    ];
    for (const label of labels) {
      const th = node("th", label);
      th.scope = "col";
      header.append(th);
    }
    const head = node("thead");
    head.append(header);
    table.append(head);
    const body = node("tbody");
    for (const day of days) {
      const row = node("tr");
      [
        dateLabel(day.date),
        day.orders,
        day.tickets,
        day.snacks,
        money(day.ticketRevenue),
        money(day.snackRevenue),
        money(day.discountTotal),
        money(day.totalRevenue),
      ].forEach((value, index) => {
        const cell = node("td", String(value));
        cell.dataset.label = labels[index];
        row.append(cell);
      });
      body.append(row);
    }
    table.append(body);
    const tableScroll = node("div", null, "bang-cuon report-table-scroll");
    tableScroll.tabIndex = 0;
    tableScroll.setAttribute("role", "region");
    tableScroll.setAttribute("aria-label", "Bảng chi tiết doanh thu theo ngày");
    tableScroll.append(table);
    tablePanel.append(tableScroll);
    result.append(tablePanel);
  }
  async function loadUpcoming(current) {
    if (upcomingResult.hidden) upcomingStatus.textContent = "Đang tải doanh thu 7 ngày tới…";
    try {
      const days = await CineSnackApi.goi("/api/admin/reports/upcoming");
      if (current !== generation) return;
      const rows = days.map((day) => {
        const row = node("tr");
        row.append(node("td", dateLabel(day.date)), node("td", money(day.totalRevenue)));
        return row;
      });
      upcomingResult.querySelector("tbody").replaceChildren(...rows);
      const total = days.reduce((sum, day) => sum + Number(day.totalRevenue), 0);
      upcomingStatus.replaceChildren(
        dateLabel(days[0].date) + " – " + dateLabel(days[days.length - 1].date) + " · Đã thu ",
        node("strong", money(total)),
      );
      upcomingResult.hidden = false;
    } catch {
      if (current !== generation) return;
      upcomingResult.hidden = true;
      upcomingStatus.textContent = "Không tải được doanh thu 7 ngày tới. Bấm Xem báo cáo để thử lại.";
    }
  }
  async function load() {
    const current = ++generation;
    loadUpcoming(current);
    result.removeAttribute("aria-busy");
    if (!form.reportValidity()) return;
    const from = form.elements.from.value,
      to = form.elements.to.value;
    const span = (Date.parse(to) - Date.parse(from)) / 86400000;
    result.replaceChildren();
    if (span < 0 || span > 365) {
      status.textContent =
        "Chọn khoảng từ 1 đến 366 ngày, ngày kết thúc từ ngày bắt đầu trở đi.";
      return;
    }
    status.textContent = "Đang tải báo cáo…";
    result.setAttribute("aria-busy", "true");
    try {
      const days = await CineSnackApi.goi(
        "/api/admin/reports/range?" + new URLSearchParams({ from, to }),
      );
      if (current !== generation) return;
      render(days);
      status.textContent =
        dateLabel(from) + " – " + dateLabel(to) + " · " + days.length + " ngày";
    } catch (error) {
      if (current === generation)
        status.textContent = "Không tải được báo cáo. " + error.message;
    } finally {
      if (current === generation) result.removeAttribute("aria-busy");
    }
  }
  form.addEventListener("submit", (event) => {
    event.preventDefault();
    load();
  });
  form.querySelectorAll("[data-report-days]").forEach((button) =>
    button.addEventListener("click", () => {
      period(Number(button.dataset.reportDays));
      load();
    }),
  );
  period(7);
  return { load };
})();
