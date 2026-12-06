#!/usr/bin/env bash
# Y1 smoke: mã HTTP (+ nơi chuyển hướng) của các URL chính theo từng vai trò. Dùng: y1_smoke.sh http://localhost:9001 <thư mục tạm>
BASE=$1; TMP=$2
probe() { curl -s -o /dev/null -b "$1" -c "$1" -w '%{http_code}%{redirect_url}' --max-time 15 "$BASE$2" | sed -E "s#^([0-9]{3})(http://[^/]+)?(.*)#\1 \3#; s# \$##; s#^([0-9]{3}) (/.*)#\1 → \2#"; }
login() { rm -f "$1"; curl -s -o /dev/null -c "$1" -b "$1" "$BASE/auth/login"; curl -s -o /dev/null -c "$1" -b "$1" --data "username=$2&password=123456" "$BASE/auth/login"; }
G=$TMP/guest.txt; S=$TMP/student.txt; C=$TMP/consultant.txt; A=$TMP/admin.txt
rm -f "$G"; login "$S" minhlinh; login "$C" tuan; login "$A" admin
echo "| URL | Khách | Student (minhlinh) | Consultant (tuan) | Admin |"; echo "|---|---|---|---|---|"
for u in / /home/index /home/about /home/help /consultation/list "/consultation/list?category=SKILL&sort=price_asc&page=1" \
  /consultation/detail/1 /consultation/detail/999 "/consultation/search?keyword=cv" /consultation/category/SKILL \
  "/consultation/search-price?min=300000&max=400000" "/consultation/search-price?min=NaN" \
  /cart/index /booking/form /booking/list /booking/detail/1 /booking/my-packages /booking/checkout \
  /account/sign-up /account/forgot-password /account/profile /account/change-password /consultant/schedule \
  /admin/index /admin/category/index /admin/package/index /admin/consultant/index /admin/account/index \
  /admin/booking/index /admin/report/index /system/status /auth/access-denied; do
  echo "| \`$u\` | $(probe $G "$u") | $(probe $S "$u") | $(probe $C "$u") | $(probe $A "$u") |"
done
