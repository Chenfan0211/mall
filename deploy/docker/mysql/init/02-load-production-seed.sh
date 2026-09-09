#!/bin/bash
set -euo pipefail

APP_DB="${MYSQL_APP_DATABASE:-mall}"
SQL_FILE="/app-sql/mall.sql"

if [ ! -f "${SQL_FILE}" ]; then
  echo "mall.sql not mounted" >&2
  exit 1
fi

# mall.sql keeps the reviewed base dictionary/role/warehouse seed before the
# test-fixture marker. Only that bounded block is loaded in production.
seed_file="$(mktemp)"
trap 'rm -f "${seed_file}"' EXIT
awk '
  /模块：系统权限与基础字典/ { in_seed=1 }
  /初始化：全模块页面状态测试数据/ { in_seed=0; found_end=1 }
  in_seed && /^[[:space:]]*INSERT[[:space:]]+INTO[[:space:]]/ { in_insert=1 }
  in_seed && in_insert {
    line = $0
    sub(/^[[:space:]]*INSERT[[:space:]]+INTO/, "INSERT IGNORE INTO", line)
    print line
  }
  in_seed && in_insert && /;[[:space:]]*$/ { in_insert=0 }
  END {
    if (!found_end) exit 2
    if (!in_seed) exit 0
  }
' "${SQL_FILE}" > "${seed_file}"

if [ ! -s "${seed_file}" ]; then
  echo "production seed block is empty or marker is invalid" >&2
  exit 1
fi

mysql --default-character-set=utf8mb4 \
  -uroot -p"${MYSQL_ROOT_PASSWORD}" "${APP_DB}" < "${seed_file}"
