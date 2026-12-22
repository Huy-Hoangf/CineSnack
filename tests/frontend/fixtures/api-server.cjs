"use strict";

// Chỉ là máy chủ thử nghiệm lưu trong RAM. Không dùng làm backend sản phẩm.
const http = require("node:http");
const fs = require("node:fs");
const duongDan = require("node:path");
const { randomBytes } = require("node:crypto");
function taoMayChu() {
  let hienTai = Date.now();
  // Dữ liệu trình diễn tách riêng, chỉ nằm trong RAM của fixture (không kết nối SQL/SePay).
  const demoDoiSoat = process.env.CINESNACK_DEMO_SEPAY === "1" ? [
    ["DEMO01", 100000, 150000, "SAI_SO_TIEN"],
    ["DEMO02", 200000, 150000, "SAI_SO_TIEN"],
    ["DEMO03", 150000, 150000, "HET_HAN"],
    ["DEMO04", 150000, 150000, "DON_DA_THANH_TOAN"],
    ["DEMO05", 80000, null, "SAI_NOI_DUNG"],
    ["DEMO06", 120000, 120000, "SAI_TAI_KHOAN"],
    ["DEMO07", 90000, null, "KHONG_TIM_THAY_DON"],
  ].map(([orderCode, amount, expectedAmount, reason], i) => ({
    transactionId: String(9000001 + i), orderCode, amount, expectedAmount, reason,
    difference: expectedAmount == null ? null : amount - expectedAmount,
    receivedAt: new Date(hienTai - i * 60000).toISOString(),
    status: i === 6 ? "DA_XU_LY" : "CHO_XU_LY",
    ...(i === 6 ? { staffId: 4, processedAt: new Date(hienTai).toISOString(), note: "DEMO: đã kiểm tra, không hoàn" } : {}),
  })) : [];
  let soDon = 0,
    soThanhToan = 0,
    loiHoaDon = false;
  const cacDonHang = new Map(),
    phien = new Map();
  const danhMuc = {
    movie: {
      id: 1,
      name: "Chuyến phiêu lưu CineSnack",
      status: "DANG_CHIEU",
      duration: 100,
      genre: "Phiêu lưu",
      ageRating: "T13",
      format: "2D",
      posterUrl: "../assets/images/movies/dune.jpg",
    },
    showTime: {
      id: 101,
      movieId: 1,
      movieName: "Chuyến phiêu lưu CineSnack",
      roomId: 1,
      roomName: "Phòng 01",
      startsAt: new Date(hienTai + 3600000).toISOString(),
      endsAt: new Date(hienTai + 9600000).toISOString(),
      price: 80000,
      status: "SAP_CHIEU",
    },
    seats: Array.from(
      {
        length: 12,
      },
      (_, i) => ({
        id: i + 11,
        code: `A${i + 1}`,
        roomId: 1,
        status: "HOAT_DONG",
      }),
    ),
    combos: [
      {
        id: 21,
        name: "Combo Một Mình Vui",
        price: 59000,
        status: "HOAT_DONG",
      },
    ],
    products: [
      {
        id: 31,
        name: "Nước ngọt",
        price: 30000,
        status: "HOAT_DONG",
      },
    ],
  };
  const taiKhoan = [
    {
      id: 1,
      email: "khach@example.test",
      name: "Khách mô phỏng",
      role: "KHACH_HANG",
    },
    {
      id: 2,
      email: "nhanvien@example.test",
      name: "Nhân viên mô phỏng",
      role: "NHAN_VIEN",
    },
    {
      id: 3,
      email: "khac@example.test",
      name: "Khách khác",
      role: "KHACH_HANG",
    },
    {
      id: 4,
      email: "admin@example.test",
      name: "Quản trị mô phỏng",
      role: "QUAN_TRI",
    },
  ];
  const movies = new Map([[danhMuc.movie.id, danhMuc.movie]]);
  const cacSuat = new Map([[danhMuc.showTime.id, danhMuc.showTime]]);
  const rooms = [
    {
      id: 1,
      name: "Phòng 01",
      type: "2D",
      status: "HOAT_DONG",
    },
  ];
  let maPhim = 1,
    maSuat = 101;
  const tokenMoi = () => randomBytes(24).toString("hex");
  function loi(trangThai, message) {
    throw Object.assign(new Error(message), {
      status: trangThai,
    });
  }
  function doiTrangThai(ct, trangThai) {
    ct.order.status = trangThai;
    for (const hd of ct.invoices) hd.status = trangThai;
    for (const ve of ct.tickets) ve.status = trangThai;
    for (const dong of ct.snacks)
      dong.status = trangThai === "DA_THANH_TOAN" ? "CHO_NHAN" : trangThai;
  }
  function xuLyHetHan() {
    for (const ct of cacDonHang.values()) {
      if (ct.order.status === "CHO_THANH_TOAN" && Date.parse(ct.order.expiresAt) <= hienTai)
        doiTrangThai(ct, "HET_HAN");
    }
  }
  function gheDaGiu(maSo) {
    return [...cacDonHang.values()].some((ct) =>
      ct.tickets.some(
        (ve) =>
          ve.seatId === maSo && ["CHO_THANH_TOAN", "DA_THANH_TOAN", "DA_SOAT"].includes(ve.status),
      ),
    );
  }
  function kiemTraDon(noiDung) {
    if (
      !noiDung ||
      typeof noiDung.email !== "string" ||
      noiDung.email.length > 150 ||
      !/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(noiDung.email)
    )
      loi(400, "Email không hợp lệ.");
    for (const [khoa, max] of [
      ["seatIds", 10],
      ["snacks", 20],
      ["combos", 20],
    ]) {
      if (!Array.isArray(noiDung[khoa]) || noiDung[khoa].length > max)
        loi(400, "Danh sách lựa chọn không hợp lệ.");
    }
    if (!noiDung.seatIds.length && !noiDung.snacks.length && !noiDung.combos.length)
      loi(400, "Đơn hàng đang trống.");
    if (noiDung.seatIds.length ? !Number.isInteger(noiDung.showTimeId) : noiDung.showTimeId != null)
      loi(400, "Suất và ghế phải được chọn cùng nhau.");
    if (new Set(noiDung.seatIds).size !== noiDung.seatIds.length) loi(400, "Ghế bị trùng.");
    if (noiDung.seatIds.length) {
      if (
        noiDung.showTimeId !== danhMuc.showTime.id ||
        danhMuc.showTime.status !== "SAP_CHIEU" ||
        Date.parse(danhMuc.showTime.startsAt) <= hienTai
      )
        loi(409, "Suất chiếu đã bắt đầu hoặc không nhận đặt vé.");
      for (const maSo of noiDung.seatIds) {
        const ghe = danhMuc.seats.find((g) => g.id === maSo);
        if (!ghe || ghe.roomId !== danhMuc.showTime.roomId || ghe.status !== "HOAT_DONG")
          loi(400, "Ghế không hợp lệ hoặc sai phòng.");
        if (gheDaGiu(maSo)) loi(409, "Ghế đã được người khác giữ hoặc mua.");
      }
    }
    const dsDong = [];
    for (const [khoa, idKey, dsCatalog] of [
      ["snacks", "productId", danhMuc.products],
      ["combos", "comboId", danhMuc.combos],
    ]) {
      const dsId = new Set();
      for (const chon of noiDung[khoa]) {
        if (
          !chon ||
          !Number.isInteger(chon[idKey]) ||
          chon[idKey] <= 0 ||
          dsId.has(chon[idKey]) ||
          !Number.isInteger(chon.quantity) ||
          chon.quantity < 1 ||
          chon.quantity > 10
        )
          loi(400, "Sản phẩm/combo hoặc số lượng không hợp lệ.");
        dsId.add(chon[idKey]);
        const hang = dsCatalog.find((g) => g.id === chon[idKey]);
        if (!hang || hang.status !== "HOAT_DONG") loi(409, "Sản phẩm hoặc combo không còn bán.");
        dsDong.push({
          productId: khoa === "snacks" ? hang.id : null,
          comboId: khoa === "combos" ? hang.id : null,
          name: hang.name,
          quantity: chon.quantity,
          unitPrice: hang.price,
          status: "CHO_THANH_TOAN",
        });
      }
    }
    return dsDong;
  }
  function taoDon(noiDung, nguoiDung, guestSession) {
    const dsDong = kiemTraDon(noiDung);
    const tienVe = noiDung.seatIds.length * danhMuc.showTime.price;
    const tienHang = dsDong.reduce((a, g) => a + g.quantity * g.unitPrice, 0);
    if (tienVe + tienHang > 9999999999) loi(400, "Tổng tiền vượt giới hạn.");
    const maSo = ++soDon,
      ma = `DHMP${String(maSo).padStart(4, "0")}`;
    const ct = {
      order: {
        id: maSo,
        userId: nguoiDung?.id ?? null,
        email: noiDung.email,
        code: ma,
        total: tienVe + tienHang,
        status: "CHO_THANH_TOAN",
        createdAt: new Date(hienTai).toISOString(),
        expiresAt: new Date(
          Math.min(
            hienTai + 15 * 60000,
            noiDung.seatIds.length ? Date.parse(danhMuc.showTime.startsAt) : Infinity,
          ),
        ).toISOString(),
      },
      tickets: noiDung.seatIds.map((maGhe, i) => ({
        id: maSo * 100 + i,
        showTimeId: noiDung.showTimeId,
        seatId: maGhe,
        seatCode: danhMuc.seats.find((g) => g.id === maGhe).code,
        movieName: danhMuc.movie.name,
        roomName: danhMuc.showTime.roomName,
        startsAt: danhMuc.showTime.startsAt,
        code: `VEMP${maSo}${i}`,
        name: `${danhMuc.movie.name} | ${danhMuc.showTime.roomName} | ${danhMuc.seats.find((g) => g.id === maGhe).code}`,
        quantity: 1,
        unitPrice: danhMuc.showTime.price,
        status: "CHO_THANH_TOAN",
      })),
      snacks: dsDong.map((dong, i) => ({
        id: maSo * 100 + i,
        ...dong,
      })),
      invoices: [],
      payments: [],
      guestSession,
    };
    for (const [loai, tongTien, cacDongChiTiet] of [
      ["VE", tienVe, ct.tickets],
      ["BONG_NUOC", tienHang, ct.snacks],
    ]) {
      if (cacDongChiTiet.length)
        ct.invoices.push({
          code: `${loai === "VE" ? "HDVMP" : "HDBMP"}${maSo}`,
          type: loai,
          orderId: maSo,
          total: tongTien,
          email: noiDung.email,
          status: "CHO_THANH_TOAN",
          issuedAt: null,
          lines: cacDongChiTiet.map((l) => ({
            description: l.name,
            quantity: l.quantity,
            unitPrice: l.unitPrice,
          })),
        });
    }
    cacDonHang.set(ma, ct);
    return ct.order;
  }
  function traTien(ct, noiDung) {
    const tienDua = noiDung?.amountReceived;
    if (!Number.isSafeInteger(tienDua) || tienDua < ct.order.total || tienDua > 999999999999)
      loi(400, "Số tiền khách đưa phải là số nguyên và đủ tổng tiền.");
    if (ct.order.status === "DA_THANH_TOAN")
      return {
        payment: ct.payments[0],
        change: tienDua - ct.order.total,
      };
    if (ct.order.status !== "CHO_THANH_TOAN") loi(409, "Đơn không còn được thanh toán.");
    const banCu = structuredClone(ct);
    try {
      const thanhToan = {
        id: ++soThanhToan,
        orderId: ct.order.id,
        code: `TMMP${soThanhToan}`,
        provider: "TAI_QUAY",
        method: "TIEN_MAT",
        amount: ct.order.total,
        status: "THANH_CONG",
        paidAt: new Date(hienTai).toISOString(),
      };
      ct.payments.push(thanhToan);
      doiTrangThai(ct, "DA_THANH_TOAN");
      for (const hd of ct.invoices) hd.issuedAt = new Date(hienTai).toISOString();
      if (loiHoaDon) {
        loiHoaDon = false;
        throw new Error("Lỗi phát hành được tiêm trong kiểm thử.");
      }
      return {
        payment: thanhToan,
        change: tienDua - ct.order.total,
      };
    } catch (error) {
      cacDonHang.set(ct.order.code, banCu);
      throw error;
    }
  }
  const mayChu = http.createServer(async (req, res) => {
    const gui = (trangThai, duLieu) => {
      res.writeHead(trangThai, {
        "Content-Type": "application/json; charset=utf-8",
        "Cache-Control": "no-store",
      });
      res.end(trangThai === 204 ? undefined : JSON.stringify(duLieu));
    };
    try {
      const url = new URL(req.url, "http://127.0.0.1");
      if (!url.pathname.startsWith("/api/")) {
        const goc = duongDan.resolve(__dirname, "../../../src/main/resources/UI");
        const file = duongDan.resolve(
          goc,
          "." + (url.pathname === "/" ? "/html/index.html" : decodeURIComponent(url.pathname)),
        );
        if (!file.startsWith(goc + duongDan.sep) || req.method !== "GET")
          return gui(404, {
            message: "Không tìm thấy.",
          });
        const mime = {
          ".html": "text/html",
          ".js": "text/javascript",
          ".css": "text/css",
          ".svg": "image/svg+xml",
          ".jpg": "image/jpeg",
          ".png": "image/png",
          ".webp": "image/webp",
        }[duongDan.extname(file)];
        if (!mime || !fs.existsSync(file))
          return gui(404, {
            message: "Không tìm thấy.",
          });
        res.writeHead(200, {
          "Content-Type": mime + "; charset=utf-8",
          "Cache-Control": "no-store",
        });
        return res.end(fs.readFileSync(file));
      }
      const idPhien = /(?:^|;\s*)SIMSESSION=([a-f0-9]+)/.exec(req.headers.cookie || "")?.[1];
      let session = phien.get(idPhien);
      if (url.pathname === "/api/csrf" && req.method === "GET") {
        if (!session) {
          const maSo = tokenMoi();
          session = {
            token: tokenMoi(),
            user: null,
          };
          phien.set(maSo, session);
          res.setHeader("Set-Cookie", `SIMSESSION=${maSo}; HttpOnly; SameSite=Strict; Path=/`);
        }
        return gui(200, {
          headerName: "X-CSRF-TOKEN",
          token: session.token,
        });
      }
      if (
        ["POST", "PUT", "DELETE"].includes(req.method) &&
        (!session || req.headers["x-csrf-token"] !== session.token)
      )
        loi(403, "Thiếu hoặc sai token CSRF.");
      let noiDung;
      if (["POST", "PUT"].includes(req.method)) {
        const chunks = [];
        let kichThuoc = 0;
        for await (const chunk of req) {
          kichThuoc += chunk.length;
          if (kichThuoc > 16384) loi(413, "Dữ liệu quá lớn.");
          chunks.push(chunk);
        }
        const buffer = Buffer.concat(chunks);
        const loai = req.headers["content-type"] || "";
        try {
          if (loai.startsWith("multipart/form-data")) {
            const bieuMau = await new Response(buffer, {
              headers: {
                "Content-Type": loai,
              },
            }).formData();
            const phim = bieuMau.get("movie");
            if (!(phim instanceof Blob)) loi(400, "Thiếu dữ liệu phim.");
            noiDung = JSON.parse(await phim.text());
          } else {
            const text = buffer.toString("utf8");
            noiDung = loai.startsWith("application/x-www-form-urlencoded")
              ? Object.fromEntries(new URLSearchParams(text))
              : JSON.parse(text || "{}");
          }
        } catch {
          loi(400, "Dữ liệu không hợp lệ.");
        }
      }
      if (url.pathname === "/api/auth/login" && req.method === "POST") {
        const user = taiKhoan.find((u) => u.email === noiDung?.username);
        if (!user || noiDung.password !== "MoPhong123!")
          loi(401, "Email hoặc mật khẩu mô phỏng không đúng.");
        phien.delete(idPhien);
        const maSo = tokenMoi();
        Object.assign(session, {
          token: tokenMoi(),
          user,
        });
        phien.set(maSo, session);
        res.setHeader("Set-Cookie", `SIMSESSION=${maSo}; HttpOnly; SameSite=Strict; Path=/`);
        return gui(204);
      }
      xuLyHetHan();
      if (url.pathname === "/api/membership/me" && req.method === "GET") {
        if (session?.user?.role !== "KHACH_HANG") loi(403, "Chỉ dành cho khách hàng.");
        return gui(200, {
          maHang: "CLASSIC",
          phanTramGiam: 0,
          tongChiTieu: 0,
        });
      }
      if (url.pathname === "/api/notifications" && req.method === "GET") {
        if (session?.user?.role !== "KHACH_HANG") loi(403, "Chỉ dành cho khách hàng.");
        return gui(200, []);
      }
      if (
        url.pathname === "/api/discounts/preview" &&
        req.method === "POST" &&
        !noiDung?.discountCode
      ) {
        const dongHang = kiemTraDon({
          ...noiDung,
          email: noiDung.email || "xem-truoc@example.test",
        });
        const tamTinh =
          noiDung.seatIds.length * danhMuc.showTime.price +
          dongHang.reduce((tong, dong) => tong + dong.quantity * dong.unitPrice, 0);
        return gui(200, {
          subtotal: tamTinh,
          discount: 0,
          total: tamTinh,
          nguonUuDai: "KHONG",
        });
      }
      if (url.pathname === "/api/guest/orders" && req.method === "GET" && !session)
        return gui(200, []);
      if (req.method === "GET") {
        if (url.pathname === "/api/movies")
          return gui(
            200,
            [...movies.values()].filter(
              (m) => !url.searchParams.get("status") || m.status === url.searchParams.get("status"),
            ),
          );
        const movieMatch = /^\/api\/movies\/(\d+)$/.exec(url.pathname);
        if (movieMatch) {
          const phim = movies.get(Number(movieMatch[1]));
          if (!phim) loi(404, "Không tìm thấy phim.");
          return gui(200, phim);
        }
        if (url.pathname === "/api/showtimes")
          return gui(
            200,
            [...cacSuat.values()].filter(
              (s) =>
                Date.parse(s.startsAt) > hienTai &&
                s.status === "SAP_CHIEU" &&
                movies.get(s.movieId)?.status === "DANG_CHIEU" &&
                (!url.searchParams.has("movieId") ||
                  Number(url.searchParams.get("movieId")) === s.movieId),
            ),
          );
        if (url.pathname === "/api/showtimes/101/seats")
          return gui(
            200,
            danhMuc.seats.map((g) => ({
              ...g,
              price: danhMuc.showTime.price,
              available: !gheDaGiu(g.id) && Date.parse(danhMuc.showTime.startsAt) > hienTai,
            })),
          );
        if (url.pathname === "/api/snacks")
          return gui(200, {
            products: danhMuc.products,
            combos: danhMuc.combos,
          });
      }
      if (url.pathname === "/api/guest/orders" && session) {
        if (req.method === "POST") return gui(201, taoDon(noiDung, null, session));
        if (req.method === "GET") {
          const trang = Number(url.searchParams.get("page") || 0),
            kichThuoc = Number(url.searchParams.get("size") || 20);
          return gui(
            200,
            [...cacDonHang.values()]
              .filter((c) => c.guestSession === session)
              .map((c) => c.order)
              .sort((a, b) => b.id - a.id)
              .slice(trang * kichThuoc, (trang + 1) * kichThuoc),
          );
        }
      }
      const guestMatch = /^\/api\/guest\/orders\/([A-Za-z0-9]+)(?:\/(cancel|invoices))?$/.exec(
        url.pathname,
      );
      if (guestMatch) {
        const ct = cacDonHang.get(guestMatch[1]);
        if (!session || !ct || ct.guestSession !== session)
          loi(403, "Không có quyền xem đơn của phiên khách khác.");
        if (!guestMatch[2] && req.method === "GET")
          return gui(200, {
            order: ct.order,
            tickets: ct.tickets,
            snacks: ct.snacks,
          });
        if (guestMatch[2] === "invoices" && req.method === "GET") {
          if (ct.order.status !== "DA_THANH_TOAN") loi(404, "Chưa có hóa đơn.");
          return gui(200, ct.invoices);
        }
        if (guestMatch[2] === "cancel" && req.method === "POST") {
          if (ct.order.status === "DA_THANH_TOAN") loi(409, "Không hủy đơn đã thanh toán.");
          if (ct.order.status === "CHO_THANH_TOAN") doiTrangThai(ct, "HUY");
          return gui(200, ct.order);
        }
        loi(405, "Phương thức không được hỗ trợ.");
      }
      const nguoiDung = session?.user;
      if (!nguoiDung) loi(401, "Bạn cần đăng nhập.");
      if (url.pathname === "/api/auth/me" && req.method === "GET") return gui(200, nguoiDung);
      if (url.pathname === "/api/auth/logout" && req.method === "POST") {
        phien.delete(idPhien);
        res.setHeader("Set-Cookie", "SIMSESSION=; HttpOnly; SameSite=Strict; Path=/; Max-Age=0");
        return gui(204);
      }
      const laNhanVien = ["NHAN_VIEN", "QUAN_TRI"].includes(nguoiDung.role);
      if (url.pathname === "/api/admin/sepay-review" && req.method === "GET") {
        if (nguoiDung.role !== "QUAN_TRI") loi(403, "Chỉ Admin được đối soát.");
        const q = (url.searchParams.get("q") || "").toLowerCase();
        const status = url.searchParams.get("status") || "";
        const reason = url.searchParams.get("reason") || "";
        const trang = Number(url.searchParams.get("page") || 0), kichThuoc = Number(url.searchParams.get("size") || 20);
        return gui(200, demoDoiSoat.filter(d => (!q || (d.orderCode + d.transactionId).toLowerCase().includes(q)) &&
          (!status || d.status === status) && (!reason || d.reason === reason)).slice(trang * kichThuoc, (trang + 1) * kichThuoc));
      }
      const maDoiSoatDemo = /^\/api\/admin\/sepay-review\/(\d+)$/.exec(url.pathname);
      if (maDoiSoatDemo) {
        if (nguoiDung.role !== "QUAN_TRI") loi(403, "Chỉ Admin được đối soát.");
        const d = demoDoiSoat.find(d => d.transactionId === maDoiSoatDemo[1]);
        if (!d) loi(404, "Không có giao dịch DEMO.");
        if (req.method === "GET") return gui(200, { giaoDich: d, lienKet: {}, yeuCauHoan: [], nhatKy: [],
          webhook: { noi_dung: JSON.stringify({ demo: true, transactionId: d.transactionId, amount: d.amount, orderCode: d.orderCode }, null, 2) } });
        if (req.method === "POST") {
          if (d.status !== "CHO_XU_LY") loi(409, "Giao dịch DEMO đã xử lý.");
          if (noiDung.status !== "DA_XU_LY" || !noiDung.confirmed || !noiDung.note?.trim())
            loi(400, "Fixture DEMO chỉ ghi nhận không hoàn; không thực hiện chuyển tiền.");
          Object.assign(d, { status: "DA_XU_LY", staffId: nguoiDung.id, processedAt: new Date(hienTai).toISOString(), note: noiDung.note });
          return gui(204);
        }
        loi(405, "Phương thức không được hỗ trợ.");
      }
      if (url.pathname === "/api/staff/tickets/reprint-requests" && req.method === "GET") {
        if (!laNhanVien) loi(403, "Không có quyền.");
        return gui(200, []);
      }
      const adminCatalog = /^\/api\/admin\/(movies|showtimes|rooms)(?:\/(\d+))?$/.exec(
        url.pathname,
      );
      if (adminCatalog) {
        if (nguoiDung.role !== "QUAN_TRI") loi(403, "Chỉ quản trị được sửa danh mục.");
        const [, kind, rawId] = adminCatalog;
        if (kind === "rooms") {
          if (req.method !== "GET") loi(405, "Phòng chỉ được xem.");
          return gui(200, rooms);
        }
        const records = kind === "movies" ? movies : cacSuat;
        if (req.method === "GET")
          return gui(200, rawId ? records.get(Number(rawId)) : [...records.values()]);
        if (req.method === "DELETE") {
          if (!records.has(Number(rawId))) loi(404, "Không tìm thấy.");
          const id = Number(rawId);
          const relatedShows =
            kind === "movies"
              ? [...cacSuat.values()].filter((s) => s.movieId === id).map((s) => s.id)
              : [id];
          const relatedOrders = [...cacDonHang.values()].filter((c) =>
            c.tickets.some((v) => relatedShows.includes(v.showTimeId)),
          );
          if (kind === "showtimes" && relatedOrders.length)
            loi(409, "Suất chiếu đã có lịch sử vé.");
          if (kind === "movies" && relatedOrders.some((c) => c.order.status === "CHO_THANH_TOAN"))
            loi(409, "Phim còn vé chờ thanh toán.");
          if (kind === "movies" && relatedShows.length) records.get(id).status = "NGUNG_CHIEU";
          else records.delete(id);
          return gui(204);
        }
        if (!["POST", "PUT"].includes(req.method)) loi(405, "Phương thức không hỗ trợ.");
        if (
          kind === "movies" &&
          (!noiDung.name?.trim() || !Number.isInteger(noiDung.duration) || noiDung.duration < 1)
        )
          loi(400, "Phim không hợp lệ.");
        if (
          kind === "showtimes" &&
          (!movies.has(noiDung.movieId) ||
            noiDung.roomId !== 1 ||
            !Number.isFinite(Date.parse(noiDung.startsAt)) ||
            (noiDung.pricingMode !== "POLICY" && !Number.isFinite(noiDung.price)))
        )
          loi(400, "Suất không hợp lệ.");
        const maSo = rawId ? Number(rawId) : kind === "movies" ? ++maPhim : ++maSuat;
        if (req.method === "PUT" && !records.has(maSo)) loi(404, "Không tìm thấy.");
        const giaTri = {
          ...noiDung,
          id: maSo,
        };
        if (kind === "showtimes") {
          if (noiDung.pricingMode === "POLICY") {
            const ngayChieu = new Date(Date.parse(noiDung.startsAt) + 7 * 3600000).getUTCDay();
            const cuoiTuan = ngayChieu === 0 || ngayChieu === 6;
            giaTri.price = cuoiTuan ? 100000 : 70000;
            giaTri.vipSurcharge = cuoiTuan ? 30000 : 20000;
          }
          Object.assign(giaTri, {
            roomName: rooms[0].name,
            movieName: movies.get(noiDung.movieId).name,
            endsAt: new Date(
              Date.parse(noiDung.startsAt) + movies.get(noiDung.movieId).duration * 60000,
            ).toISOString(),
          });
        }
        records.set(maSo, giaTri);
        return gui(req.method === "POST" ? 201 : 200, giaTri);
      }
      if (url.pathname === "/api/orders") {
        if (req.method === "POST") return gui(201, taoDon(noiDung, nguoiDung));
        if (req.method === "GET")
          return gui(
            200,
            [...cacDonHang.values()]
              .filter((ct) => ct.order.userId === nguoiDung.id)
              .map((ct) => ct.order),
          );
      }
      if (url.pathname === "/api/admin/orders" && req.method === "GET") {
        if (!laNhanVien) loi(403, "Chỉ nhân viên được xem danh sách vận hành.");
        const truyVanDon = (url.searchParams.get("q") || "").toLowerCase();
        const trangThai = url.searchParams.get("status") || "";
        const kichThuoc = Number(url.searchParams.get("size") || 20),
          trang = Number(url.searchParams.get("page") || 0);
        return gui(
          200,
          [...cacDonHang.values()]
            .map((ct) => ct.order)
            .filter(
              (d) =>
                (!trangThai || d.status === trangThai) &&
                (d.code + " " + d.email).toLowerCase().includes(truyVanDon),
            )
            .sort((a, b) => b.id - a.id)
            .slice(trang * kichThuoc, (trang + 1) * kichThuoc),
        );
      }
      const match = /^\/api\/orders\/([A-Za-z0-9]+)(?:\/(cancel|invoices|payments\/cash))?$/.exec(
        url.pathname,
      );
      if (!match) loi(404, "Không tìm thấy API.");
      const ct = cacDonHang.get(match[1]);
      if (!ct) loi(404, "Không tìm thấy đơn.");
      if (!laNhanVien && ct.order.userId !== nguoiDung.id)
        loi(403, "Bạn không có quyền truy cập đơn này.");
      if (!match[2] && req.method === "GET")
        return gui(200, {
          order: ct.order,
          tickets: ct.tickets,
          snacks: ct.snacks,
        });
      if (match[2] === "invoices" && req.method === "GET") {
        if (ct.order.status !== "DA_THANH_TOAN") loi(404, "Đơn chưa có hóa đơn đã thanh toán.");
        return gui(200, ct.invoices);
      }
      if (match[2] === "cancel" && req.method === "POST") {
        if (ct.order.status === "DA_THANH_TOAN") loi(409, "Không hủy đơn đã thanh toán.");
        if (ct.order.status === "CHO_THANH_TOAN") doiTrangThai(ct, "HUY");
        return gui(200, ct.order);
      }
      if (match[2] === "payments/cash" && req.method === "POST") {
        if (!laNhanVien) loi(403, "Chỉ nhân viên được nhận tiền mặt.");
        return gui(200, traTien(ct, noiDung));
      }
      loi(405, "Phương thức không được hỗ trợ.");
    } catch (error) {
      gui(error.status || 500, {
        message: error.status
          ? error.message
          : "Lỗi mô phỏng; thay đổi đã được hoàn tác trong RAM.",
      });
    }
  });
  return {
    server: mayChu,
    orders: cacDonHang,
    catalog: danhMuc,
    advance(ms) {
      hienTai += ms;
    },
    failNextInvoice() {
      loiHoaDon = true;
    },
  };
}
module.exports = {
  taoMayChu,
};
if (require.main === module) {
  const moPhong = taoMayChu();
  moPhong.server.listen(Number(process.env.SIM_PORT || 18766), "127.0.0.1", () =>
    console.log(`CineSnack FE fixture: http://127.0.0.1:${moPhong.server.address().port}`),
  );
}
