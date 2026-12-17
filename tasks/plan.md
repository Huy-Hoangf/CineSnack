# Kế hoạch hoàn thiện CineSnack

Người dùng cho phép tự triển khai lần lượt ngày 17/12/2026; không chờ review trong phiên này.
Giữ stack, dữ liệu lịch sử và URL/API hiện có. Chỉ chạy SQL trên database test riêng.
Baseline đã chạy: Maven 229 PASS; frontend 25 PASS / 6 SKIP; JavaScript 47 file hợp lệ.

## Các giai đoạn và cách kiểm chứng

1. Schema, kênh bán, nhân viên, tiền mặt: kiểm thử hành vi, SQL mới và chạy lại giữ checksum.
2. Thanh toán, đối soát, ghế, phân quyền, doanh thu: unit, transaction, SQL nhiều connection, browser.
3. Vòng đời suất, hủy, hoàn, audit: kiểm tra tổng tiền, lịch sử và các tranh chấp liên quan.
4. Idempotency, email, Guest, mật khẩu, ưu đãi, combo: kiểm tra quyền sở hữu, token và lỗi tác vụ ngoài.
5. Validation, button, trạng thái UI, responsive và báo cáo: kiểm tra DOM, console, API và các kích thước.
6. Refactor, tiếng Việt, clean build, regression và báo cáo 36 mục trong Downloads.

## Quyết định đã thực hiện

- Lưu kênh bán và người tạo trong transaction tạo đơn; dữ liệu cũ giữ NULL.
- Chặn thu tiền mặt nếu không xác minh được nguồn TAI_QUAY.
- Không tự điền snapshot lịch sử từ danh mục hiện tại khi chạy lại SQL.
- Worker đọc hàng đợi email đã commit; UNKNOWN không tự gửi lại.
- Kiểm thử đồng thời trên SQL Server riêng, không gọi ngân hàng hay Gmail thật.

Đây là kế hoạch đang thực hiện, chưa phải xác nhận hoàn tất toàn dự án.

## Giai đoạn 2 — chính sách đã chốt ngày 17/12/2026

- Admin xác minh chuyển khoản bằng chứng từ PNG/JPEG/PDF đã lưu, tài khoản nhận cấu hình, số tiền, thời điểm, mã tham chiếu ngân hàng và ghi chú; audit cùng transaction.
- Một tham chiếu ngân hàng liên kết tối đa một thanh toán; webhook đến sau cùng tham chiếu chỉ bổ sung bằng chứng.
- Hoàn theo snapshot, phân bổ giảm giá theo tỷ trọng; phần lẻ VND phân bổ xác định theo thứ tự mã dịch vụ, bảo toàn tổng tiền đã thu.
- Đơn có phần dịch vụ không hủy/đã dùng được xử lý theo từng dòng, không hoàn mù toàn đơn. Không trả lại voucher sau hoàn.
- Thứ tự triển khai: thanh toán/đối soát → hoàn/audit/doanh thu → concurrency/quyền/transaction → khôi phục/idempotency/combo → UI/báo cáo → Việt hóa AST và format → nghiệm thu.
- Mỗi tác vụ: test RED → thực thi → focused GREEN → SQL/browser liên quan; clean build sau mỗi nhóm rename. Các kết quả cũ là baseline, không cộng lặp.

## Điểm tiếp tục sau review bổ sung

Quyền sửa trực tiếp được người dùng xác nhận lại, ngoại lệ duyệt trước trong AGENTS.md chỉ áp dụng nhiệm vụ 36 mục này. Bảo toàn dữ liệu và thay đổi chưa commit vẫn bắt buộc.
Ưu tiên sáu lỗi review: Guest ONLINE, idempotency bắt buộc, snapshot phòng, ghế có thể đặt, field validation, audit cấu hình hạng. Mỗi nhóm ghi bằng chứng test trước/sau; không tính lượt chạy lặp vào tổng test. Chỉ dùng database CineSnack_Test_*, không sửa database thật.
