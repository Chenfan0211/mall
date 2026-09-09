#!/usr/bin/env bash
set -euo pipefail

REPO_ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/../.." && pwd)"
cd "${REPO_ROOT}"

ENV_FILE="${ENV_FILE:-deploy/.env}"
COMPOSE_FILE="${COMPOSE_FILE:-deploy/docker-compose.yml}"
RUNTIME_MANIFEST="${RUNTIME_MANIFEST:-deploy/runtime-services.tsv}"
MIN_FREE_KB="${MIN_FREE_KB:-5242880}"
MIGRATION_MANIFEST="${MIGRATION_MANIFEST:-Sql/migration-manifest.tsv}"
MIGRATION_TOOL="${MIGRATION_TOOL:-deploy/docker/mysql/init/lib/schema-migrations.sh}"
FRONTEND_STATIC_ASSET_MANIFEST="${FRONTEND_STATIC_ASSET_MANIFEST:-deploy/frontend-static-assets.txt}"

migration_manifest_rows() {
  awk -F '\t' '
    {
      sub(/\r$/, "", $0)
    }
    /^[[:space:]]*#/ || /^[[:space:]]*$/ { next }
    NF == 2 { print $1 "\t" tolower($2) }
  ' "${MIGRATION_MANIFEST}"
}

migration_manifest_latest_version() {
  migration_manifest_rows | tail -1 | cut -f1
}

REQUIRED_MIGRATION_VERSION="$(migration_manifest_latest_version)"
EXPECTED_RUNTIME_SERVICES=(
  mall-gateway
  mall-auth-system
  mall-operation-support
  mall-catalog
  mall-trade
  mall-settlement
  mall-supplier
  mall-wms
  mall-station
  mall-user-app
)

fail() {
  echo "PRECHECK_FAILED: $*" >&2
  exit 1
}

warn() {
  echo "PRECHECK_WARN: $*" >&2
}

get_env() {
  local key="$1"
  local default="${2:-}"
  local value
  value="$(grep -E "^${key}=" "${ENV_FILE}" 2>/dev/null | tail -1 | sed 's/^[^=]*=//' | tr -d '\r' || true)"
  if [ -n "${value}" ]; then
    printf '%s' "${value}"
  else
    printf '%s' "${default}"
  fi
}

render_compose_config() {
  local rendered
  if ! rendered="$(docker compose --env-file "${ENV_FILE}" -f "${COMPOSE_FILE}" config 2>&1)"; then
    fail "docker compose config could not render production configuration: ${rendered}"
  fi
  printf '%s\n' "${rendered}"
}

rendered_service_env_value() {
  local rendered="$1"
  local service="$2"
  local key="$3"
  printf '%s\n' "${rendered}" | awk -v service="${service}" -v key="${key}" '
    $0 == "  " service ":" { in_service=1; next }
    in_service && $0 ~ /^  [A-Za-z0-9_-]+:$/ { exit }
    in_service && $0 ~ "^[[:space:]]*" key ":[[:space:]]*" { sub("^[^:]*:[[:space:]]*", ""); print; exit }
  ' | tr -d '\r' | sed -E "s/^[[:space:]]+//; s/[[:space:]]+$//; s/^['\"]//; s/['\"]$//"
}

check_payment_callback_security() {
  local rendered signature_enabled test_profile secret
  rendered="$(render_compose_config)"
  signature_enabled="$(rendered_service_env_value "${rendered}" mall-settlement PAYMENT_CALLBACK_REQUIRE_SIGNATURE)"
  test_profile="$(rendered_service_env_value "${rendered}" mall-settlement PAYMENT_CALLBACK_TEST_PROFILE)"
  secret="$(rendered_service_env_value "${rendered}" mall-settlement PAYMENT_CALLBACK_SECRET)"

  [ "${signature_enabled}" = "true" ] || fail "PAYMENT_CALLBACK_REQUIRE_SIGNATURE must be true in production"
  [ "${test_profile}" = "false" ] || fail "PAYMENT_CALLBACK_TEST_PROFILE must be false in production"
  [ -n "${secret}" ] || fail "PAYMENT_CALLBACK_SECRET is required in production"
  [[ "${secret}" != change-* ]] || fail "PAYMENT_CALLBACK_SECRET still uses placeholder value in rendered Compose"
  [ "${#secret}" -ge 32 ] || fail "PAYMENT_CALLBACK_SECRET must be at least 32 characters in production"
}

check_cors_security() {
  local origins origin
  origins="$(get_env MALL_CORS_ALLOWED_ORIGINS "")"
  [ -n "${origins}" ] || fail "MALL_CORS_ALLOWED_ORIGINS is required in production"
  [[ "${origins}" != "*" ]] || fail "MALL_CORS_ALLOWED_ORIGINS must not be wildcard when credentials are enabled"
  IFS=',' read -r -a origin_list <<< "${origins}"
  [ "${#origin_list[@]}" -gt 0 ] || fail "MALL_CORS_ALLOWED_ORIGINS is empty"
  for origin in "${origin_list[@]}"; do
    origin="$(printf '%s' "${origin}" | xargs)"
    [[ "${origin}" == https://* ]] || fail "CORS origin must use HTTPS in production: ${origin}"
    [[ "${origin}" != *'*'* ]] || fail "CORS origin patterns are not allowed in production: ${origin}"
    [[ "${origin}" != "https://localhost"* ]] || fail "localhost is not a production CORS origin"
    [[ "${origin}" != "https://127.0.0.1"* ]] || fail "127.0.0.1 is not a production CORS origin"
  done
}

check_user_file_object_storage() {
  local rendered internal_endpoint public_endpoint configured_public access_key secret_key bucket
  rendered="$(render_compose_config)"
  internal_endpoint="$(rendered_service_env_value "${rendered}" mall-user-app MALL_MINIO_ENDPOINT)"
  public_endpoint="$(rendered_service_env_value "${rendered}" mall-user-app MALL_MINIO_PUBLIC_ENDPOINT)"
  configured_public="$(get_env MALL_MINIO_PUBLIC_ENDPOINT)"
  access_key="$(rendered_service_env_value "${rendered}" mall-user-app MALL_MINIO_ACCESS_KEY)"
  secret_key="$(rendered_service_env_value "${rendered}" mall-user-app MALL_MINIO_SECRET_KEY)"
  bucket="$(rendered_service_env_value "${rendered}" mall-user-app MALL_MINIO_BUCKET)"

  [ "${internal_endpoint}" = "http://mall-minio:9000" ] || \
    fail "mall-user-app MinIO endpoint must use the internal mall-minio service"
  [[ "${configured_public}" =~ ^https://[^/]+$ ]] || \
    fail "MALL_MINIO_PUBLIC_ENDPOINT must use HTTPS without a path"
  [ "${public_endpoint}" = "${configured_public}" ] || \
    fail "mall-user-app rendered MinIO public endpoint differs from deploy environment"
  [ "${bucket}" = "mall-user-assets" ] || \
    fail "MALL_MINIO_BUCKET must be mall-user-assets for the reviewed Nginx route"
  [ "${access_key}" = "$(get_env MINIO_ROOT_USER)" ] || \
    fail "mall-user-app MinIO access key does not match the deployed MinIO credential"
  [ "${secret_key}" = "$(get_env MINIO_ROOT_PASSWORD)" ] || \
    fail "mall-user-app MinIO secret does not match the deployed MinIO credential"
}

check_wechat_pay_security() {
  local enabled app_id mch_id serial private_key private_key_file api_key notify_url
  enabled="$(get_env WECHAT_PAY_ENABLED "false")"
  [ "${enabled}" = "true" ] || fail "WECHAT_PAY_ENABLED must be true for production Settlement"
  app_id="$(get_env WECHAT_PAY_APP_ID "")"
  mch_id="$(get_env WECHAT_PAY_MCH_ID "")"
  serial="$(get_env WECHAT_PAY_MERCHANT_SERIAL_NUMBER "")"
  private_key="$(get_env WECHAT_PAY_PRIVATE_KEY_PATH "")"
  private_key_file="$(get_env WECHAT_PAY_PRIVATE_KEY_FILE "./secrets/wechat/apiclient_key.pem")"
  api_key="$(get_env WECHAT_PAY_API_V3_KEY "")"
  notify_url="$(get_env WECHAT_PAY_NOTIFY_URL "")"
  [ -n "${app_id}" ] || fail "WECHAT_PAY_APP_ID is required when WeChat Pay is enabled"
  [ -n "${mch_id}" ] || fail "WECHAT_PAY_MCH_ID is required when WeChat Pay is enabled"
  [ -n "${serial}" ] || fail "WECHAT_PAY_MERCHANT_SERIAL_NUMBER is required when WeChat Pay is enabled"
  [ -n "${private_key}" ] || fail "WECHAT_PAY_PRIVATE_KEY_PATH is required when WeChat Pay is enabled"
  [ -f "${private_key_file}" ] || fail "WeChat merchant private key file is missing: ${private_key_file}"
  [ ! -w "${private_key_file}" ] || fail "WeChat merchant private key file must be read-only: ${private_key_file}"
  [ -n "${api_key}" ] || fail "WECHAT_PAY_API_V3_KEY is required when WeChat Pay is enabled"
  [ "${#api_key}" -eq 32 ] || fail "WECHAT_PAY_API_V3_KEY must be exactly 32 characters"
  [ -n "${notify_url}" ] || fail "WECHAT_PAY_NOTIFY_URL is required when WeChat Pay is enabled"
  [[ "${notify_url}" == https://* ]] || fail "WECHAT_PAY_NOTIFY_URL must use HTTPS"
}

check_database_initialization_safety() {
  [ -f "deploy/docker/mysql/init/01-load-schema.sh" ] || fail "schema-only database initializer is missing"
  [ -f "deploy/docker/mysql/init/02-load-production-seed.sh" ] || fail "production seed initializer is missing"
  if grep -Fq '< /app-sql/mall.sql' deploy/docker/mysql/init/00-create-databases.sh; then
    fail "production database initializer must not import mall.sql fixtures"
  fi
  grep -Eq 'awk .INSERT[[:space:]]+INTO' deploy/docker/mysql/init/01-load-schema.sh \
    || fail "schema-only initializer must strip fixture INSERT statements"
  grep -Fq '初始化：全模块页面状态测试数据' deploy/docker/mysql/init/02-load-production-seed.sh \
    || fail "production seed initializer must stop before the test fixture marker"
  grep -Fq '模块：系统权限与基础字典' deploy/docker/mysql/init/02-load-production-seed.sh \
    || fail "production seed initializer must start from the reviewed base seed marker"
  local app_user nacos_user xxl_user
  app_user="$(get_env MYSQL_APP_USER "mall")"
  nacos_user="$(get_env MYSQL_NACOS_USER "nacos")"
  xxl_user="$(get_env MYSQL_XXL_JOB_USER "xxl_job")"
  [ "${app_user}" != "${nacos_user}" ] || fail "application and Nacos database users must be distinct"
  [ "${app_user}" != "${xxl_user}" ] || fail "application and XXL-Job database users must be distinct"
}

check_wechat_mini_program_security() {
  local app_id app_secret endpoint rendered auth_app_id auth_secret
  app_id="$(get_env MALL_WECHAT_APP_ID "")"
  app_secret="$(get_env MALL_WECHAT_APP_SECRET "")"
  endpoint="$(get_env MALL_WECHAT_CODE2SESSION_ENDPOINT "https://api.weixin.qq.com/sns/jscode2session")"
  [ -n "${app_id}" ] || fail "MALL_WECHAT_APP_ID is required for production mini-program login"
  [ -n "${app_secret}" ] || fail "MALL_WECHAT_APP_SECRET is required for production mini-program login"
  [[ "${app_id}" != change-* ]] || fail "MALL_WECHAT_APP_ID still uses placeholder"
  [[ "${app_secret}" != change-* ]] || fail "MALL_WECHAT_APP_SECRET still uses placeholder"
  [[ "${endpoint}" == https://api.weixin.qq.com/* ]] || fail "MALL_WECHAT_CODE2SESSION_ENDPOINT must use the official HTTPS endpoint"
  rendered="$(render_compose_config)"
  auth_app_id="$(rendered_service_env_value "${rendered}" mall-auth-system MALL_WECHAT_APP_ID)"
  auth_secret="$(rendered_service_env_value "${rendered}" mall-auth-system MALL_WECHAT_APP_SECRET)"
  [ "${auth_app_id}" = "${app_id}" ] || fail "mall-auth-system mini-program AppID mapping is incorrect"
  [ "${auth_secret}" = "${app_secret}" ] || fail "mall-auth-system mini-program secret mapping is incorrect"
}

check_nacos_security() {
  local auth_enabled identity_key identity_value username password
  auth_enabled="$(grep -E '^[[:space:]]*NACOS_AUTH_ENABLE:' "${COMPOSE_FILE}" | tail -1 | sed -E 's/.*:[[:space:]]*//' | tr -d "'\"\r")"
  [ "${auth_enabled}" = "true" ] || fail "NACOS_AUTH_ENABLE must be true in production Compose"
  identity_key="$(get_env NACOS_AUTH_IDENTITY_KEY "")"
  identity_value="$(get_env NACOS_AUTH_IDENTITY_VALUE "")"
  [ -n "${identity_key}" ] || fail "NACOS_AUTH_IDENTITY_KEY is required"
  [ -n "${identity_value}" ] || fail "NACOS_AUTH_IDENTITY_VALUE is required"
  [[ "${identity_key}" != change-* ]] || fail "NACOS_AUTH_IDENTITY_KEY still uses placeholder"
  [[ "${identity_value}" != change-* ]] || fail "NACOS_AUTH_IDENTITY_VALUE still uses placeholder"
  username="$(get_env NACOS_USERNAME "")"
  password="$(get_env NACOS_PASSWORD "")"
  [ -n "${username}" ] || fail "NACOS_USERNAME is required"
  [ -n "${password}" ] || fail "NACOS_PASSWORD is required"
  [[ "${username}" != "nacos" ]] || fail "NACOS_USERNAME must not use the default nacos account"
  [[ "${password}" != "nacos" ]] || fail "NACOS_PASSWORD must not use the default nacos password"
  [[ "${username}" != change-* ]] || fail "NACOS_USERNAME still uses placeholder"
  [[ "${password}" != change-* ]] || fail "NACOS_PASSWORD still uses placeholder"
}

check_no_public_middleware_ports() {
  local exposed rendered
  exposed="$(rg -n '0\.0\.0\.0:(3306|6379|8848|9848|9849|9876|10909|10911|10912|9200|9300|9000|9001|8080):' "${COMPOSE_FILE}" || true)"
  [ -z "${exposed}" ] || fail "middleware ports must not be publicly exposed: ${exposed}"
  rendered="$(render_compose_config)"
  exposed="$(printf '%s\n' "${rendered}" | awk '
    /^  [A-Za-z0-9_-]+:$/ { service=$0; sub(/^  /, "", service); sub(/:$/, "", service); next }
    /^[[:space:]]+ports:$/ { in_ports=1; next }
    in_ports && /^  [A-Za-z0-9_-]+:$/ { in_ports=0 }
    in_ports && /^[[:space:]]+published:/ {
      port=$0; sub(/.*published:[[:space:]]*/, "", port); gsub(/["'"'"'[:space:]]/, "", port)
      if (service ~ /^(mall-mysql|mall-redis|mall-nacos|mall-rocketmq|mall-elasticsearch|mall-minio|mall-xxl-job)$/) print service ":" port
    }
  ' || true)"
  [ -z "${exposed}" ] || fail "middleware ports must not be publicly exposed in rendered Compose: ${exposed}"
}

check_payout_safety() {
  local payout_enabled
  payout_enabled="$(get_env MALL_FINANCE_PAYOUT_ENABLED "false")"
  [ "${payout_enabled}" = "false" ] || fail "MALL_FINANCE_PAYOUT_ENABLED must be false until a payout provider is configured"
}

check_internal_service_auth() {
  local rendered user_secret operation_secret
  user_secret="$(get_env MALL_USER_INTERNAL_AUTH_SECRET "")"
  operation_secret="$(get_env MALL_OPERATION_SUPPORT_INTERNAL_AUTH_SECRET "")"
  [ -n "${user_secret}" ] || fail "MALL_USER_INTERNAL_AUTH_SECRET is required in production"
  [ -n "${operation_secret}" ] || fail "MALL_OPERATION_SUPPORT_INTERNAL_AUTH_SECRET is required in production"
  [[ "${user_secret}" != change-* ]] || \
    fail "MALL_USER_INTERNAL_AUTH_SECRET still uses placeholder value in ${ENV_FILE}"
  [[ "${operation_secret}" != change-* ]] || \
    fail "MALL_OPERATION_SUPPORT_INTERNAL_AUTH_SECRET still uses placeholder value in ${ENV_FILE}"
  [ "${#user_secret}" -ge 32 ] || \
    fail "MALL_USER_INTERNAL_AUTH_SECRET must be at least 32 characters in production"
  [ "${#operation_secret}" -ge 32 ] || \
    fail "MALL_OPERATION_SUPPORT_INTERNAL_AUTH_SECRET must be at least 32 characters in production"
  [ "${user_secret}" != "${operation_secret}" ] || \
    fail "mall-user and mall-operation-support must use different credentials"

  rendered="$(render_compose_config)"
  [ "$(rendered_service_env_value "${rendered}" mall-user-app MALL_INTERNAL_AUTH_SIGNING_SECRET)" = "${user_secret}" ] || \
    fail "rendered mall-user-app signing secret does not match mall-user credential"
  [ "$(rendered_service_env_value "${rendered}" mall-operation-support MALL_INTERNAL_AUTH_SIGNING_SECRET)" = "${operation_secret}" ] || \
    fail "rendered mall-operation-support signing secret does not match its credential"
  [ "$(rendered_service_env_value "${rendered}" mall-trade MALL_INTERNAL_AUTH_MALL_USER_SECRET)" = "${user_secret}" ] || \
    fail "rendered mall-trade mall-user verifier secret is incorrect"
  [ "$(rendered_service_env_value "${rendered}" mall-trade MALL_INTERNAL_AUTH_OPERATION_SUPPORT_SECRET)" = "${operation_secret}" ] || \
    fail "rendered mall-trade operation-support verifier secret is incorrect"
  [ "$(rendered_service_env_value "${rendered}" mall-settlement MALL_INTERNAL_AUTH_OPERATION_SUPPORT_SECRET)" = "${operation_secret}" ] || \
    fail "rendered mall-settlement operation-support verifier secret is incorrect"
}

check_no_shared_internal_auth_variable() {
  local matches
  matches="$(rg -n 'MALL_INTERNAL_AUTH_SECRET([^A-Z_]|$)' \
    deploy/docker-compose.yml deploy/.env.example \
    mall-trade/src/main/resources mall-user-app/src/main/resources \
    mall-operation-support/src/main/resources mall-settlement/src/main/resources 2>/dev/null || true)"
  [ -z "${matches}" ] || fail "shared MALL_INTERNAL_AUTH_SECRET must be removed: ${matches}"
}

check_internal_service_secret_scope() {
  local rendered service key
  rendered="$(render_compose_config)"
  while IFS='|' read -r service key; do
    [ -n "${service}" ] || continue
    case "${service}|${key}" in
      mall-user-app\|MALL_INTERNAL_AUTH_SIGNING_SECRET|\
      mall-operation-support\|MALL_INTERNAL_AUTH_SIGNING_SECRET|\
      mall-trade\|MALL_INTERNAL_AUTH_MALL_USER_SECRET|\
      mall-trade\|MALL_INTERNAL_AUTH_OPERATION_SUPPORT_SECRET|\
      mall-settlement\|MALL_INTERNAL_AUTH_OPERATION_SUPPORT_SECRET)
        ;;
      *)
        fail "${service} must not receive internal caller credentials (${key})"
        ;;
    esac
  done < <(printf '%s\n' "${rendered}" | awk '
    /^  [A-Za-z0-9_-]+:$/ {
      service=$0
      sub(/^  /, "", service)
      sub(/:$/, "", service)
      next
    }
    /^[[:space:]]+(MALL_INTERNAL_AUTH_[A-Z_]+|MALL_(USER|OPERATION_SUPPORT)_INTERNAL_AUTH_SECRET):/ {
      key=$0
      sub(/^[[:space:]]*/, "", key)
      sub(/:.*/, "", key)
      print service "|" key
    }
  ')
}

check_runtime_redis() {
  local rendered service host port password expected_password
  rendered="$(render_compose_config)"
  expected_password="$(get_env REDIS_PASSWORD "")"
  [ -n "${expected_password}" ] || fail "REDIS_PASSWORD is required in production"
  for service in mall-trade mall-user-app mall-operation-support mall-settlement; do
    host="$(rendered_service_env_value "${rendered}" "${service}" SPRING_DATA_REDIS_HOST)"
    port="$(rendered_service_env_value "${rendered}" "${service}" SPRING_DATA_REDIS_PORT)"
    password="$(rendered_service_env_value "${rendered}" "${service}" SPRING_DATA_REDIS_PASSWORD)"
    [ "${host}" = "mall-redis" ] || fail "${service} Redis host must be mall-redis"
    [ "${port}" = "6379" ] || fail "${service} Redis port must be 6379"
    [ "${password}" = "${expected_password}" ] || fail "${service} Redis password mapping is incorrect"
  done
}

check_nacos_namespace() {
  local namespace rendered gateway_namespace settlement_namespace
  namespace="$(get_env NACOS_NAMESPACE "")"
  [ -n "${namespace}" ] || fail "NACOS_NAMESPACE is required in production"
  [ "${namespace}" != "mall-test" ] || fail "NACOS_NAMESPACE must not use mall-test in production"
  [[ "${namespace}" != change-* ]] || fail "NACOS_NAMESPACE still uses placeholder value in ${ENV_FILE}"

  rendered="$(render_compose_config)"
  gateway_namespace="$(rendered_service_env_value "${rendered}" mall-gateway NACOS_NAMESPACE)"
  settlement_namespace="$(rendered_service_env_value "${rendered}" mall-settlement NACOS_NAMESPACE)"
  [ "${gateway_namespace}" = "${namespace}" ] || fail "rendered mall-gateway NACOS_NAMESPACE does not match production namespace"
  [ "${settlement_namespace}" = "${namespace}" ] || fail "rendered mall-settlement NACOS_NAMESPACE does not match production namespace"
}

check_runtime_service_manifest() {
  local service compose_service port data_id route_envs config_file route_env
  local seen_ports expected_services actual_services duplicate_services missing_services unexpected_services actual_count
  [ -f "${RUNTIME_MANIFEST}" ] || fail "runtime service manifest is missing: ${RUNTIME_MANIFEST}"

  expected_services="$(printf '%s\n' "${EXPECTED_RUNTIME_SERVICES[@]}" | LC_ALL=C sort)"
  actual_services="$(awk -F'|' '!/^#/ && NF { print $1 }' "${RUNTIME_MANIFEST}" | LC_ALL=C sort)"
  duplicate_services="$(printf '%s\n' "${actual_services}" | uniq -d)"
  [ -z "${duplicate_services}" ] || fail "runtime service manifest has duplicate ADR-002 service: ${duplicate_services}"
  actual_count="$(printf '%s\n' "${actual_services}" | sed '/^$/d' | wc -l | tr -d ' ')"
  [ "${actual_count}" -eq "${#EXPECTED_RUNTIME_SERVICES[@]}" ] || \
    fail "runtime service manifest must contain exactly ${#EXPECTED_RUNTIME_SERVICES[@]} ADR-002 services, got ${actual_count}"
  missing_services="$(comm -23 <(printf '%s\n' "${expected_services}") <(printf '%s\n' "${actual_services}"))"
  [ -z "${missing_services}" ] || fail "runtime service manifest missing ADR-002 service: ${missing_services}"
  unexpected_services="$(comm -13 <(printf '%s\n' "${expected_services}") <(printf '%s\n' "${actual_services}"))"
  [ -z "${unexpected_services}" ] || fail "runtime service manifest has unexpected service: ${unexpected_services}"

  seen_ports="$(awk -F'|' '!/^#/ && NF { print $3 }' "${RUNTIME_MANIFEST}" | sort | uniq -d)"
  [ -z "${seen_ports}" ] || fail "runtime service manifest has duplicate application ports: ${seen_ports}"

  while IFS='|' read -r service compose_service port data_id route_envs; do
    [ -n "${service}" ] || continue
    [[ "${service}" == \#* ]] && continue
    config_file="${service}/src/main/resources/application.yml"
    [ -f "${config_file}" ] || fail "runtime service application config is missing: ${config_file}"
    grep -Eq "^[[:space:]]{2}port:[[:space:]]*${port}[[:space:]]*$" "${config_file}" || \
      fail "runtime service port mismatch for ${service}: expected ${port}"
    grep -Fq "name: ${service}" "${config_file}" || fail "runtime service name mismatch for ${service}"
    grep -Fq "nacos:${data_id}" "${config_file}" || fail "Nacos dataId mismatch for ${service}: expected ${data_id}"
    if grep -Fq "optional:nacos:${data_id}" "${config_file}" \
        && [ "$(get_env PREFLIGHT_ENVIRONMENT production)" != "test" ]; then
      fail "production Nacos import must be mandatory for ${service}: ${data_id}"
    fi
    grep -Eq "^[[:space:]]{2}${compose_service}:$" "${COMPOSE_FILE}" || \
      fail "Compose default service is missing: ${compose_service}"

    IFS=',' read -r -a route_vars <<< "${route_envs}"
    for route_env in "${route_vars[@]}"; do
      [ -n "${route_env}" ] || continue
      grep -Fq "${route_env}: http://${compose_service}:${port}" "${COMPOSE_FILE}" || \
        fail "gateway route ${route_env} must target ${compose_service}:${port}"
      grep -Fq "uri: \${${route_env}:http://127.0.0.1:${port}}" \
        "mall-gateway/src/main/resources/application.yml" || \
        fail "gateway application route ${route_env} has no ${port} fallback"
    done
  done < "${RUNTIME_MANIFEST}"

  # Business modules that ADR-002 merged must never become default Compose services.
  local legacy_service
  for legacy_service in mall-auth mall-system mall-operation mall-report mall-notify mall-job mall-product mall-sale mall-content mall-payment mall-aftersale mall-finance; do
    if grep -Eq "^[[:space:]]{2}${legacy_service}:$" "${COMPOSE_FILE}"; then
      awk -v name="${legacy_service}" '
        $0 ~ "^[[:space:]]{2}" name ":$" { found=1; next }
        found && /^[[:space:]]{2}[A-Za-z0-9_-]+:$/ { exit 1 }
        found && /profiles:[[:space:]]*\[legacy\]/ { valid=1; exit }
        END { exit(valid ? 0 : 1) }
      ' "${COMPOSE_FILE}" || fail "legacy service ${legacy_service} must use the legacy profile"
    fi
  done
}

check_duplicate_published_ports() {
  local rendered duplicates
  rendered="$(render_compose_config)"
  duplicates="$(printf '%s\n' "${rendered}" | awk '/^[[:space:]]*published:[[:space:]]*/ { sub(/^[^:]*:[[:space:]]*/, ""); gsub(/["'\''[:space:]]/, ""); print }' | sort | uniq -d)"
  [ -z "${duplicates}" ] || fail "duplicate published ports in Compose: ${duplicates}"
}

check_frontend_internal_urls() {
  local source_root="$1"
  local hardcoded_urls
  command -v rg >/dev/null 2>&1 || fail "rg is required to inspect frontend runtime URLs"
  hardcoded_urls="$(rg -n --glob '*.{vue,ts,tsx,js,jsx,css,scss,json,html}' \
    'https?://(localhost|127\.0\.0\.1|10\.|172\.(1[6-9]|2[0-9]|3[0-1])\.|192\.168\.)' \
    "${source_root}" 2>/dev/null || true)"
  [ -z "${hardcoded_urls}" ] || fail "frontend runtime code contains hardcoded internal URL(s): ${hardcoded_urls}"
}

check_frontend_environment_examples() {
  local frontend env_file value
  for frontend in admin role-workbench-h5 user-h5 warehouse-h5 wms-admin; do
    env_file="web/${frontend}/.env.example"
    [ -f "${env_file}" ] || fail "frontend environment example is missing: ${env_file}"
    value="$(grep -E '^VITE_API_BASE_URL=' "${env_file}" | tail -1 | cut -d= -f2- | tr -d '\r' || true)"
    [ "${value}" = "/api" ] || fail "${env_file} must set VITE_API_BASE_URL=/api"
    check_frontend_internal_urls "web/${frontend}/src"
  done
}

check_static_resource_manifest() {
  local manifest="$1"
  local root="$2"
  local asset
  [ -f "${manifest}" ] || fail "frontend static asset manifest is missing: ${manifest}"
  while IFS= read -r asset; do
    [ -n "${asset}" ] || continue
    [[ "${asset}" == \#* ]] && continue
    [ -f "${root}/${asset}" ] || fail "required frontend static asset is missing: ${root}/${asset}"
  done < "${manifest}"
}

check_static_resources() {
  check_static_resource_manifest "${FRONTEND_STATIC_ASSET_MANIFEST}" .
  check_static_resource_references
}

check_static_resource_references() {
  local frontend source_root index_file reference asset
  for frontend in admin role-workbench-h5 user-h5 warehouse-h5 wms-admin; do
    source_root="web/${frontend}/src"
    while IFS= read -r reference; do
      [ -n "${reference}" ] || continue
      asset="web/${frontend}/src${reference}"
      grep -Fxq "${asset}" "${FRONTEND_STATIC_ASSET_MANIFEST}" || \
        fail "frontend static reference is missing from manifest: ${asset}"
    done < <(rg -o --no-filename --glob '*.{vue,ts,tsx,js,jsx,css,scss,json,html}' \
      '/static/[A-Za-z0-9._/-]+' "${source_root}" 2>/dev/null | LC_ALL=C sort -u || true)

    index_file="web/${frontend}/index.html"
    [ -f "${index_file}" ] || fail "frontend entry is missing: ${index_file}"
    grep -Fxq "${index_file}" "${FRONTEND_STATIC_ASSET_MANIFEST}" || \
      fail "frontend entry is missing from manifest: ${index_file}"
    while IFS= read -r reference; do
      [ -n "${reference}" ] || continue
      asset="web/${frontend}${reference}"
      grep -Fxq "${asset}" "${FRONTEND_STATIC_ASSET_MANIFEST}" || \
        fail "frontend entry static reference is missing from manifest: ${asset}"
    done < <(rg -o --no-filename '/src/static/[A-Za-z0-9._/-]+' "${index_file}" 2>/dev/null | LC_ALL=C sort -u || true)
  done
}

migration_version_query() {
  local database="$1"
  printf "%s" "SELECT IF((SELECT COUNT(*) FROM information_schema.tables WHERE table_schema='${database}' AND table_name IN ('evt_outbox','evt_consume_record','ord_order_item_aftersale_reservation','ord_order_item_refund_record'))=4 AND (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema='${database}' AND table_name='evt_outbox' AND column_name IN ('status','retry_count','next_retry_at','last_error','lease_owner','lease_until'))=6 AND (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema='${database}' AND table_name='evt_consume_record' AND column_name IN ('consumer_group','event_type','biz_key','event_version','status','retry_count','last_error','lease_owner','lease_until'))=9 AND (SELECT COUNT(*) FROM information_schema.statistics WHERE table_schema='${database}' AND table_name='evt_consume_record' AND index_name='idx_evt_consume_claim' AND ((seq_in_index=1 AND column_name='status' AND non_unique=1) OR (seq_in_index=2 AND column_name='lease_until' AND non_unique=1) OR (seq_in_index=3 AND column_name='id' AND non_unique=1)))=3 AND (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema='${database}' AND table_name='afs_after_sale' AND column_name='current_refund_no')=1 AND (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema='${database}' AND table_name='ord_order_item' AND column_name='after_sale_reserved_qty')=1 AND (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema='${database}' AND table_name='ord_order_item_aftersale_reservation' AND column_name='expires_at')=1 AND (SELECT COUNT(*) FROM information_schema.statistics WHERE table_schema='${database}' AND table_name='pay_refund_trade' AND index_name='uk_pay_refund_after_sale_item')=2 AND (SELECT COUNT(*) FROM information_schema.statistics WHERE table_schema='${database}' AND table_name='pay_refund_trade' AND index_name='uk_pay_refund_after_sale_item' AND non_unique=0 AND ((seq_in_index=1 AND column_name='after_sale_id') OR (seq_in_index=2 AND column_name='order_item_id')))=2 AND (SELECT COUNT(*) FROM information_schema.statistics WHERE table_schema='${database}' AND table_name='ord_order_item_aftersale_reservation' AND index_name='idx_ord_item_aftersale_lease')=3 AND (SELECT COUNT(*) FROM information_schema.statistics WHERE table_schema='${database}' AND table_name='ord_order_item_aftersale_reservation' AND index_name='idx_ord_item_aftersale_lease' AND non_unique=1 AND ((seq_in_index=1 AND column_name='reservation_status') OR (seq_in_index=2 AND column_name='expires_at') OR (seq_in_index=3 AND column_name='id')))=3, '${REQUIRED_MIGRATION_VERSION}', 'missing')"
}

schema_constraints_query() {
  local database="$1"
  printf "%s" "SELECT IF((SELECT COUNT(*) FROM information_schema.columns WHERE table_schema='${database}' AND table_name='evt_outbox' AND column_name IN ('lease_owner','lease_until'))=2 AND (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema='${database}' AND table_name='pay_refund_trade' AND column_name IN ('order_item_id','refund_qty'))=2 AND (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema='${database}' AND table_name='afs_after_sale' AND column_name='current_refund_no')=1 AND (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema='${database}' AND table_name='ord_order_item' AND column_name='after_sale_reserved_qty')=1 AND (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema='${database}' AND table_name='ord_order_item_aftersale_reservation' AND column_name='expires_at')=1 AND (SELECT COUNT(*) FROM information_schema.tables WHERE table_schema='${database}' AND table_name IN ('ord_order_item_aftersale_reservation','ord_order_item_refund_record'))=2 AND (SELECT COUNT(*) FROM information_schema.statistics WHERE table_schema='${database}' AND table_name='evt_outbox' AND index_name='uk_evt_outbox_msg' AND seq_in_index=1 AND column_name='msg_id' AND non_unique=0)=1 AND (SELECT COUNT(*) FROM information_schema.statistics WHERE table_schema='${database}' AND table_name='evt_outbox' AND index_name='uk_evt_outbox_biz' AND ((seq_in_index=1 AND column_name='biz_key' AND non_unique=0) OR (seq_in_index=2 AND column_name='event_type' AND non_unique=0) OR (seq_in_index=3 AND column_name='event_version' AND non_unique=0)))=3 AND (SELECT COUNT(*) FROM information_schema.statistics WHERE table_schema='${database}' AND table_name='evt_outbox' AND index_name='idx_evt_outbox_claim' AND ((seq_in_index=1 AND column_name='status' AND non_unique=1) OR (seq_in_index=2 AND column_name='lease_until' AND non_unique=1) OR (seq_in_index=3 AND column_name='next_retry_at' AND non_unique=1) OR (seq_in_index=4 AND column_name='id' AND non_unique=1)))=4 AND (SELECT COUNT(*) FROM information_schema.statistics WHERE table_schema='${database}' AND table_name='evt_consume_record' AND index_name='uk_evt_consume_biz' AND ((seq_in_index=1 AND column_name='consumer_group' AND non_unique=0) OR (seq_in_index=2 AND column_name='event_type' AND non_unique=0) OR (seq_in_index=3 AND column_name='biz_key' AND non_unique=0) OR (seq_in_index=4 AND column_name='event_version' AND non_unique=0)))=4 AND (SELECT COUNT(*) FROM information_schema.statistics WHERE table_schema='${database}' AND table_name='fin_account_flow' AND index_name='uk_fin_account_flow_biz_no' AND seq_in_index=1 AND column_name='biz_no' AND non_unique=0)=1 AND (SELECT COUNT(*) FROM information_schema.statistics WHERE table_schema='${database}' AND table_name='pay_fund_flow' AND index_name='uk_pay_fund_flow_biz_type' AND ((seq_in_index=1 AND column_name='biz_no' AND non_unique=0) OR (seq_in_index=2 AND column_name='flow_type' AND non_unique=0)))=2 AND (SELECT COUNT(*) FROM information_schema.statistics WHERE table_schema='${database}' AND table_name='pay_refund_trade' AND index_name='uk_pay_refund_after_sale_item')=2 AND (SELECT COUNT(*) FROM information_schema.statistics WHERE table_schema='${database}' AND table_name='pay_refund_trade' AND index_name='uk_pay_refund_after_sale_item' AND non_unique=0 AND ((seq_in_index=1 AND column_name='after_sale_id') OR (seq_in_index=2 AND column_name='order_item_id')))=2 AND (SELECT COUNT(*) FROM information_schema.statistics WHERE table_schema='${database}' AND table_name='ord_order_item_aftersale_reservation' AND index_name='uk_ord_item_aftersale_reservation')=2 AND (SELECT COUNT(*) FROM information_schema.statistics WHERE table_schema='${database}' AND table_name='ord_order_item_aftersale_reservation' AND index_name='uk_ord_item_aftersale_reservation' AND non_unique=0 AND ((seq_in_index=1 AND column_name='after_sale_id') OR (seq_in_index=2 AND column_name='order_item_id')))=2 AND (SELECT COUNT(*) FROM information_schema.statistics WHERE table_schema='${database}' AND table_name='ord_order_item_aftersale_reservation' AND index_name='idx_ord_item_aftersale_lease')=3 AND (SELECT COUNT(*) FROM information_schema.statistics WHERE table_schema='${database}' AND table_name='ord_order_item_aftersale_reservation' AND index_name='idx_ord_item_aftersale_lease' AND non_unique=1 AND ((seq_in_index=1 AND column_name='reservation_status') OR (seq_in_index=2 AND column_name='expires_at') OR (seq_in_index=3 AND column_name='id')))=3 AND (SELECT COUNT(*) FROM information_schema.statistics WHERE table_schema='${database}' AND table_name='ord_order_item_refund_record' AND index_name='uk_ord_item_refund_record')=2 AND (SELECT COUNT(*) FROM information_schema.statistics WHERE table_schema='${database}' AND table_name='ord_order_item_refund_record' AND index_name='uk_ord_item_refund_record' AND non_unique=0 AND ((seq_in_index=1 AND column_name='refund_no') OR (seq_in_index=2 AND column_name='order_item_id')))=2 AND (SELECT COUNT(*) FROM pay_refund_trade WHERE refund_status IN (10,20,30,40) AND (after_sale_id IS NULL OR order_item_id IS NULL OR refund_qty IS NULL OR refund_qty<=0))=0 AND (SELECT COUNT(*) FROM (SELECT after_sale_id,order_item_id FROM pay_refund_trade WHERE after_sale_id IS NOT NULL AND order_item_id IS NOT NULL GROUP BY after_sale_id,order_item_id HAVING COUNT(*)>1) duplicate_refund)=0 AND (SELECT COUNT(*) FROM pay_refund_trade refund_trade JOIN (SELECT after_sale_id FROM afs_after_sale_item WHERE is_deleted=0 GROUP BY after_sale_id HAVING COUNT(*)<>1) multi_item ON multi_item.after_sale_id=refund_trade.after_sale_id WHERE refund_trade.refund_status IN (10,20,30,40))=0 AND (SELECT COUNT(*) FROM afs_after_sale after_sale LEFT JOIN pay_refund_trade refund_trade ON refund_trade.after_sale_id=after_sale.id AND refund_trade.refund_no=after_sale.current_refund_no AND refund_trade.is_deleted=0 AND refund_trade.refund_status IN (10,20) WHERE after_sale.is_deleted=0 AND after_sale.status=35 AND (after_sale.current_refund_no IS NULL OR refund_trade.id IS NULL))=0 AND (SELECT COUNT(*) FROM ord_order_item WHERE after_sale_reserved_qty<0 OR after_sale_reserved_qty>qty-refunded_qty)=0 AND (SELECT COUNT(*) FROM ord_order_item_aftersale_reservation WHERE is_deleted=0 AND (reservation_status NOT IN (10,15,20,30,40) OR reserved_qty<=0 OR (reservation_status=10 AND expires_at IS NULL) OR (reservation_status=15 AND expires_at IS NOT NULL)))=0, 'ready', 'missing')"
}

event_recovery_constraints_query() {
  local database="$1"
  printf "%s" "SELECT IF("
  printf "%s" "(SELECT COUNT(*) FROM information_schema.tables WHERE table_schema='${database}' AND table_name='op_event_recovery_log')=1"
  printf "%s" " AND (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema='${database}' AND table_name='evt_consume_record' AND column_name='payload_json')=1"
  printf "%s" " AND (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema='${database}' AND table_name='evt_consume_record' AND column_name IN ('lease_owner','lease_until'))=2"
  printf "%s" " AND (SELECT COUNT(*) FROM information_schema.statistics WHERE table_schema='${database}' AND table_name='evt_consume_record' AND index_name='idx_evt_consume_claim' AND ((seq_in_index=1 AND column_name='status' AND non_unique=1) OR (seq_in_index=2 AND column_name='lease_until' AND non_unique=1) OR (seq_in_index=3 AND column_name='id' AND non_unique=1)))=3"
  printf "%s" " AND (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema='${database}' AND table_name='afs_after_sale' AND column_name IN ('reservation_confirm_status','reservation_confirm_fail_reason','reservation_confirm_time'))=3"
  printf "%s" " AND (SELECT COUNT(*) FROM evt_consume_record WHERE status='DEAD_LETTER' AND (payload_json IS NULL OR JSON_VALID(payload_json)=0))=0"
  printf "%s" ", 'ready', 'missing')"
}

check_event_recovery_constraints() {
  local database query result
  database="$(get_env MYSQL_APP_DATABASE "mall")"
  if [[ ! "${database}" =~ ^[A-Za-z0-9_]+$ ]]; then
    fail "MYSQL_APP_DATABASE contains unsupported characters: ${database}"
  fi
  query="$(event_recovery_constraints_query "${database}")"
  if ! result="$(docker compose --env-file "${ENV_FILE}" -f "${COMPOSE_FILE}" exec -T \
      -e MYSQL_PWD="$(get_env MYSQL_APP_PASSWORD)" mall-mysql \
      mysql -u"$(get_env MYSQL_APP_USER "mall")" -D"${database}" --batch --skip-column-names \
      -e "${query}" 2>&1)"; then
    fail "event recovery constraints check could not run: ${result}"
  fi
  result="$(printf '%s' "${result}" | tr -d '\r' | tail -1)"
  [ "${result}" = "ready" ] || fail "event recovery constraints are not ready: expected ready, got ${result:-empty}"
}

check_schema_constraints() {
  local database query result
  database="$(get_env MYSQL_APP_DATABASE "mall")"
  if [[ ! "${database}" =~ ^[A-Za-z0-9_]+$ ]]; then
    fail "MYSQL_APP_DATABASE contains unsupported characters: ${database}"
  fi
  query="$(schema_constraints_query "${database}")"
  if ! result="$(docker compose --env-file "${ENV_FILE}" -f "${COMPOSE_FILE}" exec -T \
      -e MYSQL_PWD="$(get_env MYSQL_APP_PASSWORD)" mall-mysql \
      mysql -u"$(get_env MYSQL_APP_USER "mall")" -D"${database}" --batch --skip-column-names \
      -e "${query}" 2>&1)"; then
    fail "database constraints check could not run: ${result}"
  fi
  result="$(printf '%s' "${result}" | tr -d '\r' | tail -1)"
  [ "${result}" = "ready" ] || fail "database constraints are not ready: expected ready, got ${result:-empty}"
}

check_mysql_migration_version() {
  local database
  local expected_version
  local query
  local actual_version
  database="$(get_env MYSQL_APP_DATABASE "mall")"
  if [[ ! "${database}" =~ ^[A-Za-z0-9_]+$ ]]; then
    fail "MYSQL_APP_DATABASE contains unsupported characters: ${database}"
  fi
  expected_version="${REQUIRED_MIGRATION_VERSION}"
  query="$(migration_version_query "${database}")"

  if ! actual_version="$(docker compose --env-file "${ENV_FILE}" -f "${COMPOSE_FILE}" exec -T \
      -e MYSQL_PWD="$(get_env MYSQL_APP_PASSWORD)" mall-mysql \
      mysql -u"$(get_env MYSQL_APP_USER "mall")" -D"${database}" --batch --skip-column-names \
      -e "${query}" 2>&1)"; then
    fail "MySQL migration version check could not run: ${actual_version}"
  fi
  actual_version="$(printf '%s' "${actual_version}" | tr -d '\r' | tail -1)"
  if [ "${actual_version}" != "${expected_version}" ]; then
    fail "MySQL migration version mismatch: expected ${expected_version}, got ${actual_version:-empty}"
  fi
}

check_mysql_migration_checksum() {
  local database query actual_rows expected_rows versions csv_versions
  database="$(get_env MYSQL_APP_DATABASE "mall")"
  [[ "${database}" =~ ^[A-Za-z0-9_]+$ ]] || fail "MYSQL_APP_DATABASE contains unsupported characters: ${database}"
  SQL_FILE="Sql/mall.sql" MIGRATION_MANIFEST="${MIGRATION_MANIFEST}" bash "${MIGRATION_TOOL}" verify || \
    fail "local schema migration manifest verification failed"
  expected_rows="$(migration_manifest_rows)"
  [ -n "${expected_rows}" ] || fail "schema migration manifest is empty"
  versions="$(printf '%s\n' "${expected_rows}" | cut -f1)"
  csv_versions="$(printf '%s\n' "${versions}" | awk 'BEGIN { first=1 } { if (!first) printf ","; printf "\047%s\047", $0; first=0 }')"
  query="SELECT CONCAT(version, CHAR(9), LOWER(checksum)) FROM sys_schema_migration WHERE version IN (${csv_versions}) ORDER BY FIELD(version, ${csv_versions})"
  if ! actual_rows="$(docker compose --env-file "${ENV_FILE}" -f "${COMPOSE_FILE}" exec -T \
      -e MYSQL_PWD="$(get_env MYSQL_APP_PASSWORD)" mall-mysql \
      mysql -u"$(get_env MYSQL_APP_USER "mall")" -D"${database}" --batch --skip-column-names \
      -e "${query}" 2>&1)"; then
    fail "MySQL migration checksum check could not run: ${actual_rows}"
  fi
  actual_rows="$(printf '%s' "${actual_rows}" | tr -d '\r')"
  [ "${actual_rows}" = "${expected_rows}" ] || \
    fail "MySQL migration manifest mismatch: expected [${expected_rows}], got [${actual_rows:-empty}]"
}

check_no_production_test_fixtures() {
  local database query result
  database="$(get_env MYSQL_APP_DATABASE "mall")"
  [[ "${database}" =~ ^[A-Za-z0-9_]+$ ]] || fail "MYSQL_APP_DATABASE contains unsupported characters: ${database}"
  query="SELECT IF((SELECT COUNT(*) FROM sup_supplier WHERE supplier_no LIKE 'SUP_TEST_%')=0 AND (SELECT COUNT(*) FROM usr_user WHERE user_no LIKE 'USER_TEST_%')=0 AND (SELECT COUNT(*) FROM sys_account WHERE account_no LIKE 'ACC_TEST_%')=0 AND (SELECT COUNT(*) FROM pur_purchase_order WHERE purchase_no LIKE 'PUR_TEST_%')=0, 'clean', 'fixtures')"
  if ! result="$(docker compose --env-file "${ENV_FILE}" -f "${COMPOSE_FILE}" exec -T \
      -e MYSQL_PWD="$(get_env MYSQL_APP_PASSWORD)" mall-mysql \
      mysql -u"$(get_env MYSQL_APP_USER "mall")" -D"${database}" --batch --skip-column-names \
      -e "${query}" 2>&1)"; then
    fail "production fixture check could not run: ${result}"
  fi
  result="$(printf '%s' "${result}" | tr -d '\r' | tail -1)"
  [ "${result}" = "clean" ] || fail "production database contains test fixtures; purge test accounts and business data before release"
}

check_rocketmq_tcp() {
  local address
  local host
  local port
  address="$(get_env PREFLIGHT_ROCKETMQ_ADDR "mall-rocketmq-namesrv:9876")"
  host="${address%:*}"
  port="${address##*:}"
  if [[ ! "${host}" =~ ^[A-Za-z0-9._-]+$ ]] || [[ ! "${port}" =~ ^[0-9]+$ ]]; then
    fail "PREFLIGHT_ROCKETMQ_ADDR must use host:port format, got ${address}"
  fi

  # Container service names are only resolvable on mall-internal; probe them
  # from a RocketMQ container instead of the deployment host.
  if [[ "${host}" == mall-rocketmq-* ]]; then
    if ! docker compose --env-file "${ENV_FILE}" -f "${COMPOSE_FILE}" exec -T mall-rocketmq-broker \
        sh -c "command -v nc >/dev/null 2>&1 && nc -z -w 3 '${host}' '${port}'" >/dev/null 2>&1; then
      fail "RocketMQ TCP endpoint is unreachable from the internal network: ${address}"
    fi
  elif command -v nc >/dev/null 2>&1; then
    if ! nc -z -w 3 "${host}" "${port}"; then
      fail "RocketMQ TCP endpoint is unreachable: ${address}"
    fi
  elif command -v timeout >/dev/null 2>&1; then
    if ! PREFLIGHT_TCP_HOST="${host}" PREFLIGHT_TCP_PORT="${port}" timeout 3 bash -c \
        'exec 3<>/dev/tcp/"${PREFLIGHT_TCP_HOST}"/"${PREFLIGHT_TCP_PORT}"'; then
      fail "RocketMQ TCP endpoint is unreachable: ${address}"
    fi
  else
    fail "RocketMQ TCP check requires nc or timeout"
  fi
}

check_rocketmq_runtime_configuration() {
  local enabled rendered operation settlement configured_address expected_address
  enabled="$(get_env MALL_ROCKETMQ_ENABLED "")"
  [ "${enabled}" = "true" ] || fail "MALL_ROCKETMQ_ENABLED must be explicitly true in production"
  configured_address="$(get_env ROCKETMQ_NAMESRV_ADDR "")"
  [ -n "${configured_address}" ] || fail "ROCKETMQ_NAMESRV_ADDR is required in production"
  [[ "${configured_address}" != 127.0.0.1:* ]] || fail "ROCKETMQ_NAMESRV_ADDR must not use loopback"
  [[ "${configured_address}" != localhost:* ]] || fail "ROCKETMQ_NAMESRV_ADDR must not use localhost"
  rendered="$(render_compose_config)"
  operation="$(rendered_service_env_value "${rendered}" mall-operation-support MALL_ROCKETMQ_ENABLED)"
  settlement="$(rendered_service_env_value "${rendered}" mall-settlement MALL_ROCKETMQ_ENABLED)"
  [ "${operation}" = "${enabled}" ] || fail "mall-operation-support RocketMQ switch does not match MALL_ROCKETMQ_ENABLED"
  [ "${settlement}" = "${enabled}" ] || fail "mall-settlement RocketMQ switch does not match MALL_ROCKETMQ_ENABLED"
  expected_address="$(rendered_service_env_value "${rendered}" mall-settlement ROCKETMQ_NAMESRV_ADDR)"
  [ "${expected_address}" = "${configured_address}" ] || fail "rendered RocketMQ NameServer mapping is incorrect"
}

if ! command -v docker >/dev/null 2>&1; then
  fail "docker command not found"
fi

if ! docker compose version >/dev/null 2>&1; then
  fail "docker compose plugin not found"
fi

if [ ! -f "${ENV_FILE}" ]; then
  fail "${ENV_FILE} not found. Copy deploy/.env.example to deploy/.env first."
fi

required_names=(
  MYSQL_ROOT_PASSWORD
  MYSQL_APP_PASSWORD
  MYSQL_NACOS_PASSWORD
  MYSQL_XXL_JOB_PASSWORD
  REDIS_PASSWORD
  MALL_TOKEN_SECRET
  MALL_ACCESS_TOKEN_SECRET
  MALL_REFRESH_TOKEN_SECRET
  MALL_USER_INTERNAL_AUTH_SECRET
  MALL_OPERATION_SUPPORT_INTERNAL_AUTH_SECRET
  PAYMENT_CALLBACK_SECRET
  MALL_ROCKETMQ_ENABLED
  ROCKETMQ_NAMESRV_ADDR
  XXL_JOB_ACCESS_TOKEN
  MINIO_ROOT_USER
  MINIO_ROOT_PASSWORD
  MALL_MINIO_PUBLIC_ENDPOINT
  MALL_MINIO_BUCKET
  MALL_BASIC_AUTH_PASSWORD
)

for name in "${required_names[@]}"; do
  value="$(get_env "${name}")"
  if [ -z "${value}" ]; then
    fail "${name} is missing in ${ENV_FILE}"
  fi
  if [[ "${value}" == change-* ]]; then
    fail "${name} still uses placeholder value in ${ENV_FILE}"
  fi
done

check_payment_callback_security
check_cors_security
check_payout_safety
check_wechat_pay_security
check_wechat_mini_program_security
check_database_initialization_safety
check_nacos_security
check_no_public_middleware_ports
check_internal_service_auth
check_no_shared_internal_auth_variable
check_internal_service_secret_scope
check_user_file_object_storage
check_runtime_redis
check_nacos_namespace
check_runtime_service_manifest
check_duplicate_published_ports
check_frontend_environment_examples
check_static_resources

token_secret="$(get_env MALL_TOKEN_SECRET)"
if [ "${#token_secret}" -lt 32 ]; then
  fail "MALL_TOKEN_SECRET must be at least 32 characters"
fi

for token_name in MALL_ACCESS_TOKEN_SECRET MALL_REFRESH_TOKEN_SECRET; do
  token_value="$(get_env "${token_name}")"
  if [ "${#token_value}" -lt 32 ]; then
    fail "${token_name} must be at least 32 characters"
  fi
  if [ "${token_value}" = "${token_secret}" ]; then
    fail "${token_name} must use a secret distinct from MALL_TOKEN_SECRET"
  fi
done

xxl_job_access_token="$(get_env XXL_JOB_ACCESS_TOKEN)"
if [ "${#xxl_job_access_token}" -lt 32 ]; then
  fail "XXL_JOB_ACCESS_TOKEN must be at least 32 characters"
fi

available_kb="$(df -Pk . | awk 'NR==2 {print $4}')"
if [ -n "${available_kb}" ] && [ "${available_kb}" -lt "${MIN_FREE_KB}" ]; then
  fail "free disk is ${available_kb} KB, lower than required ${MIN_FREE_KB} KB"
fi

if command -v ss >/dev/null 2>&1; then
  if ss -lnt "( sport = :80 )" 2>/dev/null | tail -n +2 | grep -q .; then
    warn "port 80 is already listening; this is expected only when the existing mall-nginx is running"
  fi
elif command -v netstat >/dev/null 2>&1; then
  if netstat -lnt 2>/dev/null | awk '{print $4}' | grep -Eq '(^|:)80$'; then
    warn "port 80 is already listening; this is expected only when the existing mall-nginx is running"
  fi
fi

if [ ! -f deploy/docker/mysql/init/10-nacos.sql ] || [ ! -f deploy/docker/mysql/init/11-xxl-job.sql ]; then
  if command -v curl >/dev/null 2>&1; then
    echo "Middleware schemas are missing. Generating them now..."
    bash deploy/scripts/fetch-middleware-schemas.sh
  else
    fail "middleware schemas are missing and curl is not available. Run: bash deploy/scripts/fetch-middleware-schemas.sh"
  fi
fi

docker compose --env-file "${ENV_FILE}" -f "${COMPOSE_FILE}" config >/tmp/mall-compose-config.yml
check_mysql_migration_version
check_schema_constraints
check_event_recovery_constraints
check_mysql_migration_checksum
check_no_production_test_fixtures
check_rocketmq_runtime_configuration
check_rocketmq_tcp
echo "Preflight passed."
