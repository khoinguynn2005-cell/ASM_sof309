# Y2 – Nhật ký prompt Gen AI + RAG

| Mục | Giá trị |
|---|---|
| Công cụ | Claude Code (ứng dụng Claude desktop, tab Code) |
| Mô hình | **Claude Opus 5.5** (`claude-opus-5-5`) |
| Ngày | 24/11/2026 |
| Kỹ thuật RAG | Không dùng vector DB. "Kho tri thức" là 3 file Markdown trong `docs/testing/knowledge/`, được **truy xuất theo phần** và đưa vào ngữ cảnh của từng prompt (bảng dưới). Prompt yêu cầu AI chỉ dựa vào kho tri thức. |
| Giới hạn cần biết | Kho tri thức được AI lập từ đề bài + mã nguồn trong **cùng phiên làm việc**, nên bản v1 không hoàn toàn độc lập với code. Muốn kiểm tra khách quan hơn: mở phiên AI mới, chỉ đính kèm 3 file KB rồi chạy lại P2 và so sánh. |

## Kho tri thức (knowledge base)

| File | Nội dung | Dùng cho prompt |
|---|---|---|
| `KB01_tong_quan_url.md` | Tổng quan hệ thống, 21 phương thức controller, URL, tham số, Model, mã HTTP | P1, P2, P3 |
| `KB02_business_rules.md` | 32 quy tắc nghiệp vụ BR-01..BR-32 (validation, luồng PRG, upload...) | P1, P2, P3 |
| `KB03_du_lieu_mau.md` | Dữ liệu mẫu (12 gói, 6 chuyên viên, 8 lịch) để tính kết quả mong đợi | P2, P3 |

---

## P1 – Sinh Test Plan ngắn gọn

**Ngữ cảnh đưa kèm:** KB01 + KB02

```text
Bạn là Test Lead. Dựa DUY NHẤT vào tài liệu nghiệp vụ đính kèm (KB01, KB02) của hệ thống
CareerPath Booking Portal (Spring Boot MVC, Giai đoạn 1), hãy viết một Test Plan NGẮN GỌN
(tối đa 1-2 trang) bằng tiếng Việt cho việc kiểm thử các phương thức Controller.

Bắt buộc có các mục:
1. Mục tiêu
2. Phạm vi: trong phạm vi / ngoài phạm vi (nêu rõ chức năng GĐ2 chưa có)
3. Chiến lược & kỹ thuật thiết kế test (phân vùng tương đương, giá trị biên, bảng quyết định,
   chuyển trạng thái, đoán lỗi) – nói kỹ thuật nào áp dụng cho chức năng nào
4. Mức độ kiểm thử và công cụ dự kiến (JUnit 5 + MockMvc cho Y3, Selenium cho Y4)
5. Môi trường & dữ liệu test
6. Tiêu chí bắt đầu / kết thúc (entry / exit)
7. Rủi ro và cách giảm thiểu
8. Sản phẩm bàn giao

Không bịa thêm chức năng không có trong tài liệu. Chỗ nào tài liệu không nói rõ thì ghi
"Cần làm rõ" thay vì tự giả định.
```

**Kết quả AI (nguyên bản):** `02_TEST_PLAN_v1_AI.md`

---

## P2 – Sinh bộ Test Case chi tiết

**Ngữ cảnh đưa kèm:** KB01 + KB02 + KB03

```text
Tiếp tục vai trò Test Designer. Dựa DUY NHẤT vào KB01, KB02, KB03, hãy thiết kế bộ test case
chi tiết cho TẤT CẢ 21 phương thức Controller trong bảng "Bản đồ phương thức Controller" (KB01).

Yêu cầu:
- Mỗi test case là 1 dòng bảng Markdown với các cột:
  ID | Phương thức | Kỹ thuật | Tiêu đề | Tiền điều kiện | Bước / Dữ liệu vào | Kết quả mong đợi | BR | Ưu tiên
- ID theo dạng TC-<NHÓM>-<số>: HOME, CONS, BOOK, SYS, PAGE, ADV.
- Kỹ thuật ghi rõ: EP (phân vùng tương đương), BVA (giá trị biên), DT (bảng quyết định),
  ST (chuyển trạng thái), EG (đoán lỗi), UC (luồng sử dụng).
- Với mỗi ràng buộc có giới hạn (độ dài, số chữ số, dung lượng file, ngày, khoảng giá):
  phải có đủ giá trị biên ngay dưới / đúng biên / ngay trên.
- Kết quả mong đợi phải CỤ THỂ và KIỂM CHỨNG ĐƯỢC: mã HTTP, tên View, redirect URL, thuộc tính
  Model, số bản ghi tính từ dữ liệu mẫu KB03, câu thông báo lỗi đúng như KB02.
- Ưu tiên: Cao (luồng chính, mất dữ liệu, bảo mật), Trung bình, Thấp (hiển thị).
- Cột BR ghi mã quy tắc trong KB02 mà test case kiểm tra.
- Thêm vài case đoán lỗi (EG) cho tham số URL sai kiểu, ký tự đặc biệt, XSS, path traversal.
Không bịa quy tắc ngoài tài liệu. Khi tài liệu không nói rõ kết quả, ghi "Cần làm rõ: ..." vào
cột Kết quả mong đợi.
```

**Kết quả AI (nguyên bản):** `03_TEST_CASES_v1_AI.md` (90 test case)

---

## P3 – Rà soát (bước chỉnh sửa v1 → v2)

Bản v1 được đối chiếu với **mã nguồn** và **chạy thử trên app thật** (`http://localhost:9000`).
Kết quả đối chiếu và lý do từng chỉnh sửa ghi tại `04_REVIEW_v1_v2.md`.
Bản cuối cùng: `docs/testing/TEST_PLAN.md` và `docs/testing/TEST_CASES_v2.xlsx`.
