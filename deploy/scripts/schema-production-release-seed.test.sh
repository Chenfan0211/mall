#!/usr/bin/env bash
set -euo pipefail

REPO_ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/../.." && pwd)"
SEED_SCRIPT="${REPO_ROOT}/deploy/docker/mysql/init/03-load-production-release-seed.sh"

work_dir="$(mktemp -d)"
trap 'rm -rf "${work_dir}"' EXIT
sql_file="${work_dir}/mall.sql"
mysql_log="${work_dir}/mysql.log"
fake_bin="${work_dir}/bin"
mkdir -p "${fake_bin}"

cat > "${sql_file}" <<'SQL'
INSERT IGNORE INTO demo VALUES ('test-fixture');
-- MALL-PRODUCTION-SEED-BEGIN: user-file-authorities-v1
INSERT IGNORE INTO demo VALUES ('reviewed-production-seed');
-- MALL-PRODUCTION-SEED-END: user-file-authorities-v1
SQL
cat > "${fake_bin}/mysql" <<'SH'
#!/usr/bin/env bash
set -euo pipefail
cat >> "${FAKE_MYSQL_LOG}"
SH
chmod +x "${fake_bin}/mysql"

PATH="${fake_bin}:${PATH}" FAKE_MYSQL_LOG="${mysql_log}" SQL_FILE="${sql_file}" \
MYSQL_ROOT_PASSWORD="unit-test" "${SEED_SCRIPT}"

grep -Fq 'reviewed-production-seed' "${mysql_log}"
if grep -Fq 'test-fixture' "${mysql_log}"; then
  echo "production release seed imported an unreviewed fixture" >&2
  exit 1
fi
printf 'production release seed contract passed\n'
