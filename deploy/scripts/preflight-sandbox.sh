#!/usr/bin/env bash
set -euo pipefail

REPO_ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/../.." && pwd)"
cd "${REPO_ROOT}"

ENV_FILE="${ENV_FILE:-deploy/.env.sandbox}"
COMPOSE_FILE="${COMPOSE_FILE:-deploy/docker-compose.yml}"
COMPOSE_OVERRIDE_FILE="${COMPOSE_OVERRIDE_FILE:-deploy/docker-compose.sandbox.yml}"

fail() {
  echo "SANDBOX_PRECHECK_FAILED: $*" >&2
  exit 1
}

get_env() {
  local key="$1"
  local value
  value="$(grep -E "^${key}=" "${ENV_FILE}" 2>/dev/null | tail -1 | sed 's/^[^=]*=//' | tr -d '\r' || true)"
  printf '%s' "${value}"
}

render_compose_config() {
  local rendered
  if ! rendered="$(docker compose --env-file "${ENV_FILE}" -f "${COMPOSE_FILE}" -f "${COMPOSE_OVERRIDE_FILE}" config 2>&1)"; then
    fail "docker compose config could not render Sandbox configuration: ${rendered}"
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
    in_service && $0 ~ "^[[:space:]]*" key ":[[:space:]]*" {
      sub("^[^:]*:[[:space:]]*", "")
      print
      exit
    }
  ' | tr -d '\r' | sed -E "s/^[[:space:]]+//; s/[[:space:]]+$//; s/^['\"]//; s/['\"]$//"
}

rendered_service_volume_source() {
  local rendered="$1"
  local service="$2"
  local target="$3"
  printf '%s\n' "${rendered}" | awk -v service="${service}" -v target="${target}" '
    $0 == "  " service ":" { in_service=1; next }
    in_service && $0 ~ /^  [A-Za-z0-9_-]+:$/ { exit }
    in_service && $0 == "    volumes:" { in_volumes=1; next }
    in_volumes && $0 ~ /^    [A-Za-z0-9_-]+:$/ { exit }
    in_volumes && $0 ~ /^[[:space:]]*source:[[:space:]]*/ {
      source=$0
      sub("^[^:]*:[[:space:]]*", "", source)
      next
    }
    in_volumes && $0 ~ /^[[:space:]]*target:[[:space:]]*/ {
      actual_target=$0
      sub("^[^:]*:[[:space:]]*", "", actual_target)
      if (actual_target == target) {
        print source
        exit
      }
    }
  ' | tr -d '\r' | sed -E "s/^[[:space:]]+//; s/[[:space:]]+$//; s/^['\"]//; s/['\"]$//"
}

require_env() {
  local key="$1"
  local value
  value="$(get_env "${key}")"
  [ -n "${value}" ] || fail "${key} is required for Sandbox"
  case "${value}" in
    change-*|*production*|*prod*) fail "${key} must use a Sandbox-specific value" ;;
  esac
}

require_rendered_value() {
  local rendered="$1"
  local service="$2"
  local key="$3"
  local expected="$4"
  local actual
  actual="$(rendered_service_env_value "${rendered}" "${service}" "${key}")"
  [ "${actual}" = "${expected}" ] || fail "${service} ${key} must be ${expected} in Sandbox"
}

require_sandbox_datasource_url() {
  local key="$1"
  local value="$2"
  [ -n "${value}" ] || fail "${key} must be set to a Sandbox datasource"
  [[ "${value}" =~ ^jdbc:mysql://mall-mysql:3306/mall_sandbox(\?[^[:space:]]*)?$ ]] \
    || fail "${key} must target jdbc:mysql://mall-mysql:3306/mall_sandbox in Sandbox"
}

require_sandbox_endpoint() {
  local key="$1"
  local value="$2"
  local expected="$3"
  [ "${value}" = "${expected}" ] \
    || fail "${key} must target ${expected} in Sandbox"
}

require_env_endpoint_if_present() {
  local key="$1"
  local expected="$2"
  local value
  value="$(get_env "${key}")"
  [ -z "${value}" ] || require_sandbox_endpoint "${key}" "${value}" "${expected}"
}

require_sandbox_cors() {
  local origins="$1"
  local origin
  [ -n "${origins}" ] || fail "MALL_CORS_ALLOWED_ORIGINS is required for Sandbox"
  IFS=',' read -ra values <<< "${origins}"
  for origin in "${values[@]}"; do
    origin="$(printf '%s' "${origin}" | sed -E 's/^[[:space:]]+//; s/[[:space:]]+$//')"
    case "${origin}" in
      http://127.0.0.1:*|http://localhost:*|https://sandbox.*) ;;
      ""|"*"|null) fail "Sandbox CORS wildcard/null/empty origins are forbidden" ;;
      *) fail "Sandbox CORS origin must be loopback HTTP or an HTTPS sandbox host: ${origin}" ;;
    esac
  done
}

require_sandbox_wechat_private_key_volume() {
  local source="$1"
  local normalized_source
  normalized_source="${source//\\//}"
  case "${normalized_source}" in
    ./docker/sandbox/wechat-disabled.pem|"${REPO_ROOT}"/deploy/docker/sandbox/wechat-disabled.pem) ;;
    *) fail "mall-settlement WeChat private-key mount must use deploy/docker/sandbox/wechat-disabled.pem in Sandbox" ;;
  esac
}

require_sandbox_fixture_volume() {
  local source="$1"
  local normalized_source="${source//\\//}"
  case "${normalized_source}" in
    ./docker/mysql/fixtures/sandbox-channel.sql|*/deploy/docker/mysql/fixtures/sandbox-channel.sql) ;;
    *) fail "mall-mysql Sandbox fixture mount must use deploy/docker/mysql/fixtures/sandbox-channel.sql" ;;
  esac
}

[ -f "${ENV_FILE}" ] || fail "Sandbox environment file is missing: ${ENV_FILE}"
[ -f "${COMPOSE_FILE}" ] || fail "base Compose file is missing: ${COMPOSE_FILE}"
[ -f "${COMPOSE_OVERRIDE_FILE}" ] || fail "Sandbox Compose override is missing: ${COMPOSE_OVERRIDE_FILE}"

[ "$(get_env COMPOSE_PROJECT_NAME)" = "mall-sandbox" ] || fail "COMPOSE_PROJECT_NAME must be mall-sandbox"
[ "$(get_env MALL_DEPLOY_ROOT)" = "/opt/mall-sandbox" ] || fail "MALL_DEPLOY_ROOT must be /opt/mall-sandbox"
[ "$(get_env MALL_PUBLIC_BIND_ADDRESS)" = "127.0.0.1" ] || fail "MALL_PUBLIC_BIND_ADDRESS must be 127.0.0.1"
[ "$(get_env MALL_PUBLIC_HTTP_PORT)" = "18080" ] || fail "MALL_PUBLIC_HTTP_PORT must be 18080"
[ "$(get_env MYSQL_APP_DATABASE)" = "mall_sandbox" ] || fail "MYSQL_APP_DATABASE must be mall_sandbox"
[ "$(get_env SPRING_DATA_REDIS_DATABASE)" = "8" ] || fail "SPRING_DATA_REDIS_DATABASE must be 8"
[ "$(get_env MALL_SANDBOX_SESSION_PREFIX)" = "mall:sandbox:session:" ] || fail "MALL_SANDBOX_SESSION_PREFIX must be mall:sandbox:session:"
[ "$(get_env NACOS_NAMESPACE)" = "mall-sandbox" ] || fail "NACOS_NAMESPACE must be mall-sandbox"
[ "$(get_env MALL_EVENT_TOPIC_PREFIX)" = "MALL_SANDBOX_" ] || fail "MALL_EVENT_TOPIC_PREFIX must be MALL_SANDBOX_"
[ "$(get_env MALL_EVENT_CONSUMER_GROUP)" = "mall_sandbox_operation_support_group" ] || fail "MALL_EVENT_CONSUMER_GROUP must be isolated"
[ "$(get_env MALL_EVENT_FINANCE_CONSUMER_GROUP)" = "mall_sandbox_finance_group" ] || fail "MALL_EVENT_FINANCE_CONSUMER_GROUP must be isolated"
[ "$(get_env MALL_EVENT_SUPPLIER_CONSUMER_GROUP)" = "mall_sandbox_supplier_group" ] || fail "MALL_EVENT_SUPPLIER_CONSUMER_GROUP must be isolated"
[ "$(get_env MALL_EVENT_WMS_CONSUMER_GROUP)" = "mall_sandbox_wms_group" ] || fail "MALL_EVENT_WMS_CONSUMER_GROUP must be isolated"
[ "$(get_env MALL_EVENT_TRADE_CONSUMER_GROUP)" = "mall_sandbox_trade_group" ] || fail "MALL_EVENT_TRADE_CONSUMER_GROUP must be isolated"
[ "$(get_env MALL_EVENT_SALE_CONSUMER_GROUP)" = "mall_sandbox_sale_group" ] || fail "MALL_EVENT_SALE_CONSUMER_GROUP must be isolated"
[ "$(get_env MALL_ROCKETMQ_ENABLED)" = "true" ] || fail "MALL_ROCKETMQ_ENABLED must be true in Sandbox"
[ "$(get_env MALL_MINIO_BUCKET)" = "mall-sandbox-user-assets" ] || fail "MALL_MINIO_BUCKET must be mall-sandbox-user-assets"
[ "$(get_env MALL_MINIO_PUBLIC_ENDPOINT)" = "http://127.0.0.1:18080" ] \
  || fail "MALL_MINIO_PUBLIC_ENDPOINT must be http://127.0.0.1:18080"
require_sandbox_cors "$(get_env MALL_CORS_ALLOWED_ORIGINS)"
[ "$(get_env WECHAT_PAY_ENABLED)" = "false" ] || fail "WECHAT_PAY_ENABLED must be false in Sandbox"
[ "$(get_env PAYMENT_CALLBACK_TEST_PROFILE)" = "false" ] || fail "PAYMENT_CALLBACK_TEST_PROFILE must be false in Sandbox"
[ "$(get_env MALL_FINANCE_PAYOUT_ENABLED)" = "false" ] || fail "MALL_FINANCE_PAYOUT_ENABLED must be false in Sandbox"
[ "$(get_env MALL_SANDBOX_ALIAS_BUYER_A)" = "ACC_TEST_USER_H5" ] \
  || fail "MALL_SANDBOX_ALIAS_BUYER_A must be the pre-seeded consumer account number ACC_TEST_USER_H5"

for key in MALL_SANDBOX_ACCESS_TOKEN_SECRET MALL_SANDBOX_REFRESH_TOKEN_SECRET \
  MALL_SANDBOX_RELAY_SECRET MALL_SANDBOX_TOKEN_SECRET MALL_SANDBOX_TOKEN_ISSUER \
  MALL_SANDBOX_ALIAS_BUYER_A MALL_SANDBOX_SESSION_PREFIX MALL_TOKEN_SECRET \
  MALL_ACCESS_TOKEN_SECRET MALL_REFRESH_TOKEN_SECRET MALL_INTERNAL_RELAY_SECRET; do
  require_env "${key}"
done

[ "$(get_env MALL_TOKEN_SECRET)" = "$(get_env MALL_SANDBOX_TOKEN_SECRET)" ] \
  || fail "MALL_TOKEN_SECRET must equal MALL_SANDBOX_TOKEN_SECRET for base Compose interpolation"
[ "$(get_env MALL_ACCESS_TOKEN_SECRET)" = "$(get_env MALL_SANDBOX_ACCESS_TOKEN_SECRET)" ] \
  || fail "MALL_ACCESS_TOKEN_SECRET must equal MALL_SANDBOX_ACCESS_TOKEN_SECRET for base Compose interpolation"
[ "$(get_env MALL_REFRESH_TOKEN_SECRET)" = "$(get_env MALL_SANDBOX_REFRESH_TOKEN_SECRET)" ] \
  || fail "MALL_REFRESH_TOKEN_SECRET must equal MALL_SANDBOX_REFRESH_TOKEN_SECRET for base Compose interpolation"
[ "$(get_env MALL_INTERNAL_RELAY_SECRET)" = "$(get_env MALL_SANDBOX_RELAY_SECRET)" ] \
  || fail "MALL_INTERNAL_RELAY_SECRET must equal MALL_SANDBOX_RELAY_SECRET for base Compose interpolation"

for key in MALL_SANDBOX_ACCESS_TOKEN_SECRET MALL_SANDBOX_REFRESH_TOKEN_SECRET \
  MALL_SANDBOX_RELAY_SECRET MALL_SANDBOX_TOKEN_SECRET; do
  value="$(get_env "${key}")"
  [ "${#value}" -ge 32 ] || fail "${key} must be at least 32 characters"
done

datasource_url="$(get_env SPRING_DATASOURCE_URL)"
[ -z "${datasource_url}" ] || require_sandbox_datasource_url SPRING_DATASOURCE_URL "${datasource_url}"
require_env_endpoint_if_present NACOS_SERVER_ADDR mall-nacos:8848
require_env_endpoint_if_present ROCKETMQ_NAMESRV_ADDR mall-rocketmq-namesrv:9876
require_env_endpoint_if_present SPRING_DATA_REDIS_HOST mall-redis

rendered="$(render_compose_config)"
require_rendered_value "${rendered}" mall-mysql MYSQL_APP_DATABASE mall_sandbox
require_rendered_value "${rendered}" mall-mysql MALL_LOAD_TEST_FIXTURES true
require_rendered_value "${rendered}" mall-mysql SANDBOX_FIXTURE_SQL /sandbox-fixtures/sandbox-channel.sql
require_sandbox_fixture_volume "$(rendered_service_volume_source "${rendered}" mall-mysql /sandbox-fixtures/sandbox-channel.sql)"
backend_services="mall-auth-system mall-operation-support mall-catalog mall-trade mall-settlement mall-supplier mall-wms mall-station mall-user-app"
for service in ${backend_services}; do
  require_rendered_value "${rendered}" "${service}" SPRING_PROFILES_ACTIVE sandbox
  require_rendered_value "${rendered}" "${service}" MALL_ROCKETMQ_ENABLED true
  require_sandbox_datasource_url "${service}.SPRING_DATASOURCE_URL" \
    "$(rendered_service_env_value "${rendered}" "${service}" SPRING_DATASOURCE_URL)"
  require_sandbox_endpoint "${service}.NACOS_SERVER_ADDR" \
    "$(rendered_service_env_value "${rendered}" "${service}" NACOS_SERVER_ADDR)" mall-nacos:8848
  require_rendered_value "${rendered}" "${service}" NACOS_NAMESPACE mall-sandbox
  require_rendered_value "${rendered}" "${service}" NACOS_GROUP "$(get_env NACOS_GROUP)"
  require_sandbox_endpoint "${service}.SPRING_DATA_REDIS_HOST" \
    "$(rendered_service_env_value "${rendered}" "${service}" SPRING_DATA_REDIS_HOST)" mall-redis
  require_rendered_value "${rendered}" "${service}" SPRING_DATA_REDIS_DATABASE 8
  require_sandbox_endpoint "${service}.ROCKETMQ_NAMESRV_ADDR" \
    "$(rendered_service_env_value "${rendered}" "${service}" ROCKETMQ_NAMESRV_ADDR)" mall-rocketmq-namesrv:9876
done
require_rendered_value "${rendered}" mall-gateway SPRING_PROFILES_ACTIVE sandbox
require_rendered_value "${rendered}" mall-gateway MALL_SANDBOX_ACCESS_TOKEN_SECRET "$(get_env MALL_SANDBOX_ACCESS_TOKEN_SECRET)"
require_rendered_value "${rendered}" mall-gateway MALL_SANDBOX_REFRESH_TOKEN_SECRET "$(get_env MALL_SANDBOX_REFRESH_TOKEN_SECRET)"
require_rendered_value "${rendered}" mall-gateway MALL_SANDBOX_TOKEN_ISSUER "$(get_env MALL_SANDBOX_TOKEN_ISSUER)"
require_rendered_value "${rendered}" mall-gateway MALL_SANDBOX_SESSION_PREFIX "$(get_env MALL_SANDBOX_SESSION_PREFIX)"
require_sandbox_endpoint mall-gateway.NACOS_SERVER_ADDR \
  "$(rendered_service_env_value "${rendered}" mall-gateway NACOS_SERVER_ADDR)" mall-nacos:8848
require_rendered_value "${rendered}" mall-gateway NACOS_NAMESPACE mall-sandbox
require_rendered_value "${rendered}" mall-gateway NACOS_GROUP "$(get_env NACOS_GROUP)"
require_sandbox_endpoint mall-gateway.SPRING_DATA_REDIS_HOST \
  "$(rendered_service_env_value "${rendered}" mall-gateway SPRING_DATA_REDIS_HOST)" mall-redis
require_rendered_value "${rendered}" mall-gateway SPRING_DATA_REDIS_DATABASE 8
require_rendered_value "${rendered}" mall-gateway MALL_CORS_ALLOWED_ORIGINS "$(get_env MALL_CORS_ALLOWED_ORIGINS)"
require_rendered_value "${rendered}" mall-auth-system MALL_SANDBOX_ACCESS_TOKEN_SECRET "$(get_env MALL_SANDBOX_ACCESS_TOKEN_SECRET)"
require_rendered_value "${rendered}" mall-auth-system MALL_SANDBOX_REFRESH_TOKEN_SECRET "$(get_env MALL_SANDBOX_REFRESH_TOKEN_SECRET)"
require_rendered_value "${rendered}" mall-auth-system MALL_SANDBOX_TOKEN_ISSUER "$(get_env MALL_SANDBOX_TOKEN_ISSUER)"
require_rendered_value "${rendered}" mall-auth-system MALL_SANDBOX_SESSION_PREFIX "$(get_env MALL_SANDBOX_SESSION_PREFIX)"
require_rendered_value "${rendered}" mall-auth-system MALL_SANDBOX_ALIAS_BUYER_A "$(get_env MALL_SANDBOX_ALIAS_BUYER_A)"
require_rendered_value "${rendered}" mall-settlement WECHAT_PAY_ENABLED false
require_rendered_value "${rendered}" mall-settlement PAYMENT_CALLBACK_TEST_PROFILE false
require_rendered_value "${rendered}" mall-settlement MALL_FINANCE_PAYOUT_ENABLED false
require_rendered_value "${rendered}" mall-settlement MALL_EVENT_TOPIC_PREFIX MALL_SANDBOX_
require_rendered_value "${rendered}" mall-settlement MALL_EVENT_FINANCE_CONSUMER_GROUP mall_sandbox_finance_group
require_rendered_value "${rendered}" mall-operation-support MALL_EVENT_TOPIC_PREFIX MALL_SANDBOX_
require_rendered_value "${rendered}" mall-operation-support MALL_EVENT_CONSUMER_GROUP mall_sandbox_operation_support_group
require_rendered_value "${rendered}" mall-catalog MALL_EVENT_TOPIC_PREFIX MALL_SANDBOX_
require_rendered_value "${rendered}" mall-catalog MALL_EVENT_ROCKETMQ_SALE_CONSUMER_GROUP mall_sandbox_sale_group
require_rendered_value "${rendered}" mall-trade MALL_EVENT_TOPIC_PREFIX MALL_SANDBOX_
require_rendered_value "${rendered}" mall-trade MALL_EVENT_ROCKETMQ_TRADE_CONSUMER_GROUP mall_sandbox_trade_group
require_rendered_value "${rendered}" mall-supplier MALL_EVENT_TOPIC_PREFIX MALL_SANDBOX_
require_rendered_value "${rendered}" mall-supplier MALL_EVENT_ROCKETMQ_SUPPLIER_CONSUMER_GROUP mall_sandbox_supplier_group
require_rendered_value "${rendered}" mall-wms MALL_EVENT_TOPIC_PREFIX MALL_SANDBOX_
require_rendered_value "${rendered}" mall-wms MALL_EVENT_ROCKETMQ_WMS_CONSUMER_GROUP mall_sandbox_wms_group
for key in WECHAT_PAY_APP_ID WECHAT_PAY_MCH_ID WECHAT_PAY_MERCHANT_SERIAL_NUMBER \
  WECHAT_PAY_API_V3_KEY WECHAT_PAY_NOTIFY_URL; do
  require_rendered_value "${rendered}" mall-settlement "${key}" ""
done
require_rendered_value "${rendered}" mall-settlement WECHAT_PAY_PRIVATE_KEY_PATH /run/secrets/wechat-apiclient-key.pem
require_sandbox_wechat_private_key_volume "$(rendered_service_volume_source "${rendered}" mall-settlement /run/secrets/wechat-apiclient-key.pem)"
require_sandbox_datasource_url mall-settlement.SPRING_DATASOURCE_URL "$(rendered_service_env_value "${rendered}" mall-settlement SPRING_DATASOURCE_URL)"
require_sandbox_endpoint mall-settlement.NACOS_SERVER_ADDR "$(rendered_service_env_value "${rendered}" mall-settlement NACOS_SERVER_ADDR)" mall-nacos:8848
require_sandbox_endpoint mall-settlement.ROCKETMQ_NAMESRV_ADDR "$(rendered_service_env_value "${rendered}" mall-settlement ROCKETMQ_NAMESRV_ADDR)" mall-rocketmq-namesrv:9876
require_sandbox_endpoint mall-settlement.SANDBOX_ROCKETMQ_NAMESRV_ADDR "$(rendered_service_env_value "${rendered}" mall-settlement SANDBOX_ROCKETMQ_NAMESRV_ADDR)" mall-rocketmq-namesrv:9876
require_sandbox_endpoint mall-user-app.MALL_MINIO_ENDPOINT \
  "$(rendered_service_env_value "${rendered}" mall-user-app MALL_MINIO_ENDPOINT)" http://mall-minio:9000
require_rendered_value "${rendered}" mall-user-app MALL_MINIO_BUCKET mall-sandbox-user-assets
require_rendered_value "${rendered}" mall-user-app MALL_MINIO_PUBLIC_ENDPOINT http://127.0.0.1:18080

echo "Sandbox preflight passed."
