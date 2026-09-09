#!/usr/bin/env bash
set -euo pipefail

REPO_ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/../.." && pwd)"
cd "${REPO_ROOT}"

ENV_FILE="${ENV_FILE:-deploy/.env}"
COMPOSE_FILE="${COMPOSE_FILE:-deploy/docker-compose.yml}"
SQL_FILE="${SQL_FILE:-Sql/mall.sql}"
MIGRATION_MANIFEST="${MIGRATION_MANIFEST:-Sql/migration-manifest.tsv}"
MIGRATION_TOOL="${MIGRATION_TOOL:-deploy/docker/mysql/init/lib/schema-migrations.sh}"
MYSQL_SERVICE="${MYSQL_SERVICE:-mall-mysql}"
MYSQL_APP_DATABASE="${MYSQL_APP_DATABASE:-mall}"
MYSQL_APP_USER="${MYSQL_APP_USER:-mall}"
MYSQL_APP_PASSWORD="${MYSQL_APP_PASSWORD:-}"

fail() {
  echo "SCHEMA_UPGRADE_FAILED: $*" >&2
  exit 1
}

[[ "${MYSQL_APP_DATABASE}" =~ ^[A-Za-z0-9_]+$ ]] || fail "MYSQL_APP_DATABASE contains unsupported characters"
[[ "${MYSQL_APP_USER}" =~ ^[A-Za-z0-9_]+$ ]] || fail "MYSQL_APP_USER contains unsupported characters"

SQL_FILE="${SQL_FILE}" MIGRATION_MANIFEST="${MIGRATION_MANIFEST}" "${MIGRATION_TOOL}" verify

while IFS=$'\t' read -r version checksum; do
  [ -n "${version}" ] || continue
  query="SELECT checksum FROM sys_schema_migration WHERE version='${version}' LIMIT 1;"
  recorded="$(docker compose --env-file "${ENV_FILE}" -f "${COMPOSE_FILE}" exec -T \
    -e MYSQL_PWD="${MYSQL_APP_PASSWORD}" "${MYSQL_SERVICE}" \
    mysql -u"${MYSQL_APP_USER}" -D"${MYSQL_APP_DATABASE}" --batch --skip-column-names \
    -e "${query}" | tr -d '\r' | tail -1)"

  if [ -n "${recorded}" ]; then
    [ "${recorded,,}" = "${checksum,,}" ] || \
      fail "recorded checksum mismatch for ${version}: expected ${checksum}, got ${recorded}"
    printf 'schema migration already applied: %s\n' "${version}"
    continue
  fi

  {
    SQL_FILE="${SQL_FILE}" MIGRATION_MANIFEST="${MIGRATION_MANIFEST}" "${MIGRATION_TOOL}" extract "${version}"
    printf "\nINSERT INTO sys_schema_migration(version, checksum, executed_by) VALUES ('%s', '%s', 'deploy-upgrade');\n" \
      "${version}" "${checksum}"
  } | docker compose --env-file "${ENV_FILE}" -f "${COMPOSE_FILE}" exec -T \
    -e MYSQL_PWD="${MYSQL_APP_PASSWORD}" "${MYSQL_SERVICE}" \
    mysql -u"${MYSQL_APP_USER}" -D"${MYSQL_APP_DATABASE}" --default-character-set=utf8mb4
  printf 'schema migration applied: %s\n' "${version}"
done < <(SQL_FILE="${SQL_FILE}" MIGRATION_MANIFEST="${MIGRATION_MANIFEST}" "${MIGRATION_TOOL}" list)
