#!/usr/bin/env bash
# Chờ SQL Server (service container của GitHub Actions) sẵn sàng rồi nạp database/database.sql.
# Dùng:  bash .github/scripts/load-database.sh <id-container>     (cần biến môi trường DB_PASSWORD)
# Khi lỗi, script in NGUYÊN NHÂN rõ ràng (thiếu secret, container dừng, thiếu sqlcmd, lỗi SQL) + log container,
# thay vì chỉ báo "Process completed with exit code 1".
set -u

CONTAINER="${1:?Thiếu id container SQL Server}"
SQL_FILE="database/database.sql"

if [ -z "${DB_PASSWORD:-}" ]; then
  echo "::error::Secret DB_PASSWORD chưa được tạo hoặc đang rỗng. Vào Settings > Secrets and variables > Actions > New repository secret (tên DB_PASSWORD)."
  exit 1
fi

# sqlcmd nằm ở /opt/mssql-tools18 (image mới) hoặc /opt/mssql-tools (image cũ)
find_sqlcmd() {
  for p in /opt/mssql-tools18/bin/sqlcmd /opt/mssql-tools/bin/sqlcmd; do
    if docker exec "$CONTAINER" test -x "$p" 2>/dev/null; then
      echo "$p"
      return 0
    fi
  done
  return 1
}

dump_container() {
  echo "----- 60 dòng log cuối của container SQL Server -----"
  docker logs --tail 60 "$CONTAINER" 2>&1 || true
}

SQLCMD=""
READY=0
for i in $(seq 1 40); do
  if [ "$(docker inspect -f '{{.State.Running}}' "$CONTAINER" 2>/dev/null)" != "true" ]; then
    echo "::error::Container SQL Server đã DỪNG. Thường do mật khẩu DB_PASSWORD không đủ mạnh (cần >= 8 ký tự, có chữ hoa, chữ thường, số, ký tự đặc biệt)."
    dump_container
    exit 1
  fi
  if [ -z "$SQLCMD" ]; then
    SQLCMD="$(find_sqlcmd || true)"
  fi
  if [ -n "$SQLCMD" ] && docker exec "$CONTAINER" "$SQLCMD" -S localhost -U sa -P "$DB_PASSWORD" -C -Q "SELECT 1" >/dev/null 2>&1; then
    READY=1
    break
  fi
  echo "SQL Server chưa sẵn sàng ($i/40)... sqlcmd=${SQLCMD:-chưa tìm thấy}"
  sleep 3
done

if [ "$READY" != "1" ]; then
  if [ -z "$SQLCMD" ]; then
    echo "::error::Image SQL Server không có sqlcmd (đã thử /opt/mssql-tools18 và /opt/mssql-tools)."
    docker exec "$CONTAINER" ls /opt 2>&1 || true
  else
    echo "::error::Không đăng nhập được SQL Server sau 2 phút (sai mật khẩu hoặc server chưa khởi động xong)."
  fi
  dump_container
  exit 1
fi

echo "SQL Server sẵn sàng (sqlcmd: $SQLCMD). Nạp $SQL_FILE ..."
docker cp "$SQL_FILE" "$CONTAINER:/tmp/database.sql"
# -f 65001: đọc file UTF-8 để giữ đúng tiếng Việt; -b: lỗi SQL -> script thoát mã khác 0
if ! docker exec "$CONTAINER" "$SQLCMD" -S localhost -U sa -P "$DB_PASSWORD" -C -b -f 65001 -i /tmp/database.sql; then
  echo "::error::Nạp database.sql bị lỗi (xem thông báo Msg ... ở trên)."
  dump_container
  exit 1
fi
echo "Đã nạp database.sql."
