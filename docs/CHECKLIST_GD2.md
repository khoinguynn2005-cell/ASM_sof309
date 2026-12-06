# Checklist kiểm thử – Giai đoạn 2 (Database, quản trị, đặt lịch và bảo mật)

Nhánh git: `gd2` · Ngày kiểm thử: 03/12/2026 · Database: `CareerPathBooking` (dữ liệu mẫu từ `database/database.sql`)

> Kết quả chạy tự động: **92/92 test pass** (`mvnw clean test`, `BUILD SUCCESS`).
> Trước khi chạy test: chạy lại `database/database.sql` (test cần đúng 8 lịch mẫu). Các test có ghi dữ liệu đều `@Transactional` nên tự rollback.

## Tài khoản mẫu (mật khẩu đều là `123456`, lưu trong DB dạng BCrypt)

| Username | Vai trò | Ghi chú |
|---|---|---|
| `admin` | ADMIN | |
| `tuan`, `nguyen` | CONSULTANT | gắn với chuyên viên #1, #2 |
| `minhlinh`, `khoa`, `mai` | STUDENT | minhlinh có 3 lịch (#1, #3, #8) |
| `locked` | STUDENT | đã khóa → không đăng nhập được |

---

## DATA – Database, Entity, Repository, CRUD

| Mã | Nội dung | Cách kiểm tra | Kết quả |
|---|---|---|---|
| DATA-01 | Script tạo DB, bảng, PK, FK, dữ liệu mẫu; mật khẩu mẫu dạng BCrypt | `DatabaseConnectionTest` (6 bảng, 7 FK) | ✅ |
| DATA-02 | Entity mapping đúng bảng/cột, quan hệ 1-n / n-1 | Hibernate `ddl-auto=validate` khi khởi động + mọi test | ✅ |
| DATA-03 | 6 Repository `extends JpaRepository`, dùng findAll/findById/save/deleteById/existsById | Đọc `repository/*`; CRUD trong `AdminTest` | ✅ |
| DATA-04 | CRUD loại tư vấn; không xóa loại còn gói | `AdminTest.loaiTuVan_themSuaXoa`, `loaiTuVan_conGoi_khongXoaDuoc` | ✅ |
| DATA-04 | CRUD gói tư vấn + upload ảnh + chọn loại từ DB + validation + sort + phân trang | `AdminTest.goiTuVan_*` (3 test) | ✅ |
| DATA-04 | Chuyên viên: lọc chuyên môn, khóa/mở, thêm/sửa/xóa | `AdminTest.chuyenVien_*` | ✅ |
| DATA-04 | Tài khoản: tìm theo username/email/role, phân quyền, khóa/mở; không tự khóa; không xóa TK đã đặt lịch | `AdminTest.taiKhoan_*` | ✅ |
| DATA-04 | Lịch đặt: xem, chi tiết, đổi trạng thái, lọc ngày/trạng thái/chuyên viên | `AdminTest.lichDat_locVaCapNhat` | ✅ |
| DATA-05 / QUERY-02 | 6 gói/trang, First/Prev/Next/Last, tổng trang, tổng bản ghi, sắp xếp giá/tên/ngày/độ phổ biến, giữ điều kiện khi chuyển trang | `ConsultationControllerTest.danhSach_hienTatCaGoi`, `sapXep_*`, `phanTrang_giuDieuKienTimKiem` | ✅ |

## QUERY – Truy vấn

| Mã | Nội dung | Vị trí | Kết quả |
|---|---|---|---|
| QUERY-01 | ≥5 Derived Query: theo loại, active, khoảng giá, tên chứa từ khóa, booking theo username | `ConsultationPackageRepository`, `BookingRepository.findByAccount_Username...` | ✅ |
| QUERY-01 | `@Query` JPQL tìm nâng cao: keyword + category + min + max + active | `ConsultationPackageRepository.search` / `searchByPopularity`; test `locKetHop_tuKhoa_loai_khoangGia` | ✅ |
| QUERY-03 | Query theo quan hệ: booking detail theo Booking, Consultant, Package, Paid, PreferredDate | `BookingDetailRepository` | ✅ |
| QUERY-04 | Native SQL | `ReportRepository.topCustomers` (`SELECT TOP 10 ...`); test `baoCao_topKhachHang_nativeSql` | ✅ |

## WEB / CART / BOOKING / ACCOUNT

| Mã | Nội dung | Cách kiểm tra | Kết quả |
|---|---|---|---|
| WEB-01 | Trang chủ: gói nổi bật (đặt nhiều) + gói mới; khách xem được trang chủ/danh sách/chi tiết | `HomeControllerTest`, `AuthFlowTest.maTranPhanQuyen_*` | ✅ |
| CART-01 | Giỏ theo session, mỗi người 1 giỏ, sửa chuyên viên/ngày/giờ, bỏ gói, xóa giỏ, tổng tạm tính | `CartCheckoutTest.khach_themGoiVaoGio_*` | ✅ |
| BOOKING-01 | Phải đăng nhập mới đặt; checkout tạo 1 Booking + N BookingDetail; xóa giỏ sau khi đặt | `CartCheckoutTest.khach_bamCheckout_phaiDangNhap`, `checkout_taoMotBookingNhieuDetail_vaXoaGio` | ✅ |
| BOOKING-01 | Student chỉ thấy lịch của mình, Consultant lịch liên quan, Admin tất cả | `CartCheckoutTest.xemLich_theoVaiTro` | ✅ |
| BOOKING-01 | Hủy lịch, gói đã từng đặt | `huyLich_theoQuyTac`, `goiDaTungDat` | ✅ |
| (thêm) | Không đặt trùng chuyên viên + ngày + giờ (với lịch khác và trong cùng giỏ) | `checkout_chuyenVienDaBanGioDo_bichan`, `checkout_haiGoiTrungGioTrongGio_bichan` | ✅ |
| ACCOUNT-01 | Đăng ký, đăng nhập, đăng xuất, hồ sơ, đổi mật khẩu, quên mật khẩu; TK inactive không đăng nhập được; không hiện mật khẩu | `AuthFlowTest` (14 test) | ✅ |

## REPORT-01 – Báo cáo (số liệu tính tay từ dữ liệu mẫu, không tính lịch #4 đã hủy)

| Báo cáo | Kết quả mong đợi | Test | Kết quả |
|---|---|---|---|
| Doanh thu theo loại | STUDY đứng đầu: 1.600.000 ₫, 3 lượt, max 750.000, min 250.000, TB 533.333; tổng 4.630.000 ₫ | `baoCao_doanhThuTheoLoai` | ✅ |
| Top 10 khách | minhlinh: 3 lịch, 2.200.000 ₫; mai chỉ còn 1 lịch | `baoCao_topKhachHang_nativeSql` | ✅ |
| Chuyên viên được đặt nhiều | #1 Nguyễn Anh Tuấn: 3 lượt, 1.350.000 ₫ | `baoCao_chuyenVienDuocDatNhieu_vaTrangBaoCao` | ✅ |

## SECURITY

| Mã | Nội dung | Cách kiểm tra | Kết quả |
|---|---|---|---|
| SECURITY-01 | Chưa đăng nhập → `/auth/login` (đăng nhập xong quay lại đúng trang); không đủ quyền → `/auth/access-denied` (403); kiểm tra tập trung ở `AuthInterceptor`, Controller không tự kiểm tra | `AuthFlowTest.khach_vaoTrangCanDangNhap_*`, `sinhVien_vaoTrangAdmin_biChan`, `consultantVaAdmin_khongDungGioDatLich`, `maTranPhanQuyen_cacTruongHopDuocPhep` | ✅ |
| SECURITY-02 | LogInterceptor ghi URL, method, username, role, thời gian, ALLOWED/BLOCKED | `AuthFlowTest.logInterceptor_ghiLogCaRequestBiChan` + xem console | ✅ |

---

## Full flow end-to-end (mục 3.2 của đề) – đã chạy thủ công trên trình duyệt ngày 03/12/2026

| # | Bước | Kết quả quan sát |
|---|---|---|
| 1 | Khách lọc `/consultation/list?category=SKILL&min=300000&max=400000&sort=price_asc` | 3 gói, ô lọc giữ giá trị |
| 2 | Khách bấm thêm gói 7 vào giỏ, chọn khung giờ 16:00-17:00 | Giỏ 1 gói, tổng 350.000 ₫ |
| 3 | Bấm "Tiếp tục đặt lịch" | Bị chuyển sang `/auth/login` |
| 4 | Đăng nhập `minhlinh` | Quay lại đúng trang xác nhận, giỏ vẫn còn, họ tên/email điền sẵn |
| 5 | Nhập SĐT, xác nhận | Tạo lịch **#9**, giỏ về 0, có nút Hủy lịch |
| 6 | Đăng xuất, đăng nhập `tuan` | Vào thẳng `/consultant/schedule`, thấy 2 buổi sắp tới của mình |
| 7 | `tuan` mở `/admin/index` | Trang "Không đủ quyền", HTTP 403 |
| 8 | Đăng nhập `admin`, mở báo cáo | Báo cáo đã cộng cả lịch #9 (4.980.000 ₫, 12 lượt) |
| 9 | Admin mở sửa gói, danh sách tài khoản bản tiếng Anh | Hiển thị đúng, không thiếu key |
| 10 | Console server | Dòng `[ACCESS] ... | BLOCKED` cho request bị chặn |
| 11 | Sau khi thử | Chạy lại `database.sql` để xóa lịch #9 |

## Lỗi GĐ1 đã sửa trên nhánh gd2 (nhánh `main` vẫn giữ nguyên cho bài Kiểm thử)

| Mã | Lỗi | Cách sửa |
|---|---|---|
| BUG-01 | `/booking/form?packageId=abc` → HTTP 400 | Nhận chuỗi rồi tự đổi sang số; sai thì bỏ qua |
| BUG-02 | `?min=NaN` / `Infinity` → HTTP 500 | Kiểm tra giá phải là số hữu hạn, không âm |
| BUG-03 | Email `a@b` được chấp nhận | Regex email bắt buộc có tên miền `.xx` |
| BUG-04 | `?lang=fr` nhưng `<html lang="fr">` | `th:lang` chỉ nhận `vi` / `en` |

## Hạn chế còn lại

- Chưa chống CSRF (không dùng Spring Security theo yêu cầu đề); đăng xuất bằng GET.
- Tìm kiếm vẫn phân biệt dấu ("phong van" không ra "Phỏng vấn") do collation `CI_AS`.
- Chưa gửi email (đăng ký, quên mật khẩu, xác nhận lịch) – thuộc phần làm thêm.
- Cookie session tên `JSESSIONID` trùng với Lab4 nếu chạy song song trên cùng trình duyệt.
