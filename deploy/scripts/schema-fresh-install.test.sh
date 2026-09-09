#!/usr/bin/env bash
set -euo pipefail

REPO_ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/../.." && pwd)"
FRESH_SCRIPT="${REPO_ROOT}/deploy/docker/mysql/init/01-load-schema.sh"

work_dir="$(mktemp -d)"
trap 'rm -rf "${work_dir}"' EXIT

sql_file="${work_dir}/mall.sql"
manifest_file="${work_dir}/migration-manifest.tsv"
mysql_log="${work_dir}/mysql.log"
fake_bin="${work_dir}/bin"
mkdir -p "${fake_bin}"

cat > "${sql_file}" <<'SQL'
-- MALL-MIGRATION-BEGIN: V1
CREATE TABLE sys_schema_migration (version VARCHAR(128) PRIMARY KEY, checksum CHAR(64), executed_by VARCHAR(128));
INSERT INTO sys_schema_migration(version, checksum, executed_by) VALUES ('fixture', 'fixture', 'fixture');
INSERT IGNORE INTO sys_schema_migration(version, checksum, executed_by) VALUES ('fixture-ignore', 'fixture', 'fixture');
-- MALL-MIGRATION-END: V1
-- MALL-MIGRATION-BEGIN: V2
ALTER TABLE sys_schema_migration ADD COLUMN executed_at DATETIME NULL;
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

v1_checksum="$(segment_checksum V1)"
v2_checksum="$(segment_checksum V2)"
printf 'V1\t%s\nV2\t%s\n' "${v1_checksum}" "${v2_checksum}" > "${manifest_file}"

cat > "${fake_bin}/mysql" <<'SH'
#!/usr/bin/env bash
set -euo pipefail
cat >> "${FAKE_MYSQL_LOG}"
SH
chmod +x "${fake_bin}/mysql"

PATH="${fake_bin}:${PATH}" \
FAKE_MYSQL_LOG="${mysql_log}" \
SQL_FILE="${sql_file}" \
MIGRATION_MANIFEST="${manifest_file}" \
MIGRATION_TOOL="${REPO_ROOT}/deploy/docker/mysql/init/lib/schema-migrations.sh" \
MYSQL_ROOT_PASSWORD="unit-test" \
"${FRESH_SCRIPT}"

grep -Fq 'CREATE TABLE sys_schema_migration' "${mysql_log}"
grep -Fq 'ALTER TABLE sys_schema_migration ADD COLUMN executed_at' "${mysql_log}"
if grep -Fq "VALUES ('fixture'" "${mysql_log}"; then
  echo "fresh install imported a fixture INSERT" >&2
  exit 1
fi
if grep -Fq "VALUES ('fixture-ignore'" "${mysql_log}"; then
  echo "fresh install imported an INSERT IGNORE fixture" >&2
  exit 1
fi
grep -Fq "VALUES ('V1', '${v1_checksum}'" "${mysql_log}"
grep -Fq "VALUES ('V2', '${v2_checksum}'" "${mysql_log}"

printf 'schema fresh install contract passed\n'
