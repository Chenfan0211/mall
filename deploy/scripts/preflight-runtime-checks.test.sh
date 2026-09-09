#!/usr/bin/env bash
set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
PREFLIGHT_SCRIPT="${SCRIPT_DIR}/preflight.sh"

# Load declarations and runtime-check functions without executing the full host preflight.
eval "$(sed '/^if ! command -v docker/,$d' "${PREFLIGHT_SCRIPT}")"

declare -A TEST_ENV=()
DOCKER_OUTPUT="2026-09-02-final-blockers-v1"
DOCKER_STATUS=0
NC_STATUS=0
DOCKER_CONFIG_OUTPUT=$'services:\n  mall-gateway:\n    environment:\n      NACOS_NAMESPACE: "mall-prod"\n  mall-settlement:\n    environment:\n      NACOS_NAMESPACE: "mall-prod"\n      PAYMENT_CALLBACK_REQUIRE_SIGNATURE: "true"\n      PAYMENT_CALLBACK_TEST_PROFILE: "false"\n      PAYMENT_CALLBACK_SECRET: "production-callback-secret-with-32-characters"\n'

get_env() {
  local key="$1"
  local default="${2:-}"
  printf '%s' "${TEST_ENV[${key}]:-${default}}"
}

docker() {
  if [[ "$*" == *" config"* ]]; then
    printf '%s' "${DOCKER_CONFIG_OUTPUT}"
  else
    printf '%s\n' "${DOCKER_OUTPUT}"
  fi
  return "${DOCKER_STATUS}"
}

nc() {
  return "${NC_STATUS}"
}

assert_fails_with() {
  local expected="$1"
  shift
  local output
  if output="$("$@" 2>&1)"; then
    echo "expected command to fail: $*" >&2
    exit 1
  fi
  if [[ "${output}" != *"${expected}"* ]]; then
    echo "expected failure containing '${expected}', got: ${output}" >&2
    exit 1
  fi
}

assert_contains() {
  local expected="$1"
  local actual="$2"
  if [[ "${actual}" != *"${expected}"* ]]; then
    echo "expected '${expected}' in: ${actual}" >&2
    exit 1
  fi
}

TEST_ENV[PREFLIGHT_ENVIRONMENT]="test"
TEST_ENV[PAYMENT_CALLBACK_REQUIRE_SIGNATURE]="false"
TEST_ENV[PAYMENT_CALLBACK_TEST_PROFILE]="true"
TEST_ENV[PAYMENT_CALLBACK_SECRET]=""
DOCKER_CONFIG_OUTPUT=$'services:\n  mall-settlement:\n    environment:\n      PAYMENT_CALLBACK_REQUIRE_SIGNATURE: "false"\n      PAYMENT_CALLBACK_TEST_PROFILE: "true"\n      PAYMENT_CALLBACK_SECRET: ""\n'
assert_fails_with "PAYMENT_CALLBACK_REQUIRE_SIGNATURE must be true" check_payment_callback_security
TEST_ENV[MALL_FINANCE_PAYOUT_ENABLED]="true"
assert_fails_with "MALL_FINANCE_PAYOUT_ENABLED must be false" check_payout_safety
TEST_ENV[MALL_FINANCE_PAYOUT_ENABLED]="false"
DOCKER_CONFIG_OUTPUT=$'services:\n  mall-settlement:\n    environment:\n      PAYMENT_CALLBACK_REQUIRE_SIGNATURE: "true"\n      PAYMENT_CALLBACK_TEST_PROFILE: "false"\n      PAYMENT_CALLBACK_SECRET: "production-callback-secret-with-32-characters"\n'

TEST_ENV[PREFLIGHT_ENVIRONMENT]="production"
TEST_ENV[MALL_REQUIRED_MIGRATION_VERSION]="forged-version"
check_mysql_migration_version

DOCKER_OUTPUT="missing"
assert_fails_with "MySQL migration version mismatch" check_mysql_migration_version
DOCKER_OUTPUT="2026-09-02-final-blockers-v1"

assert_contains "2026-09-02-final-blockers-v1" "$(migration_manifest_latest_version)"
manifest_rows="$(migration_manifest_rows)"
DOCKER_OUTPUT="${manifest_rows}"
check_mysql_migration_checksum
DOCKER_OUTPUT="${manifest_rows%$'\n'*}"$'\n'"2026-09-02-final-blockers-v1"$'\t'"$(printf '0%.0s' {1..64})"
assert_fails_with "MySQL migration manifest mismatch" check_mysql_migration_checksum
DOCKER_OUTPUT="2026-09-02-final-blockers-v1"

migration_query="$(migration_version_query mall)"
assert_contains "table_name='pay_refund_trade' AND index_name='uk_pay_refund_after_sale_item')=2" "${migration_query}"
assert_contains "column_name IN ('consumer_group','event_type','biz_key','event_version','status','retry_count','last_error','lease_owner','lease_until'))=9" "${migration_query}"
assert_contains "index_name='idx_evt_consume_claim'" "${migration_query}"
assert_contains "column_name='expires_at'" "${migration_query}"
assert_contains "index_name='idx_ord_item_aftersale_lease'" "${migration_query}"

schema_query="$(schema_constraints_query mall)"
assert_contains "seq_in_index" "${schema_query}"
assert_contains "lease_owner" "${schema_query}"
assert_contains "non_unique=0" "${schema_query}"
assert_contains "IN (10,20,30,40)" "${schema_query}"
assert_contains "current_refund_no" "${schema_query}"
assert_contains "uk_pay_refund_after_sale_item" "${schema_query}"
assert_contains "seq_in_index=2" "${schema_query}"
assert_contains "after_sale.status=35" "${schema_query}"
assert_contains "after_sale_id IS NULL" "${schema_query}"
assert_contains "is_deleted" "${schema_query}"
assert_contains "table_name='pay_refund_trade' AND index_name='uk_pay_refund_after_sale_item')=2" "${schema_query}"
assert_contains "table_name='ord_order_item_aftersale_reservation' AND index_name='uk_ord_item_aftersale_reservation')=2" "${schema_query}"
assert_contains "table_name='ord_order_item_aftersale_reservation' AND index_name='uk_ord_item_aftersale_reservation' AND non_unique=0 AND ((seq_in_index=1 AND column_name='after_sale_id') OR (seq_in_index=2 AND column_name='order_item_id')))=2" "${schema_query}"
assert_contains "table_name='ord_order_item_refund_record' AND index_name='uk_ord_item_refund_record')=2" "${schema_query}"
assert_contains "table_name='ord_order_item_refund_record' AND index_name='uk_ord_item_refund_record' AND non_unique=0 AND ((seq_in_index=1 AND column_name='refund_no') OR (seq_in_index=2 AND column_name='order_item_id')))=2" "${schema_query}"
assert_contains "column_name='expires_at'" "${schema_query}"
assert_contains "index_name='idx_ord_item_aftersale_lease'" "${schema_query}"
assert_contains "reservation_status=10 AND expires_at IS NULL" "${schema_query}"

event_recovery_query="$(event_recovery_constraints_query mall)"
assert_contains "column_name='payload_json'" "${event_recovery_query}"
assert_contains "column_name IN ('lease_owner','lease_until')" "${event_recovery_query}"
assert_contains "index_name='idx_evt_consume_claim'" "${event_recovery_query}"
assert_contains "table_name='op_event_recovery_log'" "${event_recovery_query}"
assert_contains "column_name IN ('reservation_confirm_status','reservation_confirm_fail_reason','reservation_confirm_time')" "${event_recovery_query}"
assert_contains "status='DEAD_LETTER' AND (payload_json IS NULL OR JSON_VALID(payload_json)=0)" "${event_recovery_query}"

TEST_ENV[MALL_USER_INTERNAL_AUTH_SECRET]=""
TEST_ENV[MALL_OPERATION_SUPPORT_INTERNAL_AUTH_SECRET]=""
DOCKER_CONFIG_OUTPUT=$'services:\n  mall-operation-support:\n    environment:\n      MALL_INTERNAL_AUTH_SIGNING_SECRET: ""\n  mall-trade:\n    environment:\n      MALL_INTERNAL_AUTH_MALL_USER_SECRET: ""\n      MALL_INTERNAL_AUTH_OPERATION_SUPPORT_SECRET: ""\n  mall-settlement:\n    environment:\n      MALL_INTERNAL_AUTH_OPERATION_SUPPORT_SECRET: ""\n  mall-user-app:\n    environment:\n      MALL_INTERNAL_AUTH_SIGNING_SECRET: ""\n'
assert_fails_with "MALL_USER_INTERNAL_AUTH_SECRET is required" check_internal_service_auth

TEST_ENV[MALL_USER_INTERNAL_AUTH_SECRET]="production-user-internal-secret-32-characters"
TEST_ENV[MALL_OPERATION_SUPPORT_INTERNAL_AUTH_SECRET]="production-user-internal-secret-32-characters"
assert_fails_with "must use different credentials" check_internal_service_auth

TEST_ENV[MALL_OPERATION_SUPPORT_INTERNAL_AUTH_SECRET]="production-operation-support-secret-32-characters"
DOCKER_CONFIG_OUTPUT=$'services:\n  mall-operation-support:\n    environment:\n      MALL_INTERNAL_AUTH_SIGNING_SECRET: "production-operation-support-secret-32-characters"\n  mall-trade:\n    environment:\n      MALL_INTERNAL_AUTH_MALL_USER_SECRET: "production-user-internal-secret-32-characters"\n      MALL_INTERNAL_AUTH_OPERATION_SUPPORT_SECRET: "production-operation-support-secret-32-characters"\n  mall-settlement:\n    environment:\n      MALL_INTERNAL_AUTH_OPERATION_SUPPORT_SECRET: "production-operation-support-secret-32-characters"\n  mall-user-app:\n    environment:\n      MALL_INTERNAL_AUTH_SIGNING_SECRET: "production-user-internal-secret-32-characters"\n'
check_internal_service_auth
check_no_shared_internal_auth_variable

DOCKER_CONFIG_OUTPUT=$'services:\n  mall-auth-system:\n    environment:\n      MALL_USER_INTERNAL_AUTH_SECRET: "production-user-internal-secret-32-characters"\n  mall-operation-support:\n    environment:\n      MALL_INTERNAL_AUTH_SIGNING_SECRET: "production-operation-support-secret-32-characters"\n  mall-trade:\n    environment:\n      MALL_INTERNAL_AUTH_MALL_USER_SECRET: "production-user-internal-secret-32-characters"\n      MALL_INTERNAL_AUTH_OPERATION_SUPPORT_SECRET: "production-operation-support-secret-32-characters"\n  mall-settlement:\n    environment:\n      MALL_INTERNAL_AUTH_OPERATION_SUPPORT_SECRET: "production-operation-support-secret-32-characters"\n  mall-user-app:\n    environment:\n      MALL_INTERNAL_AUTH_SIGNING_SECRET: "production-user-internal-secret-32-characters"\n'
assert_fails_with "mall-auth-system must not receive internal caller credentials" check_internal_service_secret_scope

DOCKER_CONFIG_OUTPUT=$'services:\n  mall-operation-support:\n    environment:\n      MALL_INTERNAL_AUTH_SIGNING_SECRET: "production-operation-support-secret-32-characters"\n  mall-trade:\n    environment:\n      MALL_INTERNAL_AUTH_MALL_USER_SECRET: "production-user-internal-secret-32-characters"\n      MALL_INTERNAL_AUTH_OPERATION_SUPPORT_SECRET: "production-operation-support-secret-32-characters"\n  mall-settlement:\n    environment:\n      MALL_INTERNAL_AUTH_OPERATION_SUPPORT_SECRET: "production-operation-support-secret-32-characters"\n  mall-user-app:\n    environment:\n      MALL_INTERNAL_AUTH_SIGNING_SECRET: "production-user-internal-secret-32-characters"\n'
check_internal_service_secret_scope

TEST_ENV[MALL_MINIO_PUBLIC_ENDPOINT]="https://mall.example.com"
TEST_ENV[MALL_MINIO_BUCKET]="mall-user-assets"
TEST_ENV[MINIO_ROOT_USER]="mall-minio-user"
TEST_ENV[MINIO_ROOT_PASSWORD]="production-minio-secret"
DOCKER_CONFIG_OUTPUT=$'services:\n  mall-user-app:\n    environment:\n      MALL_MINIO_ENDPOINT: "http://mall-minio:9000"\n      MALL_MINIO_PUBLIC_ENDPOINT: "https://mall.example.com"\n      MALL_MINIO_ACCESS_KEY: "mall-minio-user"\n      MALL_MINIO_SECRET_KEY: "production-minio-secret"\n      MALL_MINIO_BUCKET: "mall-user-assets"\n'
check_user_file_object_storage
TEST_ENV[MALL_MINIO_PUBLIC_ENDPOINT]="http://mall.example.com"
assert_fails_with "MALL_MINIO_PUBLIC_ENDPOINT must use HTTPS" check_user_file_object_storage
TEST_ENV[MALL_MINIO_PUBLIC_ENDPOINT]="https://mall.example.com"

TEST_ENV[REDIS_PASSWORD]="production-redis-password"
DOCKER_CONFIG_OUTPUT=$'services:\n  mall-operation-support:\n    environment:\n      SPRING_DATA_REDIS_HOST: "mall-redis"\n      SPRING_DATA_REDIS_PORT: "6379"\n      SPRING_DATA_REDIS_PASSWORD: "production-redis-password"\n  mall-trade:\n    environment:\n      SPRING_DATA_REDIS_HOST: "mall-redis"\n      SPRING_DATA_REDIS_PORT: "6379"\n      SPRING_DATA_REDIS_PASSWORD: "production-redis-password"\n  mall-settlement:\n    environment:\n      SPRING_DATA_REDIS_HOST: "mall-redis"\n      SPRING_DATA_REDIS_PORT: "6379"\n      SPRING_DATA_REDIS_PASSWORD: "production-redis-password"\n  mall-user-app:\n    environment:\n      SPRING_DATA_REDIS_HOST: "mall-redis"\n      SPRING_DATA_REDIS_PORT: "6379"\n      SPRING_DATA_REDIS_PASSWORD: "production-redis-password"\n'
check_runtime_redis

DOCKER_CONFIG_OUTPUT=$'services:\n  mall-operation-support:\n    environment:\n      SPRING_DATA_REDIS_HOST: ""\n      SPRING_DATA_REDIS_PORT: "6379"\n      SPRING_DATA_REDIS_PASSWORD: "production-redis-password"\n'
assert_fails_with "mall-trade Redis host must be mall-redis" check_runtime_redis

TEST_ENV[PREFLIGHT_ROCKETMQ_ADDR]="127.0.0.1:9876"
NC_STATUS=0
check_rocketmq_tcp
NC_STATUS=1
assert_fails_with "RocketMQ TCP endpoint is unreachable" check_rocketmq_tcp

TEST_ENV[PREFLIGHT_SKIP_ROCKETMQ_CHECK]="true"
assert_fails_with "RocketMQ TCP endpoint is unreachable" check_rocketmq_tcp

# Production callback verification must never be enabled without a non-placeholder secret.
TEST_ENV[PREFLIGHT_ENVIRONMENT]="production"
TEST_ENV[PAYMENT_CALLBACK_VERIFICATION_ENABLED]="true"
TEST_ENV[PAYMENT_CALLBACK_REQUIRE_SIGNATURE]="true"
TEST_ENV[PAYMENT_CALLBACK_TEST_PROFILE]="false"
TEST_ENV[PAYMENT_CALLBACK_SECRET]=""
DOCKER_CONFIG_OUTPUT=$'services:\n  mall-settlement:\n    environment:\n      PAYMENT_CALLBACK_REQUIRE_SIGNATURE: "true"\n      PAYMENT_CALLBACK_TEST_PROFILE: "false"\n      PAYMENT_CALLBACK_SECRET: ""\n'
assert_fails_with "PAYMENT_CALLBACK_SECRET is required" check_payment_callback_security

TEST_ENV[PAYMENT_CALLBACK_SECRET]="change-me"
DOCKER_CONFIG_OUTPUT=$'services:\n  mall-settlement:\n    environment:\n      PAYMENT_CALLBACK_REQUIRE_SIGNATURE: "true"\n      PAYMENT_CALLBACK_TEST_PROFILE: "false"\n      PAYMENT_CALLBACK_SECRET: "change-me"\n'
assert_fails_with "PAYMENT_CALLBACK_SECRET still uses placeholder" check_payment_callback_security

TEST_ENV[PAYMENT_CALLBACK_SECRET]="production-callback-secret-with-32-characters"
TEST_ENV[PAYMENT_CALLBACK_REQUIRE_SIGNATURE]="false"
DOCKER_CONFIG_OUTPUT=$'services:\n  mall-settlement:\n    environment:\n      PAYMENT_CALLBACK_REQUIRE_SIGNATURE: "false"\n      PAYMENT_CALLBACK_TEST_PROFILE: "false"\n      PAYMENT_CALLBACK_SECRET: "production-callback-secret-with-32-characters"\n'
assert_fails_with "PAYMENT_CALLBACK_REQUIRE_SIGNATURE must be true" check_payment_callback_security
TEST_ENV[PAYMENT_CALLBACK_REQUIRE_SIGNATURE]="true"
TEST_ENV[PAYMENT_CALLBACK_TEST_PROFILE]="true"
DOCKER_CONFIG_OUTPUT=$'services:\n  mall-settlement:\n    environment:\n      PAYMENT_CALLBACK_REQUIRE_SIGNATURE: "true"\n      PAYMENT_CALLBACK_TEST_PROFILE: "true"\n      PAYMENT_CALLBACK_SECRET: "production-callback-secret-with-32-characters"\n'
assert_fails_with "PAYMENT_CALLBACK_TEST_PROFILE must be false" check_payment_callback_security
TEST_ENV[PAYMENT_CALLBACK_TEST_PROFILE]="false"
DOCKER_CONFIG_OUTPUT=$'services:\n  mall-settlement:\n    environment:\n      PAYMENT_CALLBACK_REQUIRE_SIGNATURE: "true"\n      PAYMENT_CALLBACK_TEST_PROFILE: "false"\n      PAYMENT_CALLBACK_SECRET: "production-callback-secret-with-32-characters"\n'
check_payment_callback_security

# The contract is the single source of truth for Compose, gateway, Nacos and ports.
check_runtime_service_manifest
missing_manifest="$(mktemp)"
rm -f "${missing_manifest}"
saved_manifest="${RUNTIME_MANIFEST}"
RUNTIME_MANIFEST="${missing_manifest}"
assert_fails_with "runtime service manifest is missing" check_runtime_service_manifest
RUNTIME_MANIFEST="${saved_manifest}"

missing_service_manifest="$(mktemp)"
sed '/^mall-settlement|/d' "${RUNTIME_MANIFEST}" > "${missing_service_manifest}"
RUNTIME_MANIFEST="${missing_service_manifest}"
assert_fails_with "runtime service manifest must contain exactly 10 ADR-002 services" check_runtime_service_manifest
RUNTIME_MANIFEST="${saved_manifest}"
rm -f "${missing_service_manifest}"

duplicate_service_manifest="$(mktemp)"
cp "${RUNTIME_MANIFEST}" "${duplicate_service_manifest}"
grep '^mall-settlement|' "${RUNTIME_MANIFEST}" >> "${duplicate_service_manifest}"
RUNTIME_MANIFEST="${duplicate_service_manifest}"
assert_fails_with "runtime service manifest has duplicate ADR-002 service" check_runtime_service_manifest
RUNTIME_MANIFEST="${saved_manifest}"
rm -f "${duplicate_service_manifest}"

legacy_compose="$(mktemp)"
cp "${COMPOSE_FILE}" "${legacy_compose}"
printf '\n  mall-auth:\n    image: legacy\n' >> "${legacy_compose}"
saved_compose="${COMPOSE_FILE}"
COMPOSE_FILE="${legacy_compose}"
assert_fails_with "legacy service mall-auth must use the legacy profile" check_runtime_service_manifest
COMPOSE_FILE="${saved_compose}"
rm -f "${legacy_compose}"

legacy_profile_compose="$(mktemp)"
cp "${COMPOSE_FILE}" "${legacy_profile_compose}"
printf '\n  mall-auth:\n    image: legacy\n    profiles: [legacy]\n' >> "${legacy_profile_compose}"
COMPOSE_FILE="${legacy_profile_compose}"
check_runtime_service_manifest
COMPOSE_FILE="${saved_compose}"
rm -f "${legacy_profile_compose}"

check_frontend_environment_examples

internal_url_dir="$(mktemp -d)"
for internal_ip in 127.0.0.1 10.1.2.3 172.16.2.3 192.168.2.3; do
  printf 'export const endpoint = "http://%s/api";\n' "${internal_ip}" > "${internal_url_dir}/${internal_ip}.ts"
  assert_fails_with "hardcoded internal URL" check_frontend_internal_urls "${internal_url_dir}"
  rm -f "${internal_url_dir}/${internal_ip}.ts"
done
for extension in css scss json html; do
  for internal_ip in 127.0.0.1 10.1.2.3 172.16.2.3 192.168.2.3; do
    printf 'endpoint=http://%s/api\n' "${internal_ip}" > "${internal_url_dir}/${extension}-${internal_ip}.${extension}"
    assert_fails_with "hardcoded internal URL" check_frontend_internal_urls "${internal_url_dir}"
    rm -f "${internal_url_dir}/${extension}-${internal_ip}.${extension}"
  done
done
rmdir "${internal_url_dir}"

assets_root="$(mktemp -d)"
while IFS= read -r asset; do
  [ -n "${asset}" ] || continue
  [[ "${asset}" == \#* ]] && continue
  mkdir -p "${assets_root}/$(dirname "${asset}")"
  cp "${asset}" "${assets_root}/${asset}"
done < "${FRONTEND_STATIC_ASSET_MANIFEST}"
check_static_resource_manifest "${FRONTEND_STATIC_ASSET_MANIFEST}" "${assets_root}"
while IFS= read -r asset; do
  [ -n "${asset}" ] || continue
  [[ "${asset}" == \#* ]] && continue
  rm -f "${assets_root}/${asset}"
  assert_fails_with "required frontend static asset is missing" check_static_resource_manifest "${FRONTEND_STATIC_ASSET_MANIFEST}" "${assets_root}"
  cp "${asset}" "${assets_root}/${asset}"
done < "${FRONTEND_STATIC_ASSET_MANIFEST}"
rm -rf "${assets_root}"

DOCKER_CONFIG_OUTPUT=$'services:\n  mysql-a:\n    ports:\n      - mode: ingress\n        host_ip: 0.0.0.0\n        published: "3306"\n        target: 3306\n  mysql-b:\n    ports:\n      - mode: ingress\n        host_ip: 0.0.0.0\n        published: "3306"\n        target: 3307\n'
assert_fails_with "duplicate published ports" check_duplicate_published_ports
DOCKER_CONFIG_OUTPUT=$'services:\n  mall-gateway:\n    environment:\n      NACOS_NAMESPACE: "mall-prod"\n  mall-settlement:\n    environment:\n      NACOS_NAMESPACE: "mall-prod"\n      PAYMENT_CALLBACK_REQUIRE_SIGNATURE: "true"\n      PAYMENT_CALLBACK_TEST_PROFILE: "false"\n      PAYMENT_CALLBACK_SECRET: "production-callback-secret-with-32-characters"\n'

TEST_ENV[NACOS_NAMESPACE]="mall-test"
assert_fails_with "NACOS_NAMESPACE must not use mall-test" check_nacos_namespace
TEST_ENV[NACOS_NAMESPACE]="mall-prod"
check_nacos_namespace

check_static_resources

missing_entry_manifest="$(mktemp)"
grep -Fxv 'web/warehouse-h5/index.html' "${FRONTEND_STATIC_ASSET_MANIFEST}" > "${missing_entry_manifest}"
saved_frontend_static_asset_manifest="${FRONTEND_STATIC_ASSET_MANIFEST}"
FRONTEND_STATIC_ASSET_MANIFEST="${missing_entry_manifest}"
assert_fails_with "frontend entry is missing from manifest: web/warehouse-h5/index.html" check_static_resources
FRONTEND_STATIC_ASSET_MANIFEST="${saved_frontend_static_asset_manifest}"
rm -f "${missing_entry_manifest}"

DOCKER_OUTPUT="ready"
check_schema_constraints
check_event_recovery_constraints
DOCKER_OUTPUT="missing"
assert_fails_with "database constraints are not ready" check_schema_constraints
assert_fails_with "event recovery constraints are not ready" check_event_recovery_constraints

# Production initialization must strip each INSERT block without truncating later DDL.
assert_contains "if (!skip) print" "$(sed -n '1,160p' deploy/docker/mysql/init/01-load-schema.sh)"
assert_contains "if (skip && \$0 ~ /;[[:space:]]*\$/) skip=0" "$(sed -n '1,160p' deploy/docker/mysql/init/01-load-schema.sh)"
assert_contains "模块：系统权限与基础字典" "$(sed -n '1,160p' deploy/docker/mysql/init/02-load-production-seed.sh)"
assert_contains "初始化：全模块页面状态测试数据" "$(sed -n '1,160p' deploy/docker/mysql/init/02-load-production-seed.sh)"
assert_contains "MALL_LOAD_TEST_FIXTURES" "$(sed -n '1,160p' deploy/docker/mysql/fixtures/01-load-test-fixtures.sh)"
assert_contains "MYSQL_NACOS_PASSWORD" "$(sed -n '1,80p' deploy/docker/mysql/init/00-create-databases.sh)"
assert_contains "MYSQL_XXL_JOB_PASSWORD" "$(sed -n '1,80p' deploy/docker/mysql/init/00-create-databases.sh)"
assert_contains "sys_schema_migration" "$(rg -n sys_schema_migration deploy/scripts/preflight.sh)"
assert_contains "check_no_production_test_fixtures" "$(sed -n '1,740p' deploy/scripts/preflight.sh)"
assert_contains 'MALL_ROCKETMQ_ENABLED: ${MALL_ROCKETMQ_ENABLED:?MALL_ROCKETMQ_ENABLED is required}' "$(sed -n '1,80p' deploy/docker-compose.yml)"

echo "preflight runtime checks passed"
