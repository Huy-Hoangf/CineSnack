"use strict";
window.CineSnackTheater = window.CineSnackTheater || {};
window.CineSnackTheater.camera = (context) => {
  const { layPhanTu } = context;
  let cameraControls = null,
    cameraSession = 0;
  function stopCamera(message = "") {
    cameraSession++;
    cameraControls?.stop();
    cameraControls = null;
    layPhanTu("ticket-camera").hidden = true;
    layPhanTu("ticket-camera-status").textContent = message;
  }
  async function startCamera(inputId) {
    stopCamera();
    if (!navigator.mediaDevices?.getUserMedia || !window.ZXingBrowser) {
      layPhanTu("ticket-camera-status").textContent =
        "Trình duyệt không mở được camera. Bạn vẫn có thể nhập mã vé.";
      return;
    }
    const session = cameraSession;
    const video = layPhanTu("ticket-camera-video");
    layPhanTu("ticket-camera").hidden = false;
    layPhanTu("ticket-camera-status").textContent =
      "Đưa mã QR hoặc mã vạch trên vé vào khung hình.";
    try {
      const reader = new ZXingBrowser.BrowserMultiFormatReader();
      reader.possibleFormats = [ZXingBrowser.BarcodeFormat.QR_CODE, ZXingBrowser.BarcodeFormat.CODE_128];
      const controls = await reader.decodeFromVideoDevice(
        undefined,
        video,
        (result, _error, controls) => {
          if (!result || session !== cameraSession) return;
          const code = result.getText().trim();
          if (!/^[A-Za-z0-9]{1,30}$/.test(code)) return;
          controls.stop();
          stopCamera("Đã đọc mã " + code + ". Kiểm tra rồi bấm nút xác nhận.");
          const input = layPhanTu(inputId);
          input.value = code;
          input.focus();
        },
      );
      if (session === cameraSession) cameraControls = controls;
      else controls.stop();
    } catch {
      if (session === cameraSession) {
        stopCamera(
          "Không thể mở camera. Kiểm tra quyền truy cập hoặc nhập mã vé.",
        );
      }
    }
  }
  layPhanTu("issue-camera-start").addEventListener("click", () =>
    startCamera("issue-code"),
  );
  layPhanTu("checkin-camera-start").addEventListener("click", () =>
    startCamera("ticket-code"),
  );
  layPhanTu("ticket-camera-stop").addEventListener("click", () =>
    stopCamera("Camera đã tắt."),
  );
  document.addEventListener("visibilitychange", () => {
    if (document.hidden) stopCamera();
  });
  window.addEventListener("beforeunload", () => stopCamera());
  return { startCamera, stopCamera };
};
