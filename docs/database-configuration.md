# Cấu hình SQL Server

Spring Boot mặc định kết nối database `CineSnack` trên `localhost:1433` bằng Windows Authentication. Xem URL mặc định trong [application.properties](../src/main/resources/application.properties).

Để kết nối database khác, đặt biến môi trường `SPRING_DATASOURCE_URL` trước khi chạy ứng dụng. Ví dụ trên PowerShell:

```powershell
$env:SPRING_DATASOURCE_URL = 'jdbc:sqlserver://localhost:1433;databaseName=CineSnack_Test_local;encrypt=true;trustServerCertificate=true;integratedSecurity=true'
mvn spring-boot:run
```

Nếu dùng SQL Server Authentication, bỏ `integratedSecurity=true` khỏi URL và đặt `SPRING_DATASOURCE_USERNAME` cùng `SPRING_DATASOURCE_PASSWORD` trong môi trường.

Nếu workspace từng sao chép `DatabaseConnection.java` từ mẫu cũ, hãy chuyển file đó ra ngoài mã nguồn và chạy `mvn clean` để bỏ cấu hình cũ khỏi bản build.

Các test tích hợp `SqlServerPaymentIT` và `SqlServerAdminSnackIT` yêu cầu `CINESNACK_TEST_DB_URL` trỏ đến database riêng đã có schema, với tên bắt đầu bằng `CineSnack_Test_`. Có thể chạy chúng bằng `mvn '-Dtest=SqlServerPaymentIT,SqlServerAdminSnackIT' test`.
