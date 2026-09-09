#!/bin/bash
set -euo pipefail

if [ "${MALL_LOAD_TEST_FIXTURES:-false}" != "true" ]; then
  echo "test fixtures are disabled; set MALL_LOAD_TEST_FIXTURES=true in an isolated environment" >&2
  exit 1
fi

APP_DB="${MYSQL_APP_DATABASE:-mall}"
SQL_FILE="${MALL_SQL_FILE:-/app-sql/mall.sql}"
SANDBOX_FIXTURE_SQL="${SANDBOX_FIXTURE_SQL:-}"
fixture_file="$(mktemp)"
trap 'rm -f "${fixture_file}"' EXIT

awk '
  /初始化：全模块页面状态测试数据/ { in_fixture=1 }
  in_fixture && /^[[:space:]]*INSERT[[:space:]]+INTO[[:space:]]/ { in_insert=1 }
  in_fixture && in_insert { print }
  in_fixture && in_insert && /;[[:space:]]*$/ { in_insert=0 }
' "${SQL_FILE}" > "${fixture_file}"

if [ -n "${SANDBOX_FIXTURE_SQL}" ]; then
  [ -f "${SANDBOX_FIXTURE_SQL}" ] || {
    echo "sandbox fixture file is missing: ${SANDBOX_FIXTURE_SQL}" >&2
    exit 1
  }
  printf '\n' >> "${fixture_file}"
  sed 's/\r$//' "${SANDBOX_FIXTURE_SQL}" >> "${fixture_file}"
fi

if [ ! -s "${fixture_file}" ]; then
  echo "test fixture block is empty or marker is invalid" >&2
  exit 1
fi

mysql --default-character-set=utf8mb4 \
  -uroot -p"${MYSQL_ROOT_PASSWORD}" "${APP_DB}" < "${fixture_file}"
