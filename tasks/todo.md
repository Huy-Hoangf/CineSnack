# Tiến độ đang thực hiện

- [x] Xác nhận phạm vi và quyền tự triển khai.
- [x] Git status, công cụ, baseline Maven/frontend/JS.
- [x] Lưu nguồn tạo đơn, nhân viên xác thực và chặn tiền mặt cho đơn online/không rõ nguồn.
- [x] SQL test mới, backup/verify và kiểm tra chạy lại giữ dữ liệu.
- [x] Tái hiện và bỏ backfill snapshot gây thay đổi dữ liệu khi chạy lại SQL.
- [x] Test SQL đồng thời tranh ghế, idempotency, webhook, tiền mặt, giao món.
- [x] Lưu webhook sai nội dung/tài khoản vào đối soát.
- [x] Ẩn hash mật khẩu khỏi JSON.
- [x] Hàng đợi email bền vững và worker giới hạn năm đơn/lượt.
- [x] Tiến độ thành viên từ cấu hình backend; browser điện thoại 390px.
- [ ] Khảo sát đầy đủ từng endpoint, caller, role và mọi nút/form.
- [ ] Xác minh chuyển khoản thủ công và audit đầy đủ.
- [ ] Hoàn tiền, thông báo hủy suất, doanh thu thuần và chi tiêu sau hoàn.
- [ ] Khôi phục Guest, quên mật khẩu và thu hồi session.
- [ ] Combo, validation toàn bộ, báo cáo lấp đầy/phim bán chạy.
- [ ] Đồng bộ toàn bộ identifier tiếng Việt theo symbol/AST.
- [ ] Ma trận regression đầy đủ 36 đầu mục và nghiệm thu.

## Giai đoạn 2 — kết quả đã kiểm chứng

- [x] Admin xác minh chuyển khoản với chứng từ tải lên, tài khoản nhận, thời điểm, số tiền và audit; webhook đến sau liên kết thanh toán cũ.
- [x] Lưu nguyên bản webhook đã xác thực; API chi tiết đối soát, giao diện xem bằng chứng và chứng từ hoàn.
- [x] Yêu cầu hoàn hiện có: chuẩn bị từng đơn vị dịch vụ, phân bổ VND bảo toàn tổng, xác nhận chứng từ, chống lặp và rollback audit.
- [x] Chi tiêu thành viên trừ tiền hoàn; báo cáo tiền thu, tiền hoàn và doanh thu thuần.
- [x] Thông báo đơn bền vững sau hủy/hoàn, worker Gmail giới hạn, UNKNOWN không tự gửi lại.
- [x] SQL concurrency: Couple bốn khách, webhook khác mã cùng đơn, hủy đơn/webhook, hủy suất/tạo đơn/thanh toán, hai nhân viên soát vé.
- [x] Khôi phục Guest và mật khẩu: form, API, hash token, một lần, hạn dùng, rate limit; SQL tranh token Guest.
- [x] Kiểm tra khóa tài khoản và thay đổi mật khẩu giữa phiên qua dấu phiên; 2 test từ chối phiên cũ.
- [x] Combo: kiểm tra thành phần, kích hoạt, chặn đổi thành phần đã bán; snapshot tên/số lượng trong đơn; SQL kiểm chứng tên lịch sử.
- [x] Snapshot sức chứa cho suất mới; báo cáo lấp đầy theo suất/phòng/phim và tiền vé sau giảm phân bổ VND.
- [x] Tách vòng đời suất theo thời gian; mã checkout bắt buộc tại ba API tạo đơn, không bắt buộc ở API xem trước.
- [ ] Hoàn tất kiểm thử hết hạn/khóa tài khoản khi reset; worker email khôi phục giả lập, không gửi thật.
- [ ] Các tranh chấp còn lại: sửa ghế/đặt vé, hết hạn/thanh toán, hoàn/soát vé/giao món.
- [ ] Hoàn tất ma trận quyền toàn bộ endpoint, audit chung và validation theo field.
- [ ] Việt hóa theo symbol/AST, kiểm tra mọi caller và clean build; format mã nguồn tự viết.
- [ ] Chạy lại đầy đủ frontend, browser, SQL, E2E và Maven clean package sau các thay đổi cuối.

Bằng chứng hiện tại: audit-maven.log 246 PASS; reports-sql-harness.log và target/sqlserver-integration.log 31 PASS (không cộng lượt chạy lặp). Bộ browser trước nhóm combo/báo cáo: 75 PASS, 1 FAIL do nhãn doanh thu cũ; đã sửa assertion theo chính sách và đang chạy lại. Chưa dùng kết quả đang chạy để nghiệm thu.

## Checkpoint review bổ sung ngày 17/12/2026

- Đã đọc lại trạng thái và log checkpoint: Maven 250 PASS; browser phạm vi checkout 2 PASS.
- Đã tái hiện rồi sửa: chỉ khôi phục Guest có kênh ONLINE ở cả lúc tạo và dùng token; kênh NULL không suy đoán. Giữ nguyên hạn giữ ghế.
- Đã tái hiện rồi sửa: ghế có thể đặt trừ cả ghế đã bán và đang giữ; tỷ lệ lấp đầy chỉ tính đã bán. Thêm SQL test loại ghế giữ hết hạn.
- Bắt buộc requestId tại ba API và ba service tạo đơn; bỏ nhánh NULL bỏ qua idempotency. API báo giá dùng nhóm Default không bắt buộc key. Fixture cũ cập nhật bằng cây cú pháp Java, không đổi assertion nghiệp vụ.
- Snapshot đổi phòng cho suất chưa có vé đã có; bổ sung guard NOT EXISTS VE ngay tại repository, giữ snapshot NULL lịch sử khi không đổi phòng. Test H2 tái hiện và đã sửa.
- Validation: ánh xạ cả field trong danh sách sang tên JSON công khai; hiển thị lỗi tại ô nhập qua helper API chung, xóa khi sửa, bảo toàn aria-describedby. Browser mới 1 PASS.
- Bằng chứng Maven sau bốn sửa lỗi và nested validation: field-and-review-maven.log 256 PASS / 0 FAIL / 0 SKIP.
- Đang bổ sung quản trị cấu hình hạng thành viên và audit cùng transaction: unit mới 1 PASS; SQL rollback và UI đang triển khai, CHƯA nghiệm thu.
- SQL harness mới: CineSnack_Test_GD2_Review_20261217 đã tạo, backup/verify và chạy lại schema hai lần giữ checksum. Suite SQL đang chạy, chưa chốt kết quả.
- Việc tiếp theo: hoàn thiện UI/audit hạng, chạy SQL và Maven package; chạy 6 integration frontend với fixture đã sửa và E2E; hoàn thiện Việt hóa còn lại, format, regression và báo cáo đầy đủ Downloads.
