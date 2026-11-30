# Cấu hình SQL Server

## Cài lần đầu trên máy cá nhân

1. Mở SSMS và kết nối đúng SQL Server mà ứng dụng dùng.
2. Mở [database/cinesnack.sql](../database/cinesnack.sql), chọn toàn bộ file và bấm Execute. Tài khoản SQL cần quyền tạo database cho lần đầu.
3. Chạy `mvn spring-boot:run`. File SQL tạo database `CineSnack`, các bảng, danh mục demo và tài khoản mẫu khi khởi tạo lần đầu.

Dữ liệu demo và tài khoản mẫu dành cho máy phát triển. Đặt `@TaoDuLieuDemo = 0` trước khi chạy nếu chỉ cần cấu trúc. Đặt `@TaoLichDemoMoRong = 1` để thêm các suất demo trong 30 ngày tới khi đã có danh mục và tám phòng demo.

## Nâng cấp database đã có dữ liệu

Sao lưu trước rồi chạy cùng file `database/cinesnack.sql` trên đúng SQL Server. File kiểm tra schema hiện có để chỉ áp dụng các phần còn thiếu. Trên database đã có bảng đơn hàng, chế độ mặc định bỏ qua dữ liệu demo.

File hỗ trợ nâng cấp từ schema hóa đơn tách có sẵn. Với hóa đơn nháp theo luồng cũ, các chi tiết được chuyển về đơn, sau đó bản ghi nháp được dọn. Hóa đơn đã thanh toán và mã vé được giữ. Nếu script báo schema cũ thiếu cấu trúc cần thiết, chuyển thông báo lỗi cho người phụ trách database.

## Kết nối Spring Boot

Spring Boot mặc định kết nối database `CineSnack` trên `localhost:1433` bằng Windows Authentication. Xem URL mặc định trong [application.properties](../src/main/resources/application.properties).

Để kết nối database khác, đặt biến môi trường `SPRING_DATASOURCE_URL` trước khi chạy ứng dụng. Ví dụ trên PowerShell:

```powershell
$env:SPRING_DATASOURCE_URL = 'jdbc:sqlserver://localhost:1433;databaseName=CineSnack_Test_local;encrypt=true;trustServerCertificate=true;integratedSecurity=true'
mvn spring-boot:run
```

Nếu dùng SQL Server Authentication, bỏ `integratedSecurity=true` khỏi URL và đặt `SPRING_DATASOURCE_USERNAME` cùng `SPRING_DATASOURCE_PASSWORD` trong môi trường.

Nếu workspace từng sao chép `DatabaseConnection.java` từ mẫu cũ, hãy chuyển file đó ra ngoài mã nguồn và chạy `mvn clean` để bỏ cấu hình cũ khỏi bản build.

Các test tích hợp `SqlServerPaymentIT` và `SqlServerAdminSnackIT` yêu cầu `CINESNACK_TEST_DB_URL` trỏ đến database riêng đã có schema, với tên bắt đầu bằng `CineSnack_Test_`. Có thể chạy chúng bằng `mvn '-Dtest=SqlServerPaymentIT,SqlServerAdminSnackIT' test`.
