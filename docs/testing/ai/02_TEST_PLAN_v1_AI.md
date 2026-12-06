# Test Plan v1 – bản AI sinh (nguyên bản, chưa chỉnh sửa)

> Sinh bởi Claude Opus 5.5 từ prompt P1 (`01_PROMPTS.md`), ngữ cảnh KB01 + KB02.

## 1. Mục tiêu
Xác nhận 21 phương thức Controller của CareerPath Booking Portal (GĐ1) xử lý đúng request, trả đúng View / redirect / mã HTTP, đưa đúng dữ liệu vào Model và tuân thủ business rule BR-01..BR-32.

## 2. Phạm vi
**Trong phạm vi:** HomeController, ConsultationController, BookingController, SystemController, AuthController, AccountController, CartController, AdminController, GlobalExceptionHandler, GlobalModelAdvice.

**Ngoài phạm vi:** đăng nhập/đăng ký, phân quyền, giỏ hàng, CRUD quản trị (GĐ2); kiểm thử hiệu năng, bảo mật chuyên sâu; giao diện trên nhiều trình duyệt.

## 3. Chiến lược & kỹ thuật
| Kỹ thuật | Áp dụng cho |
|---|---|
| Phân vùng tương đương (EP) | Từ khóa tìm kiếm, mã loại, mã gói, đuôi file, khung giờ |
| Giá trị biên (BVA) | Độ dài họ tên/email (100), ghi chú (255), SĐT (10-11 số), ngày (hôm qua/hôm nay/ngày mai), file (5MB, 10MB), khoảng giá |
| Bảng quyết định (DT) | Kiểm tra gói + chuyên viên (tồn tại × đang hoạt động), `min`/`max` có/không có |
| Chuyển trạng thái (ST) | Luồng PRG: form → lỗi → form; form → hợp lệ → list → F5 |
| Đoán lỗi (EG) | Tham số sai kiểu, ký tự đặc biệt, XSS, path traversal |

## 4. Mức độ & công cụ
- Kiểm thử mức Controller (tích hợp với DB thật): JUnit 5 + Spring MockMvc (Y3).
- Kiểm thử giao diện end-to-end: Selenium WebDriver (Y4).

## 5. Môi trường & dữ liệu
Windows, JDK 17+, SQL Server, Spring Boot chạy cổng 9000. Dữ liệu mẫu nạp bằng `database/database.sql`.

## 6. Tiêu chí
- **Bắt đầu:** ứng dụng build và chạy được, database có dữ liệu mẫu.
- **Kết thúc:** 100% test case ưu tiên Cao đã chạy; không còn lỗi mức Cao chưa xử lý.

## 7. Rủi ro
| Rủi ro | Giảm thiểu |
|---|---|
| Dữ liệu test làm thay đổi DB | Chạy lại `database.sql` trước mỗi đợt test |
| Ngày tháng phụ thuộc ngày chạy | Tính ngày tương đối (hôm nay ± n) |
| Cần làm rõ: hành vi khi chọn chuyên viên không phụ trách gói | Hỏi giảng viên / chủ sản phẩm |

## 8. Bàn giao
Test Plan, bộ Test Case (Excel), báo cáo kết quả chạy test.
