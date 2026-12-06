# Rà soát bản AI GĐ2 (v1) → bản cuối (v3)

| Mục | Giá trị |
|---|---|
| Đầu vào | `06_TEST_CASES_GD2_v1_AI.md`: phần A (116 TC mới, prompt P4) và phần B (sửa TC GĐ1, prompt P5) |
| Cách rà soát | Viết JUnit cho **toàn bộ** 223 TC (107 GĐ1 + 116 GĐ2), chạy trên DB dữ liệu mẫu. Case nào Fail thì đọc stack trace, rồi xác định lỗi nằm ở TC, ở script hay ở ứng dụng |
| AI hỗ trợ rà soát | Claude Opus 5.5 (`claude-opus-5-5`): đọc log Surefire, phân tích nguyên nhân, đề xuất sửa (prompt P6, P9 trong `08_MINH_CHUNG_Y3_Y6.md`) |
| Kết quả chạy | Lần 1: **220 Pass / 2 Fail / 1 Error**. Sau khi sửa: **223 / 223 Pass** (CSV: `results/Y3_run1_tc.csv`, `results/Y3_final_tc.csv`) |
| Sinh viên duyệt cuối | ☐ Đã đọc và đồng ý từng quyết định dưới đây (ký tên, ngày) |
| Đầu ra | `docs/testing/TEST_CASES_v3.xlsx`: 233 TC (thêm 10 kịch bản Selenium UI-01..UI-10). Mỗi dòng thay đổi được ghi ở sheet **"Thay doi v2-v3"** |

## 1. Case không Pass ở lần chạy đầu

| Mã | v1 (AI) | Thực tế | Lỗi ở đâu | Quyết định |
|---|---|---|---|---|
| **R1** TC-CONS-15 (từ khóa rỗng) | Phần B chỉ đổi "12 gói" thành `page.totalElements` = 12, vẫn giữ `keyword` = "" | GĐ2 trả `keyword` = **null** (từ khóa rỗng được coi như không lọc) | **TC.** AI P5 sửa được số gói nhưng bỏ sót giá trị khác trong cùng ô | Sửa kết quả mong đợi: `keyword` = null |
| **R2** TC-CONS-32 (giá âm) | Không có trong phần B, vẫn mong đợi "1 gói (gói 6)" | GĐ2 coi giá âm là tham số sai (BR-08 mới): chuyển về `/consultation/list` + thông báo. Script lỗi `NullPointerException` vì model không còn `page` | **TC.** AI P5 không nhận ra rằng BR-08 thay đổi kéo theo TC này | Sửa kết quả mong đợi theo BR-08 GĐ2; BR = BR-07, BR-08 |
| **R3** TC-ADV-02 (`langUrlEn` giữ query) | `langUrlEn` = `/consultation/search?keyword=cv&lang=en` | Script nhận `/consultation/search?lang=en` | **Script.** MockMvc `.param("keyword","cv")` không tạo query string, nên `request.getQueryString()` = null. Trên trình duyệt thật vẫn đúng | Giữ nguyên TC; sửa script thành `get("/consultation/search?keyword=cv")` |

Nhận xét: cả 3 trường hợp đều **không phải lỗi ứng dụng**. R1, R2 cho thấy AI đối chiếu quy tắc đã thay đổi chưa đầy đủ: nó tìm các TC có chữ "12 gói", nhưng không lần theo các TC chịu ảnh hưởng gián tiếp. R3 là giới hạn của công cụ kiểm thử. Nếu chỉ đọc thông báo Fail mà không đối chiếu với trình duyệt thật, rất dễ ghi nhầm thành BUG.

## 2. Lỗi GĐ1 (BUG-01..04): chạy lại để chứng minh

Phần B ghi "chạy lại trên GĐ2" cho TC-BOOK-05, TC-BOOK-15, TC-CONS-35/36, TC-ADV-05. Để có đủ **cả Fail lẫn Pass**, cùng 5 kiểm tra này được chạy trên **2 phiên bản mã**:

| Lỗi | TC | GĐ1 (commit `707408f`, `tools/run_gd1_bugs.sh`) | GĐ2 (bản hiện tại, `@Tag("bug")`) |
|---|---|---|---|
| BUG-01 | TC-BOOK-05 | Fail: `Status expected:<200> but was:<400>` | Pass |
| BUG-02 | TC-CONS-35 | Error: `SQLServerException … not a valid instance of data type float` | Pass |
| BUG-02 | TC-CONS-36 | Error: như trên (Infinity) | Pass |
| BUG-03 | TC-BOOK-15 | Fail: `Status expected:<200> but was:<302>` (đã lưu email `a@b`) | Pass |
| BUG-04 | TC-ADV-05 | Fail: trang trả `<html lang="fr">` | Pass |

Bằng chứng: `results/gd1/` (XML + TXT của Surefire) và `results/gd2_bugs/bugs_gd2.csv`.

## 3. Câu hỏi cần làm rõ

| Mã | Trạng thái v3 | Ghi chú |
|---|---|---|
| Q1 (TC-BOOK-44 đặt trùng chuyên viên + ngày + giờ) | **Đã trả lời** bằng BR-45 (GĐ2) | AI P5 đã cập nhật đúng; TC Pass |
| Q2 (TC-BOOK-43 giới hạn 100 ký tự tính trước hay sau trim) | Còn mở | Test **khóa hành vi hiện tại** (đang báo lỗi `Size`), trạng thái TC giữ "Cần làm rõ" |
| Q3 (TC-BOOK-25 chuyên viên không phụ trách gói) | Còn mở | Test khóa hành vi hiện tại (cho lưu), trạng thái TC giữ "Cần làm rõ" |

Ở bản đầu của script, nhãn Q2/Q3 của 2 test bị đảo so với sheet "Loi va cau hoi"; đã sửa lại cho khớp.

## 4. Script kiểm tra ít hơn TC (ghi rõ, không báo cáo quá mức)

| TC | TC yêu cầu | Script tự động kiểm tra | Phần còn lại |
|---|---|---|---|
| TC-AUTH-13 | Trang 403 hiện "Tài khoản minhlinh (Sinh viên)" | Có chữ "minhlinh" | Phần "(Sinh viên)" đã kiểm tra bằng mắt ở Y1 |
| TC-CHK-04 | Cảnh báo + nút đặt lịch bị vô hiệu hóa | Câu cảnh báo | Thuộc tính `disabled` cần Selenium |
| TC-BKG-09, TC-ADM-BKG-01 | Danh sách đúng thứ tự | Đúng **tập** lịch (đã sắp xếp lại) | Thứ tự hiển thị |
| TC-RPT-01 | Giá trung bình đúng | Sai số cho phép 1 đồng | Làm tròn số thực |

## 5. Nhóm smoke

Bản AI đánh dấu [SMOKE] cho 8 TC GĐ2, và v3 giữ nguyên cả 8. Riêng GĐ1, bản v2 có 12 case Smoke; v3 chỉ giữ **4** case tiêu biểu (TC-HOME-02, TC-CONS-01, TC-BOOK-07, TC-SYS-01) để job smoke chạy nhanh (máy cá nhân: smoke 30 giây, toàn bộ 1 phút 48 giây). Tổng smoke: 12 JUnit + 4 Selenium (UI-01, UI-02, UI-06, UI-10). Cột "Nhóm" trong Excel được điền **từ `@Tag("smoke")` thật trong mã**, nên Excel và CI luôn khớp nhau.

## 6. Thêm mới ở v3

- 116 TC GĐ2 của AI P4: **giữ nguyên nội dung**, vì toàn bộ đều Pass ở lần 1.
- 10 kịch bản giao diện UI-01..UI-10 (Y4): đăng ký, đăng nhập, đăng xuất, CRUD Loại tư vấn. Khi rà soát code Selenium của AI, phát hiện UI-08 có mô tả "mã không đổi được" nhưng **thiếu** lệnh kiểm tra. Đã thêm `assertTrue(page.idIsReadOnly())` (chi tiết ở `08_MINH_CHUNG_Y3_Y6.md` mục 5).

## 7. Đánh giá chất lượng bản AI GĐ2

| Tiêu chí | Kết quả |
|---|---|
| Phần A (TC mới) | 116/116 Pass ở lần chạy đầu. Kết quả mong đợi đủ cụ thể để tự động hóa trực tiếp (URL, View, câu thông báo, số bản ghi) |
| Phần B (sửa TC cũ) | 17 dòng đúng; **bỏ sót 2 TC** (R1, R2), tức khoảng 2% số TC GĐ1 |
| Nguyên nhân chính | RAG đưa vào danh sách quy tắc đã đổi, nhưng AI không truy vết đủ TC bị ảnh hưởng gián tiếp |
| Bài học | Phải **chạy** TC (Y3) mới phát hiện được; đọc lại bằng mắt bản v1 không thấy 2 lỗi này |
