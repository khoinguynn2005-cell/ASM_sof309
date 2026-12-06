# Y1 – Kiểm tra URL theo vai trò trên bản GĐ2 (03/12/2026)

Chạy: `bash docs/testing/tools/y1_smoke.sh http://localhost:9001 <thư mục tạm>` sau khi app chạy ở cổng 9001 và database vừa nạp `database.sql`.
Ký hiệu `302 → /x` = chuyển hướng tới /x. Đối chiếu với ma trận phân quyền trang 28 của đề GĐ2: **khớp toàn bộ**.

`/system/status`: `{"status":"UP","database":"UP","data":{"activePackages":11,"activeConsultants":6,"bookings":8}}`

| URL | Khách | Student (minhlinh) | Consultant (tuan) | Admin |
|---|---|---|---|---|
| `/` | 302 → /home/index | 302 → /home/index | 302 → /home/index | 302 → /home/index |
| `/home/index` | 200 | 200 | 200 | 200 |
| `/home/about` | 200 | 200 | 200 | 200 |
| `/home/help` | 200 | 200 | 200 | 200 |
| `/consultation/list` | 200 | 200 | 200 | 200 |
| `/consultation/list?category=SKILL&sort=price_asc&page=1` | 200 | 200 | 200 | 200 |
| `/consultation/detail/1` | 200 | 200 | 200 | 200 |
| `/consultation/detail/999` | 404 | 404 | 404 | 404 |
| `/consultation/search?keyword=cv` | 200 | 200 | 200 | 200 |
| `/consultation/category/SKILL` | 200 | 200 | 200 | 200 |
| `/consultation/search-price?min=300000&max=400000` | 200 | 200 | 200 | 200 |
| `/consultation/search-price?min=NaN` | 302 → /consultation/list | 302 → /consultation/list | 302 → /consultation/list | 302 → /consultation/list |
| `/cart/index` | 200 | 200 | 302 → /auth/access-denied | 302 → /auth/access-denied |
| `/booking/form` | 302 → /auth/login | 200 | 302 → /auth/access-denied | 302 → /auth/access-denied |
| `/booking/list` | 302 → /auth/login | 200 | 200 | 200 |
| `/booking/detail/1` | 302 → /auth/login | 200 | 200 | 200 |
| `/booking/my-packages` | 302 → /auth/login | 200 | 302 → /auth/access-denied | 302 → /auth/access-denied |
| `/booking/checkout` | 302 → /auth/login | 302 → /cart/index | 302 → /auth/access-denied | 302 → /auth/access-denied |
| `/account/sign-up` | 200 | 200 | 200 | 200 |
| `/account/forgot-password` | 200 | 200 | 200 | 200 |
| `/account/profile` | 302 → /auth/login | 200 | 200 | 200 |
| `/account/change-password` | 302 → /auth/login | 200 | 200 | 200 |
| `/consultant/schedule` | 302 → /auth/login | 302 → /auth/access-denied | 200 | 200 |
| `/admin/index` | 302 → /auth/login | 302 → /auth/access-denied | 302 → /auth/access-denied | 200 |
| `/admin/category/index` | 302 → /auth/login | 302 → /auth/access-denied | 302 → /auth/access-denied | 200 |
| `/admin/package/index` | 302 → /auth/login | 302 → /auth/access-denied | 302 → /auth/access-denied | 200 |
| `/admin/consultant/index` | 302 → /auth/login | 302 → /auth/access-denied | 302 → /auth/access-denied | 200 |
| `/admin/account/index` | 302 → /auth/login | 302 → /auth/access-denied | 302 → /auth/access-denied | 200 |
| `/admin/booking/index` | 302 → /auth/login | 302 → /auth/access-denied | 302 → /auth/access-denied | 200 |
| `/admin/report/index` | 302 → /auth/login | 302 → /auth/access-denied | 302 → /auth/access-denied | 200 |
| `/system/status` | 200 | 200 | 200 | 200 |
| `/auth/access-denied` | 403 | 403 | 403 | 403 |
