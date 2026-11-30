# Đơn, thanh toán QR và hóa đơn

Đơn mới lưu vé và bắp nước theo `don_hang_id`. Hai bảng hóa đơn chỉ nhận bản ghi khi thanh toán thành công. Đơn giữ ghế tối đa 15 phút (không vượt giờ chiếu); quá thời gian này, đơn chuyển sang `HUY`, giải phóng ghế và không tạo hóa đơn.

## Nâng cấp SQL Server hiện có

1. Sao lưu database `CineSnack`.
2. Chạy `database/order-invoice-migration.sql` trên database đó. Script chuyển chi tiết cũ sang tham chiếu đơn, giữ hóa đơn đã thanh toán, xóa các bản ghi hóa đơn nháp chưa phát hành và thêm khóa ngoại mới. Script dùng transaction và rollback khi lỗi.
3. Sau khi nâng cấp, có thể chạy `database/cinesnack.sql` để cập nhật phần schema/dữ liệu danh mục còn thiếu. Không dùng script reset để nâng cấp.

Database mới dùng `database/cinesnack.sql`, đã chứa cấu trúc đơn và hóa đơn mới. Không cần chạy migration trên database mới.

## Cấu hình QR

Thiết lập các biến môi trường trên máy chạy Spring Boot:

| Biến | Nội dung |
|---|---|
| `CINESNACK_QR_BANK_ID` | Mã ngân hàng dùng cho VietQR (ví dụ BIN ngân hàng) |
| `CINESNACK_QR_BANK_NAME` | Tên ngân hàng hiển thị trong popup (mặc định Techcombank) |
| `CINESNACK_QR_ACCOUNT_NO` | Số tài khoản nhận tiền |
| `CINESNACK_QR_ACCOUNT_NAME` | Tên chủ tài khoản hiển thị |

Nếu chưa cấu hình ngân hàng hoặc số tài khoản, API QR trả 503 và màn hình đơn báo chưa cấu hình. QR lấy số tiền và mã đơn từ database. Mã QR được hiển thị qua dịch vụ ảnh VietQR. Nếu chưa cấu hình SePay, nhân viên xác nhận chuyển khoản sau khi đối soát.

Nút **Tải ảnh QR** chuyển ảnh QR đang hiển thị sang PNG ngay trong trình duyệt. Nếu ảnh VietQR không tải được, nút sẽ không hoạt động.

## Xác nhận tự động bằng SePay

Tạo webhook **Tiền vào**, định dạng **JSON**, xác thực **HMAC-SHA256** trên SePay. Chọn đúng tài khoản nhận tiền đã cấu hình cho QR và đặt khóa HMAC vào biến môi trường `SEPAY_WEBHOOK_SECRET` của Spring Boot hoặc thuộc tính `payment.sepay.webhook-secret` trong `~/.cinesnack/qr.properties`. Trong **Cấu trúc mã thanh toán** của SePay, cấu hình tiền tố `DH`, loại **Số và chữ**, hậu tố tối thiểu và tối đa đều là `28`. Nếu có mẫu `DH` ngắn hơn, đặt mẫu CineSnack trước mẫu đó để SePay nhận đủ mã đơn.

Trên localhost, bật **Test mode**, tạo tài khoản ngân hàng giả lập và chọn **Nhận qua SePay CLI** khi tạo webhook. Chạy `sepay login` và duyệt thiết bị, rồi dùng tài khoản giả lập cho cấu hình QR của lần chạy thử. Mở terminal khác để chuyển webhook về Spring Boot:

```powershell
sepay webhook listen --env sandbox --forward http://localhost:8080/api/webhooks/sepay
```

Tạo đơn thử để lấy mã và số tiền, sau đó mô phỏng giao dịch tiền vào trong SePay Test mode bằng đúng số tiền và dùng mã đơn làm nội dung chuyển khoản. Nếu dùng `sepay sandbox simulate`, truyền mã đầy đủ qua `--override content=<MÃ_ĐƠN>` vì cờ `--code` giới hạn 10 ký tự. Để trống bộ lọc mã trên webhook thử nghiệm để SePay vẫn gửi giao dịch khi trường `code` rỗng. CineSnack có thể nhận diện một mã đơn đầy đủ trong nội dung đã ký. Khi thành công, đơn hiện **Đã thanh toán** và hệ thống phát hành hóa đơn, vé nếu đơn có vé. Xem [tài liệu SePay CLI](https://developer.sepay.vn/vi/agents/cli/webhook-listen) và [cấu hình mã thanh toán](https://developer.sepay.vn/vi/sepay-webhooks/cau-hinh-ma-thanh-toan).

Khi dùng Live, cấu hình webhook tới `https://<tên-miền>/api/webhooks/sepay` và dùng khóa HMAC cùng tài khoản nhận tiền của môi trường Live. CineSnack chỉ xác nhận nếu số tiền khớp và đơn còn hiệu lực lúc xử lý webhook. Với giao dịch lệch tiền hoặc tới khi đơn đã hết hạn, dùng ID SePay trong log ứng dụng để đối soát trên dashboard SePay.

## Email xác nhận và hóa đơn PDF

Sau khi thanh toán và phát hành hóa đơn được lưu thành công, CineSnack gửi email kèm một PDF chứa hóa đơn vé, hóa đơn bắp nước hoặc cả hai theo đơn. PDF có mã vạch Code 128 chứa mã `VE…` theo từng ghế và mã `HDB…` để nhận bắp nước tại quầy. Mã chữ nằm bên dưới mã vạch để nhập tay. Nội dung email cũng ghi các mã tương ứng. Với đơn tài khoản, email có liên kết mở đơn và khách đăng nhập bằng tài khoản đã đặt.

Cấu hình Gmail API trong `~/.cinesnack/gmail.properties` bằng `mail.gmail.client-id`, `mail.gmail.client-secret`, `mail.gmail.refresh-token` và `mail.gmail.sender-email`. Refresh token phải có quyền `gmail.send`. Nếu Google trả `invalid_grant`, cấp lại quyền cho tài khoản gửi và cập nhật token trước khi khởi động lại. Lỗi gửi email được ghi vào log. Đơn và hóa đơn đã thanh toán vẫn có thể mở từ CineSnack.

## Liên kết xem lại đơn guest

Sau khi nhân viên xác nhận thanh toán, email của đơn guest có liên kết chỉ đọc để xem vé và hóa đơn trên trình duyệt khác. Liên kết hết hạn sau 90 ngày; mã đơn hoặc email riêng lẻ không cấp quyền xem. Không chia sẻ liên kết này cho người khác.

Cấu hình `security.guest-link-secret` bằng chuỗi Base64 của ít nhất 32 byte ngẫu nhiên trong `~/.cinesnack/guest.properties` hoặc biến môi trường `GUEST_ACCESS_SECRET`. Giữ nguyên khóa qua các lần khởi động và không đưa khóa vào Git. Cấu hình `PUBLIC_BASE_URL` thành URL công khai của website khi triển khai, ví dụ `https://cinema.example`; mặc định `http://localhost:8080` chỉ dùng khi chạy tại máy cá nhân. Nếu chưa cấu hình khóa, email xác nhận vẫn được gửi nhưng không có liên kết tra cứu từ thiết bị khác.

Staff vào **Tạo đơn tại quầy** để bán vé và bắp nước. Mục **Theo dõi thanh toán** cập nhật đơn chờ mỗi 10 giây. Sau khi kiểm tra giao dịch thực tế, staff nhập mã giao dịch và số tiền thực nhận bằng đúng tổng tiền đơn để xác nhận chuyển khoản. Xác nhận tiền mặt vẫn hỗ trợ tiền thừa cho khách mua trực tiếp.
