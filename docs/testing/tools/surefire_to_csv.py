"""Đọc báo cáo surefire (TEST-*.xml) -> CSV kết quả theo mã test case.

Dùng:  python docs/testing/tools/surefire_to_csv.py target/surefire-reports docs/testing/results/run2_tc.csv

Mỗi test JUnit có @DisplayName bắt đầu bằng mã TC (vd "TC-CONS-01: ..."), surefire ghi tên đó vào
thuộc tính name của <testcase> (nhờ usePhrasedTestCaseMethodName trong pom.xml).
"""
import csv
import glob
import os
import re
import sys
import xml.etree.ElementTree as ET

TC_ID = re.compile(r"^(TC-[A-Z]+(?:-[A-Z]+)?-\d+[a-z]?)\s*:\s*(.*)$")


def read_results(report_dir):
    rows = []
    for path in sorted(glob.glob(os.path.join(report_dir, "TEST-*.xml"))):
        root = ET.parse(path).getroot()
        for case in root.iter("testcase"):
            m = TC_ID.match(case.get("name", ""))
            if not m:
                continue
            status, message = "Pass", ""
            for tag, label in (("failure", "Fail"), ("error", "Error"), ("skipped", "Skipped")):
                node = case.find(tag)
                if node is not None:
                    status = label
                    message = (node.get("message") or node.text or "").strip().splitlines()[0][:300] if (node.get("message") or node.text) else ""
                    break
            rows.append({
                "tc": m.group(1),
                "title": m.group(2),
                "class": case.get("classname", ""),
                "status": status,
                "time_s": case.get("time", ""),
                "message": message,
            })
    return rows


def main():
    report_dir, out = sys.argv[1], sys.argv[2]
    rows = read_results(report_dir)
    os.makedirs(os.path.dirname(out) or ".", exist_ok=True)
    with open(out, "w", newline="", encoding="utf-8-sig") as f:
        writer = csv.DictWriter(f, fieldnames=["tc", "title", "class", "status", "time_s", "message"])
        writer.writeheader()
        writer.writerows(rows)
    counts = {}
    for r in rows:
        counts[r["status"]] = counts.get(r["status"], 0) + 1
    print(f"{len(rows)} test case -> {out}  {counts}")


if __name__ == "__main__":
    main()
