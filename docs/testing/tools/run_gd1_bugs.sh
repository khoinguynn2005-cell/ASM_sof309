#!/usr/bin/env bash
# Chạy 5 test hồi quy BUG-01..04 trên MÃ NGUỒN GĐ1 (commit 707408f) để chứng minh lỗi tồn tại trước khi sửa.
# - Tạo git worktree tạm (không đụng tới thư mục đang làm việc), chép test + db.properties (gitignore) vào.
# - Lưu báo cáo surefire XML vào docs/testing/results/gd1/, rồi xóa worktree.
# Dùng: bash docs/testing/tools/run_gd1_bugs.sh [thư_mục_tạm]
set -u
ROOT="$(git rev-parse --show-toplevel)"
WT="${1:-$ROOT/target/gd1-worktree}"
OUT="$ROOT/docs/testing/results/gd1"

git -C "$ROOT" worktree remove --force "$WT" 2>/dev/null
git -C "$ROOT" worktree add --detach "$WT" 707408f
cp "$ROOT/src/main/resources/db.properties" "$WT/src/main/resources/db.properties"
cp "$ROOT/docs/testing/tools/gd1/BugRegressionGd1Test.java" "$WT/src/test/java/poly/edu/"

(cd "$WT" && ./mvnw -q test -Dtest=BugRegressionGd1Test -Dsurefire.failIfNoSpecifiedTests=false) > "$ROOT/docs/testing/results/debug/Y3_gd1_bugs.log" 2>&1
echo "GĐ1 mvnw exit code: $? (khác 0 = có test fail, đúng kỳ vọng)"

mkdir -p "$OUT"
cp "$WT"/target/surefire-reports/TEST-poly.edu.BugRegressionGd1Test.xml "$OUT/" 2>/dev/null
cp "$WT"/target/surefire-reports/poly.edu.BugRegressionGd1Test.txt "$OUT/" 2>/dev/null
git -C "$ROOT" worktree remove --force "$WT"
echo "Báo cáo: $OUT"
