#!/usr/bin/env bash
set -euo pipefail

REPO_ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/../.." && pwd)"
UPGRADE_SCRIPT="${REPO_ROOT}/deploy/scripts/apply-schema-upgrades.sh"

work_dir="$(mktemp -d)"
trap 'rm -rf "${work_dir}"' EXIT

sql_file="${work_dir}/mall.sql"
manifest_file="${work_dir}/migration-manifest.tsv"
fake_bin="${work_dir}/bin"
docker_log="${work_dir}/docker.log"
mkdir -p "${fake_bin}"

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

v1_checksum="$(segment_checksum V1)"
v2_checksum="$(segment_checksum V2)"
printf 'V1\t%s\nV2\t%s\n' "${v1_checksum}" "${v2_checksum}" > "${manifest_file}"

cat > "${fake_bin}/docker" <<'SH'
#!/usr/bin/env bash
set -euo pipefail
printf 'ARGS:%s\n' "$*" >> "${FAKE_DOCKER_LOG}"
if [[ "$*" == *"SELECT checksum"*"version='V1'"* ]]; then
  printf '%s\n' "${EXISTING_V1_CHECKSUM}"
  exit 0
fi
if [[ "$*" == *"SELECT checksum"*"version='V2'"* ]]; then
  exit 0
fi
cat >> "${FAKE_DOCKER_LOG}"
SH
chmod +x "${fake_bin}/docker"

PATH="${fake_bin}:${PATH}" \
FAKE_DOCKER_LOG="${docker_log}" \
EXISTING_V1_CHECKSUM="${v1_checksum}" \
SQL_FILE="${sql_file}" \
MIGRATION_MANIFEST="${manifest_file}" \
ENV_FILE="${work_dir}/unused.env" \
COMPOSE_FILE="${work_dir}/unused-compose.yml" \
"${UPGRADE_SCRIPT}"

if grep -Fq 'CREATE TABLE demo' "${docker_log}"; then
  echo "upgrade runner reapplied an already recorded migration" >&2
  exit 1
fi
grep -Fq 'ALTER TABLE demo ADD COLUMN name VARCHAR(32);' "${docker_log}"
grep -Fq "VALUES ('V2', '${v2_checksum}'" "${docker_log}"

printf 'schema upgrade runner contract passed\n'
