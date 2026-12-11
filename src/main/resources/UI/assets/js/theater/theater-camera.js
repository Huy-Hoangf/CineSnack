"use strict";
window.CineSnackTheater = window.CineSnackTheater || {};
window.CineSnackTheater.camera = (nguCanh) => {
  const { layPhanTu } = nguCanh;
  let dieuKhienCamera = null,
    phienCamera = 0;
  function dungCamera(thongDiep = "") {
    phienCamera++;
    dieuKhienCamera?.stop();
    dieuKhienCamera = null;
    layPhanTu("ticket-camera").hidden = true;
    layPhanTu("ticket-camera-status").textContent = thongDiep;
  }
  async function batCamera(maONhap) {
    dungCamera();
    if (!navigator.mediaDevices?.getUserMedia || !window.ZXingBrowser) {
      layPhanTu("ticket-camera-status").textContent =
        "Trình duyệt không mở được camera. Bạn vẫn có thể nhập mã vé.";
      return;
    }
    const phien = phienCamera;
    const video = layPhanTu("ticket-camera-video");
    layPhanTu("ticket-camera").hidden = false;
    layPhanTu("ticket-camera-status").textContent =
      "Đưa mã QR hoặc mã vạch trên vé vào khung hình.";
    try {
      const boDoc = new ZXingBrowser.BrowserMultiFormatReader();
      boDoc.possibleFormats = [ZXingBrowser.BarcodeFormat.QR_CODE, ZXingBrowser.BarcodeFormat.CODE_128];
      const dieuKhien = await boDoc.decodeFromVideoDevice(
        undefined,
        video,
        (ketQua, _loi, dieuKhien) => {
          if (!ketQua || phien !== phienCamera) return;
          const ma = ketQua.getText().trim();
          if (!/^[A-Za-z0-9]{1,30}$/.test(ma)) return;
          dieuKhien.stop();
          dungCamera("Đã đọc mã " + ma + ". Kiểm tra rồi bấm nút xác nhận.");
          const oNhap = layPhanTu(maONhap);
          oNhap.value = ma;
          oNhap.focus();
        },
      );
      if (phien === phienCamera) dieuKhienCamera = dieuKhien;
      else dieuKhien.stop();
    } catch {
      if (phien === phienCamera) {
        dungCamera(
          "Không thể mở camera. Kiểm tra quyền truy cập hoặc nhập mã vé.",
        );
      }
    }
  }
  layPhanTu("issue-camera-start").addEventListener("click", () =>
    batCamera("issue-code"),
  );
  layPhanTu("checkin-camera-start").addEventListener("click", () =>
    batCamera("ticket-code"),
  );
  layPhanTu("ticket-camera-stop").addEventListener("click", () =>
    dungCamera("Camera đã tắt."),
  );
  document.addEventListener("visibilitychange", () => {
    if (document.hidden) dungCamera();
  });
  window.addEventListener("beforeunload", () => dungCamera());
  return { startCamera: batCamera, stopCamera: dungCamera };
};
