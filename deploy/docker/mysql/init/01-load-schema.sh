#!/bin/bash
set -euo pipefail

APP_DB="${MYSQL_APP_DATABASE:-mall}"
SQL_FILE="${SQL_FILE:-/app-sql/mall.sql}"
MIGRATION_MANIFEST="${MIGRATION_MANIFEST:-/app-sql/migration-manifest.tsv}"
MIGRATION_TOOL="${MIGRATION_TOOL:-/docker-entrypoint-initdb.d/lib/schema-migrations.sh}"

# Production schema initialization executes DDL only. The reviewed base seed is
# loaded separately by 02-load-production-seed.sh; test fixtures are never run.
SQL_FILE="${SQL_FILE}" MIGRATION_MANIFEST="${MIGRATION_MANIFEST}" "${MIGRATION_TOOL}" verify

{
  awk '
    BEGIN { skip=0 }
    {
      if (!skip && $0 ~ /^[[:space:]]*INSERT([[:space:]]+IGNORE)?[[:space:]]+INTO[[:space:]]/) {
        skip=1
      }
      if (!skip) print
      if (skip && $0 ~ /;[[:space:]]*$/) skip=0
    }
  ' "${SQL_FILE}"

  while IFS=$'\t' read -r version checksum; do
    [ -n "${version}" ] || continue
    printf "\nINSERT INTO sys_schema_migration(version, checksum, executed_by) VALUES ('%s', '%s', 'deploy-init') ON DUPLICATE KEY UPDATE version=version;\n" \
      "${version}" "${checksum}"
  done < <(SQL_FILE="${SQL_FILE}" MIGRATION_MANIFEST="${MIGRATION_MANIFEST}" "${MIGRATION_TOOL}" list)
} | mysql --default-character-set=utf8mb4 -uroot -p"${MYSQL_ROOT_PASSWORD}" "${APP_DB}"
