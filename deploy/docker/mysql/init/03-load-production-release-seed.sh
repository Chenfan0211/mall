#!/usr/bin/env bash
set -euo pipefail

APP_DB="${MYSQL_APP_DATABASE:-mall}"
SQL_FILE="${SQL_FILE:-/app-sql/mall.sql}"

[ -f "${SQL_FILE}" ] || { echo "mall.sql not mounted" >&2; exit 1; }

seed_file="$(mktemp)"
trap 'rm -f "${seed_file}"' EXIT
if ! awk '
  {
    line=$0
    sub(/\r$/, "", line)
  }
  line ~ /^-- MALL-PRODUCTION-SEED-BEGIN: / {
    if (active) exit 41
    label=line
    sub(/^-- MALL-PRODUCTION-SEED-BEGIN: /, "", label)
    active=1
    found++
    next
  }
  line ~ /^-- MALL-PRODUCTION-SEED-END: / {
    end_label=line
    sub(/^-- MALL-PRODUCTION-SEED-END: /, "", end_label)
    if (!active || end_label != label) exit 42
    active=0
    next
  }
  active { print line }
  END {
    if (active || found == 0) exit 43
  }
' "${SQL_FILE}" > "${seed_file}"; then
  echo "production release seed markers are missing or malformed" >&2
  exit 1
fi

[ -s "${seed_file}" ] || { echo "production release seed is empty" >&2; exit 1; }
mysql --default-character-set=utf8mb4 -uroot -p"${MYSQL_ROOT_PASSWORD}" "${APP_DB}" < "${seed_file}"
