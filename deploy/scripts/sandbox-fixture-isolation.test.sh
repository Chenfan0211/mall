#!/usr/bin/env bash
set -euo pipefail

REPO_ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/../.." && pwd)"
SQL_FILE="${REPO_ROOT}/Sql/mall.sql"
MIGRATION_MANIFEST="${REPO_ROOT}/Sql/migration-manifest.tsv"
MIGRATION_TOOL="${REPO_ROOT}/deploy/docker/mysql/init/lib/schema-migrations.sh"
FIXTURE_LOADER="${REPO_ROOT}/deploy/docker/mysql/fixtures/01-load-test-fixtures.sh"

while IFS=$'\t' read -r version _checksum; do
  [ -n "${version}" ] || continue
  segment="$(SQL_FILE="${SQL_FILE}" MIGRATION_MANIFEST="${MIGRATION_MANIFEST}" \
    "${MIGRATION_TOOL}" extract "${version}")"
  if printf '%s\n' "${segment}" | grep -Fq "sandbox:ACC_TEST_USER_H5"; then
    echo "Sandbox identity fixture leaked into production migration ${version}" >&2
    exit 1
  fi
done < <(SQL_FILE="${SQL_FILE}" MIGRATION_MANIFEST="${MIGRATION_MANIFEST}" "${MIGRATION_TOOL}" list)

work_dir="$(mktemp -d)"
trap 'rm -rf "${work_dir}"' EXIT
mkdir -p "${work_dir}/bin"
printf '%s\n' '#!/usr/bin/env bash' 'set -euo pipefail' 'cat > "${FIXTURE_CAPTURE}"' > "${work_dir}/bin/mysql"
chmod +x "${work_dir}/bin/mysql"

PATH="${work_dir}/bin:${PATH}" FIXTURE_CAPTURE="${work_dir}/fixture.sql" \
MALL_LOAD_TEST_FIXTURES=true MALL_SQL_FILE="${SQL_FILE}" MYSQL_ROOT_PASSWORD=test \
MYSQL_APP_DATABASE=mall_sandbox \
SANDBOX_FIXTURE_SQL="${REPO_ROOT}/deploy/docker/mysql/fixtures/sandbox-channel.sql" \
"${FIXTURE_LOADER}"

grep -Fq "'sandbox-mini-app', 'sandbox:ACC_TEST_USER_H5'" "${work_dir}/fixture.sql" \
  || { echo 'Sandbox identity is missing from the isolated fixture payload' >&2; exit 1; }

printf 'sandbox fixture isolation contract passed\n'
