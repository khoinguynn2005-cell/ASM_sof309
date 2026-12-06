# KB03 – Dữ liệu mẫu dùng làm dữ liệu test (tri thức RAG cho Gen AI)

Nạp bằng `database/database.sql` (chạy lại script là quay về đúng dữ liệu này). Ngày tính theo ngày chạy script.

## Loại tư vấn (ConsultationCategories)

| Id | Tên |
|---|---|
| CAREER | Định hướng nghề nghiệp |
| STUDY | Học tập & du học |
| SKILL | Kỹ năng sự nghiệp |
| PERSONAL | Phát triển bản thân |

## Gói tư vấn (ConsultationPackages) – 12 gói, 11 đang hoạt động

| Id | Tên | Giá (₫) | Loại | Chuyên viên | Active |
|---|---|---|---|---|---|
| 1 | La bàn sự nghiệp của bạn | 450.000 | CAREER | 1 | 1 |
| 2 | Chọn ngành đúng ngay từ đầu | 350.000 | CAREER | 1 | 1 |
| 3 | Lộ trình nghề IT cho sinh viên | 500.000 | CAREER | 6 | 1 |
| 4 | Chinh phục học bổng mơ ước | 600.000 | STUDY | 2 | 1 |
| 5 | Du học Úc - Canada từ A đến Z | 750.000 | STUDY | 2 | 1 |
| 6 | Kế hoạch học tập hiệu quả | 250.000 | STUDY | 5 | 1 |
| 7 | Phỏng vấn tự tin, ghi điểm | 350.000 | SKILL | 4 | 1 |
| 8 | CV & LinkedIn nổi bật | 300.000 | SKILL | 5 | 1 |
| 9 | Kỹ năng thuyết trình chuyên nghiệp | 400.000 | SKILL | 4 | **0 (tạm ngừng)** |
| 10 | Thấu hiểu mình, vững bước đi | 400.000 | PERSONAL | 3 | 1 |
| 11 | Quản lý áp lực mùa thi | 280.000 | PERSONAL | 3 | 1 |
| 12 | Xây dựng thói quen tích cực | 900.000 | PERSONAL | 3 | 1 |

Giá thấp nhất 250.000, cao nhất 900.000.

## Chuyên viên (Consultants) – Id 1..6, tất cả đang hoạt động

1 Nguyễn Anh Tuấn · 2 Trần Hà Nguyên · 3 Phạm Minh Quân · 4 Lê Phương Linh · 5 Võ Thanh Hằng · 6 Đặng Quốc Bảo

## Lịch đặt (Bookings) – 8 lịch, 12 dòng chi tiết

Trạng thái có: NEW, CONFIRMED, DONE, CANCELLED. Lịch 7 là khách chưa có tài khoản (Username = NULL).

## Tài khoản (Accounts) – chỉ dùng ở GĐ2

admin (ADMIN), tuan, nguyen (CONSULTANT), minhlinh, khoa, mai (STUDENT), locked (bị khóa). Mật khẩu mẫu: `123456`.

---

## Cập nhật GĐ2 (03/12/2026)

### Tài khoản – mật khẩu mẫu đều là `123456` (lưu BCrypt)

| Username | Vai trò | Active | Ghi chú |
|---|---|---|---|
| admin | ADMIN | 1 | |
| tuan | CONSULTANT | 1 | gắn chuyên viên #1 Nguyễn Anh Tuấn |
| nguyen | CONSULTANT | 1 | gắn chuyên viên #2 Trần Hà Nguyên |
| minhlinh | STUDENT | 1 | lịch #1 (DONE), #3 (CONFIRMED, buổi hôm nay+3), #8 (NEW, buổi hôm nay+14) |
| khoa | STUDENT | 1 | lịch #2 (DONE), #5 (CONFIRMED, buổi hôm nay+5) |
| mai | STUDENT | 1 | lịch #4 (CANCELLED), #6 (NEW) |
| locked | STUDENT | **0** | bị khóa |

### Chi tiết lịch đặt (BookingDetails) – ngày tính từ hôm nay (H)

| Lịch | Người đặt | Trạng thái | Buổi: gói / chuyên viên / ngày / giờ / giá / đã trả |
|---|---|---|---|
| 1 | minhlinh | DONE | gói 1 / CV1 / H−38 / 09:00-10:00 / 450.000 / có · gói 10 / CV3 / H−36 / 14:00-15:00 / 400.000 / có |
| 2 | khoa | DONE | gói 4 / CV2 / H−27 / 10:00-11:00 / 600.000 / có |
| 3 | minhlinh | CONFIRMED | gói 7 / CV4 / H+3 / 15:00-16:00 / 350.000 / có · gói 8 / CV5 / H+3 / 16:00-17:00 / 300.000 / chưa |
| 4 | mai | CANCELLED | gói 2 / CV1 / H−12 / 08:00-09:00 / 350.000 / chưa |
| 5 | khoa | CONFIRMED | gói 1 / CV1 / H+5 / 09:00-10:00 / 450.000 / có |
| 6 | mai | NEW | gói 5 / CV2 / H+7 / 10:00-11:00 / 750.000 / chưa · gói 11 / CV3 / H+8 / 14:00-15:00 / 280.000 / chưa |
| 7 | (khách) | NEW | gói 7 / CV4 / H+10 / 19:00-20:00 / 350.000 / chưa |
| 8 | minhlinh | NEW | gói 1 / CV1 / H+14 / 09:00-10:00 / 450.000 / chưa · gói 6 / CV5 / H+14 / 10:00-11:00 / 250.000 / chưa |
