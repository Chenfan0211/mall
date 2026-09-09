#!/usr/bin/env bash
set -euo pipefail

REPO_ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/../.." && pwd)"
MIGRATION_TOOL="${REPO_ROOT}/deploy/docker/mysql/init/lib/schema-migrations.sh"

work_dir="$(mktemp -d)"
trap 'rm -rf "${work_dir}"' EXIT

sql_file="${work_dir}/mall.sql"
manifest_file="${work_dir}/migration-manifest.tsv"

cat > "${sql_file}" <<'SQL'
-- MALL-MIGRATION-BEGIN: V1
CREATE TABLE demo (id BIGINT PRIMARY KEY);
-- MALL-MIGRATION-END: V1
-- MALL-MIGRATION-BEGIN: V2
ALTER TABLE demo ADD COLUMN name VARCHAR(32);
-- MALL-MIGRATION-END: V2
SQL

segment_checksum() {
  local version="$1"
  awk -v version="${version}" '
    $0 == "-- MALL-MIGRATION-BEGIN: " version { active=1; next }
    $0 == "-- MALL-MIGRATION-END: " version { active=0; exit }
    active { print }
  ' "${sql_file}" | sha256sum | awk '{print $1}'
}

printf 'V1\t%s\nV2\t%s\n' "$(segment_checksum V1)" "$(segment_checksum V2)" > "${manifest_file}"

SQL_FILE="${sql_file}" MIGRATION_MANIFEST="${manifest_file}" "${MIGRATION_TOOL}" verify

extracted="$(SQL_FILE="${sql_file}" MIGRATION_MANIFEST="${manifest_file}" "${MIGRATION_TOOL}" extract V2)"
if [ "${extracted}" != 'ALTER TABLE demo ADD COLUMN name VARCHAR(32);' ]; then
  echo "unexpected extracted migration: ${extracted}" >&2
  exit 1
fi

sed -i 's/VARCHAR(32)/VARCHAR(64)/' "${sql_file}"
if SQL_FILE="${sql_file}" MIGRATION_MANIFEST="${manifest_file}" "${MIGRATION_TOOL}" verify >/dev/null 2>&1; then
  echo "mutated immutable migration unexpectedly passed checksum verification" >&2
  exit 1
fi

printf 'schema migration manifest contract passed\n'
