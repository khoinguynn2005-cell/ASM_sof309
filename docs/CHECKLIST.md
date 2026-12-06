# Checklist kiểm thử – Giai đoạn 1 (Website MVC và giao diện người dùng)

Dự án: **CareerPath Booking Portal** – package `poly.edu`
Ngày kiểm thử: 21/11/2026 · Database: `CareerPathBooking` (SQL Server Express, dữ liệu mẫu từ `database/database.sql`)

Ký hiệu cột **Cách kiểm tra**:
- **Tự động**: tên test JUnit/MockMvc trong `src/test/java/poly/edu/` (chạy `mvnw test`)
- **Thủ công**: mở trình duyệt và làm theo bước ghi trong cột

> Kết quả chạy tự động gần nhất: **47/47 test pass** (`BUILD SUCCESS`).
> Trước khi chạy test, database phải đang ở dữ liệu mẫu (chạy lại `database/database.sql` nếu đã thêm hoặc xóa dữ liệu).

---

## MVC-01 – Khởi tạo project

| # | Nội dung kiểm tra | Cách kiểm tra | Kết quả |
|---|---|---|---|
| 1 | Project chạy được | `CareerPathBookingApplicationTests.contextLoads` + chạy app | ✅ |
| 2 | Đủ dependency: Web, Thymeleaf, DevTools, Lombok, Data JPA, SQL Server Driver, Validation | Xem `pom.xml` | ✅ |
| 3 | Có thư mục controller, entity, repository, service, templates, static, file application.properties | Xem cây thư mục `src/main` | ✅ |
| 4 | Kết nối đúng database, đủ 6 bảng có dữ liệu, đủ 7 khóa ngoại | `DatabaseConnectionTest` (8 test) | ✅ |

## MVC-02 – Trang chủ, giới thiệu, trợ giúp

| # | Nội dung kiểm tra | Cách kiểm tra | Kết quả |
|---|---|---|---|
| 1 | `/home/index`, `/home/about`, `/home/help` trả đúng View | `HomeControllerTest.trangGioiThieuVaTroGiup`, `trangChu_controllerDuaDuLieuVaoModel` | ✅ |
| 2 | Trang chủ có: tên hệ thống, mô tả, gói nổi bật, chuyên viên tiêu biểu, tổng số gói, tổng lượt đặt, menu | `HomeControllerTest.trangChu_controllerDuaDuLieuVaoModel` (kiểm tra từng attribute trong Model) | ✅ |
| 3 | Controller truyền dữ liệu bằng Model, không viết cứng dữ liệu trong HTML | Đọc `HomeController.index()` + `home/index.html` (mọi số liệu đều là `${...}`) | ✅ |
| 4 | `/` chuyển về `/home/index` | `HomeControllerTest.diaChiGoc_chuyenVeTrangChu` | ✅ |

## MVC-03 – Controller và xử lý request

| # | URL | Kỹ thuật | Cách kiểm tra | Kết quả |
|---|---|---|---|---|
| 1 | `/consultation/list` | `@GetMapping` | `ConsultationControllerTest.danhSach_hienTatCaGoi` | ✅ |
| 2 | `/consultation/detail/{id}` | `@PathVariable` | `chiTiet_dungGoi_coGoiCungLoai`, `chiTiet_khongTonTai_tra404CoThongBao` | ✅ |
| 3 | `/consultation/search?keyword=` | `@RequestParam` | `timTheoTuKhoa_requestParam` | ✅ |
| 4 | `/consultation/category/{id}` | `@PathVariable` | `locTheoLoai_pathVariable` | ✅ |
| 5 | `/consultation/search-price?min=&max=` | `@RequestParam` + `Optional` | `timTheoKhoangGia_optional` (có cả trường hợp bỏ trống) | ✅ |
| 6 | `/booking/form` | `@GetMapping` | `BookingControllerTest.moForm_tuTrangChiTiet_chonSanGoiVaChuyenVien` | ✅ |
| 7 | `/booking/save` | `@PostMapping` + `@ModelAttribute` | `BookingControllerTest.duLieuHopLe_luuDatabase_redirectVeDanhSach` | ✅ |
| 8 | Sau khi lưu chuyển về `/booking/list` | `redirect:` | như trên (kiểm tra `redirectedUrl`) | ✅ |
| 9 | `/system/status` | `@ResponseBody` (JSON) | `SystemAndPagesTest.systemStatus_traVeJson` | ✅ |
| 10 | Nhập sai kiểu trên URL (`?min=abc`) không ra trang lỗi 400 | `ConsultationControllerTest.nhapSaiKieu_quayVeDanhSachKemThongBao` | ✅ |

## MVC-04 – Trưng bày gói tư vấn (mục "sinh viên phải tự kiểm tra", trang 13)

| # | Nội dung kiểm tra | Cách kiểm tra | Kết quả |
|---|---|---|---|
| 1 | Dữ liệu truyền đúng từ Controller sang View | MockMvc `model().attribute(...)` trong `HomeControllerTest`, `ConsultationControllerTest` | ✅ |
| 2 | Link chi tiết đúng id | Test kiểm tra HTML có `/consultation/detail/1`; thủ công: bấm "Xem chi tiết" ở gói bất kỳ, so mã gói trên trang chi tiết | ✅ |
| 3 | Trạng thái hiển thị đúng dữ liệu | Gói 9 (Active = 0) hiện nhãn "Tạm ngừng", ảnh xám, không có nút đặt lịch: `danhSach_hienTatCaGoi`, `chiTiet_goiTamNgung_khongChoDatLich` | ✅ |
| 4 | Không hard-code danh sách trong HTML | Danh sách lặp bằng `th:each` trong `fragments/package-card.html`; loại tư vấn lấy từ bảng `ConsultationCategories` | ✅ |
| 5 | Có thông báo khi không tìm thấy dữ liệu | `timTheoTuKhoa_khongCoKetQua_hienThongBao`, loại không tồn tại trong `locTheoLoai_pathVariable` | ✅ |
| 6 | Có gói tư vấn cùng loại ở trang chi tiết | `chiTiet_dungGoi_coGoiCungLoai` (gói 1 → 2 gói cùng loại, không gồm chính nó) | ✅ |
| 7 | Dùng đủ th:text, th:each, th:href, th:src, th:if, th:unless, th:switch, th:case, th:classappend | Xem bảng "Vị trí các thuộc tính Thymeleaf" bên dưới | ✅ |
| 8 | Định dạng tiền tệ, ngày tháng | `450.000 ₫` (`#numbers.formatDecimal`), `22/09/2026` (`#temporals.format`): test kiểm tra chuỗi `450.000 ₫` | ✅ |

## MVC-05 – Form đặt lịch, data binding, upload (trang 14)

| # | Nội dung kiểm tra | Cách kiểm tra | Kết quả |
|---|---|---|---|
| 1 | Form submit đúng URL | `th:action="@{/booking/save}"` method POST; test gửi POST tới `/booking/save` | ✅ |
| 2 | Dữ liệu binding đúng object | `duLieuHopLe_luuDatabase_redirectVeDanhSach` đọc lại Booking vừa lưu: đúng trạng thái NEW, đúng giá gói, đúng file | ✅ |
| 3 | File upload nhận được | Như trên: file `minh chung.pdf` được lưu thành `<uuid>_minh_chung.pdf` và tồn tại trên đĩa | ✅ |
| 4 | File sai định dạng bị từ chối | `fileSaiDinhDang_biTuChoi` (`.exe`) | ✅ |
| 5 | Refresh sau submit không bị submit lại | **Thủ công (đã làm)**: đặt lịch thành công → F5 trang `/booking/list` → số lịch không tăng, thông báo flash biến mất | ✅ |
| 6 | Form có `enctype="multipart/form-data"`, dùng `th:object`, `th:field` | Xem `booking/form.html` | ✅ |

## MVC-06 – Validation và hiển thị lỗi (trang 15)

| # | Nội dung kiểm tra | Cách kiểm tra | Kết quả |
|---|---|---|---|
| 1 | Validation chạy phía server | Form có `novalidate` (trình duyệt không chặn); `guiFormTrong_baoLoiTatCaFieldBatBuoc` gửi form trống → 7 field báo lỗi | ✅ |
| 2 | Field lỗi hiển thị đúng | `nhapSaiDinhDang_baoLoiDungField_vaGiuDuLieuDaNhap`: email → `Email`, phone → `Pattern`, ngày quá khứ → `FutureOrPresent`, ghi chú 256 ký tự → `Size` | ✅ |
| 3 | Dữ liệu nhập sai không bị mất | Cùng test trên: HTML có `value="Nguyễn Văn Test"`; thủ công: nhập email sai rồi gửi, các ô khác vẫn giữ giá trị | ✅ |
| 4 | `BindingResult` đứng ngay sau object `@Valid` | Xem chữ ký `BookingController.save(@Valid ... form, BindingResult result, ...)` | ✅ |
| 5 | Có thông báo lỗi tổng quát ở đầu form | Test kiểm tra chuỗi "Vui lòng kiểm tra lại" | ✅ |
| 6 | Nhập đúng → chuyển về danh sách + thông báo thành công | `duLieuHopLe_luuDatabase_redirectVeDanhSach` (flash `savedBookingId`) | ✅ |
| 7 | Nhập sai kiểu (ngày "abc") | `nhapSaiKieuNgay_baoLoiTypeMismatch` | ✅ |
| 8 | Gói tạm ngừng / khung giờ lạ (sửa HTML gửi lên) bị chặn | `goiTamNgung_hoacKhungGioLa_biTuChoi` | ✅ |

## MVC-07 – Layout và đa ngôn ngữ (trang 16)

| # | Nội dung kiểm tra | Cách kiểm tra | Kết quả |
|---|---|---|---|
| 1 | Header, menu, footer dùng chung | Chỉ viết 1 lần trong `layout/header.html`, `layout/footer.html`; `SystemAndPagesTest.trangKhung_dungLayoutChung` kiểm tra có `site-header` và `site-footer` | ✅ |
| 2 | Các trang render đúng content | Mỗi trang con truyền `<main>` vào `layout/base :: view(title, content)` | ✅ |
| 3 | Đủ trang dùng layout: trang chủ, danh sách, chi tiết, giỏ, đăng nhập, tài khoản, quản trị | `/home/index`, `/consultation/list`, `/consultation/detail/1`, `/cart/index`, `/auth/login`, `/account/profile`, `/admin/index` | ✅ |
| 4 | Message key đúng (không còn `??key??`) | Mọi test MockMvc kiểm tra `not(containsString("??"))` ở cả `lang=vi` và `lang=en` | ✅ |
| 5 | Chuyển ngôn ngữ hoạt động | **Thủ công (đã làm)**: bấm EN ở trang Giới thiệu → sang trang Trợ giúp vẫn tiếng Anh (cookie lưu 30 ngày) | ✅ |
| 6 | Đổi ngôn ngữ giữ nguyên trang và từ khóa tìm kiếm | Link VI/EN dựng từ URL hiện tại (`GlobalModelAdvice`) | ✅ |

---

## Vị trí các thuộc tính Thymeleaf đề yêu cầu

| Thuộc tính | Ví dụ trong project |
|---|---|
| `th:text` | Mọi trang, vd tên gói `${pkg.name}` |
| `th:each` | `consultation/list.html` (danh sách gói), `home/help.html` (5 câu hỏi), `booking/list.html` |
| `th:href` | `@{/consultation/detail/{id}(id=${pkg.id})}` trong `fragments/package-card.html` |
| `th:src` | Ảnh gói: link ngoài hoặc `/images/...` hoặc ảnh mặc định |
| `th:if` / `th:unless` | Danh sách rỗng ↔ lưới thẻ; nút đặt lịch chỉ hiện khi gói đang mở |
| `th:switch` / `th:case` | Trạng thái gói (`package-card.html`), trạng thái lịch NEW/CONFIRMED/DONE/CANCELLED (`booking/list.html`), tiêu đề trang danh sách |
| `th:classappend` | Menu đang chọn, ngôn ngữ đang chọn, thẻ gói tạm ngừng, dòng lịch vừa đặt |
| `th:object` / `th:field` / `th:errors` / `th:errorclass` | `booking/form.html` |
| `#{...}` | Toàn bộ chữ trên giao diện, kể cả thông báo validation |

---

## Kịch bản demo thủ công khi bảo vệ (khoảng 5 phút)

1. Mở `/` → tự chuyển `/home/index`. Chỉ ra: gói nổi bật, chuyên viên tiêu biểu, các con số lấy từ database.
2. Bấm **EN** → giao diện tiếng Anh; sang trang khác vẫn giữ tiếng Anh. Bấm **VI** để quay lại.
3. Gõ "cv" ở ô tìm kiếm → `/consultation/search?keyword=cv` ra 1 gói.
4. Bấm loại "Kỹ năng sự nghiệp" → `/consultation/category/SKILL` ra 3 gói, có 1 gói "Tạm ngừng".
5. Lọc giá 300000 – 400000 → 5 gói, ô nhập giữ lại giá trị.
6. Mở `/consultation/detail/999` → thông báo không tìm thấy (HTTP 404).
7. Vào chi tiết gói 7 → bấm **Đặt lịch gói này** → form chọn sẵn gói và chuyên viên.
8. Bấm **Xác nhận** khi để trống số điện thoại, email sai → lỗi ở đầu form và dưới từng ô, dữ liệu đã nhập còn nguyên.
9. Sửa cho đúng, gửi lại → chuyển `/booking/list`, có thông báo thành công, dòng mới được tô nổi bật. Bấm F5 → không tạo lịch trùng.
10. Mở `/system/status` → JSON trạng thái hệ thống.
11. Sau khi demo: chạy lại `database/database.sql` để xóa lịch vừa tạo (test tự động cần đúng 8 lịch mẫu).

## Hạn chế đã biết của Giai đoạn 1

- Chưa có đăng nhập: `/booking/list` hiện **tất cả** lịch đặt, file đính kèm mở được nếu biết link → GĐ2 chặn bằng Interceptor.
- Trình duyệt luôn xóa file đã chọn khi trang báo lỗi tải lại → form nhắc tên file để chọn lại.
- Tìm kiếm phân biệt dấu ("phong van" không ra "Phỏng vấn") do collation mặc định của SQL Server.
- Trường hợp file lớn hơn 10MB và trường hợp database mất kết nối (`/system/status` trả 503) mới được xử lý trong code, **chưa thử thực tế**.
