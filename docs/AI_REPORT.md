# Báo cáo sử dụng AI – Giai đoạn 1

Dự án: **CareerPath Booking Portal** – môn Phát triển web nâng cao cùng AI (Java)
Phạm vi: Giai đoạn 1 – Website MVC và giao diện người dùng (MVC-01 → MVC-07)

> **Bản nháp do AI soạn từ nhật ký làm việc thực tế.** Những chỗ ghi `[SV bổ sung]` là phần sinh viên phải tự viết
> (đánh giá cá nhân, ảnh chụp prompt, những gì đã tự sửa tay). Đọc lại và sửa toàn bộ trước khi nộp.

---

## 1. AI tools đã sử dụng

| Công cụ | Dùng để làm gì |
|---|---|
| **Claude Code** (model Claude Opus 5.5, trong ứng dụng Claude desktop) | Đọc và phân tích đề, lên kế hoạch, sinh code khung, viết test, chạy test và chạy app để kiểm tra, soạn checklist và báo cáo |
| `[SV bổ sung]` | Nếu có dùng thêm ChatGPT / Gemini / Copilot thì ghi vào đây |

## 2. Cách làm việc với AI

Quy trình cố định: **AI phân tích → sinh viên duyệt → AI làm từng bước nhỏ → AI tự chạy test → sinh viên xem lại → bước tiếp theo.**

1. Yêu cầu AI **chỉ phân tích, chưa code**. AI đọc file PDF đề và project rỗng, chỉ ra 4 chỗ đề bài không khớp với nhau (xem mục 5). Sinh viên chốt cách xử lý từng chỗ.
2. Yêu cầu AI lập kế hoạch **dựa trên 4 bài lab đã làm** (lab1, Lab2, Lab3_JAV203, Lab4) và **có database**. Kế hoạch gồm 10 bước B0–B9, mỗi bước ghi rõ lấy pattern từ lab nào.
3. Duyệt và cho làm từng bước. Sau mỗi bước AI phải: build, chạy toàn bộ test, mở app trên trình duyệt để xem giao diện, rồi báo cáo lại.

## 3. Prompt quan trọng

| # | Prompt (nguyên văn) | Kết quả |
|---|---|---|
| 1 | "đọc phân tích asm giai đoạn 1, chưa đc code trcc khi đc tôi duyệt qua" | Bản phân tích yêu cầu GĐ1, tiêu chí điểm A, 4 điểm vênh của đề |
| 2 | "xây dựng asm 1 dựa trên 4 bài lab1,2,3,4 môn jav203 tôi đã làm, lên kế hoạch đi, cần có database nữa" | Bảng ánh xạ lab → ASM, kế hoạch B0–B9, danh sách lỗi trong lab cần sửa |
| 3 | "Duyệt, bắt đầu B0" | Đổi package `poly.edu`, thêm validation, cấu hình properties |
| 4 | "có class để test kết nối data chưa" → "Làm B1, gộp class kiểm tra kết nối" | `database.sql`, `DatabaseConnectionChecker`, `DatabaseConnectionTest` |
| 5 | "ghi DB_PASSWORD: SAU DẤU 2 CHẤM HẢ" | AI giải thích cú pháp `${BIEN:mac_dinh}` và rủi ro lộ mật khẩu khi nộp bài |
| 6 | "Làm B2" … "Làm B6", "Làm B7 + B8" | Entity/Repository/Service, layout + i18n, trang chủ, trang gói tư vấn, form đặt lịch, status, các trang khung |
| 7 | "ủa file repotory làm gì vậy … có mấy file bạn để khai báo pakage thôi …" | AI giải thích vai trò Repository và các file `package-info.java` |

`[SV bổ sung]` Đính kèm ảnh chụp màn hình các prompt trên (khuyến khích theo đề).

## 4. Phần code có AI hỗ trợ

| Phần | File chính | Nguồn / mức độ AI |
|---|---|---|
| Cấu trúc project, dependency | `pom.xml`, `application.properties` | AI sinh, sinh viên đã tự sửa properties (xem mục 6) |
| Database + dữ liệu mẫu | `database/database.sql` | AI sinh theo bảng của đề + cột bổ sung đã duyệt; style lấy từ project `demo_RESTAPI_SPI` |
| Entity, Repository, Service | `entity/*`, `repository/*`, `service/*` | AI sinh; quan hệ và tên cột đã kiểm tra bằng Hibernate `ddl-auto=validate` |
| Layout + đa ngôn ngữ | `layout/*.html`, `I18nConfig`, `messages_*.properties` | AI ghép giao diện **lab1** với cơ chế layout + `MessageConfig` của **Lab4** |
| Trang chủ, danh sách, chi tiết | `HomeController`, `ConsultationController`, `home/*`, `consultation/*`, `fragments/package-card.html` | AI sinh; các URL theo pattern của **Lab2**, thẻ/badge/định dạng tiền theo **Lab3** |
| Form đặt lịch, validation, upload | `BookingForm`, `BookingController`, `FileStorageService`, `booking/*` | AI sinh; validation theo **Lab4**, upload an toàn theo **lab1** |
| Status, trang khung | `SystemController`, `cart/`, `auth/`, `account/`, `admin/` | AI sinh |
| Test tự động (47 test) | `src/test/java/poly/edu/*` | AI sinh và chạy |

## 5. Các lỗi phát hiện được từ AI-generated code (và điểm vênh của đề)

### 5.1 Lỗi trong code AI sinh ra

| # | Lỗi | Phát hiện bằng cách nào | Cách sửa |
|---|---|---|---|
| 1 | Đặt `th:each` và `th:replace` **trên cùng một thẻ** → fragment không nhận được biến `pkg`, vì Thymeleaf chạy `th:replace` trước `th:each` | AI rà lại thứ tự ưu tiên thuộc tính của Thymeleaf trước khi chạy | Bọc `th:each` vào `<th:block>` bên ngoài (`home/index.html`, `consultation/list.html`) |
| 2 | Sau khi đặt lịch, URL bị gắn `;jsessionid=...` (lộ mã session trên thanh địa chỉ) | Thử thật trên trình duyệt ở bước B6 | `server.servlet.session.tracking-modes=cookie`; kiểm tra lại bằng request không có cookie: chỉ còn `/booking/list` |
| 3 | Test gọi `.param("email", ...)` lần 2 trên MockMvc → **thêm** giá trị chứ không thay thế → request "sai" thành hợp lệ, **1 lịch thật bị ghi vào database** | 4 test fail, đếm lại bảng Bookings thấy 9 dòng thay vì 8 | Dựng tham số bằng Map, thêm `@Transactional` cho cả class test để tự rollback, chạy lại `database.sql` |
| 4 | Cấu hình `spring.messages.*` ban đầu sẽ **không nạp** file ngôn ngữ, vì Spring Boot chỉ tự nạp khi có file `messages.properties` gốc mà đề chỉ yêu cầu `_vi` và `_en` | AI tự phát hiện khi viết B3, trước khi chạy | Khai báo `MessageSource` trong `I18nConfig` (giống Lab4) |
| 5 | Từ Thymeleaf 3.1 không đọc được `#request` trong View → không tô màu được menu đang chọn | Biết trước khi viết header | `GlobalModelAdvice` đưa `currentPath` vào Model cho mọi trang |
| 6 | Bean Validation với số điện thoại để trống báo **2 lỗi** cùng lúc (`@NotBlank` và `@Pattern`) | Rà lại rule khi viết `BookingForm` | Regex `^$|^\d{10,11}$`: ô trống chỉ còn báo lỗi `@NotBlank` |
| 7 | File lớn hơn 10MB: Tomcat ngắt kết nối thay vì báo lỗi | Dự đoán từ cấu hình mặc định (**chưa thử thực tế**) | `server.tomcat.max-swallow-size=-1` + `GlobalExceptionHandler` quay về form kèm thông báo |
| 8 | Spring Boot 4 đổi package của `@AutoConfigureMockMvc` | Tìm trong thư viện `.m2` trước khi viết test | Dùng `org.springframework.boot.webmvc.test.autoconfigure` |

### 5.2 Điểm vênh của đề bài AI chỉ ra (sinh viên đã duyệt cách xử lý)

| Vênh | Cách xử lý |
|---|---|
| MVC-04 yêu cầu gói có "Chuyên viên phụ trách" nhưng bảng `ConsultationPackages` không có cột này | Thêm FK `ConsultantId` |
| Form đặt lịch có FullName/Email/Phone/Attachment nhưng bảng `Bookings` không có; GĐ1 chưa đăng nhập mà `Username` là FK | Thêm 4 cột vào `Bookings`, `Username` cho phép NULL; form dùng DTO `BookingForm` riêng |
| Consultant không liên kết Accounts → GĐ2 consultant không biết lịch nào của mình | Thêm `Consultants.Username` (FK, NULL được) |
| GĐ2 yêu cầu sắp xếp theo "ngày tạo" nhưng bảng không có cột | Thêm `ConsultationPackages.CreatedDate` |

## 6. Các phần đã refactor

### 6.1 Code lab cũ được sửa khi đưa vào ASM

| Lab | Vấn đề trong lab | Trong ASM |
|---|---|---|
| lab1 | Trang chủ viết cứng toàn bộ gói, chuyên viên, con số trong HTML (lỗi mức D của đề) | Toàn bộ lấy từ database qua Model |
| Lab2 | Tự kiểm tra dữ liệu bằng `if` trong Controller | Bean Validation (`@Valid`, `BindingResult`, `th:errors`) |
| Lab3 | Dữ liệu nằm trong List của Service | JPA Repository + SQL Server |
| Lab4 | Lưu file **trước** khi kiểm tra lỗi; trả View thay vì redirect (F5 gửi lại form) | Kiểm tra trước, chỉ lưu khi hợp lệ; PRG `redirect:/booking/list` |
| Lab4 | Option loại sản phẩm viết cứng trong HTML; `href="/css/..."` | Option lấy từ database; dùng `@{...}` |
| Lab4 | `java.util.Date`, `new Locale("vi")` (đã deprecated) | `LocalDate`, `Locale.forLanguageTag("vi")` |
| lab1 | Upload giữ tên gốc → 2 người cùng gửi `cv.pdf` sẽ ghi đè nhau | Đặt tên `UUID_tên-file`, giới hạn đuôi và dung lượng |

### 6.2 Sinh viên tự sửa tay

- Sửa `application.properties`: đổi `server.port` sang `9000` và ghi trực tiếp thông tin kết nối database.
- `[SV bổ sung]` Các chỗ khác đã tự sửa sau khi đọc code (giao diện, câu chữ, dữ liệu mẫu…).

## 7. AI-assisted review cho giao diện và validation (tiêu chí mức A)

**Giao diện**
- Kiểm tra cả trang ở 2 ngôn ngữ, trên màn hình máy tính (1280px) và điện thoại (375px) bằng trình duyệt tích hợp.
- Tự động kiểm tra không còn key chưa dịch `??key??` trên mọi trang, ở cả `vi` và `en`.
- Thẻ gói tư vấn gom về 1 fragment dùng chung cho 3 trang → sửa 1 chỗ, cả 3 trang đổi theo.
- Trạng thái "không có dữ liệu" có ở mọi danh sách; mã gói không tồn tại trả HTTP 404 kèm thông báo.

**Validation**
- Form có `novalidate` để chứng minh validation chạy ở **server**, không phụ thuộc trình duyệt.
- Ngoài annotation, server kiểm tra thêm những điều annotation không làm được: gói/chuyên viên phải đang hoạt động, khung giờ phải nằm trong danh sách, đuôi và dung lượng file. Chặn được trường hợp người dùng sửa HTML để gửi id gói đang tạm ngừng.
- Thông báo lỗi lấy theo ngôn ngữ đang chọn (`message = "{key}"`), cả lỗi nhập sai kiểu (`typeMismatch`).
- Nhập sai → dữ liệu được giữ lại; riêng file bị trình duyệt xóa → form nhắc tên file để chọn lại.

Chi tiết từng mục kiểm tra: xem [CHECKLIST.md](CHECKLIST.md).

## 8. So sánh tối ưu (Optimization comparison)

| Vấn đề | Cách làm đơn giản | Cách đã dùng | Kết quả kiểm chứng |
|---|---|---|---|
| Trang Lịch đã đặt đọc lịch + chi tiết + gói + chuyên viên | Quan hệ LAZY, mỗi dòng gọi thêm SELECT (lỗi N+1: 1 câu lấy lịch + nhiều câu cho từng chi tiết) | `@EntityGraph` trên `BookingRepository` | Đọc log SQL: **1 câu SELECT** với `LEFT JOIN` 3 bảng. (Số câu của cách đơn giản là ước tính, chưa đo.) |
| Gói nổi bật | Lấy hết gói lên Java rồi đếm, sắp xếp | 1 câu JPQL đếm bằng subquery + `Limit` | Database chỉ trả về 4 dòng |
| Truy vấn chỉ đọc | `@Transactional` mặc định | `@Transactional(readOnly = true)` ở Service | Hibernate bỏ bước dò thay đổi |
| Tìm theo loại/khoảng giá | — | Index trên các cột khóa ngoại trong `database.sql` | — |

## 9. Đánh giá hạn chế của AI trong project

- **AI vẫn viết sai**: cả lỗi Thymeleaf (5.1 #1) lẫn lỗi trong chính test (5.1 #3). Lỗi #3 còn ghi dữ liệu thật vào database, nên **không thể tin test do AI viết chỉ vì nó "xanh"**, phải đọc hiểu test.
- **Có lỗi chỉ lộ ra khi chạy thật** (5.1 #2 `jsessionid`): test MockMvc không bắt được, phải mở trình duyệt.
- **Kiến thức phiên bản**: Spring Boot 4 / Thymeleaf 3.1 đổi package và bỏ `#request`. AI phải tra thư viện thật thay vì nhớ.
- **Không tự biết môi trường máy**: máy chưa có `JAVA_HOME`, mật khẩu database do sinh viên cung cấp.
- **Có xu hướng làm nhiều hơn yêu cầu**: ví dụ các file `package-info.java` tạo ở B0 để giữ thư mục, sau này không còn cần thiết. Sinh viên phát hiện khi đọc code và yêu cầu xóa 6 file; chỉ giữ lại file trong `interceptor/` (thư mục chưa có class đến GĐ2).
- **Một số trường hợp chỉ xử lý trong code mà chưa thử thật**: file > 10MB, database mất kết nối.
- `[SV bổ sung]` Đánh giá của bản thân: phần nào AI giúp nhiều nhất, phần nào phải tự hiểu lại, AI có làm mình hiểu sai chỗ nào không.

## 10. Việc cần làm trước khi nộp

- [ ] Đọc hiểu toàn bộ code, tự trả lời được luồng `/home/index` và `/booking/save` (đã ghi chú đầu `HomeController` và `BookingController`).
- [ ] **Xóa mật khẩu database khỏi `application.properties`** trước khi nén file nộp LMS.
- [ ] Chạy lại `database/database.sql` rồi `mvnw test` → phải 47/47 pass.
- [ ] Đính kèm ảnh chụp prompt; điền các mục `[SV bổ sung]`.
- [ ] Đóng gói theo đúng tên: `<Tên>_<MãMôn>_Assignment.zip`.
