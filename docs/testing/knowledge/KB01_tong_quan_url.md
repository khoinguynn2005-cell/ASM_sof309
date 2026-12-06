# KB01 – Tổng quan hệ thống & bản đồ URL (tri thức RAG cho Gen AI)

> Tài liệu này là **nguồn tri thức** đưa vào prompt khi sinh Test Plan / Test Case (Y2).
> Nội dung trích từ đề ASM môn "Phát triển web cùng AI" (GĐ1) và mã nguồn dự án.

## 1. Hệ thống

- Tên: **CareerPath Booking Portal** – website đặt lịch tư vấn hướng nghiệp / du học / kỹ năng.
- Công nghệ: Spring Boot 4.2 (Spring MVC + Thymeleaf), Spring Data JPA, SQL Server, Bean Validation, Lombok, Java 17.
- Chạy tại `http://localhost:9000`. Database `CareerPathBooking` (6 bảng: ConsultationCategories, Accounts, Consultants, ConsultationPackages, Bookings, BookingDetails).
- Đa ngôn ngữ: thêm `?lang=vi` hoặc `?lang=en` vào URL bất kỳ, lựa chọn lưu trong cookie. Mặc định tiếng Việt.
- **Giai đoạn 1** (đang kiểm thử): chưa có đăng nhập. Các trang `auth`, `account`, `cart` chỉ là trang khung, sẽ làm ở GĐ2.

## 2. Bản đồ phương thức Controller

| # | Controller.method | HTTP + URL | Tham số | Kết quả trả về |
|---|---|---|---|---|
| 1 | HomeController.root | GET `/` | – | redirect `/home/index` |
| 2 | HomeController.index | GET `/home/index` | – | View `home/index`; Model: `featuredPackages` (≤4), `featuredConsultants` (≤4), `categories`, `packageCount`, `bookingCount`, `consultantCount` |
| 3 | HomeController.about | GET `/home/about` | – | View `home/about` |
| 4 | HomeController.help | GET `/home/help` | – | View `home/help` |
| 5 | ConsultationController.list | GET `/consultation/list` | – | View `consultation/list`; Model: `mode=all`, `packages` (tất cả gói), `categories` |
| 6 | ConsultationController.detail | GET `/consultation/detail/{id}` | `id`: Integer (PathVariable) | View `consultation/detail`; Model: `packageId`, `pkg`, `related`. Không tìm thấy: HTTP **404**, trang có thông báo |
| 7 | ConsultationController.search | GET `/consultation/search?keyword=` | `keyword`: String, mặc định `""` | View `consultation/list`; `mode=search`, `keyword` (đã trim) |
| 8 | ConsultationController.category | GET `/consultation/category/{id}` | `id`: String (mã loại) | View `consultation/list`; `mode=category`, `selectedCategoryId`, `selectedCategory` (null nếu không có loại) |
| 9 | ConsultationController.searchPrice | GET `/consultation/search-price?min=&max=` | `min`, `max`: Optional<Double> | View `consultation/list`; `mode=price`, `min`, `max` (dạng số nguyên) |
| 10 | ConsultationController.handleInvalidParam | (xử lý lỗi) | Khi tham số URL sai kiểu trong ConsultationController | redirect `/consultation/list`, flash `errorKey=consultation.invalidParam` |
| 11 | BookingController.form | GET `/booking/form?packageId=` | `packageId`: Optional<Integer> | View `booking/form`; Model `bookingForm` (ngày mặc định = ngày mai), `packages`, `consultants`, `timeSlots`, `today`, `allowedExtensions` |
| 12 | BookingController.saveByGet | GET `/booking/save` | – | redirect `/booking/form` |
| 13 | BookingController.save | POST `/booking/save` (multipart) | `BookingForm` | Lỗi: trả lại View `booking/form` (giữ dữ liệu + lỗi). Hợp lệ: lưu DB, flash `savedBookingId`, redirect `/booking/list` |
| 14 | BookingController.list | GET `/booking/list` | – | View `booking/list`; Model `bookings` (mới nhất trước) |
| 15 | SystemController.status | GET `/system/status` | – | JSON (`@ResponseBody`): `application`, `serverTime`, `status`, `database`, `data{activePackages, activeConsultants, bookings}`. DB lỗi: HTTP **503**, không có `data` |
| 16 | AuthController.login | GET `/auth/login` | – | View `auth/login` (khung GĐ1) |
| 17 | AccountController.profile | GET `/account/profile` | – | View `account/profile` (khung GĐ1) |
| 18 | CartController.index | GET `/cart/index` | – | View `cart/index` (khung GĐ1) |
| 19 | AdminController.index | GET `/admin/index` | – | View `admin/index`; Model: `categoryCount`, `packageCount`, `activePackageCount`, `consultantCount`, `bookingCount`, `modules` (6 module) |
| 20 | GlobalExceptionHandler.handleMaxUploadSize | (xử lý lỗi toàn cục) | Request upload > 10MB | redirect `/booking/form`, flash `errorKey=booking.attachment.size` |
| 21 | GlobalModelAdvice.addLayoutAttributes | (chạy trước mọi Controller) | – | Model: `currentPath`, `langUrlVi`, `langUrlEn` (giữ nguyên tham số hiện tại, chỉ thay `lang`) |

---

## 3. Cập nhật Giai đoạn 2 (03/12/2026) – bản đang kiểm thử

GĐ2 thêm đăng nhập, phân quyền bằng Interceptor, giỏ đặt lịch, quản trị CRUD, báo cáo. App chạy cổng **9000** (máy dev có thể dùng 9001). Mọi URL dưới đây đi qua `AuthInterceptor` (kiểm quyền) và `LogInterceptor` (ghi log).

### 3.1. Ma trận phân quyền (AuthInterceptor)

| Nhóm URL | Khách | STUDENT | CONSULTANT | ADMIN |
|---|---|---|---|---|
| `/home/**`, `/consultation/**`, `/system/status`, `/auth/**`, `/account/sign-up`, `/account/forgot-password` | Có | Có | Có | Có |
| `/cart/**` | Có | Có | Không | Không |
| `/booking/form`, `/booking/save`, `/booking/checkout`, `/booking/cancel/**`, `/booking/my-packages` | Không | Có | Không | Không |
| `/booking/**` còn lại (`list`, `detail/{id}`, `attachment/{id}`) | Không | Có | Có | Có |
| `/account/**` còn lại (`profile`, `change-password`) | Không | Có | Có | Có |
| `/consultant/schedule/**` | Không | Không | Có | Có |
| `/admin/**` | Không | Không | Không | Có |

"Không" khi **chưa đăng nhập** → redirect `/auth/login` (nhớ URL GET để quay lại sau khi đăng nhập). "Không" khi **đã đăng nhập nhưng sai vai trò** → redirect `/auth/access-denied` (trang này trả HTTP **403**).

### 3.2. Phương thức Controller mới / thay đổi

| # | Controller.method | HTTP + URL | Kết quả |
|---|---|---|---|
| 22 | AuthController.loginForm | GET `/auth/login?username=` | View `auth/login`; đã đăng nhập → redirect trang chủ theo vai trò |
| 23 | AuthController.login | POST `/auth/login` (username, password) | Sai → View `auth/login` + lỗi chung; đúng → lưu `authUser` vào session, redirect URL đã nhớ hoặc: ADMIN `/admin/index`, CONSULTANT `/consultant/schedule`, STUDENT `/home/index` |
| 24 | AuthController.logout | GET `/auth/logout` | Hủy session (cả giỏ), redirect `/home/index` |
| 25 | AuthController.accessDenied | GET `/auth/access-denied` | View `auth/access-denied`, HTTP 403 |
| 26 | AccountController.signUp | GET/POST `/account/sign-up` | Đăng ký STUDENT; thành công → redirect `/auth/login?username=<tên>` |
| 27 | AccountController.profile / updateProfile | GET/POST `/account/profile` | Sửa họ tên, email; redirect `/account/profile` |
| 28 | AccountController.changePassword | GET/POST `/account/change-password` | Thành công → redirect `/account/profile` |
| 29 | AccountController.forgotPassword | GET/POST `/account/forgot-password` | Đúng username + email → flash `tempPassword` (8 ký tự), redirect cùng URL |
| 30 | CartController.add | GET `/cart/add/{id}` | Thêm gói vào giỏ (session), redirect `/cart/index` + flash |
| 31 | CartController.index / update / remove / clear | GET `/cart/index`, POST `/cart/update[?next=checkout]`, POST `/cart/remove/{id}`, POST `/cart/clear` | Xem / sửa / bỏ / xóa giỏ |
| 32 | BookingController.checkoutForm / checkout | GET/POST `/booking/checkout` | Xác nhận giỏ → 1 Booking + N BookingDetail → redirect `/booking/detail/{id}` |
| 33 | BookingController.detail | GET `/booking/detail/{id}` | Chỉ lịch người đó được xem; không có / không được xem → HTTP 404 |
| 34 | BookingController.cancel | POST `/booking/cancel/{id}` | Hủy lịch của chính mình |
| 35 | BookingController.myPackages | GET `/booking/my-packages` | Gói đã từng đặt (Model `packages`) |
| 36 | BookingController.attachment | GET `/booking/attachment/{id}` | Tải file minh chứng nếu được xem lịch, ngược lại 404 |
| 37 | ConsultantScheduleController.schedule | GET `/consultant/schedule?scope=upcoming|all&consultantId=` | Model `details` (buổi tư vấn) |
| 38 | AdminCategoryController | `/admin/category/index`, `/edit/{id}`, POST `/create`, `/update`, `/delete/{id}` | CRUD loại tư vấn |
| 39 | AdminPackageController | `/admin/package/index` (= `/page`), GET/POST `/create`, `/edit/{id}`, POST `/update`, `/delete/{id}` | CRUD gói, upload ảnh, lọc, sắp xếp, phân trang |
| 40 | AdminConsultantController | `/admin/consultant/index?specialty=`, GET/POST `/create`, `/edit/{id}`, POST `/update`, `/toggle/{id}`, `/delete/{id}` | CRUD chuyên viên |
| 41 | AdminAccountController | `/admin/account/index?keyword=&role=&page=`, GET/POST `/create`, `/edit/{username}`, POST `/update`, `/toggle/{u}`, `/delete/{u}` | CRUD tài khoản |
| 42 | AdminBookingController | `/admin/booking/index?status=&from=&to=&consultantId=&page=`, `/detail/{id}`, POST `/status/{id}`, POST `/paid/{detailId}` | Quản lý lịch đặt |
| 43 | AdminReportController.index | GET `/admin/report/index` | Model `revenue`, `customers`, `consultants`, `totalRevenue`, `totalSessions` |
| 44 | ConsultationController.list (đổi) | GET `/consultation/list?keyword&category&min&max&sort&page` | Lọc kết hợp; Model `page` (Page), `packages` (≤ 6), `pageLinks`, `criteria` |
