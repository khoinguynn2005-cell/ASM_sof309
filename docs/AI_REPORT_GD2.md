# Báo cáo sử dụng AI – Giai đoạn 2

Dự án: **CareerPath Booking Portal** · Phạm vi: DATA-01 → SECURITY-02 (nhánh git `gd2`)

> **Bản nháp do AI soạn từ nhật ký làm việc thực tế.** Phần `[SV bổ sung]` sinh viên phải tự viết.
> Báo cáo Giai đoạn 1 nằm ở [AI_REPORT.md](AI_REPORT.md).

## 1. AI tools đã sử dụng

| Công cụ | Dùng để làm gì |
|---|---|
| **Claude Code** (Claude Opus 5.5, ứng dụng Claude desktop) | Đối chiếu đề với code GĐ1, lập kế hoạch C0–C9, sinh code, viết 45 test mới, chạy test, chạy app và thao tác thử trên trình duyệt, soạn checklist và báo cáo |
| `[SV bổ sung]` | Công cụ AI khác nếu có |

## 2. Cách làm việc

1. Yêu cầu AI **lập kế hoạch trước, chưa code**. AI đối chiếu yêu cầu GĐ2 (trang 17–29 của đề) với code hiện có và đưa ra 10 bước C0–C9 kèm **5 quyết định cần sinh viên chốt**.
2. Sinh viên duyệt cả kế hoạch: "làm hết c0 - c9, nếu tới đoạn nào bạn phân vân không đủ thông tin yêu cầu bạn phải hỏi lại tôi".
3. Sau mỗi bước AI phải biên dịch và chạy toàn bộ test. Bước cuối AI chạy app thật và thao tác full flow trên trình duyệt.

## 3. Prompt quan trọng

| # | Prompt (nguyên văn) | Kết quả |
|---|---|---|
| 1 | "lam gd 2 di" | AI không code ngay mà lập kế hoạch C0–C9 + 5 quyết định (theo yêu cầu "duyệt trước khi code" từ GĐ1) |
| 2 | "làm hết c0 - c9, nếu tới đoạn nào bạn phân vân không đủ thông tin yêu cầu bạn phải hỏi lại tôi" | Làm lần lượt C0 → C9 |
| 3 | "continue" (sau khi tạm dừng một lệnh đang chạy) | Tiếp tục chạy test |

`[SV bổ sung]` Ảnh chụp màn hình các prompt.

## 4. Quyết định thiết kế

### 4.1 Sinh viên đã duyệt (5 đề xuất của AI)

| # | Quyết định | Lý do |
|---|---|---|
| 1 | Làm trên nhánh `gd2`, không sửa `main` | Bài "Kiểm thử nâng cao" đang dùng code GĐ1 và cố ý giữ BUG-01..04 |
| 2 | Mật khẩu mã hóa BCrypt (`spring-security-crypto`), không dùng Spring Security | Đề bắt bảo mật bằng Interceptor; lưu mật khẩu thô không đạt "production-ready" |
| 3 | Form đặt nhanh `/booking/form` giữ lại nhưng bắt buộc đăng nhập Student | Ma trận phân quyền: Guest không vào `/booking/**` |
| 4 | Quên mật khẩu: tạo mật khẩu tạm, hiện 1 lần | Đề cho phép "tạo mật khẩu mới hoặc mã xác nhận đơn giản" |
| 5 | Không đặt trùng chuyên viên + ngày + khung giờ (lịch chưa hủy) | Trả lời câu hỏi Q1 còn bỏ ngỏ của bài kiểm thử |

### 4.2 AI tự quyết (sinh viên cần xem lại)

| Quyết định | Lý do |
|---|---|
| `/account/sign-up`, `/account/forgot-password` mở cho khách dù ma trận ghi `/account/**` Guest = Không | Người chưa có tài khoản mới cần 2 trang này |
| Tạo / hủy lịch chỉ dành cho Student (Consultant, Admin vẫn xem `/booking/list`, `/booking/detail`) | Ma trận đã chặn Consultant/Admin dùng giỏ |
| "Lọc booking theo ngày" ở trang admin = lọc theo **ngày đặt** (từ – đến) | Đề không nói rõ ngày đặt hay ngày tư vấn; ngày tư vấn đã xem được ở `/consultant/schedule` |
| Doanh thu và lượt đặt trong báo cáo **không tính lịch đã hủy** | Lịch hủy không phát sinh doanh thu |
| Student chỉ hủy được lịch NEW/CONFIRMED khi buổi sớm nhất còn ở tương lai | Đề chỉ ghi "hủy lịch nếu cần" |
| Không xóa gói / chuyên viên / tài khoản đã có lịch → gợi ý "tạm ngừng" / "khóa" | Giữ lịch sử và khóa ngoại |

`[SV bổ sung]` Đồng ý hay muốn đổi quyết định nào.

## 5. Phần code có AI hỗ trợ

| Bước | Nội dung | File chính |
|---|---|---|
| C0 | Nhánh gd2, BCrypt, mật khẩu mẫu dạng mã hóa | `pom.xml`, `database/database.sql` |
| C1 | Đăng nhập/đăng ký/hồ sơ/mật khẩu, `AuthInterceptor`, `LogInterceptor`, menu theo vai trò | `interceptor/*`, `config/SecurityConfig`, `AuthController`, `AccountController`, `AccountService` |
| C2 | Giỏ `@SessionScope`, checkout, lịch theo vai trò, hủy, gói đã đặt, lịch tư vấn chuyên viên, file minh chứng có kiểm tra quyền | `CartService`, `BookingService`, `BookingController`, `CartController`, `ConsultantScheduleController` |
| C3 | Tìm kiếm nâng cao `@Query`, sắp xếp, phân trang giữ điều kiện, gói mới | `ConsultationPackageRepository`, `PackageSearch`, `PageLink`, `fragments/pagination.html` |
| C4–C7 | CRUD quản trị 5 nhóm | `controller/admin/*`, `templates/admin/*` |
| C8 | 3 báo cáo: JPQL + native SQL, projection interface | `ReportRepository`, `AdminReportController` |
| C9 | 45 test mới (tổng 92), checklist, báo cáo này | `src/test/java/poly/edu/*` |

## 6. Lỗi phát hiện được từ AI-generated code

| # | Lỗi | Phát hiện bằng cách nào | Cách sửa |
|---|---|---|---|
| 1 | **Tìm kiếm tiếng Việt không ra kết quả**: JPQL `concat('%', :keyword, '%')` bị Hibernate dịch thành `cast(? as varchar(max))` trên SQL Server → mất dấu, "phỏng vấn" thành "ph?ng v?n" | Test `locKetHop_tuKhoa_loai_khoangGia` fail; đọc câu SQL trong log rồi chạy thử bằng `sqlcmd` | Dựng sẵn mẫu `%từ khóa%` trong Java (`QueryUtils.likePattern`), câu JPQL chỉ còn `like :keyword escape '!'` |
| 2 | Link phân trang **làm mất điều kiện tìm kiếm** khi request không có query string thô | Test `phanTrang_giuDieuKienTimKiem` | Dựng URL từ `getParameterMap()` rồi `encode()` (từ khóa tiếng Việt vẫn đúng) |
| 3 | Viết `escape '\'` trong text block Java: `\'` là ký tự thoát của Java nên câu JPQL bị hỏng | AI tự đọc lại trước khi biên dịch | Đổi ký tự thoát sang `!` |
| 4 | Regex trong file Java mất dấu `\` khi AI ghi file bằng lệnh shell → lỗi biên dịch "illegal escape character" | Biên dịch fail | Ghi lại file bằng công cụ ghi file thay vì lệnh shell |
| 5 | Thymeleaf **không cho** chèn chữ vào `onclick` (chống XSS) → không dùng `confirm('...')` được | AI biết trước khi viết | `data-confirm` + đoạn JS chung trong `site.js` |
| 6 | Ô giá hiện `350000.0` | Xem trên trình duyệt | `@NumberFormat` + ô `type="text"` (đúng bài học Lab4) |
| 7 | Sau khi thêm `AuthInterceptor`, **13 test cũ fail** (chuyển hướng 302 sang `/auth/login`) | Chạy toàn bộ test | Đây là dấu hiệu bảo mật hoạt động; thêm `TestSessions` để test đăng nhập trước khi gọi |
| 8 | Test dùng `hasProperty(...)` trên `record` → luôn fail (record không có getter JavaBean) | Test fail | Kiểm tra trực tiếp bằng `record.url()` |
| 9 | Test bỏ tick checkbox "Đang mở" nhưng gói vẫn active | Test fail | Hiểu cơ chế ô ẩn `_active` mà `th:field` sinh cho checkbox; test gửi thêm `_active` như trình duyệt |

## 7. Phần đã refactor

- **Code GĐ1 → GĐ2**:
  - Đường dẫn ảnh gom về `getImageUrl()` / `getAvatarUrl()` thay cho biểu thức 3 nhánh lặp ở nhiều View.
  - Thông báo flash gom vào layout chung.
  - Nhãn trạng thái lịch gom thành fragment `fragments/status.html`.
  - File minh chứng chuyển sang thư mục riêng, **không mở công khai** nữa.
- **4 lỗi của GĐ1** (BUG-01..04) đã sửa trên nhánh gd2. Chi tiết ở [CHECKLIST_GD2.md](CHECKLIST_GD2.md).
- `[SV bổ sung]` Những chỗ sinh viên tự sửa tay sau khi đọc code.

## 8. So sánh tối ưu

| Vấn đề | Cách đơn giản | Cách đã dùng |
|---|---|---|
| Đếm số gói của từng loại (trang quản trị loại) | Gọi `category.getPackages().size()` cho từng loại → nhiều câu SELECT | 1 câu `GROUP BY` trả về projection `CategoryCount` |
| Báo cáo | Lấy hết BookingDetail về Java rồi cộng | `SUM/COUNT/AVG/MAX/MIN` + `GROUP BY` ngay trong database |
| Phân trang | Lấy hết gói rồi cắt danh sách bằng Java | `Pageable` → SQL `OFFSET … FETCH` + câu `COUNT` |
| Sắp xếp theo độ phổ biến | Lấy hết rồi sort bằng Java | `ORDER BY` subquery đếm lượt đặt + `countQuery` riêng |

## 9. Đánh giá hạn chế của AI

- **Không biết trước lỗi riêng của Hibernate + SQL Server** (lỗi #1). Chỉ test với dữ liệu tiếng Việt thật mới lộ ra, và phải đọc câu SQL sinh ra mới hiểu nguyên nhân.
- **Công cụ ghi file của AI có thể làm hỏng ký tự thoát** (lỗi #4). Code AI sinh ra phải biên dịch và đọc lại.
- **AI tự đưa ra một số quyết định nghiệp vụ** khi đề không ghi rõ (mục 4.2). Sinh viên phải đọc lại và chịu trách nhiệm khi bảo vệ.
- **Test do AI viết cũng sai** (lỗi #8, #9). Test xanh chưa chắc đúng ý.
- `[SV bổ sung]` Đánh giá cá nhân.

## 10. Việc cần làm trước khi nộp / bảo vệ

- [ ] Đọc hiểu luồng: `AuthInterceptor.preHandle` → Controller; `CartService` (`@SessionScope`); `BookingService.checkout`; `ReportRepository`.
- [ ] Chạy lại `database/database.sql` rồi `mvnw test` → 92/92.
- [ ] Không commit mật khẩu database (`db.properties` đã nằm trong `.gitignore`).
- [ ] Quyết định khi nào gộp nhánh `gd2` vào `main` (ảnh hưởng tới bài Kiểm thử).
