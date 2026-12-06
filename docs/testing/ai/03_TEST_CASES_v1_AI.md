# Test Case v1 – bản AI sinh (nguyên bản, chưa chỉnh sửa)

> Sinh bởi Claude Opus 5.5 từ prompt P2 (`01_PROMPTS.md`), ngữ cảnh KB01 + KB02 + KB03.
> Tiền điều kiện chung (TC chung): ứng dụng chạy tại `http://localhost:9000`, DB vừa nạp `database/database.sql`, ngôn ngữ tiếng Việt.

| ID | Phương thức | Kỹ thuật | Tiêu đề | Tiền điều kiện | Bước / Dữ liệu vào | Kết quả mong đợi | BR | Ưu tiên |
|---|---|---|---|---|---|---|---|---|
| TC-HOME-01 | HomeController.root | UC | Địa chỉ gốc chuyển về trang chủ | TC chung | GET `/` | HTTP 302, redirect `/home/index` | – | Trung bình |
| TC-HOME-02 | HomeController.index | UC | Trang chủ đưa đủ dữ liệu vào Model | TC chung | GET `/home/index` | HTTP 200, View `home/index`; `packageCount`=11, `consultantCount`=6, `bookingCount`=8, `categories` 4 phần tử | BR-28 | Cao |
| TC-HOME-03 | HomeController.index | EP | Gói nổi bật là gói đang hoạt động, đặt nhiều nhất | TC chung | GET `/home/index` | `featuredPackages` ≤ 4 phần tử, không có gói 9, phần tử đầu là gói 1 (được đặt 3 lần) | BR-28 | Trung bình |
| TC-HOME-04 | HomeController.index | EP | Trang chủ tiếng Anh | TC chung | GET `/home/index?lang=en` | HTTP 200, nội dung hiển thị tiếng Anh | BR-31 | Thấp |
| TC-HOME-05 | HomeController.about | UC | Trang giới thiệu | TC chung | GET `/home/about` | HTTP 200, View `home/about`, có layout chung | BR-30 | Thấp |
| TC-HOME-06 | HomeController.help | UC | Trang trợ giúp | TC chung | GET `/home/help` | HTTP 200, View `home/help`, có layout chung | BR-30 | Thấp |
| TC-CONS-01 | ConsultationController.list | EP | Danh sách hiện tất cả gói | TC chung | GET `/consultation/list` | HTTP 200, View `consultation/list`, `mode`=all, `packages` 12 phần tử, `categories` 4 | BR-01 | Cao |
| TC-CONS-02 | ConsultationController.list | EP | Thứ tự: gói hoạt động trước, mới nhất trước | TC chung | GET `/consultation/list` | Phần tử đầu là gói 12 (mới nhất), phần tử cuối là gói 9 (tạm ngừng) | BR-02 | Trung bình |
| TC-CONS-03 | ConsultationController.list | EP | Gói tạm ngừng có nhãn, không có nút đặt lịch | TC chung | GET `/consultation/list`, xem thẻ gói 9 | Thẻ gói 9 có nhãn "Tạm ngừng", không có link `/booking/form?packageId=9` | BR-01 | Trung bình |
| TC-CONS-04 | ConsultationController.detail | EP | Chi tiết gói hợp lệ có gói cùng loại | TC chung | GET `/consultation/detail/1` | HTTP 200, `pkg.id`=1, `related` = gói 2, 3 (không có gói 1) | BR-03 | Cao |
| TC-CONS-05 | ConsultationController.detail | EP | Chi tiết gói tạm ngừng | TC chung | GET `/consultation/detail/9` | HTTP 200, có thông báo "đang tạm ngừng nhận lịch", không có nút "Đặt lịch gói này" | BR-01, BR-03 | Trung bình |
| TC-CONS-06 | ConsultationController.detail | EP | Gói không tồn tại | TC chung | GET `/consultation/detail/999` | HTTP 404, View `consultation/detail`, thông báo "Không có gói tư vấn nào có mã 999" | BR-04 | Cao |
| TC-CONS-07 | ConsultationController.detail | BVA | Mã gói = 0 (ngay dưới mã nhỏ nhất) | TC chung | GET `/consultation/detail/0` | HTTP 404 + thông báo không có gói | BR-04 | Thấp |
| TC-CONS-08 | ConsultationController.detail | EG | Mã gói âm | TC chung | GET `/consultation/detail/-1` | HTTP 404 + thông báo không có gói | BR-04 | Thấp |
| TC-CONS-09 | ConsultationController.detail | EG | Mã gói không phải số | TC chung | GET `/consultation/detail/abc` | Redirect `/consultation/list`, hiện thông báo "Giá trị tìm kiếm không hợp lệ" | BR-08 | Cao |
| TC-CONS-10 | ConsultationController.detail | BVA | Mã gói vượt giới hạn Integer | TC chung | GET `/consultation/detail/2147483648` | Redirect `/consultation/list` + thông báo tham số không hợp lệ | BR-08 | Thấp |
| TC-CONS-11 | ConsultationController.search | EP | Tìm theo từ khóa, không phân biệt hoa thường | TC chung | GET `/consultation/search?keyword=cv` | `mode`=search, `packages` 1 phần tử: gói 8 "CV & LinkedIn nổi bật" | BR-05 | Cao |
| TC-CONS-12 | ConsultationController.search | EP | Từ khóa có khoảng trắng hai đầu | TC chung | `keyword=  CV  ` | Kết quả như TC-CONS-11; `keyword` trong Model = "CV" | BR-05 | Trung bình |
| TC-CONS-13 | ConsultationController.search | EP | Từ khóa tiếng Việt có dấu | TC chung | `keyword=học` | 3 gói: 4, 5, 6 | BR-05 | Trung bình |
| TC-CONS-14 | ConsultationController.search | BVA | Từ khóa rỗng | TC chung | `keyword=` | 12 gói | BR-05 | Trung bình |
| TC-CONS-15 | ConsultationController.search | EP | Không truyền tham số keyword | TC chung | GET `/consultation/search` | 12 gói, `keyword`="" | BR-05 | Trung bình |
| TC-CONS-16 | ConsultationController.search | EP | Từ khóa chỉ có khoảng trắng | TC chung | `keyword=%20%20%20` | 12 gói | BR-05 | Thấp |
| TC-CONS-17 | ConsultationController.search | EP | Không có kết quả | TC chung | `keyword=xyzabc` | 0 gói, hiện thông báo rỗng + link "Xem tất cả gói tư vấn" | BR-09 | Cao |
| TC-CONS-18 | ConsultationController.search | EG | Ký tự đại diện SQL | TC chung | `keyword=%25` (ký tự `%`) | 0 gói (ký tự `%` được hiểu theo nghĩa đen, không phải "tất cả") | BR-05 | Trung bình |
| TC-CONS-19 | ConsultationController.search | EG | XSS qua từ khóa | TC chung | `keyword=<script>alert(1)</script>` | Không chạy script; từ khóa hiển thị dạng văn bản đã escape | BR-05 | Cao |
| TC-CONS-20 | ConsultationController.category | EP | Lọc theo loại hợp lệ | TC chung | GET `/consultation/category/CAREER` | `mode`=category, 3 gói (1, 2, 3), `selectedCategory.name` = "Định hướng nghề nghiệp" | BR-06 | Cao |
| TC-CONS-21 | ConsultationController.category | EP | Loại có gói tạm ngừng | TC chung | GET `/consultation/category/SKILL` | 3 gói (7, 8, 9), gói 9 có nhãn tạm ngừng | BR-01, BR-06 | Trung bình |
| TC-CONS-22 | ConsultationController.category | EP | Loại không tồn tại | TC chung | GET `/consultation/category/XYZ` | 0 gói, `selectedCategory` = null, thông báo "Không tìm thấy loại tư vấn “XYZ”" | BR-06 | Cao |
| TC-CONS-23 | ConsultationController.category | EG | Mã loại viết thường | TC chung | GET `/consultation/category/career` | Cần làm rõ: mã loại có phân biệt hoa thường không. Giả định: không tìm thấy loại | BR-06 | Thấp |
| TC-CONS-24 | ConsultationController.searchPrice | EP | Lọc đủ min và max | TC chung | `min=300000&max=500000` | 7 gói (8, 2, 7, 9, 10, 1, 3), `min`=300000, `max`=500000 | BR-07 | Cao |
| TC-CONS-25 | ConsultationController.searchPrice | DT | Chỉ có min | TC chung | `min=600000` | 3 gói (4, 5, 12), `max` = null | BR-07 | Trung bình |
| TC-CONS-26 | ConsultationController.searchPrice | DT | Chỉ có max | TC chung | `max=280000` | 2 gói (6, 11), `min` = null | BR-07 | Trung bình |
| TC-CONS-27 | ConsultationController.searchPrice | DT | Không có min, không có max | TC chung | GET `/consultation/search-price` | 12 gói | BR-07 | Trung bình |
| TC-CONS-28 | ConsultationController.searchPrice | DT | min > max tự đổi chỗ | TC chung | `min=500000&max=300000` | Kết quả như TC-CONS-24 (7 gói) | BR-07 | Cao |
| TC-CONS-29 | ConsultationController.searchPrice | BVA | min = max = giá một gói | TC chung | `min=450000&max=450000` | 1 gói (gói 1) – biên được tính bao gồm | BR-07 | Trung bình |
| TC-CONS-30 | ConsultationController.searchPrice | BVA | Trên giá cao nhất | TC chung | `min=900001` | 0 gói + thông báo rỗng | BR-07, BR-09 | Thấp |
| TC-CONS-31 | ConsultationController.searchPrice | EG | Giá không phải số | TC chung | `min=abc` | Redirect `/consultation/list` + thông báo "Giá trị tìm kiếm không hợp lệ" | BR-08 | Cao |
| TC-CONS-32 | ConsultationController.searchPrice | EG | Giá âm | TC chung | `min=-100&max=260000` | 1 gói (gói 6) | BR-07 | Thấp |
| TC-CONS-33 | ConsultationController.searchPrice | EG | Giá số thập phân | TC chung | `min=300000.5&max=500000` | 6 gói (không có gói 8 giá 300.000); ô min hiển thị 300000 | BR-07 | Thấp |
| TC-CONS-34 | ConsultationController.handleInvalidParam | ST | Thông báo lỗi tham số chỉ hiện 1 lần | TC chung | GET `/consultation/search-price?min=abc` → theo redirect → F5 | Lần đầu có thông báo; sau F5 thông báo biến mất | BR-08 | Trung bình |
| TC-BOOK-01 | BookingController.form | UC | Mở form trống | TC chung | GET `/booking/form` | HTTP 200, View `booking/form`; ngày mặc định = ngày mai; `packages` 11 gói (không có gói 9); `consultants` 6; `timeSlots` 7 | BR-25, BR-26 | Cao |
| TC-BOOK-02 | BookingController.form | EP | Mở form từ gói đang hoạt động | TC chung | GET `/booking/form?packageId=1` | Gói 1 và chuyên viên 1 được chọn sẵn | BR-25 | Cao |
| TC-BOOK-03 | BookingController.form | EP | Mở form từ gói tạm ngừng | TC chung | GET `/booking/form?packageId=9` | Form trống, không chọn sẵn gói | BR-25 | Trung bình |
| TC-BOOK-04 | BookingController.form | EP | Mở form với gói không tồn tại | TC chung | GET `/booking/form?packageId=999` | Form trống, không lỗi | BR-25 | Trung bình |
| TC-BOOK-05 | BookingController.form | EG | packageId không phải số | TC chung | GET `/booking/form?packageId=abc` | Form trống (bỏ qua tham số sai), không ra trang lỗi | BR-25 | Trung bình |
| TC-BOOK-06 | BookingController.saveByGet | UC | Truy cập GET /booking/save | TC chung | GET `/booking/save` | Redirect `/booking/form` | – | Thấp |
| TC-BOOK-07 | BookingController.save | UC | Đặt lịch hợp lệ không kèm file | TC chung | fullName "Nguyễn Văn A", email "a@gmail.com", phone "0901234567", gói 1, chuyên viên 1, ngày mai, "09:00-10:00" | Redirect `/booking/list`; thông báo thành công có mã lịch; DB có 9 lịch; lịch mới: status NEW, giá 450000, Paid = false, Attachment = NULL | BR-20, BR-21 | Cao |
| TC-BOOK-08 | BookingController.save | UC | Đặt lịch hợp lệ kèm file PDF | TC chung | Như TC-BOOK-07 + file `cv.pdf` 100KB | Lưu thành công; `Attachment` = `<uuid>_cv.pdf`, file tồn tại trong `uploads/` | BR-18, BR-22 | Cao |
| TC-BOOK-09 | BookingController.save | EP | Gửi form trống | TC chung | POST không nhập gì | Trả lại form; lỗi ở 7 trường bắt buộc; tóm tắt "Vui lòng kiểm tra lại 7 thông tin"; DB không đổi | BR-10..BR-16, BR-19 | Cao |
| TC-BOOK-10 | BookingController.save | ST | Có lỗi thì giữ dữ liệu đã nhập | TC chung | Dữ liệu hợp lệ nhưng phone = "123" | Trả lại form, ô họ tên/email giữ nguyên giá trị đã nhập; chỉ báo lỗi phone | BR-19 | Cao |
| TC-BOOK-11 | BookingController.save | EP | Họ tên chỉ có khoảng trắng | Các trường khác hợp lệ | fullName = "   " | Lỗi "Vui lòng nhập họ tên" | BR-10 | Trung bình |
| TC-BOOK-12 | BookingController.save | BVA | Họ tên 100 ký tự | Các trường khác hợp lệ | fullName dài 100 | Lưu thành công | BR-10 | Trung bình |
| TC-BOOK-13 | BookingController.save | BVA | Họ tên 101 ký tự | Các trường khác hợp lệ | fullName dài 101 | Lỗi "Họ tên tối đa 100 ký tự" | BR-10 | Trung bình |
| TC-BOOK-14 | BookingController.save | EP | Email sai định dạng | Các trường khác hợp lệ | email = "abc" | Lỗi "Email không đúng định dạng" | BR-11 | Cao |
| TC-BOOK-15 | BookingController.save | EG | Email thiếu tên miền cấp cao | Các trường khác hợp lệ | email = "a@b" | Lỗi "Email không đúng định dạng" | BR-11 | Thấp |
| TC-BOOK-16 | BookingController.save | BVA | Email 101 ký tự | Các trường khác hợp lệ | email dài 101 (đúng định dạng) | Lỗi "Email tối đa 100 ký tự" | BR-11 | Thấp |
| TC-BOOK-17 | BookingController.save | BVA | SĐT 9 chữ số | Các trường khác hợp lệ | phone = "090123456" | Lỗi "Số điện thoại phải gồm 10-11 chữ số" | BR-12 | Cao |
| TC-BOOK-18 | BookingController.save | BVA | SĐT 10 chữ số | Các trường khác hợp lệ | phone = "0901234567" | Lưu thành công | BR-12 | Cao |
| TC-BOOK-19 | BookingController.save | BVA | SĐT 11 chữ số | Các trường khác hợp lệ | phone = "09012345678" | Lưu thành công | BR-12 | Trung bình |
| TC-BOOK-20 | BookingController.save | BVA | SĐT 12 chữ số | Các trường khác hợp lệ | phone = "090123456789" | Lỗi 10-11 chữ số | BR-12 | Trung bình |
| TC-BOOK-21 | BookingController.save | EP | SĐT có chữ / khoảng trắng / dấu + | Các trường khác hợp lệ | phone = "09012a4567", "090 123 4567", "+84901234567" | Cả 3 đều lỗi 10-11 chữ số | BR-12 | Trung bình |
| TC-BOOK-22 | BookingController.save | DT | Gói tạm ngừng | Các trường khác hợp lệ | consultationPackageId = 9 (sửa HTML) | Lỗi "Gói tư vấn không tồn tại hoặc đang tạm ngừng" | BR-13 | Cao |
| TC-BOOK-23 | BookingController.save | DT | Gói không tồn tại | Các trường khác hợp lệ | consultationPackageId = 999 | Lỗi gói không tồn tại | BR-13 | Cao |
| TC-BOOK-24 | BookingController.save | DT | Chuyên viên không tồn tại | Các trường khác hợp lệ | consultantId = 999 | Lỗi "Chuyên viên không tồn tại hoặc đang tạm ngừng" | BR-14 | Cao |
| TC-BOOK-25 | BookingController.save | DT | Chuyên viên không phụ trách gói | Các trường khác hợp lệ | gói 1 + chuyên viên 3 | Cần làm rõ. Theo BR-14 chỉ cần chuyên viên đang hoạt động → lưu thành công | BR-14 | Thấp |
| TC-BOOK-26 | BookingController.save | BVA | Ngày hôm qua | Các trường khác hợp lệ | preferredDate = hôm nay − 1 | Lỗi "Không được chọn ngày trong quá khứ" | BR-15 | Cao |
| TC-BOOK-27 | BookingController.save | BVA | Ngày hôm nay | Các trường khác hợp lệ | preferredDate = hôm nay | Lưu thành công | BR-15 | Cao |
| TC-BOOK-28 | BookingController.save | EG | Ngày sai định dạng | Các trường khác hợp lệ | preferredDate = "25/11/2026" | Lỗi tại ô ngày, không lưu | BR-15 | Trung bình |
| TC-BOOK-29 | BookingController.save | EP | Khung giờ ngoài danh sách | Các trường khác hợp lệ | preferredTime = "12:00-13:00" | Lỗi "Khung giờ không hợp lệ" | BR-16 | Cao |
| TC-BOOK-30 | BookingController.save | BVA | Khung giờ đầu và cuối danh sách | Các trường khác hợp lệ | "08:00-09:00"; "19:00-20:00" | Cả hai lưu thành công | BR-16 | Thấp |
| TC-BOOK-31 | BookingController.save | BVA | Ghi chú 255 / 256 ký tự | Các trường khác hợp lệ | note dài 255; note dài 256 | 255: lưu thành công; 256: lỗi "Ghi chú tối đa 255 ký tự" | BR-17 | Trung bình |
| TC-BOOK-32 | BookingController.save | EP | Ghi chú chỉ có khoảng trắng, dữ liệu có khoảng trắng hai đầu | Các trường khác hợp lệ | note = "   ", fullName = "  Nguyễn Văn A  " | Lưu thành công; Note = NULL; FullName = "Nguyễn Văn A" | BR-23 | Thấp |
| TC-BOOK-33 | BookingController.save | EP | File sai đuôi | Các trường khác hợp lệ | file `virus.exe` | Lỗi "Chỉ nhận file PDF, JPG, PNG, DOC, DOCX"; không lưu | BR-18 | Cao |
| TC-BOOK-34 | BookingController.save | EP | Đuôi file viết hoa | Các trường khác hợp lệ | file `CV.PDF` | Lưu thành công | BR-18 | Thấp |
| TC-BOOK-35 | BookingController.save | EP | File không có đuôi | Các trường khác hợp lệ | file `readme` | Lỗi định dạng file | BR-18 | Thấp |
| TC-BOOK-36 | BookingController.save | BVA | File đúng 5MB / 5MB + 1 byte | Các trường khác hợp lệ | file pdf 5.242.880 byte; 5.242.881 byte | 5MB: lưu thành công; 5MB+1: lỗi "File quá lớn, tối đa 5MB" | BR-18 | Cao |
| TC-BOOK-37 | BookingController.save | EG | Tên file có ký tự đặc biệt / path traversal | Các trường khác hợp lệ | file `../../evil.pdf`; file `Minh chứng.pdf` | File lưu trong `uploads/`, tên dạng `<uuid>_evil.pdf`, `<uuid>_Minh_ch_ng.pdf` | BR-22 | Cao |
| TC-BOOK-38 | BookingController.save | ST | F5 sau khi đặt lịch không tạo lịch trùng | Vừa làm TC-BOOK-07 | Trên `/booking/list` nhấn F5 | Số lịch không tăng; thông báo thành công không còn | BR-21 | Cao |
| TC-BOOK-39 | BookingController.list | EP | Danh sách lịch đặt | TC chung | GET `/booking/list` | HTTP 200, View `booking/list`, 8 lịch, lịch đầu tiên là lịch 8 (đặt hôm nay); lịch 7 hiện "Khách" | BR-27 | Trung bình |
| TC-BOOK-40 | GlobalExceptionHandler.handleMaxUploadSize | BVA | Upload vượt 10MB | Các trường khác hợp lệ | file pdf 11MB | Redirect `/booking/form`, thông báo "File quá lớn, tối đa 5MB"; không lưu | BR-24 | Cao |
| TC-SYS-01 | SystemController.status | EP | Trạng thái khi DB hoạt động | TC chung | GET `/system/status` | HTTP 200, Content-Type JSON; `status`=UP, `database`=UP, `data.activePackages`=11, `data.activeConsultants`=6, `data.bookings`=8 | BR-29 | Cao |
| TC-SYS-02 | SystemController.status | EP | Trạng thái khi DB lỗi | Dừng SQL Server (hoặc DataSource lỗi) | GET `/system/status` | HTTP 503, `status`=DOWN, `database`=DOWN, không có `data` | BR-29 | Cao |
| TC-PAGE-01 | AuthController.login | UC | Trang đăng nhập (khung) | TC chung | GET `/auth/login` | HTTP 200, View `auth/login`, có layout chung | BR-30 | Thấp |
| TC-PAGE-02 | AccountController.profile | UC | Trang tài khoản (khung) | TC chung | GET `/account/profile` | HTTP 200, View `account/profile` | BR-30 | Thấp |
| TC-PAGE-03 | CartController.index | UC | Trang giỏ đặt lịch (khung) | TC chung | GET `/cart/index` | HTTP 200, View `cart/index` | BR-30 | Thấp |
| TC-PAGE-04 | AdminController.index | EP | Trang quản trị số liệu từ DB | TC chung | GET `/admin/index` | `categoryCount`=4, `packageCount`=12, `activePackageCount`=11, `consultantCount`=6, `bookingCount`=8, `modules` 6 phần tử | BR-32 | Trung bình |
| TC-ADV-01 | GlobalModelAdvice.addLayoutAttributes | EP | currentPath tô màu menu | TC chung | GET `/consultation/list` | Model `currentPath` = "/consultation/list"; menu "Gói tư vấn" có class active | BR-30 | Thấp |
| TC-ADV-02 | GlobalModelAdvice.addLayoutAttributes | EP | Link đổi ngôn ngữ giữ tham số | TC chung | GET `/consultation/search?keyword=cv` | `langUrlEn` = "/consultation/search?keyword=cv&lang=en" | BR-31 | Trung bình |
| TC-ADV-03 | GlobalModelAdvice.addLayoutAttributes | ST | Ngôn ngữ được ghi nhớ | TC chung | GET `/home/index?lang=en`, rồi GET `/home/about` (không có lang) | Trang thứ hai vẫn tiếng Anh | BR-31 | Trung bình |
| TC-ADV-04 | GlobalModelAdvice.addLayoutAttributes | EG | Ngôn ngữ không hỗ trợ | TC chung | GET `/home/index?lang=fr` | Cần làm rõ. Giả định: hiển thị tiếng Việt (mặc định) | BR-31 | Thấp |
