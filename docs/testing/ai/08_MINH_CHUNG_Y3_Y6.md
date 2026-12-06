# Y6 – Minh chứng sử dụng AI (Y3 → Y5)

| Mục | Giá trị |
|---|---|
| Công cụ / mô hình | Claude Code (chế độ agent) – **Claude Opus 5.5** (`claude-opus-5-5`) |
| Ngày | 03/12/2026 |
| Cách làm việc | Sinh viên giao từng bước và **duyệt kế hoạch trước khi AI viết code**. Các prompt P7–P11 bên dưới là yêu cầu của từng bước. AI đọc mã nguồn, viết code, chạy lệnh, đọc log; sinh viên xem kết quả và quyết định giữ / sửa |
| Bản AI gốc được lưu lại | Test case GĐ2: `06_TEST_CASES_GD2_v1_AI.md`. Code Selenium v1: `ai/y4_v1/`. Log chạy lần đầu: `results/debug/` |

Bảng đối chiếu với yêu cầu Y6:

| Yêu cầu Y6 | Mục |
|---|---|
| Thiết kế test với AI | §1 (P4–P6, P7) |
| Page Object: prompt + code AI vs code cuối | §2 |
| Debug: stack trace + phân tích của AI | §3 (D1, D2, D3) |
| GitHub Actions YAML + giải thích | §4 |
| Review: danh sách gợi ý + quyết định của sinh viên | §5 |

---

## 1. Thiết kế test và sinh script JUnit (Y2 → Y3)

Thiết kế test case: prompt P4, P5 (RAG với `knowledge/KB01..KB03`) ở `05_PROMPTS_GD2.md`; rà soát v1 → v3 ở `07_REVIEW_GD2.md`.

### P7 – Sinh JUnit từ test case

```text
Ngữ cảnh: ứng dụng Spring Boot 4 (Spring MVC + Thymeleaf + JPA, SQL Server), dữ liệu mẫu database/database.sql.
Đầu vào: 107 TC GĐ1 (TEST_CASES_v2.xlsx) + 116 TC GĐ2 (06_TEST_CASES_GD2_v1_AI.md, phần A) + phần B.
Yêu cầu:
1. Mỗi TC = 1 phương thức @Test, @DisplayName("<Mã TC>: <tiêu đề ngắn>") để báo cáo Surefire hiện mã TC.
2. Dùng MockMvc + @SpringBootTest + @Transactional (rollback, không làm bẩn DB mẫu).
   Chỉ dùng server thật (RANDOM_PORT) khi MockMvc không mô phỏng được (giới hạn upload multipart).
3. Kết quả mong đợi so sánh CHÍNH XÁC: mã HTTP, View, URL redirect, thuộc tính Model, câu thông báo, số bản ghi.
4. Đánh @Tag("smoke") cho case [SMOKE]; @Tag("bug") cho case chứng minh BUG-01..04.
5. Không sửa kết quả mong đợi để test "xanh": case nào Fail thì giữ nguyên và báo lại kèm stack trace.
6. Gom code dùng chung vào lớp cha (đăng nhập theo vai trò, lấy đủ các trang của danh sách phân trang).
```

Kết quả: 11 lớp test trong `src/test/java/poly/edu/tc/` (223 TC). Lớp cha `TcSupport` và `TestSessions` tạo session đăng nhập sẵn cho STUDENT, CONSULTANT, ADMIN. Lần chạy đầu: 220 Pass / 2 Fail / 1 Error, xem D2.

---

## 2. Page Object Selenium (Y4)

### P8 – Prompt

```text
Viết test Selenium (TestNG) cho 3 chức năng: đăng ký, đăng nhập (+ đăng xuất), CRUD trang /admin/category/index.
- Mô hình Page Object: BasePage (chờ, nhập liệu, đọc thông báo, lỗi dưới ô) + LoginPage, SignUpPage, AdminCategoryPage.
  Lớp test KHÔNG chứa By/locator, chỉ gọi hàm nghiệp vụ.
- App chạy bằng @SpringBootTest(webEnvironment = RANDOM_PORT) trong cùng lần mvnw test (không cần chạy app tay).
- Chrome headless mặc định (CI), -Dheadless=false để xem trình duyệt.
- TestNG groups smoke / regression; báo cáo Extent HTML, đính kèm ảnh khi lỗi.
- Dữ liệu tự sinh (username theo thời gian), tự dọn sau khi chạy để chạy lại nhiều lần được.
- Kịch bản: UI-01 đăng ký hợp lệ, UI-02 đăng nhập bằng tài khoản vừa tạo, UI-03 đăng xuất, UI-04 đăng ký sai,
  UI-05 sai mật khẩu, UI-06 thêm loại, UI-07 thêm trùng mã, UI-08 sửa tên, UI-09 xóa loại còn gói, UI-10 xóa loại.
```

### Code AI v1 và code cuối

- **Bản AI v1 (nguyên bản):** `docs/testing/ai/y4_v1/`. Chạy lần đầu được **10/10 Pass** (`results/debug/Y4_run1_selenium.log`).
- **Bản cuối:** `src/test/java/poly/edu/selenium/`, sau khi áp dụng 4 gợi ý review (§5). Chạy lại 10/10 Pass, kèm ảnh `results/selenium/screens/UI-01..UI-10.png` và báo cáo `results/selenium/ExtentReport.html`.

| File | AI v1 | Bản cuối | Lý do |
|---|---|---|---|
| `pages/BasePage` | Chỉ có `click()` | Thêm `clickAndWaitForNewPage()` (chờ thẻ `html` cũ "stale"), `clickConfirmAndWaitForNewPage()` | #1: kiểm tra URL ngay sau click dễ chập chờn trên máy CI chậm |
| `pages/AdminCategoryPage` | Tìm `By.linkText("Sửa")`, `button.danger` | Tìm theo `a[href$='/admin/category/edit/ID']`, `form[action$='/delete/ID'] button` | #2: đổi ngôn ngữ (`?lang=en`) thì chữ "Sửa" thành "Edit", kịch bản hỏng |
| `pages/AdminCategoryPage` | `edit(id, newName)` một bước | `openEdit(id)` + `rename(newName)` | Cho phép kiểm tra trạng thái form giữa 2 bước (UI-08) |
| `AdminCategoryCrudUiTest.update` | Không kiểm tra ô Mã loại | `assertTrue(page.idIsReadOnly())` | Phát hiện khi review: mô tả có "mã không đổi được" nhưng code thiếu kiểm tra |
| `SignUpLoginUiTest`, `AdminCategoryCrudUiTest` | Chỉ dùng `priority` | Thêm `dependsOnMethods` cho UI-02, UI-03, UI-10 | #3: UI-01 lỗi thì UI-02 báo Skipped (rõ nguyên nhân) thay vì Fail dây chuyền |
| `ExtentReportListener` | Chỉ chụp ảnh khi Fail | Chụp ảnh cả khi Pass | #4: cần ảnh làm minh chứng trong báo cáo |

Ví dụ đoạn thay đổi chính:

```java
// AI v1 – AdminCategoryPage
public void delete(String id) {
    driver.findElement(row(id)).findElement(By.cssSelector("button.danger")).click();
    wait.until(ExpectedConditions.alertIsPresent()).accept();
}

// Bản cuối – tìm theo action của form, chờ trang tải lại xong
private static By deleteButton(String id) {
    return By.cssSelector("form[action$='/admin/category/delete/" + id + "'] button[type=submit]");
}
public void delete(String id) {
    clickConfirmAndWaitForNewPage(driver.findElement(deleteButton(id)));
}
```

---

## 3. Debug với AI

### P9 – Prompt dùng cho mọi lần debug

```text
Đây là log Maven/Surefire của lần chạy test vừa rồi (dán log). Hãy:
1. Chỉ ra dòng lỗi gốc (root cause), không chỉ dòng lỗi cuối.
2. Phân loại: lỗi cấu hình / lỗi script test / test case sai / lỗi ứng dụng thật.
3. Đề xuất cách sửa nhỏ nhất; KHÔNG sửa kết quả mong đợi chỉ để test qua.
4. Nói cách kiểm chứng sau khi sửa.
```

### D1 – Surefire không tìm được test JUnit 6 (lỗi cấu hình)

Log: `results/debug/D1_surefire_junit6_discovery.log`

```text
[ERROR] There was an error in the forked process
[ERROR] TestEngine with ID 'junit-jupiter' failed to discover tests
[ERROR] org.apache.maven.surefire.booter.SurefireBooterForkException: There was an error in the forked process
```

| Phân tích của AI | |
|---|---|
| Bối cảnh | Lỗi xuất hiện ngay sau khi thêm `surefire-testng` (để chạy Selenium/TestNG chung với JUnit) |
| Nguyên nhân | Khi khai báo provider tường minh, Surefire 3.5.6 tự nạp `junit-platform-launcher` **1.x**, trong khi Spring Boot 4.2 dùng JUnit Jupiter **6**. Launcher cũ không tương thích với engine mới, nên bước discover thất bại |
| Loại | Cấu hình build |
| Cách sửa | Khai báo dependency `org.junit.platform:junit-platform-launcher` (phiên bản do Spring Boot quản lý) scope test, để launcher cùng thế hệ với Jupiter 6 |
| Kiểm chứng | `mvnw test`: JUnit và TestNG cùng chạy trong 1 lần build; báo cáo có cả 2 loại |

Một lỗi nhỏ đi kèm: AI đề xuất `surefire-testng 3.6.1` nhưng Maven báo 404 (phiên bản không tồn tại). AI tra lại và chốt dùng 3.5.6 cho cả plugin lẫn 2 provider. Trường hợp này cho thấy **AI có thể "bịa" số phiên bản**, nên phải chạy thử mới biết.

### D2 – Lần chạy JUnit đầu: 2 Fail + 1 Error

Log: `results/debug/D2_Y3_run1_failures.log`

```text
[ERROR] poly.edu.tc.Gd1HomeConsultationTcTest.cons15 <<< FAILURE!
java.lang.AssertionError: Model attribute 'keyword' expected:<> but was:<null>

[ERROR] poly.edu.tc.Gd1HomeConsultationTcTest.cons32 <<< ERROR!
java.lang.NullPointerException: Cannot invoke "org.springframework.data.domain.Page.getContent()" because "p" is null
	at poly.edu.tc.TcSupport.allPackageIds(TcSupport.java:65)

[ERROR] poly.edu.tc.Gd1SystemPagesTcTest.adv02 <<< FAILURE!
java.lang.AssertionError: Model attribute 'langUrlEn' expected:</consultation/search?keyword=cv&lang=en>
    but was:</consultation/search?lang=en>
```

| Case | Phân tích của AI | Loại | Quyết định |
|---|---|---|---|
| cons15 | GĐ2 bỏ qua từ khóa rỗng và đặt `keyword` = null. TC v1 vẫn mong đợi "" | TC sai | Sửa TC (R1) |
| cons32 | NPE nằm ở **script**, nhưng gốc rễ là response không còn Model `page`: GĐ2 chuyển hướng giá âm về danh sách (BR-08). Không nên vá script bằng kiểm tra null, vì làm vậy sẽ che mất thay đổi nghiệp vụ | TC lỗi thời | Sửa TC (R2) |
| adv02 | Mở URL bằng trình duyệt thật thì `langUrlEn` đúng. MockMvc `.param()` chỉ thêm tham số, **không** tạo query string, nên `getQueryString()` = null | Script sai | Sửa script, giữ TC (R3) |

Có một lỗi tạm thời không lặp lại: "Read timed out" khi nạp context (24 Error, 1 lớp chạy 274 giây). AI kiểm tra SQL Server và không thấy phiên nào bị khóa. Chạy lại thì Pass, nên được ghi nhận là sự cố môi trường, không sửa code.

### D3 – Lỗi thật của ứng dụng GĐ1 (BUG-02)

Log: `results/gd1/poly.edu.BugRegressionGd1Test.txt` (chạy trên commit `707408f`)

```text
poly.edu.BugRegressionGd1Test.TC_CONS_35 <<< ERROR!
jakarta.servlet.ServletException: Request processing failed:
  org.springframework.dao.InvalidDataAccessResourceUsageException: JDBC exception executing SQL
  [The incoming tabular data stream (TDS) remote procedure call (RPC) protocol stream is incorrect.
   Parameter 3 (""): The supplied value is not a valid instance of data type float. ...]
```

| Phân tích của AI | |
|---|---|
| Nguyên nhân | Spring chuyển chuỗi `NaN` / `Infinity` thành `Double` **hợp lệ** nên không vào nhánh "sai kiểu". Repository truyền `Double.NaN` xuống SQL Server, mà kiểu `float` của SQL Server không chứa được NaN, nên phát sinh lỗi TDS và HTTP 500 |
| Loại | Lỗi ứng dụng thật (BUG-02, mức Cao) |
| Cách sửa (đã có ở GĐ2) | Kiểm tra `Double.isFinite(min/max)` trong controller; không hữu hạn thì chuyển về danh sách + `consultation.invalidParam` |
| Kiểm chứng | Cùng test: GĐ1 Error, GĐ2 Pass (`results/gd2_bugs/bugs_gd2.csv`) |

---

## 4. GitHub Actions (Y5)

### P10 – Prompt

```text
Viết .github/workflows/ci.yml cho project Maven (mvnw), Java 17, DB SQL Server:
- Chạy khi push và pull request vào main; cho phép bấm chạy tay.
- Job smoke chạy trước (mvnw test -Dgroups=smoke); job full chỉ chạy khi smoke xanh.
- DB: SQL Server trong service container, nạp database/database.sql (tiếng Việt UTF-8).
- Mật khẩu DB lấy từ GitHub Secret, không ghi trong file.
- Upload báo cáo JUnit XML, TestNG, Extent HTML làm artifact, kể cả khi test fail.
- In bảng kết quả theo mã TC vào trang tóm tắt của lần chạy.
```

### Giải thích file `.github/workflows/ci.yml`

| Khối | Ý nghĩa |
|---|---|
| `on: push / pull_request / workflow_dispatch` | Chạy mỗi lần push (mọi nhánh), mỗi PR vào `main`, hoặc bấm tay trên tab Actions |
| `concurrency` + `cancel-in-progress` | Push liên tiếp trên cùng nhánh thì hủy lần chạy cũ, tiết kiệm thời gian runner |
| `env: DB_PASSWORD: ${{ secrets.DB_PASSWORD }}` | `application.properties` đọc `spring.datasource.password=${DB_PASSWORD:}`, nên mật khẩu không nằm trong mã nguồn |
| `services: mssql` (image `mssql/server:2022-latest`) | Mỗi job có một SQL Server riêng, sạch, mở cổng 1433 |
| Step "Chờ SQL Server … nạp database.sql" | Lặp `SELECT 1` tối đa 30 lần (SQL Server khởi động chậm), sau đó `sqlcmd -f 65001 -b`: đọc UTF-8 giữ tiếng Việt; lỗi SQL thì step fail |
| `actions/setup-java@v4` + `cache: maven` | JDK 17 Temurin; cache thư viện Maven giữa các lần chạy |
| Job `smoke`: `./mvnw -B test -Dgroups=smoke` | `-Dgroups` lọc **cả** JUnit `@Tag("smoke")` lẫn TestNG `groups="smoke"`: 12 JUnit + 4 Selenium |
| Job `full`: `needs: smoke` | Chỉ chạy toàn bộ (JUnit + Selenium headless, Chrome có sẵn trên runner Ubuntu) khi smoke đã Pass |
| Step "Tóm tắt kết quả" (`if: always()`) | `tools/surefire_to_csv.py` đổi XML Surefire thành bảng theo mã TC, rồi ghi vào `$GITHUB_STEP_SUMMARY` |
| `actions/upload-artifact@v4` (`if: always()`) | Upload `target/surefire-reports/` (JUnit XML, TestNG HTML), `target/extent-report/`, `tc-results.csv`, giữ 14 ngày; test fail vẫn tải được báo cáo về |

### Kiểm chứng

| Việc | Kết quả |
|---|---|
| Cú pháp YAML | Hợp lệ (parse bằng PyYAML) |
| Lệnh của job smoke chạy trên máy cá nhân | `mvnw -B test -Dgroups=smoke`: 12 JUnit + 4 TestNG Pass, 30 giây (`results/debug/Y5_local_smoke.log`) |
| Lệnh của job full | `mvnw -B clean test`: toàn bộ JUnit + 10 Selenium Pass, 1 phút 48 giây (`results/debug/Y3Y4_final_run2.log`) |
| Chạy trên GitHub | **Chưa chạy**: sinh viên chưa commit / push. Trước khi push cần tạo secret `DB_PASSWORD` (Settings → Secrets and variables → Actions) |

Phát hiện thêm khi làm Y5: bản GĐ2 trước đó ghi cứng mật khẩu DB làm giá trị mặc định trong `application.properties`. Đã đổi thành `${DB_PASSWORD:}`; máy cá nhân lấy mật khẩu từ `db.properties` (không đưa lên git).

---

## 5. Review code test với AI

### P11 – Prompt

```text
Review bộ test Selenium vừa viết (ai/y4_v1) như một reviewer khó tính:
- Chỗ nào dễ chập chờn (flaky) khi chạy trên CI?
- Locator nào dễ gãy khi giao diện đổi?
- Test nào phụ thuộc nhau mà chưa khai báo?
- Mô tả test nào không khớp với lệnh assert?
Liệt kê gợi ý, mức độ khuyên dùng, lợi / hại. Không tự sửa – chờ tôi chọn.
```

### Danh sách gợi ý của AI và quyết định của sinh viên

| # | Gợi ý của AI | AI khuyên | Quyết định của sinh viên | Lý do |
|---|---|---|---|---|
| 1 | Chờ trang mới tải xong (`stalenessOf`) sau mỗi lần submit, thay vì đọc URL ngay | Nên làm | **Áp dụng** | Tránh Fail ngẫu nhiên trên runner CI chậm |
| 2 | Tìm nút Sửa / Xóa theo `href` / `action` thay vì theo chữ | Nên làm | **Áp dụng** | Kịch bản không hỏng khi đổi ngôn ngữ |
| 3 | `dependsOnMethods` cho UI-02, UI-03, UI-10 | Nên làm | **Áp dụng** | Lỗi dây chuyền hiện thành Skipped, dễ đọc báo cáo |
| 4 | Chụp ảnh cả khi Pass | Tùy chọn | **Áp dụng** | Cần ảnh minh chứng cho báo cáo |
| 5 | Dùng `PageFactory` / `@FindBy` | Không cần | Không áp dụng | Cách `By` + `findElement` hiện tại rõ ràng hơn, không bị lỗi phần tử cũ sau khi tải lại trang |
| 6 | Viết lại UI-04 bằng dữ liệu tham số hóa (mỗi ô sai là 1 lần chạy) | Không cần | Không áp dụng | 1 lần submit kiểm tra được đồng thời 3 lỗi dưới ô; tách ra làm chậm bộ test |
| 7 | Chạy thêm trên Firefox | Không cần | Không áp dụng | Yêu cầu ASM không đòi đa trình duyệt; runner CI có sẵn Chrome |
| 8 | (Phát hiện khi review) UI-08 mô tả "mã không đổi được" nhưng không có assert | Bắt buộc | **Áp dụng** | Mô tả và kiểm tra phải khớp nhau |

Kết quả sau review: chạy lại 10/10 Pass. Thứ tự chạy, thời gian và ảnh nằm ở `results/selenium/`.

### Nhận xét chung về việc dùng AI

| Điểm mạnh | Điểm phải kiểm soát |
|---|---|
| Sinh nhanh 116 TC có kết quả mong đợi cụ thể; 100% Pass ngay lần đầu | Bỏ sót TC bị ảnh hưởng gián tiếp khi quy tắc thay đổi (R1, R2) |
| Đọc stack trace dài, tách đúng lỗi cấu hình / script / TC / ứng dụng | "Bịa" phiên bản thư viện không tồn tại (surefire 3.6.1) |
| Viết Page Object, YAML CI đúng cấu trúc ngay bản đầu | Code đầu chạy Pass nhưng vẫn có điểm dễ chập chờn và một assert bị thiếu; chỉ phát hiện được nhờ review |
| | Mọi kết quả AI đưa ra đều phải **chạy thật** để kiểm chứng; sinh viên quyết định cuối cùng |
