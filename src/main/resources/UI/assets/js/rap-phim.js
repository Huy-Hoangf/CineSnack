(function () {
  "use strict";

  const khoaGio = "cinesnack-gio-v2";
  const idHopLe = (so) => Number.isSafeInteger(so) && so > 0;
  const giaHopLe = (so) => typeof so === "number" && Number.isFinite(so) && so >= 0;
  function boDau(chuoi) {
    return String(chuoi)
      .normalize("NFD")
      .replace(/[\u0300-\u036f]/g, "")
      .replace(/đ/gi, "d")
      .toLowerCase()
      .trim();
  }
  function layNgay(hienTai = new Date()) {
    return [0, 1, 2].map((so) => {
      const ngay = new Date(hienTai.getFullYear(), hienTai.getMonth(), hienTai.getDate() + so);
      return `${ngay.getFullYear()}-${String(ngay.getMonth() + 1).padStart(2, "0")}-${String(ngay.getDate()).padStart(2, "0")}`;
    });
  }
  function dinhDangNgay(chuoi) {
    return new Intl.DateTimeFormat("vi-VN", {
      dateStyle: "short",
      timeZone: "Asia/Ho_Chi_Minh",
    }).format(new Date(chuoi.length === 10 ? chuoi + "T00:00:00+07:00" : chuoi));
  }
  function dinhDangSuat(chuoi) {
    return new Intl.DateTimeFormat("vi-VN", {
      dateStyle: "short",
      timeStyle: "short",
      timeZone: "Asia/Ho_Chi_Minh",
    }).format(new Date(chuoi));
  }
  function ngaySuat(chuoi) {
    const cacPhan = new Intl.DateTimeFormat("en-CA", {
      year: "numeric",
      month: "2-digit",
      day: "2-digit",
      timeZone: "Asia/Ho_Chi_Minh",
    }).formatToParts(new Date(chuoi));
    const lay = (khoa) => cacPhan.find((phan) => phan.type === khoa).value;
    return `${lay("year")}-${lay("month")}-${lay("day")}`;
  }
  function gioSuat(chuoi) {
    return new Intl.DateTimeFormat("vi-VN", {
      hour: "2-digit",
      minute: "2-digit",
      timeZone: "Asia/Ho_Chi_Minh",
    }).format(new Date(chuoi));
  }
  function dinhDangTien(so) {
    if (typeof so === "string" && /^-?\d+$/.test(so)) so = BigInt(so);
    return new Intl.NumberFormat("vi-VN", {
      style: "currency",
      currency: "VND",
    }).format(so);
  }
  function tinhTien(gio) {
    const tienVe = gio.ghe.reduce((tong, muc) => tong + muc.price, 0);
    const tienBap = [...gio.snacks, ...gio.combos].reduce(
      (tong, muc) => tong + muc.unitPrice * muc.quantity,
      0,
    );
    return {
      tienVe,
      tienBap,
      tong: tienVe + tienBap,
    };
  }
  function gioHopLe(gio, hienTai = new Date()) {
    if (
      !gio ||
      gio.version !== 2 ||
      !Array.isArray(gio.ghe) ||
      !Array.isArray(gio.snacks) ||
      !Array.isArray(gio.combos) ||
      gio.ghe.length > 10 ||
      gio.snacks.length > 20 ||
      gio.combos.length > 20
    )
      return false;
    if (!gio.ghe.length && !gio.snacks.length && !gio.combos.length) return false;
    if (gio.ghe.length) {
      if (
        !idHopLe(gio.maSuatChieu) ||
        gio.suat?.id !== gio.maSuatChieu ||
        !idHopLe(gio.phim?.id) ||
        !(Date.parse(gio.suat.startsAt) > hienTai.getTime())
      )
        return false;
    } else if (gio.maSuatChieu !== null) return false;
    if (
      new Set(gio.ghe.map((muc) => muc?.id)).size !== gio.ghe.length ||
      gio.ghe.some(
        (muc) => !muc || !idHopLe(muc.id) || typeof muc.code !== "string" || !giaHopLe(muc.price),
      )
    )
      return false;
    for (const [danhSach, khoa] of [
      [gio.snacks, "productId"],
      [gio.combos, "comboId"],
    ]) {
      if (
        new Set(danhSach.map((muc) => muc?.[khoa])).size !== danhSach.length ||
        danhSach.some(
          (muc) =>
            !muc ||
            !idHopLe(muc[khoa]) ||
            !Number.isInteger(muc.quantity) ||
            muc.quantity < 1 ||
            muc.quantity > 10 ||
            !giaHopLe(muc.unitPrice),
        )
      )
        return false;
    }
    return true;
  }
  function taoYeuCau(gio, thuDienTu) {
    return {
      email: thuDienTu,
      showTimeId: gio.maSuatChieu,
      seatIds: gio.ghe.map((muc) => muc.id),
      snacks: gio.snacks.map((muc) => ({
        productId: muc.productId,
        quantity: muc.quantity,
      })),
      combos: gio.combos.map((muc) => ({
        comboId: muc.comboId,
        quantity: muc.quantity,
      })),
    };
  }
  function layGio() {
    try {
      return JSON.parse(sessionStorage.getItem(khoaGio));
    } catch {
      return null;
    }
  }
  function poster(duongDan) {
    if (duongDan) {
      try {
        const urlAnh = new URL(duongDan, location.href);
        if (["http:", "https:"].includes(urlAnh.protocol) && !urlAnh.username && !urlAnh.password) {
          return urlAnh.href;
        }
      } catch (loi) {
        console.warn("Đường dẫn poster không hợp lệ:", duongDan, loi);
      }
    }
    return "../assets/images/poster-placeholder.svg";
  }
  function qrPngUrl(anh) {
    if (!anh.complete || !anh.naturalWidth) throw new Error("Ảnh QR chưa tải xong.");
    const khungVe = document.createElement("canvas");
    khungVe.width = anh.naturalWidth;
    khungVe.height = anh.naturalHeight;
    const nguCanh = khungVe.getContext("2d");
    nguCanh.fillStyle = "#fff";
    nguCanh.fillRect(0, 0, khungVe.width, khungVe.height);
    nguCanh.drawImage(anh, 0, 0);
    return new Promise((hoanTat, tuChoi) =>
      khungVe.toBlob(
        (tepAnh) =>
          tepAnh
            ? hoanTat(URL.createObjectURL(tepAnh))
            : tuChoi(new Error("Không thể tạo ảnh PNG.")),
        "image/png",
      ),
    );
  }
  function tongHopSuCo(cacSuat) {
    const cacDon = new Map();
    let soVe = 0, duKien = 0, daThu = 0;
    for (const suat of cacSuat) {
      soVe += suat.paidTickets + suat.checkedTickets + suat.heldTickets;
      for (const dong of suat.donLienQuan || []) {
        if (!cacDon.has(dong.maDonHang)) cacDon.set(dong.maDonHang, { ...dong, tongVe: 0, soChon: 0 });
        const don = cacDon.get(dong.maDonHang);
        don.tongVe += dong.ve;
        don.soChon++;
      }
    }
    for (const don of cacDon.values()) {
      daThu += don.daThu;
      const gia = don.tongVe + (don.soChon === don.soSuat ? don.bap : 0);
      if (don.giaGoc > 0) duKien += Math.min(don.daThu, Math.round(don.daThu * gia / don.giaGoc));
    }
    return [cacSuat.length + " suất", soVe + " vé", cacDon.size + " đơn",
      "đã thu " + dinhDangTien(daThu), "dự kiến xem xét hoàn " + dinhDangTien(duKien)].join(" · ");
  }
  const rap = {
    tongHopSuCo,
    khoaGio,
    boDau,
    layNgay,
    dinhDangNgay,
    dinhDangSuat,
    ngaySuat,
    gioSuat,
    dinhDangTien,
    tinhTien,
    gioHopLe,
    taoYeuCau,
    layGio,
    poster,
    qrPngUrl,
  };
  if (typeof module !== "undefined" && module.exports) module.exports = rap;
  else window.CineSnack = rap;
})();
