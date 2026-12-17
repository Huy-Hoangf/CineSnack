package com.cinesnack.common.controller;

import jakarta.validation.ConstraintViolationException;
import java.util.Map;
import org.springframework.dao.*;
import org.springframework.http.*;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.server.ResponseStatusException;

@RestControllerAdvice(basePackages = "com.cinesnack")
public class XuLyNgoaiLeApi {

    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<Map<String, String>> xuLyLoiNghiepVu(ResponseStatusException ngoaiLe) {
        return ResponseEntity.status(ngoaiLe.getStatusCode()).body(
            Map.of(
                "message",
                ngoaiLe.getReason() == null ? "Yêu cầu không hợp lệ" : ngoaiLe.getReason()
            )
        );
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, Object>> xuLyLoiTheoTruong(
        MethodArgumentNotValidException ngoaiLe
    ) {
        var cacLoi = new java.util.LinkedHashMap<String, String>();
        Object doiTuong = ngoaiLe.getBindingResult().getTarget();
        for (var loi : ngoaiLe.getBindingResult().getFieldErrors()) {
            String ten = tenTruongCongKhai(doiTuong == null ? null : doiTuong.getClass(), loi.getField());
            String thongBao = switch (loi.getCode() == null ? "" : loi.getCode()) {
                case "NotNull", "NotBlank", "NotEmpty" -> "Vui lòng nhập đầy đủ trường này.";
                case "Email" -> "Địa chỉ email không hợp lệ.";
                case "Size" -> "Độ dài hoặc số lượng chưa đúng giới hạn cho phép.";
                case
                    "Min",
                    "Max",
                    "DecimalMin",
                    "DecimalMax",
                    "Positive",
                    "PositiveOrZero",
                    "Digits" -> "Giá trị hoặc số chữ số chưa đúng giới hạn cho phép.";
                case "Pattern" -> "Định dạng chưa hợp lệ.";
                case "AssertTrue" -> "Vui lòng kiểm tra và xác nhận thông tin.";
                default -> "Thông tin chưa hợp lệ. Vui lòng kiểm tra lại.";
            };
            if (
                loi.getDefaultMessage() != null && loi.getDefaultMessage().matches("(?s).*[À-ỹ].*")
            ) thongBao = loi.getDefaultMessage();
            cacLoi.putIfAbsent(ten, thongBao);
        }
        return ResponseEntity.badRequest().body(
            Map.of("message", "Vui lòng kiểm tra các trường được báo lỗi.", "errors", cacLoi)
        );
    }

    private String tenTruongCongKhai(Class<?> loai, String duongDan) {
        var ketQua = new java.util.ArrayList<String>();
        for (String phan : duongDan.split("\\.")) {
            int viTri = phan.indexOf('[');
            String ten = viTri < 0 ? phan : phan.substring(0, viTri);
            String chiSo = viTri < 0 ? "" : phan.substring(viTri);
            String tenJson = ten;
            Class<?> loaiKeTiep = null;
            if (loai != null && loai.isRecord()) {
                for (var truong : loai.getRecordComponents()) {
                    if (!ten.equals(truong.getName())) continue;
                    var json = truong.getAccessor().getAnnotation(com.fasterxml.jackson.annotation.JsonProperty.class);
                    if (json != null && !json.value().isBlank()) tenJson = json.value();
                    loaiKeTiep = truong.getType();
                    if (!chiSo.isEmpty() && truong.getGenericType() instanceof java.lang.reflect.ParameterizedType thamSo
                        && thamSo.getActualTypeArguments()[0] instanceof Class<?> loaiPhanTu) loaiKeTiep = loaiPhanTu;
                    break;
                }
            }
            ketQua.add(tenJson + chiSo);
            loai = loaiKeTiep;
        }
        return String.join(".", ketQua);
    }

    @ExceptionHandler({
        ConstraintViolationException.class,
        HttpMessageNotReadableException.class,
        MethodArgumentTypeMismatchException.class,
        HandlerMethodValidationException.class,
    })
    public ResponseEntity<Map<String, String>> xuLyDuLieuKhongHopLe(Exception ngoaiLe) {
        return taoPhanHoi(HttpStatus.BAD_REQUEST, "Dữ liệu gửi lên không hợp lệ");
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<Map<String, String>> loiXungDot(DataIntegrityViolationException ngoaiLe) {
        return taoPhanHoi(
            HttpStatus.CONFLICT,
            "Dữ liệu đã thay đổi hoặc bị trùng, vui lòng kiểm tra lại đơn hàng"
        );
    }

    @ExceptionHandler(DataAccessException.class)
    public ResponseEntity<Map<String, String>> xuLyLoiCoSoDuLieu(DataAccessException ngoaiLe) {
        return taoPhanHoi(
            HttpStatus.SERVICE_UNAVAILABLE,
            "Không thể xử lý dữ liệu lúc này, vui lòng thử lại"
        );
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<Map<String, String>> xuLyLoiKhongDuKien(Exception ngoaiLe) {
        return taoPhanHoi(HttpStatus.INTERNAL_SERVER_ERROR, "Không thể xử lý yêu cầu lúc này");
    }

    private ResponseEntity<Map<String, String>> taoPhanHoi(HttpStatus trangThai, String thongBao) {
        return ResponseEntity.status(trangThai).body(Map.of("message", thongBao));
    }
}
