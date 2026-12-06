# Tài liệu kiểm thử – ASM "Kiểm thử nâng cao cùng AI"

Hệ thống được kiểm thử: **CareerPath Booking Portal** (thư mục gốc của project này).

## Y1 – Build lại ứng dụng (24/11/2026)

| Kiểm tra | Kết quả |
|---|---|
| Compile (`JAVA_HOME` = jdk-19, `mvnw compile`) | Thành công |
| Nạp dữ liệu mẫu `database/database.sql` | 4 loại, 7 tài khoản, 6 chuyên viên, 12 gói, 8 lịch, 12 chi tiết |
| `mvnw test` | **47/47 pass**, BUILD SUCCESS |
| Chạy app cổng 9000, mở 20 URL chính | Tất cả đúng mã HTTP mong đợi; `/system/status` báo DB UP |

Cách chạy:

```powershell
$env:JAVA_HOME = "C:\Program Files\Java\jdk-19"; .\mvnw.cmd spring-boot:run
```

## Y2 – Thiết kế Test Case & tài liệu

| File | Nội dung |
|---|---|
| [BAO_CAO_Y1_Y2.docx](BAO_CAO_Y1_Y2.docx) | Báo cáo Word Y1 + Y2 (15 trang) |
| [TEST_PLAN.md](TEST_PLAN.md) | Test Plan bản cuối (v2) |
| [TEST_CASES_v2.xlsx](TEST_CASES_v2.xlsx) | 107 test case: bìa, tổng hợp (công thức), test case theo controller, ma trận BR, lỗi, bản AI v1, nhật ký thay đổi |
| [knowledge/](knowledge) | Kho tri thức RAG: URL, business rule BR-01..32, dữ liệu mẫu |
| [ai/01_PROMPTS.md](ai/01_PROMPTS.md) | Prompt đã dùng, phiên bản AI, cách làm RAG |
| [ai/02_TEST_PLAN_v1_AI.md](ai/02_TEST_PLAN_v1_AI.md) | Test Plan do AI sinh (nguyên bản) |
| [ai/03_TEST_CASES_v1_AI.md](ai/03_TEST_CASES_v1_AI.md) | 90 test case do AI sinh (nguyên bản) |
| [ai/04_REVIEW_v1_v2.md](ai/04_REVIEW_v1_v2.md) | Rà soát: AI sai ở đâu, sửa gì, vì sao |

### Lỗi phát hiện khi kiểm chứng

| Mã | Mô tả | Mức độ |
|---|---|---|
| BUG-01 | `/booking/form?packageId=abc` trả HTTP 400 | Trung bình |
| BUG-02 | `/consultation/search-price?min=NaN` (hoặc `Infinity`) trả HTTP 500 | Cao |
| BUG-03 | Email `a@b` được chấp nhận (cần xác nhận quy tắc) | Thấp |
| BUG-04 | `?lang=fr` hiện tiếng Việt nhưng `<html lang="fr">` | Thấp |

Các lỗi trên có ở bản GĐ1 và **đã được sửa ở GĐ2**. Ở Y3 cùng một bộ kiểm tra được chạy trên cả 2 bản: GĐ1 Fail, GĐ2 Pass (xem dưới).

## Y1 (làm lại trên GĐ2) → Y6 – 03/12/2026

| File / thư mục | Nội dung |
|---|---|
| [BAO_CAO_ASSIGNMENT_Y1_Y6.docx](BAO_CAO_ASSIGNMENT_Y1_Y6.docx) | Báo cáo Word Y1–Y6 (27 trang, cập nhật 06/12/2026: ảnh minh chứng, khung Ý chính + Lý thuyết) – bản PDF: [BAO_CAO_ASSIGNMENT_Y1_Y6.pdf](BAO_CAO_ASSIGNMENT_Y1_Y6.pdf) |
| [TEST_PLAN.md](TEST_PLAN.md) | Test Plan v3 (GĐ1 + GĐ2 + Selenium + CI), §9 kết quả |
| [TEST_CASES_v3.xlsx](TEST_CASES_v3.xlsx) | 233 test case + kết quả chạy; sheet "Ket qua chay", "Thay doi v2-v3", bản AI GĐ2 nguyên bản |
| [ai/05_PROMPTS_GD2.md](ai/05_PROMPTS_GD2.md) · [ai/06_TEST_CASES_GD2_v1_AI.md](ai/06_TEST_CASES_GD2_v1_AI.md) | Prompt P4–P6 + bản AI GĐ2 (nguyên bản) |
| [ai/07_REVIEW_GD2.md](ai/07_REVIEW_GD2.md) | Rà soát AI v1 → v3 sau khi chạy JUnit |
| [ai/08_MINH_CHUNG_Y3_Y6.md](ai/08_MINH_CHUNG_Y3_Y6.md) | Y6: prompt P7–P11, Page Object AI v1 vs bản cuối, debug, giải thích YAML, review |
| [ai/y4_v1/](ai/y4_v1) | Code Selenium do AI viết (bản v1, trước review) |
| [results/](results) | CSV kết quả, log chạy (`debug/`), bằng chứng BUG GĐ1 (`gd1/`) và GĐ2 (`gd2_bugs/`), báo cáo + ảnh Selenium, ảnh minh chứng theo chức năng (`evidence/`, chạy 05/12/2026) |
| [tools/](tools) | `surefire_to_csv.py`, `run_gd1_bugs.sh`, `build_tc_v3.py` |
| `src/test/java/poly/edu/tc/` | 223 test JUnit theo mã TC |
| `src/test/java/poly/edu/selenium/` | Selenium + TestNG + Page Object, Extent report |
| `.github/workflows/ci.yml` | GitHub Actions: job smoke → job full, upload báo cáo |

Chạy test:

```powershell
$env:JAVA_HOME = "C:\Program Files\Java\jdk-19"; .\mvnw.cmd clean test
```

```powershell
$env:JAVA_HOME = "C:\Program Files\Java\jdk-19"; .\mvnw.cmd test "-Dgroups=smoke"
```

Mặc định Chrome **hiện lên** khi chạy trên máy; thêm `"-Dheadless=true"` để chạy ẩn (CI dùng cách này). Báo cáo Selenium: `target/extent-report/ExtentReport.html`.
