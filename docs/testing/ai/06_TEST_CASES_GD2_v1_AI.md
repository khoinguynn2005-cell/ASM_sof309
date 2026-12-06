# Test case GĐ2 – bản AI sinh (v1, nguyên bản)

> Kết quả của prompt P4 (phần A) và P5 (phần B) trong `05_PROMPTS_GD2.md`. **Giữ nguyên, không sửa tay.**
> Ký hiệu: H = ngày chạy test; CVn = chuyên viên mã n; "đăng nhập X" = đã đăng nhập bằng tài khoản mẫu X / 123456.

## Phần A – Test case mới (P4)

| ID | Phương thức | Kỹ thuật | Tiêu đề | Tiền điều kiện | Bước / Dữ liệu vào | Kết quả mong đợi | BR | Ưu tiên |
|---|---|---|---|---|---|---|---|---|
| TC-AUTH-01 | AuthController.loginForm | UC | Mở trang đăng nhập | Khách | GET `/auth/login` | HTTP 200, View `auth/login`, có ô username, password | BR-33 | Thấp |
| TC-AUTH-02 | AuthController.login | UC | Đăng nhập STUDENT đúng | Khách | POST `/auth/login` minhlinh / 123456 | Redirect `/home/index`; session `authUser.role` = STUDENT; thông báo "Xin chào Nguyễn Minh Linh..." | BR-35 | Cao [SMOKE] |
| TC-AUTH-03 | AuthController.login | DT | Đăng nhập ADMIN → trang quản trị | Khách | POST admin / 123456 | Redirect `/admin/index` | BR-35 | Cao |
| TC-AUTH-04 | AuthController.login | DT | Đăng nhập CONSULTANT → lịch tư vấn | Khách | POST tuan / 123456 | Redirect `/consultant/schedule` | BR-35 | Trung bình |
| TC-AUTH-05 | AuthController.login | EP | Sai mật khẩu | Khách | POST minhlinh / sai123 | HTTP 200, View `auth/login`, "Tên đăng nhập hoặc mật khẩu không đúng.", không có `authUser` | BR-33 | Cao |
| TC-AUTH-06 | AuthController.login | EG | Username không tồn tại | Khách | POST khongco / 123456 | Cùng thông báo như TC-AUTH-05 (không lộ username tồn tại) | BR-33 | Trung bình |
| TC-AUTH-07 | AuthController.login | DT | Tài khoản bị khóa, đúng mật khẩu | Khách | POST locked / 123456 | "Tài khoản đã bị khóa, vui lòng liên hệ quản trị viên.", không đăng nhập | BR-34 | Cao |
| TC-AUTH-08 | AuthController.login | DT | Tài khoản bị khóa, sai mật khẩu | Khách | POST locked / sai | "Tên đăng nhập hoặc mật khẩu không đúng." (không báo bị khóa) | BR-33, BR-34 | Thấp |
| TC-AUTH-09 | AuthController.login | EP | Bỏ trống cả hai ô | Khách | POST username="" password="" | Lỗi dưới ô "Vui lòng nhập tên đăng nhập", "Vui lòng nhập mật khẩu" | BR-33 | Trung bình |
| TC-AUTH-10 | AuthController.login | ST | Bị chặn → đăng nhập → quay lại đúng trang | Khách | GET `/booking/list` → đăng nhập minhlinh | Lần 1: redirect `/auth/login`; sau đăng nhập redirect `/booking/list` | BR-35 | Cao |
| TC-AUTH-11 | AuthController.loginForm | ST | Đã đăng nhập mở lại trang login | Đăng nhập admin | GET `/auth/login` | Redirect `/admin/index` | BR-35 | Thấp |
| TC-AUTH-12 | AuthController.logout | ST | Đăng xuất | Đăng nhập minhlinh | GET `/auth/logout` | Redirect `/home/index`; session bị hủy; "Bạn đã đăng xuất." | BR-41 | Trung bình |
| TC-AUTH-13 | AuthController.accessDenied | UC | Trang không đủ quyền | Đăng nhập minhlinh | GET `/auth/access-denied` | HTTP 403, View `auth/access-denied`, có "Tài khoản minhlinh (Sinh viên)" | BR-58 | Trung bình |
| TC-AUTH-14 | AuthController.login | EG | Đổi mã session sau đăng nhập | Khách có session S | Đăng nhập minhlinh | Mã session sau đăng nhập khác S (chống session fixation) | BR-35 | Trung bình |
| TC-SEC-01 | AuthInterceptor | DT | Khách vào trang quản trị | Khách | GET `/admin/index` | Redirect `/auth/login` | BR-58 | Cao |
| TC-SEC-02 | AuthInterceptor | DT | STUDENT vào trang quản trị | Đăng nhập minhlinh | GET `/admin/index` | Redirect `/auth/access-denied` | BR-58 | Cao [SMOKE] |
| TC-SEC-03 | AuthInterceptor | DT | CONSULTANT vào quản trị loại tư vấn | Đăng nhập tuan | GET `/admin/category/index` | Redirect `/auth/access-denied` | BR-58 | Cao |
| TC-SEC-04 | AuthInterceptor | DT | CONSULTANT / ADMIN vào giỏ | Đăng nhập tuan, admin | GET `/cart/index` | Cả hai: redirect `/auth/access-denied` | BR-58 | Trung bình |
| TC-SEC-05 | AuthInterceptor | DT | STUDENT vào lịch tư vấn | Đăng nhập minhlinh | GET `/consultant/schedule` | Redirect `/auth/access-denied` | BR-58 | Trung bình |
| TC-SEC-06 | AuthInterceptor | DT | Khách dùng giỏ | Khách | GET `/cart/index` | HTTP 200 | BR-58 | Trung bình |
| TC-SEC-07 | AuthInterceptor | DT | Khách vào đăng ký, quên mật khẩu, hồ sơ | Khách | GET `/account/sign-up`, `/account/forgot-password`, `/account/profile` | 200, 200, redirect `/auth/login` | BR-58 | Trung bình |
| TC-SEC-08 | AuthInterceptor | DT | CONSULTANT đặt lịch / xem lịch | Đăng nhập tuan | GET `/booking/form`, `/booking/list` | `/booking/form` → access-denied; `/booking/list` → 200 | BR-58 | Trung bình |
| TC-SEC-09 | AuthInterceptor | DT | ADMIN vào lịch tư vấn | Đăng nhập admin | GET `/consultant/schedule` | HTTP 200 | BR-58 | Thấp |
| TC-LOG-01 | LogInterceptor | UC | Ghi log request bị chặn | Đăng nhập minhlinh | GET `/admin/index`, đọc console | Có dòng `[ACCESS] ... | GET /admin/index | user=minhlinh | role=STUDENT | BLOCKED | 302 | ...ms` | BR-59 | Trung bình |
| TC-LOG-02 | LogInterceptor | UC | Ghi log request của khách | Khách | GET `/home/index` | Có dòng `... | user=- | role=GUEST | ALLOWED | 200 | ...` | BR-59 | Thấp |
| TC-LOG-03 | LogInterceptor | EP | Không ghi log file tĩnh | Khách | GET `/css/app.css` | Không có dòng `[ACCESS]` cho `/css/app.css` | BR-59 | Thấp |
| TC-ACC-01 | AccountController.signUpForm | UC | Mở trang đăng ký | Khách | GET `/account/sign-up` | HTTP 200, View `account/sign-up` | BR-36 | Thấp |
| TC-ACC-02 | AccountController.signUp | UC | Đăng ký hợp lệ | Khách | sv_test01 / matkhau1 / matkhau1 / "Sinh Viên Test" / sv.test01@gmail.com | Redirect `/auth/login?username=sv_test01`; tài khoản STUDENT, active, mật khẩu BCrypt; đăng nhập được | BR-36, BR-37 | Cao [SMOKE] |
| TC-ACC-03 | AccountController.signUp | EP | Username đã tồn tại | Khách | username = minhlinh | Lỗi "Tên đăng nhập đã được sử dụng" | BR-36 | Cao |
| TC-ACC-04 | AccountController.signUp | BVA | Username 3 ký tự | Khách | username = abc | Lỗi định dạng username | BR-36 | Trung bình |
| TC-ACC-05 | AccountController.signUp | BVA | Username 4 ký tự | Khách | username = abcd (còn lại hợp lệ) | Đăng ký thành công | BR-36 | Trung bình |
| TC-ACC-06 | AccountController.signUp | EP | Username có dấu cách / tiếng Việt | Khách | username = "minh linh", "minhlính" | Lỗi định dạng username | BR-36 | Thấp |
| TC-ACC-07 | AccountController.signUp | BVA | Mật khẩu 5 ký tự | Khách | password = 12345 | Lỗi "Mật khẩu từ 6 đến 50 ký tự" | BR-36 | Trung bình |
| TC-ACC-08 | AccountController.signUp | EP | Nhập lại mật khẩu không khớp | Khách | 123456 / 654321 | Lỗi "Mật khẩu nhập lại không khớp" | BR-36 | Cao |
| TC-ACC-09 | AccountController.signUp | EG | Email thiếu tên miền | Khách | email = a@b | Lỗi định dạng email | BR-11, BR-36 | Trung bình |
| TC-ACC-10 | AccountController.signUp | EP | Email trùng (khác hoa thường) | Khách | email = MINHLINH@student.edu.vn | Lỗi "Email đã được tài khoản khác sử dụng" | BR-36 | Trung bình |
| TC-ACC-11 | AccountController.profile | UC | Xem hồ sơ | Đăng nhập minhlinh | GET `/account/profile` | HTTP 200, ô họ tên = "Nguyễn Minh Linh", email đúng; không có ô mật khẩu | BR-37, BR-38 | Trung bình |
| TC-ACC-12 | AccountController.updateProfile | UC | Cập nhật hồ sơ | Đăng nhập minhlinh | fullname = "Nguyễn Minh Linh 2" | Redirect `/account/profile`; DB và tên trên header đổi theo | BR-38 | Trung bình |
| TC-ACC-13 | AccountController.updateProfile | EP | Email trùng tài khoản khác | Đăng nhập minhlinh | email = khoa.le@student.edu.vn | Lỗi email đã được sử dụng | BR-38 | Trung bình |
| TC-ACC-14 | AccountController.changePassword | EP | Sai mật khẩu hiện tại | Đăng nhập minhlinh | current = sai | Lỗi "Mật khẩu hiện tại không đúng" | BR-39 | Cao |
| TC-ACC-15 | AccountController.changePassword | EP | Mật khẩu mới trùng mật khẩu cũ | Đăng nhập minhlinh | 123456 → 123456 | Lỗi "Mật khẩu mới phải khác mật khẩu hiện tại" | BR-39 | Thấp |
| TC-ACC-16 | AccountController.changePassword | UC | Đổi mật khẩu thành công | Đăng nhập minhlinh | 123456 → moi123456 | Redirect `/account/profile`; đăng nhập được bằng mật khẩu mới, không bằng mật khẩu cũ | BR-39 | Cao |
| TC-ACC-17 | AccountController.forgotPassword | UC | Quên mật khẩu đúng thông tin | Khách | khoa + KHOA.LE@student.edu.vn | Redirect `/account/forgot-password`, flash mật khẩu tạm 8 ký tự; đăng nhập được bằng mật khẩu tạm | BR-40 | Cao |
| TC-ACC-18 | AccountController.forgotPassword | EP | Email không khớp | Khách | khoa + sai@gmail.com | "Tên đăng nhập và email không khớp, hoặc tài khoản đang bị khóa." | BR-40 | Trung bình |
| TC-ACC-19 | AccountController.forgotPassword | DT | Tài khoản bị khóa | Khách | locked + locked@student.edu.vn | Thông báo như TC-ACC-18, không tạo mật khẩu tạm | BR-40 | Trung bình |
| TC-CART-01 | CartController.add | UC | Khách thêm gói vào giỏ | Khách | GET `/cart/add/1` | Redirect `/cart/index`; giỏ 1 gói, chuyên viên 1, ngày H+1, khung giờ trống | BR-42 | Cao [SMOKE] |
| TC-CART-02 | CartController.add | EP | Thêm trùng gói | Giỏ có gói 1 | GET `/cart/add/1` | Thông báo "đã có trong giỏ", giỏ vẫn 1 gói | BR-42 | Trung bình |
| TC-CART-03 | CartController.add | EP | Thêm gói tạm ngừng | Khách | GET `/cart/add/9` | "Gói tư vấn không tồn tại hoặc đang tạm ngừng.", giỏ không đổi | BR-42 | Trung bình |
| TC-CART-04 | CartController.add | EP | Thêm gói không tồn tại | Khách | GET `/cart/add/999` | Như TC-CART-03 | BR-42 | Thấp |
| TC-CART-05 | CartController.update | UC | Sửa chuyên viên / ngày / giờ | Giỏ có gói 1 | POST `/cart/update` items[0]: CV2, H+20, 10:00-11:00 | Giỏ lưu đúng giá trị mới | BR-42 | Trung bình |
| TC-CART-06 | CartController.remove | UC | Bỏ 1 gói | Giỏ có gói 1, 2 | POST `/cart/remove/1` | Giỏ còn gói 2 | BR-42 | Trung bình |
| TC-CART-07 | CartController.clear | UC | Xóa giỏ | Giỏ có 2 gói | POST `/cart/clear` | Giỏ rỗng, hiện "Giỏ đặt lịch đang trống" | BR-42 | Thấp |
| TC-CART-08 | CartController.index | EG | Mỗi session một giỏ | Session A có gói 1 | Session B mở `/cart/index` | Giỏ B rỗng | BR-42 | Cao |
| TC-CART-09 | CartController.index | EP | Tổng tạm tính | Giỏ gói 2 + gói 6 | GET `/cart/index` | Tổng = 600.000 ₫ | BR-42 | Trung bình |
| TC-CHK-01 | BookingController.checkoutForm | ST | Khách checkout phải đăng nhập, giỏ còn nguyên | Khách, giỏ có gói 1 | GET `/booking/checkout` → đăng nhập minhlinh | Redirect `/auth/login`, sau đăng nhập về `/booking/checkout`, giỏ vẫn có gói 1 | BR-35, BR-44 | Cao |
| TC-CHK-02 | BookingController.checkoutForm | EP | Checkout giỏ rỗng | Đăng nhập minhlinh, giỏ rỗng | GET `/booking/checkout` | Redirect `/cart/index` + thông báo giỏ trống | BR-44 | Trung bình |
| TC-CHK-03 | BookingController.checkout | UC | Checkout 2 gói thành công | Đăng nhập minhlinh; giỏ gói 2 (CV1, H+20, 08:00-09:00) + gói 6 (CV5, H+20, 10:00-11:00) | POST `/booking/checkout` họ tên, email, SĐT 0901234567 | 1 lịch NEW của minhlinh, 2 buổi, tổng 600.000; giỏ rỗng; redirect `/booking/detail/{id}` | BR-45, BR-46 | Cao [SMOKE] |
| TC-CHK-04 | BookingController.checkout | EP | Gói trong giỏ chưa chọn khung giờ | Giỏ gói 1 chưa có giờ | GET `/booking/checkout` | `problems` có gói 1, nút xác nhận bị tắt | BR-44 | Trung bình |
| TC-CHK-05 | BookingController.checkout | DT | Chuyên viên đã bận giờ đó | Giỏ gói 2, CV1, H+5, 09:00-10:00 (trùng lịch #5) | GET rồi POST `/booking/checkout` | Lỗi "Chuyên viên đã có lịch..."; không tạo lịch | BR-45 | Cao |
| TC-CHK-06 | BookingController.checkout | DT | 2 gói trong giỏ trùng chuyên viên + giờ | Giỏ gói 2, 3 cùng CV6, H+20, 14:00-15:00 | GET `/booking/checkout` | Gói 3 báo "Trùng chuyên viên, ngày và khung giờ với một gói khác trong giỏ" | BR-45 | Trung bình |
| TC-CHK-07 | BookingController.checkout | EP | SĐT liên hệ sai | Giỏ hợp lệ | POST phone = 123 | Trả lại trang xác nhận, lỗi SĐT, không tạo lịch | BR-12 | Trung bình |
| TC-CHK-08 | BookingController.checkout | BVA | Ngày trong giỏ là hôm qua | Giỏ gói 2 ngày H−1 | GET `/booking/checkout` | Lỗi "Không được chọn ngày trong quá khứ" | BR-44 | Trung bình |
| TC-BKG-01 | BookingController.list | DT | STUDENT xem lịch của mình | Đăng nhập minhlinh | GET `/booking/list` | 3 lịch: #8, #3, #1 | BR-43 | Cao [SMOKE] |
| TC-BKG-02 | BookingController.list | DT | CONSULTANT xem lịch liên quan | Đăng nhập tuan | GET `/booking/list` | 4 lịch: #8, #5, #4, #1 | BR-43 | Trung bình |
| TC-BKG-03 | BookingController.list | DT | ADMIN xem tất cả | Đăng nhập admin | GET `/booking/list` | 8 lịch | BR-43 | Trung bình |
| TC-BKG-04 | BookingController.detail | DT | STUDENT xem lịch của mình / của người khác | Đăng nhập minhlinh | GET `/booking/detail/1`, `/booking/detail/2` | #1 → 200; #2 (của khoa) → 404 | BR-43 | Cao |
| TC-BKG-05 | BookingController.detail | DT | CONSULTANT xem lịch không liên quan | Đăng nhập tuan | GET `/booking/detail/2` | 404 | BR-43 | Trung bình |
| TC-BKG-06 | BookingController.cancel | ST | Hủy lịch CONFIRMED của mình | Đăng nhập minhlinh | POST `/booking/cancel/3` | Lịch #3 → CANCELLED; "Đã hủy lịch đặt." | BR-47 | Cao |
| TC-BKG-07 | BookingController.cancel | DT | Hủy lịch đã DONE | Đăng nhập minhlinh | POST `/booking/cancel/1` | "Lịch này không thể hủy..."; #1 vẫn DONE | BR-47 | Trung bình |
| TC-BKG-08 | BookingController.cancel | EG | Hủy lịch của người khác | Đăng nhập minhlinh | POST `/booking/cancel/5` | "Không tìm thấy lịch đặt."; #5 không đổi | BR-47 | Cao |
| TC-BKG-09 | BookingController.myPackages | UC | Gói đã từng đặt | Đăng nhập minhlinh | GET `/booking/my-packages` | 5 gói: 1, 10, 7, 8, 6 | BR-48 | Trung bình |
| TC-BKG-10 | BookingController.attachment | DT | Tải file minh chứng theo quyền | Lịch mới của minhlinh có file | GET `/booking/attachment/{id}` bằng minhlinh, khoa | minhlinh: 200; khoa: 404 | BR-22, BR-43 | Cao |
| TC-BKG-11 | BookingController.form | UC | Form đặt nhanh điền sẵn thông tin tài khoản | Đăng nhập minhlinh | GET `/booking/form` | Ô họ tên = "Nguyễn Minh Linh", email = minhlinh@student.edu.vn | BR-13..BR-16 | Trung bình |
| TC-SCH-01 | ConsultantScheduleController.schedule | DT | Consultant xem buổi sắp tới | Đăng nhập tuan | GET `/consultant/schedule` | 2 buổi (H+5, H+14) | BR-49 | Cao |
| TC-SCH-02 | ConsultantScheduleController.schedule | EP | Consultant xem cả buổi đã qua | Đăng nhập tuan | `scope=all` | 4 buổi | BR-49 | Trung bình |
| TC-SCH-03 | ConsultantScheduleController.schedule | EP | Admin xem tất cả, lọc theo chuyên viên | Đăng nhập admin | `scope=all`; rồi `scope=all&consultantId=2` | 12 buổi; rồi 2 buổi | BR-49 | Trung bình |
| TC-SCH-04 | ConsultantScheduleController.schedule | EG | Consultant cố lọc chuyên viên khác | Đăng nhập tuan | `scope=all&consultantId=2` | Vẫn chỉ 4 buổi của tuan | BR-49 | Cao |
| TC-ADM-CAT-01 | AdminCategoryController.create | UC | Thêm loại, mã chữ thường | Đăng nhập admin | id = test_cat, name = "Loại thử" | Lưu với mã `TEST_CAT` | BR-50 | Cao [SMOKE] |
| TC-ADM-CAT-02 | AdminCategoryController.create | EP | Mã trùng | Có TEST_CAT | id = TEST_CAT | Lỗi "Mã loại đã tồn tại" | BR-50 | Trung bình |
| TC-ADM-CAT-03 | AdminCategoryController.create | BVA | Mã 1 ký tự / 2 ký tự / 21 ký tự | Đăng nhập admin | id = A; AB; 21 ký tự | A: lỗi; AB: lưu; 21: lỗi | BR-50 | Trung bình |
| TC-ADM-CAT-04 | AdminCategoryController.create | EP | Tên trùng | Đăng nhập admin | name = "Định hướng nghề nghiệp" | Lỗi "Tên loại đã tồn tại" | BR-50 | Trung bình |
| TC-ADM-CAT-05 | AdminCategoryController.update | UC | Sửa tên loại | Có TEST_CAT | name = "Loại đã sửa" | Lưu tên mới, mã giữ nguyên | BR-50 | Trung bình |
| TC-ADM-CAT-06 | AdminCategoryController.delete | UC | Xóa loại chưa có gói | Có TEST_CAT | POST `/admin/category/delete/TEST_CAT` | Xóa thành công | BR-50 | Trung bình |
| TC-ADM-CAT-07 | AdminCategoryController.delete | DT | Xóa loại còn gói | Đăng nhập admin | POST `/admin/category/delete/SKILL` | "Không xóa được: loại này còn gói tư vấn..."; SKILL còn | BR-50 | Cao |
| TC-ADM-PKG-01 | AdminPackageController.index | EP | Lọc gói tạm ngừng | Đăng nhập admin | `status=inactive` | 1 gói (gói 9) | BR-51 | Trung bình |
| TC-ADM-PKG-02 | AdminPackageController.index | EP | Lọc theo loại + phân trang | Đăng nhập admin | `category=SKILL`; rồi không lọc | 3 gói; không lọc: 6 gói/trang, 2 trang | BR-51 | Trung bình |
| TC-ADM-PKG-03 | AdminPackageController.create | UC | Thêm gói có upload ảnh | Đăng nhập admin | Tên, CAREER, CV6, 550000, 60 phút, ảnh `anh goi.png` | Lưu gói; ảnh `/uploads/packages/<uuid>_anh_goi.png` | BR-51 | Cao |
| TC-ADM-PKG-04 | AdminPackageController.create | BVA | Thời lượng 14 / 15 / 480 / 481 | Đăng nhập admin | duration lần lượt | 14: lỗi; 15: lưu; 480: lưu; 481: lỗi | BR-51 | Trung bình |
| TC-ADM-PKG-05 | AdminPackageController.create | EP | Dữ liệu sai | Đăng nhập admin | name rỗng, loại KHONG_CO, giá −1, file `x.exe` | Lỗi ở name, categoryId, price, imageFile; không lưu | BR-51 | Cao |
| TC-ADM-PKG-06 | AdminPackageController.update | UC | Sửa gói, bỏ tick "Đang mở" | Gói vừa thêm | categoryId = STUDY, bỏ tick active | Gói đổi loại, Active = 0 | BR-51 | Trung bình |
| TC-ADM-PKG-07 | AdminPackageController.delete | DT | Xóa gói đã có người đặt | Đăng nhập admin | POST `/admin/package/delete/1` | "Không xóa được: gói đã có người đặt lịch..."; gói 1 còn | BR-51 | Cao |
| TC-ADM-PKG-08 | AdminPackageController.delete | UC | Xóa gói chưa ai đặt | Gói vừa thêm | POST `/admin/package/delete/{id}` | Xóa thành công | BR-51 | Trung bình |
| TC-ADM-CON-01 | AdminConsultantController.index | EP | Lọc chuyên môn | Đăng nhập admin | `specialty=kỹ năng` | 2 chuyên viên (CV4, CV5) | BR-52 | Trung bình |
| TC-ADM-CON-02 | AdminConsultantController.create | UC | Thêm chuyên viên | Đăng nhập admin | "Chuyên Viên Thử", cv.thu@careerpath.vn | Lưu thành công | BR-52 | Trung bình |
| TC-ADM-CON-03 | AdminConsultantController.create | EP | Email trùng | Đăng nhập admin | email = tuan.nguyen@careerpath.vn | Lỗi email đã được sử dụng | BR-52 | Trung bình |
| TC-ADM-CON-04 | AdminConsultantController.create | DT | Gắn tài khoản đã gắn chuyên viên khác / không phải CONSULTANT | Đăng nhập admin | username = nguyen; username = minhlinh | nguyen: "đã gắn với chuyên viên khác"; minhlinh: "không có vai trò Chuyên viên" | BR-52 | Trung bình |
| TC-ADM-CON-05 | AdminConsultantController.toggle | ST | Khóa / mở chuyên viên | Chuyên viên vừa thêm | POST `/toggle/{id}` 2 lần | Active 1 → 0 → 1 | BR-52 | Thấp |
| TC-ADM-CON-06 | AdminConsultantController.delete | DT | Xóa chuyên viên đã có lịch | Đăng nhập admin | POST `/admin/consultant/delete/1` | "Không xóa được..."; CV1 còn | BR-52 | Cao |
| TC-ADM-ACC-01 | AdminAccountController.index | EP | Tìm theo từ khóa email | Đăng nhập admin | `keyword=student` | 4 tài khoản | BR-53 | Trung bình |
| TC-ADM-ACC-02 | AdminAccountController.index | EP | Lọc theo vai trò | Đăng nhập admin | `role=CONSULTANT` | 2 tài khoản (nguyen, tuan) | BR-53 | Trung bình |
| TC-ADM-ACC-03 | AdminAccountController.create | UC | Thêm tài khoản | Đăng nhập admin | gv_moi / 123456 / CONSULTANT | Lưu, mật khẩu BCrypt | BR-53, BR-37 | Cao |
| TC-ADM-ACC-04 | AdminAccountController.create | EP | Thêm thiếu mật khẩu / trùng username / trùng email | Đăng nhập admin | minhlinh, password rỗng, email khoa.le@... | 3 lỗi tương ứng | BR-53 | Trung bình |
| TC-ADM-ACC-05 | AdminAccountController.update | EP | Sửa, để trống mật khẩu | gv_moi | password rỗng, role STUDENT | Vai trò đổi, mật khẩu giữ nguyên | BR-53 | Trung bình |
| TC-ADM-ACC-06 | AdminAccountController.toggle | EG | Admin tự khóa chính mình | Đăng nhập admin | POST `/admin/account/toggle/admin` | "Bạn không thể khóa hoặc xóa chính tài khoản đang đăng nhập." | BR-53 | Cao |
| TC-ADM-ACC-07 | AdminAccountController.delete | DT | Xóa tài khoản đã đặt lịch | Đăng nhập admin | POST `/admin/account/delete/minhlinh` | "Không xóa được..."; minhlinh còn | BR-53 | Trung bình |
| TC-ADM-ACC-08 | AdminAccountController.update | EG | Admin tự hạ quyền | Đăng nhập admin | update admin, role = STUDENT | Vai trò admin vẫn là ADMIN | BR-53 | Trung bình |
| TC-ADM-BKG-01 | AdminBookingController.index | EP | Lọc theo trạng thái | Đăng nhập admin | `status=NEW` | 3 lịch (#6, #7, #8) | BR-54 | Trung bình |
| TC-ADM-BKG-02 | AdminBookingController.index | EP | Lọc theo chuyên viên | Đăng nhập admin | `consultantId=1` | 4 lịch | BR-54 | Trung bình |
| TC-ADM-BKG-03 | AdminBookingController.index | BVA | Lọc theo ngày đặt = hôm nay | Đăng nhập admin | `from=H&to=H` | 1 lịch (#8) | BR-54 | Trung bình |
| TC-ADM-BKG-04 | AdminBookingController.updateStatus | ST | Xác nhận lịch mới | Đăng nhập admin | POST `/admin/booking/status/6` status=CONFIRMED | #6 → CONFIRMED | BR-54 | Cao |
| TC-ADM-BKG-05 | AdminBookingController.updateStatus | EG | Trạng thái lạ | Đăng nhập admin | status = XYZ | "Trạng thái không hợp lệ."; #6 không đổi | BR-54 | Trung bình |
| TC-ADM-BKG-06 | AdminBookingController.togglePaid | ST | Đánh dấu đã thanh toán | Đăng nhập admin | POST `/admin/booking/paid/{id buổi gói 5 của #6}` | Buổi đó Paid = 1; redirect `/admin/booking/detail/6` | BR-54 | Trung bình |
| TC-RPT-01 | AdminReportController.index | UC | Doanh thu theo loại | Đăng nhập admin | GET `/admin/report/index` | 4 dòng; STUDY đầu: 1.600.000 ₫, 3 lượt, max 750.000, min 250.000, TB 533.333; tổng 4.630.000 ₫ | BR-55 | Cao [SMOKE] |
| TC-RPT-02 | AdminReportController.index | UC | Top khách hàng | Đăng nhập admin | Như trên | minhlinh: 3 lịch, 2.200.000 ₫; khoa: 2 lịch, 1.050.000 ₫; mai: 1 lịch, 1.030.000 ₫ (lịch #4 hủy không tính) | BR-56 | Cao |
| TC-RPT-03 | AdminReportController.index | UC | Chuyên viên được đặt nhiều | Đăng nhập admin | Như trên | CV1 đầu: 3 lượt, 1.350.000 ₫ | BR-57 | Trung bình |
| TC-RPT-04 | AdminReportController.index | EP | Tổng lượt trên trang báo cáo | Đăng nhập admin | Như trên | `totalSessions` = 11 | BR-55 | Thấp |

## Phần B – Test case GĐ1 cần sửa (P5)

| Mã TC | Cột cần sửa | Giá trị mới (v1 AI) | Quy tắc |
|---|---|---|---|
| TC-CONS-01 | Kết quả mong đợi | HTTP 200, View `consultation/list`, `mode`=all, `packages` 6 phần tử (trang 1), `page.totalElements` = 12, `categories` 4 | BR-01 (GĐ2) |
| TC-CONS-02 | Kết quả mong đợi | Trang 1 phần tử đầu là gói 12; trang 2 phần tử cuối là gói 9 | BR-02 (GĐ2) |
| TC-CONS-14, 15, 16, 27, 37 | Kết quả mong đợi | "12 gói" → `page.totalElements` = 12 (6 gói / trang) | BR-01 (GĐ2) |
| TC-CONS-24, 28 | Kết quả mong đợi | 7 gói → `page.totalElements` = 7, trang 1 có 6 gói | BR-01 (GĐ2) |
| TC-CONS-35, 36 | Trạng thái | Giữ kết quả mong đợi; chạy lại trên GĐ2 (BUG-02 đã sửa) | BR-08 (GĐ2) |
| TC-BOOK-01..45 | Tiền điều kiện | "Đăng nhập minhlinh (STUDENT)" thay cho "TC chung" | BR-13..BR-16 (GĐ2) |
| TC-BOOK-01 | Kết quả mong đợi | Thêm: ô họ tên, email điền sẵn từ tài khoản | BR-13..BR-16 (GĐ2) |
| TC-BOOK-05 | Trạng thái | Chạy lại trên GĐ2 (BUG-01 đã sửa) | BR-25 (GĐ2) |
| TC-BOOK-07 | Kết quả mong đợi | Lịch mới gắn tài khoản minhlinh | BR-20 (GĐ2) |
| TC-BOOK-08, 37a, 37b | Kết quả mong đợi | File lưu trong `uploads/attachments/` | BR-22 (GĐ2) |
| TC-BOOK-15 | Trạng thái | Chạy lại trên GĐ2 (BUG-03 đã sửa) | BR-11 (GĐ2) |
| TC-BOOK-39 | Kết quả mong đợi | STUDENT minhlinh thấy 3 lịch (#8, #3, #1) | BR-43 |
| TC-BOOK-44 | Kết quả mong đợi | Lỗi "Chuyên viên đã có lịch vào ngày và khung giờ này..." tại ô khung giờ; không lưu | BR-45 (Q1 đã trả lời) |
| TC-PAGE-01 | Kết quả mong đợi | Trang đăng nhập thật (có form) | BR-33 |
| TC-PAGE-02 | Tiền điều kiện | Đăng nhập minhlinh | BR-58 |
| TC-PAGE-04 | Tiền điều kiện | Đăng nhập admin | BR-58 |
| TC-ADV-05 | Trạng thái | Chạy lại trên GĐ2 (BUG-04 đã sửa) | BR-31 (GĐ2) |
