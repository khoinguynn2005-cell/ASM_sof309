# Test Plan – CareerPath Booking Portal (v3, Giai đoạn 2)

> v1 do AI sinh (`ai/02_TEST_PLAN_v1_AI.md`), v2 chỉnh cho GĐ1 (`ai/04_REVIEW_v1_v2.md`).
> v3 mở rộng cho Giai đoạn 2 (đăng nhập, phân quyền, giỏ, quản trị, báo cáo) và bổ sung Y3–Y5 (JUnit, Selenium, GitHub Actions).

## 1. Mục tiêu
- Xác nhận các phương thức Controller của **cả GĐ1 và GĐ2** xử lý đúng request, trả đúng View / redirect / mã HTTP, đưa đúng dữ liệu vào Model, tuân thủ BR-01..BR-59 (`knowledge/KB02_business_rules.md`).
- Chứng minh 4 lỗi GĐ1 (BUG-01..04) **Fail trên GĐ1** và **Pass trên GĐ2** (kiểm thử hồi quy).
- Tự động hóa: JUnit (Y3), Selenium (Y4), chạy trên GitHub Actions khi push / PR (Y5).

## 2. Phạm vi
**Trong phạm vi:**
| Nhóm | Thành phần |
|---|---|
| GĐ1 (107 TC, v2 có cập nhật) | HomeController, ConsultationController, BookingController, SystemController, GlobalExceptionHandler, GlobalModelAdvice, đa ngôn ngữ |
| GĐ2 (TC mới) | AuthController, AuthInterceptor, LogInterceptor, AccountController, CartController, BookingController (checkout / list / detail / cancel / my-packages / attachment), ConsultantScheduleController, 5 trang CRUD quản trị, AdminReportController |
| Giao diện (Selenium) | Đăng ký, đăng nhập, CRUD trang quản trị **Loại tư vấn** (`/admin/category`) |

**Ngoài phạm vi:** hiệu năng / tải; kiểm thử bảo mật chuyên sâu (pentest); nhiều trình duyệt (chỉ Chrome); gửi email thật.

## 3. Chiến lược & kỹ thuật thiết kế
| Kỹ thuật | Áp dụng cho |
|---|---|
| Phân vùng tương đương (EP) | Từ khóa, mã loại, mã gói, đuôi file, vai trò, trạng thái lịch, bộ lọc quản trị |
| Giá trị biên (BVA) | Họ tên / email 100, ghi chú 255, SĐT 10–11 số, ngày (hôm qua / hôm nay), file 5MB / 10MB, username 3/4 ký tự, mật khẩu 5/6 ký tự, mã loại 1/2/20/21 ký tự, thời lượng gói 14/15/480/481 |
| Bảng quyết định (DT) | Ma trận URL × vai trò (GUEST / STUDENT / CONSULTANT / ADMIN), gói × chuyên viên, tài khoản khóa × mật khẩu đúng/sai, xóa khi còn dữ liệu liên quan |
| Chuyển trạng thái (ST) | PRG + flash; bị chặn → đăng nhập → quay lại đúng trang; giỏ → checkout → lịch NEW; NEW → CONFIRMED → CANCELLED; khóa / mở tài khoản |
| Đoán lỗi (EG) | Tham số sai kiểu, `NaN`, ký tự đại diện SQL, XSS, path traversal, tự khóa / tự hạ quyền admin, xem / hủy lịch của người khác, session fixation |
| Use case (UC) | Luồng chính của từng chức năng |

## 4. Mức độ, công cụ & nhóm test
| Mức | Công cụ | Vị trí | Yêu cầu |
|---|---|---|---|
| Controller + DB thật | JUnit 5 + Spring MockMvc, `@Transactional` rollback | `src/test/java/poly/edu/**` | Y3 |
| Giao diện end-to-end | Selenium 4 + TestNG + Page Object, Chrome headless, Extent Reports | `src/test/java/poly/edu/selenium/**` | Y4 |
| CI | GitHub Actions + SQL Server service container | `.github/workflows/ci.yml` | Y5 |

**Nhóm test:**
- `smoke`: case ưu tiên Cao đánh dấu [SMOKE] (JUnit `@Tag("smoke")`, TestNG `groups = "smoke"`). Chạy trước, nếu fail thì dừng.
- `regression`: toàn bộ còn lại.

Lệnh chạy: `mvnw test -Dgroups=smoke` (smoke JUnit), `mvnw test` (toàn bộ JUnit + TestNG).

## 5. Môi trường & dữ liệu
- Windows 11, **JDK 19** (`JAVA_HOME` trỏ jdk-19), Maven Wrapper; CI: Ubuntu + Temurin 17.
- SQL Server Express (`MSSQL$SQLEXPRESS`), database `CareerPathBooking`; CI: image `mcr.microsoft.com/mssql/server:2022-latest`.
- Mật khẩu DB **không** ghi trong mã: máy cá nhân dùng `db.properties` (gitignore), CI dùng GitHub Secret `DB_PASSWORD`.
- App chạy cổng 9000 (thủ công), 9001 khi kiểm tra Y1; Selenium dùng cổng ngẫu nhiên (`RANDOM_PORT`).
- Dữ liệu: `database/database.sql` (12 gói, 6 chuyên viên, 7 tài khoản, 8 lịch). Ngày lịch mẫu tương đối với ngày nạp (H). Nạp lại trước mỗi đợt test.
- Tài khoản mẫu: admin, nguyen, tuan, minhlinh, khoa, mai, locked (mật khẩu 123456; lịch #7 là của khách chưa có tài khoản).

## 6. Tiêu chí
- **Bắt đầu:** build thành công, 92 test JUnit sẵn có pass, DB có dữ liệu mẫu.
- **Tạm dừng:** nhóm smoke fail trên CI → không chạy nhóm regression.
- **Kết thúc:** 100% case Smoke pass; 100% case ưu tiên Cao đã chạy; mọi case Fail có mã lỗi (BUG-xx) và hướng xử lý; Selenium 3 luồng pass; workflow CI xanh và có report.

## 7. Rủi ro
| Rủi ro | Giảm thiểu |
|---|---|
| Test ghi dữ liệu làm đổi số liệu mong đợi | JUnit `@Transactional` rollback; Selenium tự xóa dữ liệu đã tạo; nạp lại `database.sql` trước mỗi đợt |
| Ngày phụ thuộc ngày chạy | Ngày tương đối (`LocalDate.now() ± n`), dữ liệu mẫu dùng `DATEADD` |
| Selenium không ổn định (chờ trang) | `WebDriverWait` + Page Object, không dùng `Thread.sleep` |
| CI không có SQL Server / sai mật khẩu | Service container + secret; bước chờ SQL Server sẵn sàng trước khi nạp dữ liệu |
| Chrome trên CI khác máy cá nhân | Selenium Manager tự tải driver khớp phiên bản Chrome |
| Phiên đăng nhập dùng chung giữa test | Mỗi test tạo `MockHttpSession` riêng (`TestSessions`); Selenium mỗi lớp một trình duyệt |

## 8. Lịch thực hiện
| Bước | Nội dung | Kết quả |
|---|---|---|
| Y1 | Dựng lại app GĐ2, kiểm tra ma trận URL × vai trò | `results/Y1_url_matrix_gd2.md` |
| Y2 | KB cập nhật GĐ2 → P4/P5 → v1 AI → rà soát → v3 | `ai/05..07`, `TEST_CASES_v3.xlsx` |
| Y3 | JUnit theo mã TC, chạy, điền kết quả; chứng minh BUG-01..04 trên GĐ1 | surefire report, cột Kết quả thực tế |
| Y4 | Selenium + TestNG + Page Object | Extent report |
| Y5 | GitHub Actions | workflow + artifact |
| Y6 | Minh chứng AI | `ai/08_MINH_CHUNG_Y3_Y6.md` |

## 9. Kết quả (chạy ngày 03/12/2026, máy cá nhân)
| Hạng mục | Kết quả |
|---|---|
| Test case v3 | 233 (107 GĐ1 + 116 GĐ2 + 10 giao diện): **231 Pass**, 2 "Cần làm rõ" (TC-BOOK-25, TC-BOOK-43: test Pass nhưng quy tắc chờ chủ sản phẩm – Q3, Q2) |
| JUnit theo TC – lần 1 | 220 Pass / 2 Fail / 1 Error → nguyên nhân: 2 TC sai (R1, R2), 1 script sai (R3); không có lỗi ứng dụng |
| JUnit theo TC – lần cuối | **223 / 223 Pass** (`results/Y3_final_tc.csv`) |
| Toàn bộ `mvnw clean test` | JUnit (cả test cũ của dự án) + 10 Selenium: 0 Fail, BUILD SUCCESS, 1 phút 48 giây |
| Smoke (`-Dgroups=smoke`) | 12 JUnit + 4 Selenium Pass, 30 giây |
| Lỗi GĐ1 (BUG-01..04) | Chạy trên commit `707408f`: 3 Fail + 2 Error; trên GĐ2: 5/5 Pass → đã sửa |
| Selenium (Y4) | 10/10 Pass, Extent report + ảnh `results/selenium/` |
| CI (Y5) | YAML hợp lệ, lệnh của 2 job chạy đúng trên máy cá nhân; **chưa chạy trên GitHub** (chưa push, cần secret `DB_PASSWORD`) |

Đánh giá theo tiêu chí kết thúc (§6): smoke 100% Pass; mọi case ưu tiên Cao đã chạy; mọi case Fail đã có mã lỗi / quyết định; Selenium 3 luồng Pass. Riêng tiêu chí "workflow CI xanh" **chưa đạt** vì chưa chạy trên GitHub.
Chi tiết: sheet "Tong hop", "Ket qua chay" của `TEST_CASES_v3.xlsx`; rà soát `ai/07_REVIEW_GD2.md`; minh chứng AI `ai/08_MINH_CHUNG_Y3_Y6.md`.

## 10. Bàn giao
- `docs/testing/TEST_PLAN.md` (tài liệu này)
- `docs/testing/TEST_CASES_v3.xlsx`: bộ test case, kết quả chạy, bản AI, nhật ký thay đổi, danh sách lỗi
- `docs/testing/knowledge/`: kho tri thức RAG; `docs/testing/ai/`: prompt, bản AI sinh, rà soát
- Mã test: JUnit, TestNG, Selenium trong `src/test/java`; workflow `.github/workflows/ci.yml`
