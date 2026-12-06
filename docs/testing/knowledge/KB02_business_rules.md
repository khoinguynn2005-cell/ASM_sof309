# KB02 – Business rules (tri thức RAG cho Gen AI)

Mỗi quy tắc có mã `BR-xx` để test case tham chiếu (cột "Quy tắc").

## A. Gói tư vấn (ConsultationController)

| Mã | Quy tắc |
|---|---|
| BR-01 | Danh sách gói hiện **tất cả** gói, kể cả gói tạm ngừng (`Active = 0`). Gói tạm ngừng có nhãn "Tạm ngừng", không có nút đặt lịch. |
| BR-02 | Thứ tự danh sách: gói đang hoạt động trước, rồi gói mới nhất (`CreatedDate` giảm dần), rồi `Id` tăng dần. |
| BR-03 | Chi tiết gói: hiện tên, giá, thời lượng, mô tả, chuyên viên phụ trách và tối đa **4 gói cùng loại** đang hoạt động (không gồm chính gói đang xem). |
| BR-04 | Chi tiết gói không tồn tại: vẫn hiện trang chi tiết kèm thông báo "Không có gói tư vấn nào có mã {id}", mã HTTP **404**. |
| BR-05 | Tìm theo từ khóa: tên gói **chứa** từ khóa, không phân biệt hoa thường, từ khóa được trim. Từ khóa rỗng hoặc chỉ có khoảng trắng → trả về tất cả gói. |
| BR-06 | Lọc theo loại: mã loại trên URL. Loại không tồn tại → danh sách rỗng và thông báo "Không tìm thấy loại tư vấn". |
| BR-07 | Lọc theo giá: `min`, `max` đều không bắt buộc. Thiếu `min` → từ 0; thiếu `max` → không giới hạn. Nhập ngược (`min > max`) → hệ thống tự đổi chỗ. Khoảng giá tính **bao gồm** hai đầu. |
| BR-08 | Tham số URL sai kiểu (vd `min=abc`, `/detail/abc`) không được ra trang lỗi 400: quay về `/consultation/list` kèm thông báo "Giá trị tìm kiếm không hợp lệ...". |
| BR-09 | Không có kết quả → hiện thông báo rỗng, gợi ý từ khóa khác / xem tất cả. |

## B. Đặt lịch (BookingController) – trường của form

| Mã | Trường | Bắt buộc | Ràng buộc | Thông báo lỗi (vi) |
|---|---|---|---|---|
| BR-10 | fullName (Họ tên) | Có | Không rỗng / không chỉ khoảng trắng; tối đa **100** ký tự | "Vui lòng nhập họ tên" / "Họ tên tối đa 100 ký tự" |
| BR-11 | email | Có | Đúng định dạng email; tối đa **100** ký tự | "Vui lòng nhập email" / "Email không đúng định dạng" / "Email tối đa 100 ký tự" |
| BR-12 | phone (SĐT) | Có | Chỉ gồm chữ số, dài **10 hoặc 11** ký tự | "Vui lòng nhập số điện thoại" / "Số điện thoại phải gồm 10-11 chữ số" |
| BR-13 | consultationPackageId | Có | Gói phải **tồn tại** và **đang hoạt động** | "Vui lòng chọn gói tư vấn" / "Gói tư vấn không tồn tại hoặc đang tạm ngừng" |
| BR-14 | consultantId | Có | Chuyên viên phải tồn tại và đang hoạt động | "Vui lòng chọn chuyên viên" / "Chuyên viên không tồn tại hoặc đang tạm ngừng" |
| BR-15 | preferredDate (Ngày mong muốn) | Có | Định dạng `yyyy-MM-dd`; **hôm nay hoặc tương lai** | "Vui lòng chọn ngày mong muốn" / "Không được chọn ngày trong quá khứ" |
| BR-16 | preferredTime (Khung giờ) | Có | Thuộc 7 khung: `08:00-09:00, 09:00-10:00, 10:00-11:00, 14:00-15:00, 15:00-16:00, 16:00-17:00, 19:00-20:00` | "Vui lòng chọn khung giờ" / "Khung giờ không hợp lệ" |
| BR-17 | note (Ghi chú) | Không | Tối đa **255** ký tự | "Ghi chú tối đa 255 ký tự" |
| BR-18 | attachment (File minh chứng) | Không | Đuôi `pdf, jpg, jpeg, png, doc, docx` (không phân biệt hoa thường); tối đa **5MB** | "Chỉ nhận file PDF, JPG, PNG, DOC, DOCX" / "File quá lớn, tối đa 5MB" |

## C. Đặt lịch – luồng xử lý

| Mã | Quy tắc |
|---|---|
| BR-19 | Form có lỗi → hiện lại form, **giữ nguyên dữ liệu đã nhập**, lỗi hiện ngay dưới từng ô và một khung tóm tắt "Vui lòng kiểm tra lại {n} thông tin chưa hợp lệ". Không lưu gì vào DB. |
| BR-20 | Form hợp lệ → tạo 1 `Booking` (trạng thái `NEW`, ngày đặt = hôm nay, chưa gắn tài khoản) + 1 `BookingDetail` (giá = giá gói **tại thời điểm đặt**, `Paid = false`). Hai bản ghi lưu trong cùng một transaction. |
| BR-21 | Sau khi lưu: **Post-Redirect-Get** → chuyển sang `/booking/list` và hiện thông báo thành công một lần (flash): "Đặt lịch thành công! Mã lịch của bạn là #{id}...". F5 trang danh sách **không** tạo thêm lịch. |
| BR-22 | File upload được lưu với tên `<UUID>_<tên-đã-làm-sạch>` (ký tự ngoài `A-Za-z0-9._-` đổi thành `_`) trong thư mục `uploads/`; không thể ghi ra ngoài thư mục này. Không upload thì cột `Attachment` = NULL. |
| BR-23 | Ghi chú chỉ có khoảng trắng → lưu NULL. Họ tên, email, SĐT được trim trước khi lưu. |
| BR-24 | Request upload lớn hơn **10MB** (giới hạn của server) → quay về form đặt lịch kèm thông báo vượt dung lượng. |
| BR-25 | Mở form từ nút "Đặt lịch gói này" (`?packageId=`): chọn sẵn gói và chuyên viên phụ trách gói đó, **chỉ khi** gói đang hoạt động. Gói tạm ngừng hoặc không tồn tại → form trống. Ngày mặc định là ngày mai. |
| BR-26 | Ô chọn gói / chuyên viên chỉ liệt kê gói, chuyên viên **đang hoạt động**. Ô ngày không cho chọn trước hôm nay (`min = today`). |
| BR-27 | Danh sách lịch đặt: tất cả lịch, mới nhất trước (GĐ1 chưa lọc theo người dùng). |

## D. Trang chủ, hệ thống, trang khung

| Mã | Quy tắc |
|---|---|
| BR-28 | Trang chủ: tối đa 4 gói nổi bật (đang hoạt động, được đặt nhiều nhất), 4 chuyên viên tiêu biểu, các loại tư vấn, tổng số gói đang hoạt động, tổng lượt đặt, số chuyên viên. Số liệu lấy từ DB, không viết cứng. |
| BR-29 | `/system/status` trả JSON: DB kết nối được → `status=UP`, `database=UP`, có `data`; DB lỗi → HTTP 503, `status=DOWN`, không có `data`. |
| BR-30 | Mọi trang dùng chung layout (header, menu, footer); menu đang chọn được tô màu theo `currentPath`. |
| BR-31 | Đổi ngôn ngữ giữ nguyên trang và tham số tìm kiếm hiện tại (chỉ thay `lang`). |
| BR-32 | Trang quản trị GĐ1: chỉ hiện số liệu tổng quan từ DB và 6 module sẽ làm ở GĐ2 (category, package, consultant, account, booking, report). |

---

# CẬP NHẬT GIAI ĐOẠN 2 (03/12/2026)

## E. Quy tắc GĐ1 bị thay đổi ở GĐ2

| Mã | Thay đổi |
|---|---|
| BR-01 / BR-02 | Danh sách gói **phân trang 6 gói / trang** (Model `page.totalElements` = tổng số gói). Thứ tự mặc định vẫn như BR-02. |
| BR-05..BR-07 | Mọi URL danh sách nhận thêm `sort` (`newest`, `price_asc`, `price_desc`, `name`, `popular`) và `page` (bắt đầu từ 1). |
| BR-08 | Thêm: giá `NaN`, `Infinity`, số âm cũng coi là tham số không hợp lệ → redirect `/consultation/list` + thông báo. Mã sai kiểu ở URL ngoài ConsultationController (vd `/booking/detail/abc`) → redirect `/home/index` + thông báo "Đường dẫn có tham số không hợp lệ". |
| BR-11 | Email phải có tên miền dạng `x.yy` (vd `a@b` **không hợp lệ**). Áp dụng cho mọi form có email. |
| BR-13..BR-16, BR-20 | Form đặt nhanh `/booking/form` **bắt buộc đăng nhập STUDENT**; họ tên + email điền sẵn từ tài khoản; lịch tạo ra **gắn với tài khoản** người đặt. |
| BR-22 | File minh chứng lưu trong `uploads/attachments/`; chỉ tải qua `/booking/attachment/{id}` (người được xem lịch). |
| BR-25 | `?packageId` không phải số (vd `abc`) → form trống, không lỗi 400. |
| BR-27 | Danh sách lịch lọc theo vai trò (BR-43). |
| BR-31 | Thẻ `<html lang>` chỉ nhận `vi` hoặc `en`; `?lang=fr` → hiển thị tiếng Việt và `lang="vi"`. |
| BR-32 | Trang quản trị: số liệu tổng quan + 6 lối tắt tới module + bảng "Lịch mới cần xác nhận". |

## F. Tài khoản (ACCOUNT-01)

| Mã | Quy tắc |
|---|---|
| BR-33 | Đăng nhập: sai username **hoặc** sai mật khẩu → cùng một thông báo "Tên đăng nhập hoặc mật khẩu không đúng." (không lộ username nào tồn tại). Bỏ trống ô → lỗi dưới ô. |
| BR-34 | Tài khoản `Active = 0` đúng mật khẩu → "Tài khoản đã bị khóa, vui lòng liên hệ quản trị viên.", không đăng nhập. |
| BR-35 | Đăng nhập thành công: đổi mã session (chống session fixation), giữ dữ liệu session (giỏ), quay lại URL GET đã bị chặn trước đó; không có thì về trang theo vai trò. Chỉ quay lại đường dẫn nội bộ bắt đầu bằng `/`. |
| BR-36 | Đăng ký: username 4–50 ký tự `[A-Za-z0-9_]`, không trùng; mật khẩu 6–50 ký tự; nhập lại mật khẩu phải khớp; họ tên ≤ 100; email đúng định dạng (BR-11), ≤ 100, không trùng. Tài khoản mới luôn là STUDENT, đang hoạt động. |
| BR-37 | Mật khẩu lưu dạng **BCrypt** (`$2a$...`), không bao giờ hiện trên giao diện. |
| BR-38 | Hồ sơ: sửa họ tên, email (email không trùng tài khoản khác); username, vai trò chỉ xem. |
| BR-39 | Đổi mật khẩu: mật khẩu hiện tại phải đúng; mật khẩu mới 6–50 ký tự, khác mật khẩu hiện tại, nhập lại khớp. |
| BR-40 | Quên mật khẩu: username + email (không phân biệt hoa thường) khớp và tài khoản đang hoạt động → tạo mật khẩu tạm 8 ký tự, hiện **một lần**. Không khớp hoặc bị khóa → "Tên đăng nhập và email không khớp, hoặc tài khoản đang bị khóa." |
| BR-41 | Đăng xuất: hủy session (mất cả giỏ), về trang chủ với thông báo "Bạn đã đăng xuất." |

## G. Giỏ đặt lịch & đặt lịch (CART-01, BOOKING-01)

| Mã | Quy tắc |
|---|---|
| BR-42 | Giỏ lưu theo **session** (mỗi người một giỏ). Chỉ thêm được gói đang hoạt động; mỗi gói chỉ 1 lần (thêm lần 2 → "đã có trong giỏ"). Khi thêm: chuyên viên = chuyên viên phụ trách gói (nếu đang hoạt động), ngày = ngày mai, khung giờ để trống. |
| BR-43 | Xem lịch theo vai trò: STUDENT chỉ lịch của mình; CONSULTANT lịch có ít nhất 1 buổi của chuyên viên gắn với tài khoản mình; ADMIN tất cả. Xem chi tiết lịch không được phép → HTTP 404. |
| BR-44 | Checkout: giỏ rỗng → về `/cart/index` + "cart.empty". Kiểm tra lại từng buổi (gói đang hoạt động, chuyên viên đang hoạt động, ngày ≥ hôm nay, khung giờ thuộc 7 khung). Có lỗi → không cho xác nhận. |
| BR-45 | **Không đặt trùng**: một chuyên viên + ngày + khung giờ chỉ có 1 buổi thuộc lịch chưa hủy (kể cả 2 gói trong cùng giỏ). Thông báo: "Chuyên viên đã có lịch vào ngày và khung giờ này, vui lòng chọn giờ khác". |
| BR-46 | Checkout thành công: 1 Booking (NEW, gắn tài khoản) + N BookingDetail (giá đọc lại từ DB), **xóa giỏ**, redirect `/booking/detail/{id}` + "Đặt lịch thành công! Mã lịch của bạn là #{id}." |
| BR-47 | Hủy lịch: chỉ chủ lịch (STUDENT), lịch đang NEW hoặc CONFIRMED và buổi sớm nhất **sau hôm nay**. Lịch của người khác → "Không tìm thấy lịch đặt." |
| BR-48 | Gói đã từng đặt: gom theo gói, đếm số buổi, ngày buổi gần nhất; không tính lịch đã hủy. |
| BR-49 | Lịch tư vấn: CONSULTANT chỉ thấy buổi của mình; ADMIN thấy tất cả, lọc được theo chuyên viên; `scope=upcoming` (mặc định) chỉ từ hôm nay, `scope=all` gồm cả buổi đã qua. |

## H. Quản trị (DATA-04) – chỉ ADMIN

| Mã | Quy tắc |
|---|---|
| BR-50 | Loại tư vấn: mã 2–20 ký tự `[A-Za-z0-9_]`, lưu **chữ in hoa**, không trùng, không đổi sau khi tạo; tên ≤ 100, không trùng. **Không xóa loại còn gói.** |
| BR-51 | Gói: tên ≤ 150 bắt buộc; loại bắt buộc và phải tồn tại; giá 0–100.000.000; thời lượng 15–480 phút; mô tả ≤ 500; ảnh upload chỉ JPG/PNG/WEBP/GIF ≤ 5MB (lưu `/uploads/packages/...`) hoặc link `http(s)://`. Không xóa gói đã có người đặt. Danh sách lọc từ khóa / loại / trạng thái, sắp xếp, 6 gói / trang. |
| BR-52 | Chuyên viên: email đúng định dạng, không trùng; tài khoản gắn kèm phải có vai trò CONSULTANT và chưa gắn chuyên viên khác; lọc theo chuyên môn (chứa, không phân biệt hoa thường); khóa / mở. Không xóa chuyên viên đã có lịch hoặc đang phụ trách gói. |
| BR-53 | Tài khoản: tìm theo username / email chứa từ khóa và theo vai trò, 10 / trang; thêm (mật khẩu bắt buộc ≥ 6); sửa (mật khẩu trống = giữ nguyên); admin không tự khóa / tự xóa / tự hạ quyền; không xóa tài khoản đã đặt lịch hoặc gắn chuyên viên. |
| BR-54 | Lịch đặt: lọc theo trạng thái, **ngày đặt** từ–đến, chuyên viên; 10 lịch / trang; đổi trạng thái chỉ nhận NEW / CONFIRMED / DONE / CANCELLED; đánh dấu đã / chưa thanh toán từng buổi. |

## I. Báo cáo (REPORT-01) – không tính lịch CANCELLED

| Mã | Quy tắc |
|---|---|
| BR-55 | Doanh thu theo loại: tên loại, tổng doanh thu, tổng lượt (số buổi), giá max / min / trung bình; xếp doanh thu giảm dần. |
| BR-56 | Top 10 khách (native SQL): username, họ tên, số lịch (đếm lịch, không đếm buổi), tổng tiền, ngày đặt đầu tiên / gần nhất; lịch của khách không có tài khoản không tính. |
| BR-57 | Chuyên viên được đặt nhiều: mã, tên, chuyên môn, tổng lượt, doanh thu liên quan; xếp lượt giảm dần, bằng nhau thì doanh thu giảm dần. |

## J. Bảo mật & log (SECURITY-01, SECURITY-02)

| Mã | Quy tắc |
|---|---|
| BR-58 | Kiểm tra quyền tập trung ở `AuthInterceptor` theo ma trận KB01 §3.1 (Controller không tự kiểm tra). |
| BR-59 | `LogInterceptor` ghi mỗi request (trừ file tĩnh) 1 dòng console: `[ACCESS] <thời gian> | <METHOD> <URL> | user=<username hoặc -> | role=<role hoặc GUEST> | ALLOWED/BLOCKED | <mã HTTP> | <thời gian xử lý>ms`. |
