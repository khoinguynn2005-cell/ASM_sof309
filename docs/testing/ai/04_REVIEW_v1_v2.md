# Rà soát bản AI (v1) → bản chỉnh sửa (v2)

| Mục | Giá trị |
|---|---|
| Đầu vào | `02_TEST_PLAN_v1_AI.md`, `03_TEST_CASES_v1_AI.md` (90 case) |
| Cách rà soát | Đối chiếu từng case với mã nguồn + chạy thử trên app thật (`http://localhost:9000`, DB dữ liệu mẫu), đọc log server khi có lỗi |
| AI hỗ trợ rà soát | Claude Opus 5.5: chạy request, đọc stack trace, đề xuất sửa |
| Sinh viên duyệt cuối | ☐ Đã đọc và đồng ý từng thay đổi bên dưới (ký tên, ngày) |
| Đầu ra | `docs/testing/TEST_PLAN.md`, `docs/testing/TEST_CASES_v2.xlsx` (107 case) |

Chi tiết từng dòng thay đổi (28 thay đổi) nằm ở sheet **"Thay doi v1-v2"** trong file Excel. Phần dưới tóm tắt **vì sao** phải sửa.

## 1. AI đoán sai hành vi hệ thống (sửa kết quả mong đợi)

| Case | v1 (AI) | Thực tế khi chạy | Quyết định |
|---|---|---|---|
| TC-CONS-23 `/consultation/category/career` | Giả định "không tìm thấy loại" | Tìm thấy loại CAREER: SQL Server so sánh chuỗi không phân biệt hoa thường | Sửa kết quả mong đợi theo thực tế. Đây là hành vi chấp nhận được, không phải lỗi |
| TC-BOOK-28 ngày sai định dạng | "Lỗi tại ô ngày" (không có câu thông báo) | "Ngày mong muốn không hợp lệ" | Ghi rõ câu thông báo để test tự động so sánh được |
| TC-HOME-04 tiếng Anh | "Hiển thị tiếng Anh" (không kiểm chứng được) | – | Ghi điểm kiểm tra cụ thể: `<html lang="en">`, tiêu đề, menu |

**Bài học:** AI chỉ biết những gì có trong kho tri thức. Kho tri thức không nói về collation của SQL Server, nên AI phải giả định và giả định sai. Vì vậy kết quả mong đợi của AI phải được kiểm chứng.

## 2. Case v1 giữ nguyên kết quả mong đợi, chạy thử phát hiện lỗi thật

| Case | Kết quả mong đợi | Thực tế | Mã lỗi |
|---|---|---|---|
| TC-BOOK-05 `/booking/form?packageId=abc` | Không ra trang lỗi 400 | **HTTP 400** | BUG-01 |
| TC-BOOK-15 email `a@b` | Báo lỗi định dạng | Được chấp nhận | BUG-03 (cần xác nhận) |

Phần này cho thấy v1 có giá trị: AI suy luận từ quy tắc BR-08 (tham số sai kiểu không được ra lỗi 400) và đặt câu hỏi cho cả BookingController, nơi lập trình viên quên xử lý.

## 3. Thiếu sót của v1 (thêm 11 case mới)

| Case mới | Vì sao v1 bỏ sót |
|---|---|
| TC-CONS-35, 36 (`min=NaN`, `min=Infinity`) | AI chỉ nghĩ tới chữ (`abc`). Với `Double`, Java còn chấp nhận các giá trị đặc biệt `NaN` và `Infinity`. Chạy thử ra **HTTP 500** → BUG-02 |
| TC-CONS-37 (`min=&max=`) | Khi người dùng bấm "Lọc" mà để trống, form gửi chuỗi rỗng chứ không phải "không có tham số" |
| TC-CONS-38 (`keyword=_`) | v1 chỉ thử ký tự `%`, quên ký tự đại diện thứ hai của SQL `LIKE` |
| TC-BOOK-41 (mã gói `abc`) | Tham số sai kiểu trong form POST (khác với trên URL) |
| TC-BOOK-42 (file 8MB) | Có **hai** giới hạn: 5MB (Controller, trả lỗi ngay ô file) và 10MB (server, redirect). v1 chỉ kiểm hai đầu, bỏ vùng giữa |
| TC-BOOK-43 (họ tên 100 ký tự sau trim) | Kết hợp hai quy tắc BR-10 và BR-23 → mâu thuẫn chưa ai quyết (Q2) |
| TC-BOOK-44 (đặt trùng lịch) | Quy tắc nghiệp vụ còn thiếu trong tài liệu (Q1) |
| TC-BOOK-45 (ô ngày `min=today`) | BR-26 chưa có case nào kiểm |
| TC-SYS-03 (định dạng JSON) | Kiểm tra hợp đồng JSON cho công cụ giám sát |
| TC-ADV-05 (`<html lang>`) | Phát hiện khi chạy TC-ADV-04 → BUG-04 |

## 4. Sửa cấu trúc để tự động hóa ở Y3

- **Tách 5 case gộp** (TC-BOOK-21, 30, 31, 36, 37) thành 12 case. Mỗi case một dữ liệu vào, để test báo Pass/Fail riêng.
- **TC-SYS-02**: v1 bảo dừng SQL Server thật, làm hỏng mọi test khác đang chạy. Đổi sang giả lập DataSource lỗi.
- **TC-BOOK-07**: thêm tiền điều kiện "DB vừa nạp lại (8 lịch)", nếu không thì không thể kiểm "DB có 9 lịch".
- Thêm cột **Nhóm** (12 case Smoke, phục vụ Y5 "chạy group smoke"), cột **Test JUnit đã có**, cột **Kết quả kiểm chứng**.

## 5. Sửa Test Plan

| Mục | v1 (AI) | v2 |
|---|---|---|
| Môi trường | "JDK 17+" | JDK 19 (đã kiểm chứng; JDK 26 chưa hỗ trợ Lombok), cổng 9000, `MSSQL$SQLEXPRESS` |
| Tiêu chí kết thúc | Không có số đo | Thêm: 100% case Smoke Pass, mọi lỗi Fail có mã BUG và hướng xử lý |
| Rủi ro | 3 rủi ro | Thêm: mật khẩu DB đang ghi cứng trong `application.properties` (ảnh hưởng Y5), CI không có SQL Server |
| Kết quả đợt 1 | – | Thêm bảng kết quả kiểm chứng T3 |
