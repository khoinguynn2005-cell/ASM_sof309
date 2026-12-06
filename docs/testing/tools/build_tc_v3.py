"""
Dựng docs/testing/TEST_CASES_v3.xlsx từ:
  - TEST_CASES_v2.xlsx            (107 TC GĐ1, đã rà soát ở Y2)
  - ai/06_TEST_CASES_GD2_v1_AI.md (AI v1: phần A 116 TC GĐ2, phần B các sửa đổi TC GĐ1)
  - results/Y3_run1_tc.csv, results/Y3_final_tc.csv (kết quả JUnit lần 1 / lần cuối)
  - results/selenium/testng-results.xml (kết quả Selenium UI-01..UI-10)
  - src/test/java/... (tên phương thức test + @Tag smoke để điền cột "Test tự động", "Nhóm")
Chạy từ thư mục gốc project:  python docs/testing/tools/build_tc_v3.py
"""
import copy
import csv
import re
import xml.etree.ElementTree as ET
from pathlib import Path

import openpyxl
from openpyxl.comments import Comment
from openpyxl.formatting.rule import CellIsRule
from openpyxl.styles import Alignment, Font, PatternFill
from openpyxl.worksheet.datavalidation import DataValidation

ROOT = Path(__file__).resolve().parents[3]
T = ROOT / "docs" / "testing"
RUN_DATE = "03/12/2026"

# ---------------------------------------------------------------- nguồn dữ liệu


def md_cells(line):
    """Tách 1 dòng bảng Markdown, không tách dấu | nằm trong `code`."""
    cells, buf, code = [], "", False
    for ch in line.strip().strip("|"):
        if ch == "`":
            code = not code
        if ch == "|" and not code:
            cells.append(buf.strip())
            buf = ""
        else:
            buf += ch
    cells.append(buf.strip())
    return cells


def md_table(text, heading):
    part = text.split(heading, 1)[1]
    rows = []
    for line in part.splitlines()[1:]:
        if line.startswith("## "):
            break
        if line.startswith("|") and not line.startswith("|---"):
            rows.append(md_cells(line))
    return rows[0], rows[1:]


def read_csv(name):
    with open(T / "results" / name, encoding="utf-8-sig") as f:
        return {r["tc"]: r for r in csv.DictReader(f)}


def scan_tests():
    """TC id -> (Lớp.phương thức, smoke?) từ @DisplayName / @Test(description) trong mã nguồn test."""
    out = {}
    for f in sorted((ROOT / "src/test/java/poly/edu").rglob("*Test.java")):
        notes = []
        for line in f.read_text(encoding="utf-8").splitlines():
            s = line.strip()
            if s.startswith("@"):
                notes.append(s)
                continue
            if notes and notes[-1].count("(") > notes[-1].count(")"):
                notes[-1] += " " + s   # chú thích viết trên nhiều dòng
                continue
            m = re.search(r"\bvoid\s+(\w+)\s*\(", s)
            if m and notes:
                block = " ".join(notes)
                idm = re.search(r'(?:@DisplayName\(|description\s*=\s*)"((?:TC-[A-Z]+(?:-[A-Z]+)?-\d+[a-z]?)|UI-\d+)\s*:', block)
                if idm:
                    smoke = '@Tag("smoke")' in block or '"smoke"' in block
                    out[idm.group(1)] = (f"{f.stem}.{m.group(1)}", smoke)
            if not s.startswith("//") and s:
                notes = [] if not s.startswith("@") else notes
    return out


TESTS = scan_tests()
RUN1 = read_csv("Y3_run1_tc.csv")
FINAL = read_csv("Y3_final_tc.csv")
UI_STATUS = {}
for m in ET.parse(T / "results/selenium/testng-results.xml").iter("test-method"):
    d = m.get("description") or ""
    if d.startswith("UI-"):
        UI_STATUS[d.split(":")[0]] = (m.get("status"), int(m.get("duration-ms", "0")))

ai_text = (T / "ai/06_TEST_CASES_GD2_v1_AI.md").read_text(encoding="utf-8")
A_HEAD, A_ROWS = md_table(ai_text, "## Phần A")
B_HEAD, B_ROWS = md_table(ai_text, "## Phần B")
assert len(A_ROWS) == 116, len(A_ROWS)

# ---------------------------------------------------------------- thay đổi v2 -> v3 cho TC GĐ1
# (mã TC, cột, giá trị mới, lý do). Nguồn: "P5" = AI phần B; "Y3" = rà soát sau khi chạy JUnit lần 1.
P5 = "AI P5 (phần B): quy tắc GĐ1 bị GĐ2 thay đổi"
Y3 = "Rà soát sau khi chạy JUnit lần 1 (07_REVIEW_GD2.md)"
TOTAL12 = "`page.totalElements` = 12 (6 gói / trang)"
CHANGES = [
    ("TC-CONS-01", "Kết quả mong đợi", "HTTP 200, View `consultation/list`, `mode`=all, `packages` 6 phần tử (trang 1), `page.totalElements` = 12, `categories` 4", P5 + " – BR-01 phân trang 6 gói / trang"),
    ("TC-CONS-02", "Kết quả mong đợi", "Trang 1 phần tử đầu là gói 12 (mới nhất); trang 2 phần tử cuối là gói 9 (tạm ngừng)", P5 + " – BR-02 trên dữ liệu phân trang"),
    ("TC-CONS-14", "Kết quả mong đợi", TOTAL12, P5),
    ("TC-CONS-15", "Kết quả mong đợi", TOTAL12 + ", `keyword` = null (từ khóa rỗng coi như không lọc)", Y3 + " – R1: GĐ2 trả `keyword` = null, AI P5 chỉ sửa số gói, bỏ sót giá trị \"\""),
    ("TC-CONS-16", "Kết quả mong đợi", TOTAL12, P5),
    ("TC-CONS-27", "Kết quả mong đợi", TOTAL12, P5),
    ("TC-CONS-37", "Kết quả mong đợi", TOTAL12, P5),
    ("TC-CONS-24", "Kết quả mong đợi", "`page.totalElements` = 7 (gói 8, 7, 3, 10, 2, 1, 9), trang 1 có 6 gói, `min`=300000, `max`=500000", P5),
    ("TC-CONS-28", "Kết quả mong đợi", "`page.totalElements` = 7, trang 1 có 6 gói", P5),
    ("TC-CONS-32", "Kết quả mong đợi", "Redirect `/consultation/list` + thông báo \"Giá trị tìm kiếm không hợp lệ (giá phải là số…). Đang hiển thị tất cả gói.\" (giá âm là tham số không hợp lệ)", Y3 + " – R2: BR-08 GĐ2 coi giá âm là tham số sai; AI P5 không nhận ra TC này bị ảnh hưởng"),
    ("TC-CONS-32", "Quy tắc (BR)", "BR-07, BR-08", Y3 + " – R2"),
    ("TC-BOOK-01", "Kết quả mong đợi", "+ ô họ tên, email điền sẵn từ tài khoản đang đăng nhập", P5 + " – BR-13..BR-16 GĐ2"),
    ("TC-BOOK-07", "Kết quả mong đợi", "+ lịch mới gắn tài khoản minhlinh", P5 + " – BR-20 GĐ2"),
    ("TC-BOOK-08", "Kết quả mong đợi", "Lưu thành công; `Attachment` = `<uuid>_cv.pdf`, file tồn tại trong `uploads/attachments/`", P5 + " – BR-22 GĐ2"),
    ("TC-BOOK-39", "Kết quả mong đợi", "HTTP 200, View `booking/list`; STUDENT minhlinh chỉ thấy 3 lịch của mình (#8, #3, #1)", P5 + " – BR-43 xem lịch theo vai trò"),
    ("TC-BOOK-44", "Kết quả mong đợi", "Lỗi \"Chuyên viên đã có lịch vào ngày và khung giờ này, vui lòng chọn giờ khác\" tại ô khung giờ; không lưu", P5 + " – Q1 đã được trả lời bằng BR-45"),
    ("TC-PAGE-01", "Kết quả mong đợi", "HTTP 200, View `auth/login`, trang đăng nhập thật (có ô username, password)", P5 + " – BR-33"),
    ("TC-PAGE-02", "Tiền điều kiện", "Đăng nhập minhlinh", P5 + " – BR-58 (trang hồ sơ cần đăng nhập)"),
    ("TC-PAGE-04", "Tiền điều kiện", "Đăng nhập admin", P5 + " – BR-58 (trang quản trị chỉ ADMIN)"),
]
BUG_ROWS = {
    "TC-BOOK-05": ("BUG-01", "GĐ1 (commit 707408f): HTTP 400 → Fail. GĐ2: không lỗi 400, form trống → Pass."),
    "TC-BOOK-15": ("BUG-03", "GĐ1: HTTP 302, lịch email 'a@b' được lưu → Fail. GĐ2: lỗi định dạng email, không lưu → Pass."),
    "TC-CONS-35": ("BUG-02", "GĐ1: HTTP 500 (SQLServerException: not a valid instance of data type float) → Fail. GĐ2: về danh sách + thông báo → Pass."),
    "TC-CONS-36": ("BUG-02", "GĐ1: HTTP 500 (cùng nguyên nhân NaN) → Fail. GĐ2: về danh sách + thông báo → Pass."),
    "TC-ADV-05": ("BUG-04", "GĐ1: <html lang=\"fr\"> → Fail. GĐ2: <html lang=\"vi\"> → Pass."),
}
RUN1_NOTE = {
    "TC-CONS-15": "Lần 1: Fail – `keyword` thực tế null, TC mong đợi \"\". Sửa TC (R1) → lần cuối Pass.",
    "TC-CONS-32": "Lần 1: Error – GĐ2 đã chuyển về danh sách (không có `page`), TC còn mong đợi 1 gói. Sửa TC (R2) → lần cuối Pass.",
    "TC-ADV-02": "Lần 1: Fail do SCRIPT – MockMvc `.param()` không tạo query string. Sửa script gọi URL có sẵn `?keyword=cv`, TC giữ nguyên (R3) → lần cuối Pass.",
}
WEAKER = {  # script kiểm tra ít hơn TC (ghi rõ để không báo cáo quá mức)
    "TC-AUTH-13": "Script chỉ kiểm tra trang có chữ \"minhlinh\"; phần \"(Sinh viên)\" kiểm tra bằng mắt ở Y1.",
    "TC-CHK-04": "Script kiểm tra câu cảnh báo, chưa kiểm tra nút Đặt lịch bị vô hiệu hóa (cần Selenium).",
    "TC-BKG-09": "Script so sánh tập lịch đã sắp xếp – chưa kiểm tra thứ tự hiển thị.",
    "TC-ADM-BKG-01": "Script so sánh tập lịch đã sắp xếp – chưa kiểm tra thứ tự hiển thị.",
    "TC-RPT-01": "Giá trung bình so sánh với sai số 1 đồng (làm tròn số thực).",
}
OPEN_Q = {"TC-BOOK-25": "Q3", "TC-BOOK-43": "Q2"}

# ---------------------------------------------------------------- mở v2
wb = openpyxl.load_workbook(T / "TEST_CASES_v2.xlsx")
ws = wb["Test Cases"]
HEAD = [c.value for c in ws[1]]
COL = {h: i + 1 for i, h in enumerate(HEAD)}
DATA_STYLE = [copy.copy(ws.cell(3, c)._style) for c in range(1, 18)]
GROUP_STYLE = copy.copy(ws["A2"]._style)
HEAD_STYLE = copy.copy(ws["Q1"]._style)

# cột R mới + đổi tên cột
ws.cell(1, 18, "Thay đổi trong v3")._style = copy.copy(HEAD_STYLE)
ws.cell(1, 18).comment = Comment("Thay đổi v2 → v3: theo AI P5 (quy tắc GĐ2) hoặc rà soát sau khi chạy JUnit (Y3).", "v3")
ws.column_dimensions["R"].width = 40
ws.cell(1, COL["Test JUnit đã có"], "Test tự động (v3)")
ws.cell(1, COL["Thay đổi so với v1"], "Thay đổi v1 → v2")
COL = {ws.cell(1, c).value: c for c in range(1, 19)}
for r in range(2, ws.max_row + 1):
    if ws.cell(r, 1).value and ws.cell(r, 2).value is None:   # dòng nhóm gộp ô A:Q -> A:R
        for rng in list(ws.merged_cells.ranges):
            if rng.min_row == r:
                ws.unmerge_cells(str(rng))
        ws.merge_cells(start_row=r, start_column=1, end_row=r, end_column=18)
    ws.cell(r, 18)._style = copy.copy(ws.cell(r, 17)._style)

change_log = []   # (mã, loại, trước, sau, lý do)
row_of = {ws.cell(r, 2).value: r for r in range(2, ws.max_row + 1) if ws.cell(r, 2).value}


def put(tc, col, value, why, kind=None):
    r = row_of[tc]
    old = ws.cell(r, COL[col]).value
    if value.startswith("+ "):
        value = f"{old}; {value[2:]}"
    ws.cell(r, COL[col], value)
    change_log.append((tc, kind or f"Sửa {col}", old, value, why))
    prev = ws.cell(r, 18).value
    ws.cell(r, 18, (prev + "\n" if prev else "") + f"Sửa {col}: {why}")


for tc, col, val, why in CHANGES:
    put(tc, col, val, why)

# TC-BOOK-*: điều kiện đăng nhập STUDENT (BR-13..16 GĐ2)
for tc in [k for k in row_of if k.startswith("TC-BOOK-")]:
    r = row_of[tc]
    old = ws.cell(r, COL["Tiền điều kiện"]).value or "TC chung"
    new = "Đăng nhập minhlinh (STUDENT)" + ("" if old == "TC chung" else "; " + old)
    ws.cell(r, COL["Tiền điều kiện"], new)
    prev = ws.cell(r, 18).value
    ws.cell(r, 18, (prev + "\n" if prev else "") + "Tiền điều kiện: đăng nhập STUDENT (GĐ2 BR-13..16)")
change_log.append(("TC-BOOK-01..45", "Sửa Tiền điều kiện", "TC chung", "Đăng nhập minhlinh (STUDENT); <điều kiện cũ nếu có>", P5 + " – GĐ2 chỉ STUDENT được đặt lịch"))

# kết quả chạy cho 107 TC GĐ1
for tc, r in row_of.items():
    if tc not in FINAL:
        raise SystemExit(f"Thiếu kết quả chạy cho {tc}")
    test, smoke = TESTS.get(tc, ("", False))
    ws.cell(r, COL["Test tự động (v3)"], test)
    old_group = ws.cell(r, COL["Nhóm"]).value
    new_group = "Smoke" if smoke else "Regression"
    if old_group != new_group:
        ws.cell(r, COL["Nhóm"], new_group)
        change_log.append((tc, "Sửa Nhóm", old_group, new_group, "Nhóm theo @Tag(\"smoke\") thực tế trên CI (Y5): smoke GĐ1 chỉ giữ 4 case tiêu biểu, phần smoke còn lại dành cho GĐ2"))
    status = FINAL[tc]["status"]
    actual = f"{RUN_DATE} (GĐ2, JUnit): {status} – đúng kết quả mong đợi."
    note_extra = []
    if tc in BUG_ROWS:
        bug, ev = BUG_ROWS[tc]
        actual = ev
        note_extra.append(f"{bug} đã sửa ở GĐ2. Bằng chứng GĐ1: results/gd1/.")
    if tc in RUN1_NOTE:
        actual += " " + RUN1_NOTE[tc]
    if tc in OPEN_Q:
        actual = f"{RUN_DATE}: JUnit Pass – khóa hành vi hiện tại (test đặc tả). Kết quả mong đợi chưa được chủ sản phẩm xác nhận ({OPEN_Q[tc]})."
        status = "Cần làm rõ"
    elif status != "Pass":
        raise SystemExit(f"{tc} chưa Pass ở lần chạy cuối")
    ws.cell(r, COL["Kết quả thực tế"], actual)
    ws.cell(r, COL["Trạng thái"], status)
    if note_extra:
        old = ws.cell(r, COL["Ghi chú"]).value or ""
        ws.cell(r, COL["Ghi chú"], (old + " " if old else "") + " ".join(note_extra))

# ---------------------------------------------------------------- thêm TC GĐ2 + giao diện
GROUP_TITLE = {
    "AUTH": "Đăng nhập / đăng xuất", "SEC": "Phân quyền (AuthInterceptor)", "LOG": "Ghi log truy cập (LogInterceptor)",
    "ACC": "Tài khoản", "CART": "Giỏ đặt lịch", "CHK": "Checkout", "BKG": "Lịch đặt theo vai trò",
    "SCH": "Lịch tư vấn của chuyên viên", "ADM-CAT": "Quản trị loại tư vấn", "ADM-PKG": "Quản trị gói tư vấn",
    "ADM-CON": "Quản trị chuyên viên", "ADM-ACC": "Quản trị tài khoản", "ADM-BKG": "Quản trị lịch đặt",
    "RPT": "Báo cáo thống kê", "UI": "Giao diện – Selenium (Y4)",
}
UI_ROWS = [
    # id, phương thức, kỹ thuật, tiêu đề, tiền ĐK, bước, mong đợi, BR, ưu tiên
    ("UI-01", "SignUpLoginUiTest.signUpValid", "UC", "Đăng ký tài khoản hợp lệ qua giao diện", "Khách, Chrome headless",
     "Mở /account/sign-up, nhập ui_<số> / Sinh Viên Selenium / ui_<số>@gmail.com / matkhau1 / matkhau1, bấm Đăng ký",
     "Sang /auth/login, thông báo \"Đăng ký thành công\", ô username điền sẵn", "BR-36", "Cao"),
    ("UI-02", "SignUpLoginUiTest.loginWithNewAccount", "UC", "Đăng nhập bằng tài khoản vừa đăng ký", "UI-01 Pass (dependsOnMethods)",
     "Mở /auth/login, nhập username UI-01 / matkhau1, bấm Đăng nhập",
     "Về /home/index, \"Xin chào Sinh Viên Selenium\", header hiện họ tên", "BR-35", "Cao"),
    ("UI-03", "SignUpLoginUiTest.logout", "ST", "Đăng xuất", "UI-02 Pass", "Bấm Đăng xuất trên header",
     "Về /home/index, \"Bạn đã đăng xuất\", header không còn tên", "BR-41", "Trung bình"),
    ("UI-04", "SignUpLoginUiTest.signUpInvalid", "EP", "Đăng ký sai nhiều ô cùng lúc", "Khách",
     "username = minhlinh (trùng), email = a@b, mật khẩu 123456 / nhập lại 654321",
     "Ở lại /account/sign-up; lỗi dưới từng ô: \"Tên đăng nhập đã được sử dụng\", \"Email không đúng định dạng\", \"Mật khẩu nhập lại không khớp\"", "BR-36", "Trung bình"),
    ("UI-05", "SignUpLoginUiTest.loginWrongPassword", "EP", "Đăng nhập sai mật khẩu", "Khách", "minhlinh / sai_mat_khau",
     "Ở lại /auth/login, \"Tên đăng nhập hoặc mật khẩu không đúng.\"", "BR-33", "Trung bình"),
    ("UI-06", "AdminCategoryCrudUiTest.create", "UC", "Thêm loại tư vấn (Create)", "Đăng nhập admin",
     "Mở /admin/category/index, nhập mã ui_cat, tên \"Loại UI Selenium\", bấm Lưu",
     "Thông báo thành công; bảng có dòng UI_CAT (mã in hoa) với đúng tên (Read)", "BR-50", "Cao"),
    ("UI-07", "AdminCategoryCrudUiTest.createDuplicate", "EP", "Thêm trùng mã loại", "UI_CAT đã có",
     "Nhập mã UI_CAT, tên khác, bấm Lưu", "Lỗi dưới ô Mã loại: \"Mã loại đã tồn tại\"", "BR-50", "Trung bình"),
    ("UI-08", "AdminCategoryCrudUiTest.update", "UC", "Sửa tên loại (Update)", "UI_CAT đã có",
     "Bấm Sửa ở dòng UI_CAT, đổi tên thành \"Loại UI đã sửa\", bấm Lưu",
     "Ô Mã loại chỉ đọc khi sửa; thông báo thành công; bảng hiện tên mới", "BR-50", "Trung bình"),
    ("UI-09", "AdminCategoryCrudUiTest.deleteInUse", "EG", "Xóa loại còn gói (SKILL)", "Đăng nhập admin",
     "Bấm Xóa ở dòng SKILL, đồng ý hộp thoại xác nhận",
     "Thông báo \"Không xóa được…\"; SKILL vẫn còn trong bảng", "BR-50", "Trung bình"),
    ("UI-10", "AdminCategoryCrudUiTest.delete", "UC", "Xóa loại vừa tạo (Delete)", "UI-06 Pass (dependsOnMethods)",
     "Bấm Xóa ở dòng UI_CAT, đồng ý hộp thoại xác nhận", "Thông báo \"Đã xóa.\"; dòng UI_CAT biến mất", "BR-50", "Cao"),
]

new_rows = []   # (group key, values dict)
for c in A_ROWS:
    tc, method, tech, title, pre, steps, exp, br, prio = c
    controller, _, meth = method.partition(".")
    smoke_ai = "[SMOKE]" in prio
    test, smoke = TESTS.get(tc, ("", False))
    if not test:
        raise SystemExit(f"Không tìm thấy test cho {tc}")
    status = FINAL[tc]["status"]
    if status != "Pass":
        raise SystemExit(f"{tc} chưa Pass")
    note = []
    if tc in WEAKER:
        note.append("Giới hạn script: " + WEAKER[tc])
    if smoke != smoke_ai:
        note.append("Nhóm khác bản AI: " + ("thêm vào smoke" if smoke else "bỏ khỏi smoke"))
    group = re.match(r"TC-((?:ADM-)?[A-Z]+)-", tc).group(1)
    new_rows.append((group, {
        "Mã TC": tc, "Controller": controller, "Phương thức": meth or method, "Tiêu đề": title, "Kỹ thuật": tech,
        "Tiền điều kiện": pre, "Bước thực hiện / Dữ liệu vào": steps, "Kết quả mong đợi": exp,
        "Kết quả thực tế": f"{RUN_DATE} (JUnit): Pass – đúng kết quả mong đợi.", "Trạng thái": "Pass",
        "Ưu tiên": prio.replace("[SMOKE]", "").strip(), "Nhóm": "Smoke" if smoke else "Regression",
        "Quy tắc (BR)": br, "Test tự động (v3)": test, "Ghi chú": " ".join(note) or None,
        "Thay đổi v1 → v2": "–", "Thay đổi trong v3": "Thêm mới từ AI P4 (giữ nguyên nội dung TC)",
    }))
for uid, meth, tech, title, pre, steps, exp, br, prio in UI_ROWS:
    st, ms = UI_STATUS[uid]
    test, smoke = TESTS[uid]
    status = {"PASS": "Pass", "FAIL": "Fail"}.get(st, "Chưa chạy (Y3)")
    new_rows.append(("UI", {
        "Mã TC": uid, "Controller": "Giao diện (Selenium)", "Phương thức": meth, "Tiêu đề": title, "Kỹ thuật": tech,
        "Tiền điều kiện": pre, "Bước thực hiện / Dữ liệu vào": steps, "Kết quả mong đợi": exp,
        "Kết quả thực tế": f"{RUN_DATE} (Selenium + TestNG, Chrome headless): {status} ({ms} ms). Ảnh: results/selenium/screens/{uid}.png",
        "Trạng thái": status, "Ưu tiên": prio, "Nhóm": "Smoke" if smoke else "Regression", "Quy tắc (BR)": br,
        "Test tự động (v3)": test, "Ghi chú": "Page Object: pages/" + ("SignUpPage, LoginPage" if meth.startswith("SignUp") else "AdminCategoryPage, LoginPage"),
        "Thay đổi v1 → v2": "–", "Thay đổi trong v3": "Thêm mới (Y4)",
    }))

r = ws.max_row + 1
stt = 107
last_group = None
for group, vals in new_rows:
    if group != last_group:
        n = sum(1 for g, _ in new_rows if g == group)
        prefix = "" if group == "UI" else "GĐ2 – "
        ws.cell(r, 1, f"{prefix}{GROUP_TITLE[group]}  ({n} test case)")
        for c in range(1, 19):
            ws.cell(r, c)._style = copy.copy(GROUP_STYLE)
        ws.merge_cells(start_row=r, start_column=1, end_row=r, end_column=18)
        r += 1
        last_group = group
    stt += 1
    ws.cell(r, 1, stt)
    for h, v in vals.items():
        ws.cell(r, COL.get(h) or (18 if h == "Thay đổi trong v3" else None), v)
    for c in range(1, 19):
        ws.cell(r, c)._style = copy.copy(DATA_STYLE[min(c, 17) - 1])
    r += 1
LAST = r - 1
TOTAL_TC = stt

ws.auto_filter.ref = f"A1:R{LAST}"
ws.data_validations.dataValidation = []
dv = DataValidation(type="list", formula1='"Pass,Fail,Cần làm rõ,Chưa chạy (Y3)"', allow_blank=True)
dv.add(f"K2:K{LAST}")
ws.add_data_validation(dv)
old_cf = [(rule.formula[0], rule.dxf) for rng in ws.conditional_formatting for rule in rng.rules]
ws.conditional_formatting = type(ws.conditional_formatting)()
for formula, dxf in old_cf:
    rule = CellIsRule(operator="equal", formula=[formula])
    rule.dxf = dxf
    ws.conditional_formatting.add(f"K2:K{LAST}", rule)

# ---------------------------------------------------------------- Tong hop
th = wb["Tong hop"]
st_head, st_body, st_pct, st_total, st_total_pct = (copy.copy(th[a]._style) for a in ("A4", "B5", "I5", "A15", "I15"))
st_title, st_h2, st_kv = copy.copy(th["A17"]._style), copy.copy(th["A18"]._style), copy.copy(th["A19"]._style)
for row in th.iter_rows(min_row=4, max_row=th.max_row):
    for c in row:
        c.value = None
        c._style = copy.copy(th["J30"]._style)
th["A1"] = "TỔNG HỢP KẾT QUẢ THIẾT KẾ & CHẠY TEST CASE (v3)"
th["A2"] = "Số liệu tính bằng công thức từ sheet 'Test Cases' – tự cập nhật khi sửa cột Trạng thái / Nhóm / Ưu tiên."
controllers = []
for rr in range(2, LAST + 1):
    v = ws.cell(rr, COL["Controller"]).value
    if ws.cell(rr, 2).value and v not in controllers:
        controllers.append(v)
heads = ["Controller / phạm vi", "Số TC", "Pass", "Fail", "Cần làm rõ", "Chưa chạy (Y3)", "Smoke", "Ưu tiên Cao", "% đã chạy"]
for i, h in enumerate(heads, 1):
    th.cell(4, i, h)._style = copy.copy(st_head)
rng = lambda col: f"'Test Cases'!${col}$2:${col}${LAST}"
for i, name in enumerate(controllers):
    rr = 5 + i
    th.cell(rr, 1, name)
    th.cell(rr, 2, f"=COUNTIF({rng('C')},A{rr})")
    for col, (kcol, val) in zip("CDEFGH", [("K", "Pass"), ("K", "Fail"), ("K", "Cần làm rõ"), ("K", "Chưa chạy (Y3)"), ("M", "Smoke"), ("L", "Cao")]):
        th[f"{col}{rr}"] = f'=COUNTIFS({rng("C")},$A{rr},{rng(kcol)},"{val}")'
    th[f"I{rr}"] = f"=IF(B{rr}=0,0,(C{rr}+D{rr}+E{rr})/B{rr})"
    for c in range(1, 10):
        th.cell(rr, c)._style = copy.copy(st_pct if c == 9 else st_body)
tot = 5 + len(controllers)
th.cell(tot, 1, "TỔNG")
for col in "BCDEFGH":
    th[f"{col}{tot}"] = f"=SUM({col}5:{col}{tot - 1})"
th[f"I{tot}"] = f"=IF(B{tot}=0,0,(C{tot}+D{tot}+E{tot})/B{tot})"
for c in range(1, 10):
    th.cell(tot, c)._style = copy.copy(st_total_pct if c == 9 else st_total)
th.column_dimensions["A"].width = 30

r0 = tot + 2
th.cell(r0, 1, "So sánh các phiên bản và kết quả chạy")._style = st_title
th.cell(r0 + 1, 1, "Chỉ số")._style = copy.copy(st_h2)
th.cell(r0 + 1, 2, "Giá trị")._style = copy.copy(st_h2)
kv = [
    ("Số TC bản AI v1 – GĐ1 (P1–P3)", "=COUNTA('AI v1 (nguyen ban)'!A2:A91)"),
    ("Số TC bản v2 – GĐ1 (sau rà soát Y2)", 107),
    ("Số TC bản AI v1 – GĐ2 (P4)", "=COUNTA('AI v1 GD2 (nguyen ban)'!A2:A117)"),
    ("Số kịch bản giao diện Selenium (Y4)", f'=COUNTIF({rng("C")},"Giao diện (Selenium)")'),
    ("Số TC bản v3", f"=B{tot}"),
    ("Số dòng thay đổi v2 → v3 (sheet Thay doi v2-v3)", "=COUNTA('Thay doi v2-v3'!A2:A200)"),
    ("JUnit lần 1: Pass / Fail / Error", "=\"220 / 2 / 1\""),
    ("JUnit lần cuối: Pass / tổng TC tự động hóa", "=\"223 / 223\""),
    ("Selenium: Pass / tổng", f'=COUNTIFS({rng("C")},"Giao diện (Selenium)",{rng("K")},"Pass")&" / "&B{r0 + 5}'),
    ("Số lỗi (BUG) – đã sửa ở GĐ2", '=COUNTIF(\'Loi va cau hoi\'!A2:A20,"BUG-*")&" – "&COUNTIFS(\'Loi va cau hoi\'!A2:A20,"BUG-*",\'Loi va cau hoi\'!H2:H20,"Đã sửa*")'),
    ("Câu hỏi còn mở (Q)", '=COUNTIFS(\'Loi va cau hoi\'!A2:A20,"Q*",\'Loi va cau hoi\'!H2:H20,"Mở*")'),
]
for i, (k, v) in enumerate(kv):
    th.cell(r0 + 2 + i, 1, k)._style = copy.copy(st_kv)
    th.cell(r0 + 2 + i, 2, v)._style = copy.copy(st_kv)

# ---------------------------------------------------------------- Ma tran BR (thêm BR-33..BR-59)
mb = wb["Ma tran BR"]
kb2 = (T / "knowledge/KB02_business_rules.md").read_text(encoding="utf-8")
br_desc = {}
for line in kb2.splitlines():
    m = re.match(r"\|\s*(BR-\d\d)\s*\|\s*(.+?)\s*\|\s*$", line)
    if m:
        br_desc.setdefault(m.group(1), re.sub(r"[*`]", "", m.group(2)))
st_mb = [copy.copy(mb.cell(33, c)._style) for c in range(1, 5)]
have = {mb.cell(rr, 1).value for rr in range(2, mb.max_row + 1)}
rr = mb.max_row + 1
for n in range(33, 60):
    br = f"BR-{n}"
    if br in have:
        continue
    d = br_desc.get(br, "")
    d = d if len(d) <= 110 else d[:107].rsplit(" ", 1)[0] + "…"
    mb.cell(rr, 1, br)
    mb.cell(rr, 2, d)
    for c in range(1, 5):
        mb.cell(rr, c)._style = copy.copy(st_mb[c - 1])
    rr += 1
for rr in range(2, mb.max_row + 1):
    br = mb.cell(rr, 1).value
    mb.cell(rr, 3, f'=COUNTIF({rng("N")},"*{br}*")')
    ids = [ws.cell(x, 2).value for x in range(2, LAST + 1) if ws.cell(x, 2).value and br in str(ws.cell(x, COL["Quy tắc (BR)"]).value or "")]
    mb.cell(rr, 4, ", ".join(ids) if ids else "(chưa có TC – xem 07_REVIEW_GD2.md)")

# ---------------------------------------------------------------- Loi va cau hoi
lq = wb["Loi va cau hoi"]
status_new = {
    "BUG-01": "Đã sửa (GĐ2) – TC-BOOK-05: GĐ1 Fail → GĐ2 Pass",
    "BUG-02": "Đã sửa (GĐ2) – TC-CONS-35/36: GĐ1 Fail → GĐ2 Pass",
    "BUG-03": "Đã sửa (GĐ2) – TC-BOOK-15: GĐ1 Fail → GĐ2 Pass",
    "BUG-04": "Đã sửa (GĐ2) – TC-ADV-05: GĐ1 Fail → GĐ2 Pass",
    "Q1": "Đã trả lời – BR-45 (không đặt trùng), TC-BOOK-44 Pass",
    "Q2": "Mở – test khóa hành vi hiện tại (lỗi khi > 100 ký tự trước trim)",
    "Q3": "Mở – test khóa hành vi hiện tại (cho phép chuyên viên khác)",
}
for rr in range(2, lq.max_row + 1):
    k = lq.cell(rr, 1).value
    if k in status_new:
        lq.cell(rr, 8, status_new[k])
lq.column_dimensions["H"].width = 44

# ---------------------------------------------------------------- Tu viet tat (bổ sung)
tv = wb["Tu viet tat"]
sec_style = copy.copy(tv["A78"]._style)
row_style = [copy.copy(tv.cell(79, c)._style) for c in range(1, 5)]
rr = tv.max_row + 1
tv.cell(rr, 1, "8. Bổ sung ở v3 (GĐ2, Y3–Y5)")
for c in range(1, 5):
    tv.cell(rr, c)._style = copy.copy(sec_style)
tv.merge_cells(start_row=rr, start_column=1, end_row=rr, end_column=4)
extra = [
    ("TC-AUTH / TC-SEC / TC-LOG", "Authentication / Security / Log", "Đăng nhập – đăng xuất; phân quyền AuthInterceptor; ghi log LogInterceptor.", "TC-SEC-02"),
    ("TC-ACC / TC-CART / TC-CHK", "Account / Cart / Checkout", "Tài khoản; giỏ đặt lịch theo session; checkout giỏ thành lịch đặt.", "TC-CHK-03"),
    ("TC-BKG / TC-SCH", "Booking / Schedule", "Xem lịch đặt theo vai trò; lịch tư vấn của chuyên viên.", "TC-BKG-01"),
    ("TC-ADM-CAT/PKG/CON/ACC/BKG", "Admin – Category / Package / Consultant / Account / Booking", "CRUD trang quản trị.", "TC-ADM-CAT-01"),
    ("TC-RPT", "Report", "Báo cáo thống kê (doanh thu, top khách, chuyên viên).", "TC-RPT-01"),
    ("UI-01..UI-10", "User Interface", "Kịch bản giao diện chạy bằng Selenium trên Chrome thật (Y4).", "UI-06"),
    ("TestNG", "Test Next Generation", "Framework chạy test Selenium: groups smoke/regression, dependsOnMethods, listener báo cáo.", "Cột Test tự động của UI-*"),
    ("Page Object", "Page Object Model", "Mỗi trang web là 1 lớp Java gói locator + thao tác; test chỉ gọi hàm nghiệp vụ.", "AdminCategoryPage"),
    ("Extent Report", "ExtentReports", "Báo cáo HTML kết quả Selenium kèm ảnh chụp màn hình.", "results/selenium/ExtentReport.html"),
    ("GitHub Actions", "–", "Dịch vụ CI của GitHub, chạy workflow .github/workflows/ci.yml khi push / pull request (Y5).", "Nhóm Smoke"),
    ("@Tag(\"smoke\") / groups", "JUnit tag / TestNG group", "Đánh dấu case chạy nhanh: mvnw test -Dgroups=smoke.", "TC-AUTH-02"),
    ("Headless", "Chạy không giao diện", "Chrome chạy ngầm, không mở cửa sổ (bắt buộc trên máy CI).", "UI-01"),
    ("BCrypt", "–", "Thuật toán băm mật khẩu một chiều; chuỗi dạng $2a$10$…", "TC-ACC-02"),
    ("Session fixation", "Cố định phiên", "Tấn công giữ nguyên mã session sau đăng nhập; hệ thống phải đổi mã session.", "TC-AUTH-14"),
    ("Test đặc tả (characterization)", "Characterization test", "Test ghi lại hành vi HIỆN TẠI khi quy tắc chưa rõ; đổi quy tắc thì sửa test.", "TC-BOOK-25, TC-BOOK-43"),
]
for vals in extra:
    rr += 1
    for c, v in enumerate(vals, 1):
        tv.cell(rr, c, v)._style = copy.copy(row_style[c - 1])

# ---------------------------------------------------------------- sheet AI v1 GĐ2 (nguyên bản) + phần B
ai = wb.copy_worksheet(wb["AI v1 (nguyen ban)"])
ai.title = "AI v1 GD2 (nguyen ban)"
st_ai_h = [copy.copy(ai.cell(1, c)._style) for c in range(1, 10)]
st_ai_d = [copy.copy(ai.cell(2, c)._style) for c in range(1, 10)]
ai.delete_rows(1, ai.max_row)
for c, h in enumerate(A_HEAD, 1):
    ai.cell(1, c, h)._style = copy.copy(st_ai_h[c - 1])
for i, row in enumerate(A_ROWS, 2):
    for c, v in enumerate(row, 1):
        ai.cell(i, c, v)._style = copy.copy(st_ai_d[c - 1])
ai.auto_filter.ref = f"A1:I{len(A_ROWS) + 1}"
ai.freeze_panes = "B2"

aib = wb.copy_worksheet(wb["Thay doi v1-v2"])
aib.title = "AI v1 GD2 - sua TC GD1"
st_b_h = [copy.copy(aib.cell(1, c)._style) for c in range(1, 6)]
st_b_d = [copy.copy(aib.cell(2, c)._style) for c in range(1, 6)]
aib.delete_rows(1, aib.max_row)
for c, h in enumerate(B_HEAD, 1):
    aib.cell(1, c, h)._style = copy.copy(st_b_h[c - 1])
for i, row in enumerate(B_ROWS, 2):
    for c, v in enumerate(row, 1):
        aib.cell(i, c, v)._style = copy.copy(st_b_d[c - 1])

# ---------------------------------------------------------------- Thay doi v2-v3
tc3 = wb.copy_worksheet(wb["Thay doi v1-v2"])
tc3.title = "Thay doi v2-v3"
st_h = [copy.copy(tc3.cell(1, c)._style) for c in range(1, 6)]
st_d = [copy.copy(tc3.cell(2, c)._style) for c in range(1, 6)]
tc3.delete_rows(1, tc3.max_row)
for c, h in enumerate(["Mã TC", "Loại thay đổi", "Giá trị trước (v2 / AI v1)", "Giá trị v3", "Lý do / nguồn"], 1):
    tc3.cell(1, c, h)._style = copy.copy(st_h[c - 1])
review_only = [
    ("TC-ADV-02", "Sửa script (TC giữ nguyên)", "mockMvc.perform(get(\"/consultation/search\").param(\"keyword\",\"cv\"))", "mockMvc.perform(get(\"/consultation/search?keyword=cv\"))", "R3: lỗi của script, không phải của TC – MockMvc .param() không tạo query string nên langUrlEn thiếu keyword"),
    ("TC-BOOK-25", "Giữ trạng thái Cần làm rõ", "Cần làm rõ (Q3)", "Cần làm rõ (Q3) – test đặc tả hành vi hiện tại", "Chủ sản phẩm chưa trả lời Q3"),
    ("TC-BOOK-43", "Giữ trạng thái Cần làm rõ", "Cần làm rõ (Q2)", "Cần làm rõ (Q2) – test đặc tả hành vi hiện tại", "Chủ sản phẩm chưa trả lời Q2"),
] + [(k, "Ghi giới hạn script", "–", v, "Script kiểm tra ít hơn TC – ghi rõ để không báo cáo quá mức") for k, v in WEAKER.items()] + [
    ("UI-01..UI-10", "Thêm case", "–", "10 kịch bản giao diện Selenium (đăng ký, đăng nhập, CRUD Loại tư vấn)", "Y4"),
    ("TC-AUTH-01..TC-RPT-04", "Thêm case", "–", "116 TC GĐ2 từ AI P4 (giữ nguyên nội dung)", "Phạm vi GĐ2"),
]
for i, row in enumerate(change_log + review_only, 2):
    for c, v in enumerate(row, 1):
        tc3.cell(i, c, v)._style = copy.copy(st_d[c - 1])
tc3.auto_filter.ref = f"A1:E{len(change_log) + len(review_only) + 1}"

# ---------------------------------------------------------------- Ket qua chay
kq = wb.create_sheet("Ket qua chay", index=wb.sheetnames.index("Test Cases") + 1)
H = Font(bold=True, color="FFFFFF", size=10)
HF = PatternFill("solid", fgColor="1F4E78")
B = Font(size=10)
TITLE = Font(bold=True, size=12)
WR = Alignment(wrap_text=True, vertical="top")


def table(r, title, heads, rows, widths=None):
    kq.cell(r, 1, title).font = TITLE
    r += 1
    for c, h in enumerate(heads, 1):
        cell = kq.cell(r, c, h)
        cell.font, cell.fill, cell.alignment = H, HF, WR
    for row in rows:
        r += 1
        for c, v in enumerate(row, 1):
            cell = kq.cell(r, c, v)
            cell.font, cell.alignment = B, WR
    return r + 2


groups = {}
for tc, row in FINAL.items():
    g = groups.setdefault(row["class"], [0, 0, 0, 0])
    g[0] += 1
    g[1] += RUN1[tc]["status"] == "Pass"
    g[2] += RUN1[tc]["status"] != "Pass"
    g[3] += row["status"] == "Pass"
grow = [(k, *v) for k, v in sorted(groups.items())]
grow.append(("TỔNG", *[sum(x[i] for x in grow) for i in range(1, 5)]))
kq.cell(1, 1, f"KẾT QUẢ CHẠY TEST TỰ ĐỘNG – {RUN_DATE}").font = Font(bold=True, size=14)
kq.cell(2, 1, "Lệnh: mvnw -B clean test (JUnit 6 + TestNG/Selenium qua Surefire). CSV sinh bằng tools/surefire_to_csv.py.").font = B
r = table(4, "1. JUnit theo nhóm (TC có mã)", ["Lớp test (DisplayName)", "Số TC", "Lần 1 Pass", "Lần 1 Fail/Error", "Lần cuối Pass"], grow)
r = table(r, "2. Case không Pass ở lần 1 và cách xử lý", ["Mã TC", "Lần 1", "Thông báo lỗi", "Nguyên nhân", "Xử lý"], [
    ("TC-CONS-15", RUN1["TC-CONS-15"]["status"], RUN1["TC-CONS-15"]["message"], "TC sai: GĐ2 trả keyword = null", "Sửa TC (R1)"),
    ("TC-CONS-32", RUN1["TC-CONS-32"]["status"], RUN1["TC-CONS-32"]["message"], "TC lỗi thời: giá âm bị BR-08 GĐ2 chặn", "Sửa TC (R2)"),
    ("TC-ADV-02", RUN1["TC-ADV-02"]["status"], RUN1["TC-ADV-02"]["message"], "Script sai: MockMvc .param() không có query string", "Sửa script (R3)"),
])
r = table(r, "3. Lỗi GĐ1 chạy lại trên GĐ2 (test @Tag(\"bug\"))", ["Mã lỗi", "Mã TC", "GĐ1 – commit 707408f", "GĐ2 – bản hiện tại"], [
    ("BUG-01", "TC-BOOK-05", "Fail: HTTP 400", "Pass"),
    ("BUG-02", "TC-CONS-35", "Error: HTTP 500 SQLServerException (NaN)", "Pass"),
    ("BUG-02", "TC-CONS-36", "Error: HTTP 500 SQLServerException (Infinity)", "Pass"),
    ("BUG-03", "TC-BOOK-15", "Fail: lưu email a@b (302)", "Pass"),
    ("BUG-04", "TC-ADV-05", "Fail: <html lang=\"fr\">", "Pass"),
])
r = table(r, "4. Selenium (TestNG, Chrome headless)", ["Mã", "Phương thức", "Kết quả", "Thời gian (ms)", "Ảnh"],
          [(u[0], u[1], UI_STATUS[u[0]][0], UI_STATUS[u[0]][1], f"results/selenium/screens/{u[0]}.png") for u in UI_ROWS])
for col, w in zip("ABCDE", (40, 30, 60, 42, 40)):
    kq.column_dimensions[col].width = w

# ---------------------------------------------------------------- Bia
bia = wb["Bia"]
bia["B3"] = "CareerPath Booking Portal – kiểm thử Controller (GĐ1 + GĐ2) và giao diện"
bia["C6"] = "Y2 (thiết kế) · Y3 (JUnit) · Y4 (Selenium) – Test Case & kết quả chạy"
bia["C7"] = "v3 – thêm chức năng GĐ2 + giao diện, đã chạy tự động"
bia["C8"] = RUN_DATE
bia["C11"] = "Claude Opus 5.5 + RAG (knowledge/KB01–KB03): GĐ1 P1–P3 (90 TC), GĐ2 P4–P5 (116 TC + sửa TC cũ)"
bia["C12"] = f"{TOTAL_TC} test case: 107 GĐ1 + 116 GĐ2 (đăng nhập, phân quyền, tài khoản, giỏ, checkout, quản trị, báo cáo) + 10 giao diện Selenium"
bia["C15"] = "Ô cần điền: thông tin người thực hiện. Kết quả thực tế / Trạng thái đã điền từ lần chạy " + RUN_DATE + "."
bia["C17"] = "TC-CONS-35: Kết quả thực tế ghi GĐ1 Fail (HTTP 500) → GĐ2 Pass; mã lỗi BUG-02 ở cột Ghi chú."
bia["C19"] = "Smoke: 12 TC JUnit + 4 kịch bản Selenium gắn @Tag(\"smoke\") / groups=\"smoke\" – job smoke trên CI (Y5). Regression: còn lại."
bia["C22"] = ("Tu viet tat · Tong hop · Test Cases · Ket qua chay · Ma tran BR · Loi va cau hoi · AI v1 (nguyen ban) · "
              "Thay doi v1-v2 · AI v1 GD2 (nguyen ban) · AI v1 GD2 - sua TC GD1 · Thay doi v2-v3")

out = T / "TEST_CASES_v3.xlsx"
wb.save(out)
print(f"Đã ghi {out} – {TOTAL_TC} TC, dòng cuối {LAST}, {len(change_log)} thay đổi tự động + {len(review_only)} thay đổi rà soát")
