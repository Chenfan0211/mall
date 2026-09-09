#!/usr/bin/env bash
set -euo pipefail

REPO_ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/../.." && pwd)"
cd "${REPO_ROOT}"
ENV_FILE="${ENV_FILE:-deploy/.env}"

get_env() {
  local key="$1"
  local default="$2"
  local val
  val="$(grep -E "^${key}=" "${ENV_FILE}" | tail -1 | sed 's/^[^=]*=//' | tr -d '\r' || true)"
  if [ -n "${val}" ]; then
    printf '%s' "${val}"
  else
    printf '%s' "${default}"
  fi
}

NACOS_ADDR="${NACOS_ADDR:-http://mall-nacos:8848}"
COMPOSE_PROJECT="$(get_env COMPOSE_PROJECT_NAME mall-prod)"
if [ -z "${NACOS_CONTAINER:-}" ]; then
  if [ "${COMPOSE_PROJECT}" = "mall-sandbox" ]; then
    NACOS_CONTAINER="${COMPOSE_PROJECT}-nacos"
  else
    NACOS_CONTAINER="mall-nacos"
  fi
fi

# Nacos is intentionally not published on the host. By default run curl from
# inside the Nacos container; an explicit NACOS_ADDR keeps an operator escape
# hatch for a separately reachable, authenticated Nacos endpoint.
nacos_transport() {
  if [ "${NACOS_ADDR}" = "http://mall-nacos:8848" ] || [ "${NACOS_ADDR}" = "https://mall-nacos:8848" ]; then
    docker exec "${NACOS_CONTAINER}" curl "$@"
  else
    curl "$@"
  fi
}
NACOS_AUTH_ARGS=()
nacos_curl() {
  nacos_transport "${NACOS_AUTH_ARGS[@]}" "$@"
}
nacos_authenticated_url() {
  local url="$1"
  if [ -z "${NACOS_TOKEN:-}" ]; then
    printf '%s' "${url}"
  elif [[ "${url}" == *\?* ]]; then
    printf '%s&accessToken=%s' "${url}" "${NACOS_TOKEN}"
  else
    printf '%s?accessToken=%s' "${url}" "${NACOS_TOKEN}"
  fi
}
NAMESPACE_ID="$(get_env NACOS_NAMESPACE '')"
GROUP="$(get_env NACOS_GROUP MALL_GROUP)"
MYSQL_DB="$(get_env MYSQL_APP_DATABASE mall)"
MYSQL_USER="$(get_env MYSQL_APP_USER mall)"
MYSQL_PASS="$(get_env MYSQL_APP_PASSWORD '')"
REDIS_PASS="$(get_env REDIS_PASSWORD '')"
REDIS_DB="$(get_env SPRING_DATA_REDIS_DATABASE 0)"
TOKEN_SECRET="$(get_env MALL_TOKEN_SECRET '')"
RELAY_SECRET="$(get_env MALL_INTERNAL_RELAY_SECRET '')"
NACOS_USERNAME="$(get_env NACOS_USERNAME '')"
NACOS_PASSWORD="$(get_env NACOS_PASSWORD '')"
MINIO_USER="$(get_env MINIO_ROOT_USER '')"
MINIO_PASS="$(get_env MINIO_ROOT_PASSWORD '')"

if [ -z "${NAMESPACE_ID}" ] || [ "${NAMESPACE_ID}" = "mall-test" ] || [[ "${NAMESPACE_ID}" == change-* ]]; then
  echo "NACOS_NAMESPACE must be an explicit non-test production namespace" >&2
  exit 1
fi
if [ -z "${RELAY_SECRET}" ]; then
  echo "MALL_INTERNAL_RELAY_SECRET is required for production config publishing" >&2
  exit 1
fi

until nacos_transport -fsS "${NACOS_ADDR}/nacos/" >/dev/null; do
  sleep 2
done

if [ -z "${NACOS_USERNAME}" ] || [ -z "${NACOS_PASSWORD}" ]; then
  echo "NACOS_USERNAME and NACOS_PASSWORD are required for authenticated config publishing" >&2
  exit 1
fi
if [ "${NACOS_ADDR}" = "http://mall-nacos:8848" ] || [ "${NACOS_ADDR}" = "https://mall-nacos:8848" ]; then
  login_response="$(nacos_transport -fsS -X POST "${NACOS_ADDR}/nacos/v1/auth/login" \
    --data-urlencode "username=${NACOS_USERNAME}" --data-urlencode "password=${NACOS_PASSWORD}")"
else
  login_response="$(nacos_transport -fsS -X POST "${NACOS_ADDR}/nacos/v1/auth/login" \
    --data-urlencode "username=${NACOS_USERNAME}" --data-urlencode "password=${NACOS_PASSWORD}")"
fi
NACOS_TOKEN="$(printf '%s' "${login_response}" | sed -n 's/.*"accessToken"[[:space:]]*:[[:space:]]*"\([^"]*\)".*/\1/p')"
[ -n "${NACOS_TOKEN}" ] || { echo "Nacos authentication failed" >&2; exit 1; }
NACOS_AUTH_ARGS=("-H" "Authorization: Bearer ${NACOS_TOKEN}")

nacos_curl -fsS -X POST "$(nacos_authenticated_url "${NACOS_ADDR}/nacos/v1/console/namespaces")" \
  --data-urlencode "customNamespaceId=${NAMESPACE_ID}" \
  --data-urlencode "namespaceName=${NAMESPACE_ID}" \
  --data-urlencode "namespaceDesc=${COMPOSE_PROJECT}-${NAMESPACE_ID}" >/tmp/nacos_namespace.out || true

verify_config() {
  local data_id="$1"
  local content_file="$2"
  local actual expected
  actual="$(nacos_curl -fsS "$(nacos_authenticated_url "${NACOS_ADDR}/nacos/v1/cs/configs?tenant=${NAMESPACE_ID}&group=${GROUP}&dataId=${data_id}")")"
  expected="$(cat "${content_file}")"
  [ "${actual}" = "${expected}" ] || {
    echo "NACOS_CONFIG_CHECK_FAILED dataId=${data_id}" >&2
    exit 1
  }
}

publish_config() {
  local data_id="$1"
  local content_file="$2"
  local upload_file="${content_file}"
  if [ "${NACOS_ADDR}" = "http://mall-nacos:8848" ] || [ "${NACOS_ADDR}" = "https://mall-nacos:8848" ]; then
    upload_file="/tmp/$(basename "${content_file}")"
    docker cp "${content_file}" "${NACOS_CONTAINER}:${upload_file}" >/dev/null
  fi
  nacos_curl -fsS -X POST "$(nacos_authenticated_url "${NACOS_ADDR}/nacos/v1/cs/configs")" \
    --data-urlencode "tenant=${NAMESPACE_ID}" \
    --data-urlencode "dataId=${data_id}" \
    --data-urlencode "group=${GROUP}" \
    --data-urlencode "type=yaml" \
    --data-urlencode "content@${upload_file}" >/dev/null
  verify_config "${data_id}" "${content_file}"
  echo "PUBLISHED ${data_id}"
}

tmpdir="$(mktemp -d)"
trap 'rm -rf "${tmpdir}"' EXIT

cat > "${tmpdir}/mall-common.yaml" <<EOF
spring:
  datasource:
    driver-class-name: com.mysql.cj.jdbc.Driver
    url: jdbc:mysql://mall-mysql:3306/${MYSQL_DB}?useUnicode=true&connectionCollation=utf8mb4_unicode_ci&serverTimezone=Asia/Shanghai&useSSL=false&allowPublicKeyRetrieval=true
    username: ${MYSQL_USER}
    password: ${MYSQL_PASS}
  data:
    redis:
      host: mall-redis
      port: 6379
      password: ${REDIS_PASS}
      database: ${REDIS_DB}

mybatis-plus:
  mapper-locations: classpath*:/mapper/**/*.xml
  configuration:
    map-underscore-to-camel-case: true
  global-config:
    db-config:
      logic-delete-field: is_deleted
      logic-delete-value: 1
      logic-not-delete-value: 0

rocketmq:
  name-server: mall-rocketmq-namesrv:9876

mall:
  security:
    token-secret: ${TOKEN_SECRET}
    internal-relay-secret: ${RELAY_SECRET}
  minio:
    endpoint: http://mall-minio:9000
    access-key: ${MINIO_USER}
    secret-key: ${MINIO_PASS}
  elasticsearch:
    uris: http://mall-elasticsearch:9200
EOF
publish_config mall-common.yaml "${tmpdir}/mall-common.yaml"

write_service_config() {
  local module="$1"
  local port="$2"
  cat > "${tmpdir}/${module}.yaml" <<EOF
server:
  port: ${port}

spring:
  application:
    name: ${module}
EOF
  publish_config "${module}.yaml" "${tmpdir}/${module}.yaml"
}

write_service_config mall-auth-system 18080
write_service_config mall-operation-support 18082
write_service_config mall-catalog 18083
write_service_config mall-trade 18085
write_service_config mall-settlement 18086
write_service_config mall-supplier 18088
write_service_config mall-wms 18090
write_service_config mall-station 18091
write_service_config mall-user-app 18092

cat > "${tmpdir}/mall-gateway.yaml" <<'EOF'
server:
  port: 18000

spring:
  application:
    name: mall-gateway
  cloud:
    gateway:
      globalcors:
        cors-configurations:
          '[/**]':
            allowed-origin-patterns: ${MALL_CORS_ALLOWED_ORIGINS:http://localhost:5173}
            allowed-methods:
              - GET
              - POST
              - PUT
              - DELETE
              - OPTIONS
            allowed-headers:
              - Authorization
              - Content-Type
              - Accept
              - X-Requested-With
              - X-Idempotent-Key
              - X-Trace-Id
              - X-Request-Id
            allow-credentials: true
      routes:
        - id: mall-auth
          uri: http://mall-auth-system:18080
          predicates:
            - Path=/api/auth/**
        - id: mall-system
          uri: http://mall-auth-system:18080
          predicates:
            - Path=/api/system/**
        - id: mall-operation
          uri: http://mall-operation-support:18082
          predicates:
            - Path=/api/operation/**
        - id: mall-product
          uri: http://mall-catalog:18083
          predicates:
            - Path=/api/product/**
        - id: mall-sale
          uri: http://mall-catalog:18083
          predicates:
            - Path=/api/sale/**
        - id: mall-trade
          uri: http://mall-trade:18085
          predicates:
            - Path=/api/trade/**
        - id: mall-payment
          uri: http://mall-settlement:18086
          predicates:
            - Path=/api/payment/**
        - id: mall-aftersale
          uri: http://mall-settlement:18086
          predicates:
            - Path=/api/aftersale/**
        - id: mall-supplier
          uri: http://mall-supplier:18088
          predicates:
            - Path=/api/supplier/**
        - id: mall-finance
          uri: http://mall-settlement:18086
          predicates:
            - Path=/api/finance/**
        - id: mall-wms
          uri: http://mall-wms:18090
          predicates:
            - Path=/api/wms/**
        - id: mall-station
          uri: http://mall-station:18091
          predicates:
            - Path=/api/station/**
        - id: mall-user
          uri: http://mall-user-app:18092
          predicates:
            - Path=/api/user/**
        - id: mall-job
          uri: http://mall-operation-support:18082
          predicates:
            - Path=/api/job/**
        - id: mall-content
          uri: http://mall-catalog:18083
          predicates:
            - Path=/api/content/**
        - id: mall-notify
          uri: http://mall-operation-support:18082
          predicates:
            - Path=/api/notify/**
        - id: mall-report
          uri: http://mall-operation-support:18082
          predicates:
            - Path=/api/report/**
EOF
publish_config mall-gateway.yaml "${tmpdir}/mall-gateway.yaml"
echo "NACOS_CONFIG_DONE namespace=${NAMESPACE_ID} group=${GROUP}"
