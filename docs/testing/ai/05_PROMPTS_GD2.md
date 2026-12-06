# Y2 (bổ sung GĐ2) – Nhật ký prompt Gen AI + RAG

| Mục | Giá trị |
|---|---|
| Công cụ / mô hình | Claude Code – **Claude Opus 5.5** (`claude-opus-5-5`) |
| Ngày | 03/12/2026 |
| Lý do | Y1 được làm lại trên bản **Giai đoạn 2** (đăng nhập, phân quyền, giỏ, quản trị, báo cáo) vì Y4 cần đăng ký / đăng nhập / CRUD. Bộ 107 test case cũ (GĐ1) cần cập nhật + bổ sung test case cho chức năng mới. |
| RAG | Cùng cách làm P1–P3: 3 file `knowledge/KB01..KB03` đã được bổ sung mục **"Cập nhật GĐ2"** (ma trận phân quyền, 23 phương thức mới, BR-33..BR-59, quy tắc GĐ1 bị đổi, tài khoản + chi tiết lịch mẫu). Chỉ các mục này được đưa vào ngữ cảnh của P4, P5. |
| Giới hạn | Như P1–P3: kho tri thức do AI lập trong cùng phiên với mã nguồn nên bản v1 không hoàn toàn độc lập. Sai lệch giữa v1 và hệ thống thật được ghi tại `07_REVIEW_GD2.md` sau khi chạy test (Y3). |

---

## P4 – Sinh test case cho chức năng GĐ2

**Ngữ cảnh đưa kèm:** KB01 §3, KB02 mục F–J, KB03 "Cập nhật GĐ2"

```text
Bạn là Test Designer. Dựa DUY NHẤT vào các mục "Cập nhật GĐ2" của KB01, KB02, KB03, hãy thiết kế
test case cho các chức năng MỚI của CareerPath Booking Portal Giai đoạn 2:
đăng nhập / đăng xuất, phân quyền AuthInterceptor, LogInterceptor, đăng ký, hồ sơ, đổi mật khẩu,
quên mật khẩu, giỏ đặt lịch, checkout, xem / hủy lịch theo vai trò, gói đã từng đặt, file minh chứng,
lịch tư vấn của chuyên viên, 5 trang CRUD quản trị và 3 báo cáo.

Giữ đúng định dạng bảng của P2:
ID | Phương thức | Kỹ thuật | Tiêu đề | Tiền điều kiện | Bước / Dữ liệu vào | Kết quả mong đợi | BR | Ưu tiên
- Nhóm ID mới: AUTH, SEC, LOG, ACC, CART, CHK, BKG, SCH, ADM-CAT, ADM-PKG, ADM-CON, ADM-ACC, ADM-BKG, RPT.
- Kỹ thuật: EP, BVA, DT, ST, EG, UC. Ràng buộc có giới hạn phải có giá trị biên (dưới / đúng / trên).
- Ma trận phân quyền: dùng bảng quyết định, mỗi ô "Không" quan trọng có ít nhất 1 case.
- Kết quả mong đợi tính cụ thể từ dữ liệu mẫu KB03 (số lịch, tổng tiền, số buổi...), ngày dùng
  ký hiệu H (hôm nay), H+n.
- Đánh dấu khoảng 8 case quan trọng nhất là [SMOKE] ở cuối cột Ưu tiên.
Không bịa quy tắc ngoài tài liệu; chỗ chưa rõ ghi "Cần làm rõ: ...".
```

**Kết quả AI (nguyên bản):** `06_TEST_CASES_GD2_v1_AI.md` – phần A (test case mới).

---

## P5 – Rà lại 107 test case GĐ1 theo quy tắc đã thay đổi

**Ngữ cảnh đưa kèm:** bảng test case v2 (107 dòng) + KB02 mục E

```text
Đây là bộ test case v2 viết cho Giai đoạn 1 và danh sách quy tắc bị thay đổi ở Giai đoạn 2 (KB02 mục E).
Hãy liệt kê những test case cần sửa để vẫn đúng với hệ thống GĐ2. Với mỗi case: mã TC, cột cần sửa
(Tiền điều kiện / Bước / Kết quả mong đợi / Trạng thái), giá trị mới và quy tắc làm thay đổi.
Không đổi mã TC, không xóa case (case lỗi BUG-xx giữ nguyên kết quả mong đợi để chứng minh lỗi đã được sửa).
```

**Kết quả AI (nguyên bản):** `06_TEST_CASES_GD2_v1_AI.md` – phần B (danh sách sửa).

---

## P6 – Rà soát v1 → v3 (sau khi chạy JUnit ở Y3)

Bản v1 của P4, P5 được đối chiếu với **kết quả chạy test JUnit thật** (Y3). Mọi chỗ AI sai / thiếu / thừa
và quyết định sửa ghi tại `07_REVIEW_GD2.md`. Bản cuối: `docs/testing/TEST_CASES_v3.xlsx`.
