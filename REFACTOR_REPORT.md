# Báo cáo refactor CineSnack

## Cập nhật sau khi sửa ba test baseline theo yêu cầu riêng

Ngày 08/12/2026, người dùng yêu cầu sửa nguyên nhân các test fail sau đợt refactor. Các kết quả fail ở các phần bên dưới là lịch sử của thời điểm refactor.

- Test Couple dùng request chỉ có vé ở cả trường hợp chọn một ghế và hai ghế, giữ kỳ vọng 160.000đ cho hai ghế. Helper cũ tự thêm combo 59.000đ nên tổng request trước đó là 219.000đ. Test hỗn hợp vé và combo hiện có vẫn kiểm tra tổng 219.000đ.
- Hai test authentication được bổ sung `window` trỏ đến global VM và các phần tử DOM mô phỏng phục vụ header/workspace. Điều kiện kích hoạt header được mô phỏng để các assertion thực sự kiểm tra điều hướng. Mã navigation/authentication thực vẫn được thực thi, các assertion về quyền và URL được giữ nguyên.
- Thay đổi sửa lỗi nằm trong hai file test. Mã nghiệp vụ ứng dụng giữ nguyên trong lượt sửa này.

Đã tái hiện một lỗi Java và hai lỗi JavaScript trước khi sửa. Kết quả sau sửa như sau.

| Lệnh | Pass | Fail | Skip | Exit |
|---|---:|---:|---:|---:|
| `node --test src/test/js/authentication.test.cjs` | 2 | 0 | 0 | 0 |
| `node --test` với tất cả file src/test/js và tests/frontend/unit | 21 | 0 | 0 | 0 |
| `mvn -B '-Dtest=*Test,*IT' test` | 197 | 0 | 6 | 0 |

Sáu SQL Server integration test tiếp tục skip theo điều kiện môi trường. Lượt này thay đổi test và báo cáo, không chạy lại browser suite. Kết quả browser 66/66 trong phần refactor là kết quả trước lượt sửa test này.

Ngày thực hiện 08/12/2026. Kế hoạch nguồn `CineSnack_Refactor_Plan.md` trong Downloads. Workspace `C:/DATN-CineSnack`.

## 1. Snapshot và phạm vi

Commit ban đầu `108b214ab4f65e57fe89bb9f4a18a8e1ed693638`. Working tree sạch trước khi triển khai. Người dùng cho phép áp dụng trực tiếp và đọc báo cáo sau khi hoàn tất.

Môi trường Windows 11, Java 17.0.12, Maven 3.9.11, Node 20.20.0. Playwright được cài tạm bên ngoài repo để chạy fixture browser với Microsoft Edge headless. Backend test dùng mock và H2. Các biến môi trường opt-in SQL Server và live URL chưa được cấu hình.

Đã thực hiện các nhóm P1/P2 trong kế hoạch. Giữ `report.js` vì module báo cáo đang có trách nhiệm điều phối riêng, chưa thấy lợi ích rõ ràng của việc tách tiếp. CSS, SQL, security và cấu hình cá nhân nằm ngoài thay đổi thực tế. Nội dung HTML được đối chiếu nguyên vẹn sau khi loại riêng các dòng script để so sánh.

## 2. Cây thư mục trước và sau

Cấu trúc các file mục tiêu trước refactor.

```text
booking/service/OrderService.java
booking/repository/OrderRepository.java
payment/service/{PaymentService,GmailEmailClient}.java
catalog/repository/AdminCatalogRepository.java
UI/assets/js/{admin,orders,theater,booking,checkout,authentication}.js
```

Sau refactor, cấu trúc chính như sau.

```text
src/main/java/com/cinesnack/
  booking/repository/
    OrderRepository.java
    OrderTicketRepository.java
    OrderSnackRepository.java
  booking/service/
    OrderService.java
    OrderPricingService.java
    OrderQueryService.java
    SnackPickupService.java
  payment/service/
    PaymentService.java
    SepayPaymentService.java
    PaymentCompletionService.java
    GmailEmailClient.java
    GmailOAuthClient.java
    GmailMessageBuilder.java
  catalog/repository/
    AdminMovieRepository.java
    AdminShowtimeRepository.java
src/main/resources/UI/assets/js/
  admin.js + admin/{admin-common,admin-orders,admin-movies,admin-showtimes,
                    admin-snacks,admin-pickups,admin-discounts,admin-staff}.js
  orders.js + orders/{order-detail,order-render,order-actions,order-invoices}.js
  theater.js + theater/{theater-rooms,theater-seats,theater-tickets,theater-camera}.js
  booking.js + booking/{booking-state,booking-showtimes,booking-seats,booking-snacks}.js
  checkout.js + checkout/{checkout-discount,checkout-payment,checkout-qr-dialog}.js
  authentication.js
  workspace-navigation.js
  account-header.js
```

## 3. Trách nhiệm và phương thức đã chuyển

| Module | Trách nhiệm và phương thức |
|---|---|
| OrderPricingService | `preview`, `quote`, `priceCart`, `kiemTraLuaChon`, `taoDongBapNuoc`, record nội bộ `PricedCart` và `FoodLine` |
| OrderQueryService | Chi tiết, danh sách khách/user/admin, `chiTiet`, quyền truy cập đơn, `kiemTraMaDonKhach`, `kiemTraDonKhach` |
| SnackPickupService | `giaoBapNuoc`, `choNhanBapNuoc`, `giaoTheoHoaDon` |
| OrderTicketRepository | `gheDaDuocDat`, `themVe`, `layVe` |
| OrderSnackRepository | `themBapNuoc`, `layBapNuoc`, giao món theo chi tiết/hóa đơn, danh sách chờ nhận |
| PaymentCompletionService | `hoanTatThanhToan`, `emailEvent` dùng chung cho ba kênh |
| SepayPaymentService | `xacNhanSePay`, `lyDoDoiSoat`, `layDoiSoat` |
| GmailOAuthClient | `accessToken`, `refreshWithOneRetry`, `invalidGrant`, preflight và cấu hình OAuth |
| GmailMessageBuilder | `messageJson`, `safeAddress`, encoding, MIME và PDF attachment |
| AdminMovieRepository | Movie CRUD, lockMovie, history/ticket/room-format checks, movie mapper |
| AdminShowtimeRepository | Show CRUD, timeline, rooms, show/room locks, active-seat/overlap checks, show mapper |
| admin modules | Helper dùng chung, đơn hàng/polling, phim/poster, suất, sản phẩm, giao món, voucher, nhân viên |
| orders modules | Render thông tin/vé/món, chi tiết và generation/WeakMap, action, hóa đơn |
| theater modules | Phòng, sơ đồ ghế, in/soát vé, camera lifecycle |
| booking modules | State/khôi phục giỏ, phim/suất, ghế/Couple, sản phẩm/combo |
| checkout modules | Preview voucher, tạo đơn/chống submit/kết quả không rõ, QR/deadline/dialog cleanup |
| workspace-navigation/account-header | Public workspace navigation, header/logout, role và redirect |

`OrderService` giữ tạo/hủy đơn và các facade public. `Details`, `Quote`, `Receipt`, `OrderRepository.Pickup` giữ owner và trường public hiện tại. `OrderRepository` giữ truy vấn tổng hợp, cập nhật toàn đơn cùng delegate đang có caller. Constructor cũ của Order/Payment và OrderRepository được giữ để hỗ trợ caller khởi tạo trực tiếp hiện có. Spring dùng constructor injection vào collaborator thực.

`AdminCatalogService` được nối vào hai repository cụ thể. Repository admin cũ được bỏ sau khi cập nhật toàn bộ caller. Test chỉ được cập nhật wiring/import/constructor tương ứng, giữ nguyên ý nghĩa assertion.

Frontend giữ `CineSnackOrders`, `CineSnackWorkspace` và các API public. Các factory được gom vào namespace theo tính năng để truyền context/state giữa module. Các HTML admin, authentication, booking, checkout, index, movies, orders, theater nạp dependency trước entrypoint và giữ `defer`.

## 4. Bảo toàn transaction, khóa và lifecycle

Transaction tạo/hủy đơn vẫn bắt đầu ở facade OrderService. `priceCart` chạy trong transaction tạo đơn, giữ thứ tự khóa suất rồi đọc/kiểm tra ghế, Clock, thời hạn giữ, giá và voucher. Pricing không dùng readOnly hoặc transaction mới. Query và pickup dùng dependency một chiều, quyền đọc đơn khách được chia sẻ với hủy đơn.

Các truy vấn SQL, tham số, RowMapper, lock hint và conditional update được chuyển nguyên nội dung. Đã so sánh multiset toàn bộ string literal trước/sau cho OrderRepository và AdminCatalogRepository cùng các file tách, kết quả khớp. Truy vấn tổng hợp/cập nhật toàn đơn ở OrderRepository giữ nguyên.

Tiền mặt, chuyển khoản thủ công và SePay đi qua PaymentCompletionService duy nhất. Phương thức hoàn tất dùng MANDATORY trong Spring, tham gia transaction của caller. Thứ tự ghi thanh toán, chuyển trạng thái đơn/chi tiết, phát hành hóa đơn và publish email event được giữ nguyên. Listener AFTER_COMMIT và retry/status delivery vẫn dùng các thành phần sẵn có. PaymentTransactionTest được nối vào Spring bean mới để kiểm tra proxy thực, rollback, gửi email sau commit và SePay replay. Có thêm test gọi completion ngoài transaction phải bị từ chối.

Gmail giữ điều kiện preflight, property key, timeout kết nối 3 giây/request 8 giây, retry OAuth và SENT/FAILED/UNKNOWN. HTTP client trong test là mock. Việc tách module không tạo gửi thử ra dịch vụ thật.

Frontend dùng một owner cho giỏ booking và state checkout. Generation chống response cũ, WeakMap chi tiết đơn/QR, chu kỳ admin 10 giây, cleanup timer/listener/object URL/camera được chuyển cùng logic. Dùng tiếp order-payment-qr, payment-deadline, invoice-email và ticket-print. Các test fixture bao gồm thanh toán, reload QR, voucher, camera, barcode và role navigation.

## 5. Kết quả kiểm thử

Lệnh Node với danh sách file được mở rộng bằng `rg --files` trong PowerShell rồi truyền qua mảng. Node 20 trên Windows không tự mở rộng wildcard đường dẫn, lần thử đầu đã được điều chỉnh cách truyền danh sách file.

| Giai đoạn / lệnh | Pass | Fail | Skip | Exit | Ghi chú |
|---|---:|---:|---:|---:|---|
| Baseline `mvn -B test` | 195 | 1 | 0 | 1 | Tổng 196, lỗi Couple đã có trước |
| Baseline `node --test` src/test/js + tests/frontend/unit | 15 | 2 | 0 | 1 | `window is not defined` trong hai test authentication |
| Baseline `node --check` từng JS | 20 | 0 | 0 | 0 | Toàn bộ JS ban đầu |
| Sau nhóm backend `mvn -B test` | 195 | 1 | 0 | 1 | Cùng lỗi Couple |
| Focused Order/Payment/Gmail/lock/clock | 57 | 1 | 0 | 1 | Tổng 58, có test proxy/transaction mới |
| Cuối `mvn -B '-Dtest=*Test,*IT' test` | 196 | 1 | 6 | 1 | Tổng 203, cả hai SQL Server IT được chọn và skip theo điều kiện môi trường |
| Cuối `node --test` src/test/js + tests/frontend/unit | 19 | 2 | 0 | 1 | Thêm 4 regression state/lifecycle, cùng hai lỗi baseline |
| `node --test --test-concurrency=2` tests/frontend/browser/*.test.cjs | 66 | 0 | 0 | 0 | Playwright + Edge, fixture trong RAM |
| `node --test` tests/frontend/integration | 0 | 0 | 6 | 0 | Thiếu CINESNACK_LIVE_URL, toàn bộ được skip |
| Cuối `node --check` từng JS | 45 | 0 | 0 | 0 | Bao gồm module mới |
| So sánh HTML ngoài script và string literal repository | Đạt | 0 | 0 | 0 | Script kiểm tra tạm ngoài repo |

Build `mvn -B -DskipTests package` thành công, exit 0, tạo executable JAR. Các test được chạy và báo cáo riêng trong bảng trên.

DOM parity `node %TEMP%/cinesnack-dom-check/check.cjs` đạt 43/43 kiểm tra, exit 0. So sánh snapshot ban đầu và bản tách cho role/section, order action, stale response, QR, camera, form và wiring. Harness dùng mock API/camera.

Kiểm tra cuối `git diff --check` đạt, exit 0. Tất cả 98 tham chiếu script tương đối trong HTML trỏ tới file tồn tại. Kiểm tra phạm vi xác nhận CSS, SQL và file cấu hình không có diff.

Bản focused dùng `-Dtest=PaymentTransactionTest,PaymentServiceTest,OrderServiceTest,OrderClockRegressionTest,BookingCatalogLockOrderTest,GmailEmailClientTest`.

Các regression mới gồm stale response chọn ghế, Couple và giới hạn ghế, submit đồng thời/kết quả mạng không rõ, preview voucher stale, QR/deadline cleanup, completion Spring proxy và MANDATORY. Assertion cũ được giữ nguyên.

## 6. Lỗi baseline và giới hạn kiểm chứng

- `OrderServiceTest.gheCouplePhaiDatHaiChoVoiGiaThuong` tại assertion dòng 140 nhận kết quả so sánh -1 thay vì 0. Lỗi xuất hiện trước refactor và tiếp tục xuất hiện sau refactor. Nguyên nhân nghiệp vụ chưa được sửa trong đợt này.
- Hai test `src/test/js/authentication.test.cjs` tạo VM thiếu `window`. Baseline đã fail trước khi tách module. Chỉ cập nhật nạp dependency, giữ nguyên assertion và lỗi baseline. Browser authentication/role test đã pass trên trình duyệt thật với fixture.
- SQL Server IT chưa thực thi vì thiếu cấu hình test opt-in. Chưa xác minh lại runtime lock contention/unique index/trigger trên SQL Server thật. Kiểm tra source SQL và test lock-order hiện có đã chạy.
- Live frontend integration có 6 test skip. Browser fixture kiểm chứng hành vi frontend và contract mô phỏng, chưa xác minh dữ liệu backend SQL Server thật.
- Chưa chạy dịch vụ Gmail/SePay thật hoặc đối chiếu báo cáo doanh thu trên database thật. Mã report/công thức giữ nguyên, test report hiện có chạy trong Maven.
- Browser suite chỉ được chạy sau refactor. Baseline trước refactor đã ghi cho Maven, Node unit và syntax. Rà soát source/HTML được dùng bổ sung cho phần so sánh trước/sau.
- Kiểm chứng UI gồm HTML ngoài script khớp, CSS không có diff và browser regression. Chưa thực hiện kiểm tra screenshot từng viewport trên mọi trang.

Chưa có regression mới được phát hiện trong các kiểm tra đã chạy. Bộ test vẫn có các lỗi baseline nêu trên, vì vậy không đánh dấu toàn bộ checklist nghiệm thu là pass.

## 7. Quyết định và bước tiếp theo

Giữ facade và constructor tương thích ở các nhóm có nhiều caller hiện tại để thu hẹp thay đổi wiring. Tổng LOC có thể tăng vì thêm import, constructor, factory và boundary rõ ràng. Mục tiêu dòng chỉ dùng tham khảo. `PaymentService` vẫn giữ validation tiền mặt/chuyển khoản và các constructor tương thích nên dài hơn khoảng tham khảo.

Trình tự triển khai có các nhóm frontend độc lập chạy song song trong khi backend được kiểm tra, sau đó chạy regression tích hợp chung. Giữ report.js theo lựa chọn P3 tùy điều kiện của kế hoạch.

Để mở rộng nghiệm thu, cần cấu hình database test SQL Server và live URL được phép rồi chạy các IT đang skip. Các lỗi baseline cần được xử lý trong một nhiệm vụ sửa lỗi riêng.

## 8. Số dòng thực tế

Đếm dòng vật lý bằng splitlines từ commit ban đầu và working tree cuối. File mới dùng dấu — ở cột trước. Dòng thay đổi gồm mã được chuyển sang module mới.

| File | Trước | Sau |
|---|---:|---:|
| `src/main/java/com/cinesnack/booking/repository/OrderRepository.java` | 387 | 286 |
| `src/main/java/com/cinesnack/booking/repository/OrderSnackRepository.java` | — | 118 |
| `src/main/java/com/cinesnack/booking/repository/OrderTicketRepository.java` | — | 75 |
| `src/main/java/com/cinesnack/booking/service/OrderPricingService.java` | — | 202 |
| `src/main/java/com/cinesnack/booking/service/OrderQueryService.java` | — | 113 |
| `src/main/java/com/cinesnack/booking/service/OrderService.java` | 509 | 279 |
| `src/main/java/com/cinesnack/booking/service/SnackPickupService.java` | — | 71 |
| `src/main/java/com/cinesnack/catalog/repository/AdminCatalogRepository.java` | 288 | Đã chuyển |
| `src/main/java/com/cinesnack/catalog/repository/AdminMovieRepository.java` | — | 146 |
| `src/main/java/com/cinesnack/catalog/repository/AdminShowtimeRepository.java` | — | 168 |
| `src/main/java/com/cinesnack/catalog/service/AdminCatalogService.java` | 214 | 218 |
| `src/main/java/com/cinesnack/payment/service/GmailEmailClient.java` | 301 | 81 |
| `src/main/java/com/cinesnack/payment/service/GmailMessageBuilder.java` | — | 104 |
| `src/main/java/com/cinesnack/payment/service/GmailOAuthClient.java` | — | 137 |
| `src/main/java/com/cinesnack/payment/service/PaymentCompletionService.java` | — | 69 |
| `src/main/java/com/cinesnack/payment/service/PaymentService.java` | 318 | 269 |
| `src/main/java/com/cinesnack/payment/service/SepayPaymentService.java` | — | 76 |
| `src/main/resources/UI/assets/js/account-header.js` | — | 125 |
| `src/main/resources/UI/assets/js/admin.js` | 1223 | 172 |
| `src/main/resources/UI/assets/js/admin/admin-common.js` | — | 72 |
| `src/main/resources/UI/assets/js/admin/admin-discounts.js` | — | 108 |
| `src/main/resources/UI/assets/js/admin/admin-movies.js` | — | 190 |
| `src/main/resources/UI/assets/js/admin/admin-orders.js` | — | 133 |
| `src/main/resources/UI/assets/js/admin/admin-pickups.js` | — | 191 |
| `src/main/resources/UI/assets/js/admin/admin-showtimes.js` | — | 188 |
| `src/main/resources/UI/assets/js/admin/admin-snacks.js` | — | 155 |
| `src/main/resources/UI/assets/js/admin/admin-staff.js` | — | 76 |
| `src/main/resources/UI/assets/js/authentication.js` | 368 | 171 |
| `src/main/resources/UI/assets/js/booking.js` | 517 | 127 |
| `src/main/resources/UI/assets/js/booking/booking-seats.js` | — | 150 |
| `src/main/resources/UI/assets/js/booking/booking-showtimes.js` | — | 118 |
| `src/main/resources/UI/assets/js/booking/booking-snacks.js` | — | 76 |
| `src/main/resources/UI/assets/js/booking/booking-state.js` | — | 90 |
| `src/main/resources/UI/assets/js/checkout.js` | 429 | 94 |
| `src/main/resources/UI/assets/js/checkout/checkout-discount.js` | — | 83 |
| `src/main/resources/UI/assets/js/checkout/checkout-payment.js` | — | 85 |
| `src/main/resources/UI/assets/js/checkout/checkout-qr-dialog.js` | — | 188 |
| `src/main/resources/UI/assets/js/orders.js` | 610 | 161 |
| `src/main/resources/UI/assets/js/orders/order-actions.js` | — | 178 |
| `src/main/resources/UI/assets/js/orders/order-detail.js` | — | 104 |
| `src/main/resources/UI/assets/js/orders/order-invoices.js` | — | 55 |
| `src/main/resources/UI/assets/js/orders/order-render.js` | — | 149 |
| `src/main/resources/UI/assets/js/theater.js` | 406 | 81 |
| `src/main/resources/UI/assets/js/theater/theater-camera.js` | — | 67 |
| `src/main/resources/UI/assets/js/theater/theater-rooms.js` | — | 130 |
| `src/main/resources/UI/assets/js/theater/theater-seats.js` | — | 106 |
| `src/main/resources/UI/assets/js/theater/theater-tickets.js` | — | 54 |
| `src/main/resources/UI/assets/js/workspace-navigation.js` | — | 82 |
| `src/main/resources/UI/html/admin.html` | 599 | 613 |
| `src/main/resources/UI/html/authentication.html` | 163 | 165 |
| `src/main/resources/UI/html/booking.html` | 277 | 283 |
| `src/main/resources/UI/html/checkout.html` | 388 | 393 |
| `src/main/resources/UI/html/index.html` | 223 | 225 |
| `src/main/resources/UI/html/movies.html` | 148 | 150 |
| `src/main/resources/UI/html/orders.html` | 113 | 119 |
| `src/main/resources/UI/html/theater.html` | 355 | 361 |
| `src/test/java/com/cinesnack/payment/service/GmailEmailClientTest.java` | 282 | 286 |
| `src/test/java/com/cinesnack/repository/CatalogRepositoryTest.java` | 111 | 111 |
| `src/test/java/com/cinesnack/repository/ShowtimeTimelineRepositoryTest.java` | 53 | 53 |
| `src/test/java/com/cinesnack/service/AdminCatalogServiceTest.java` | 307 | 308 |
| `src/test/java/com/cinesnack/service/MovieMetadataTimelineTest.java` | 71 | 73 |
| `src/test/java/com/cinesnack/service/PaymentTransactionTest.java` | 332 | 347 |
| `src/test/java/com/cinesnack/service/SqlServerPaymentIT.java` | 501 | 510 |
| `src/test/js/authentication.test.cjs` | 100 | 102 |
| `tests/frontend/unit/refactor-customer.test.cjs` | — | 146 |
