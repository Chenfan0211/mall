#!/usr/bin/env bash
set -euo pipefail

REPO_ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/../.." && pwd)"
TEST_ROOT="$(mktemp -d)"
trap 'rm -rf "${TEST_ROOT}"' EXIT

gateway_override="$(awk '
  $0 == "  mall-gateway:" { active=1 }
  active && $0 ~ /^  [A-Za-z0-9_-]+:$/ && $0 != "  mall-gateway:" { exit }
  active { print }
' "${REPO_ROOT}/deploy/docker-compose.sandbox.yml")"
for key in MALL_SANDBOX_ACCESS_TOKEN_SECRET MALL_SANDBOX_REFRESH_TOKEN_SECRET \
  MALL_SANDBOX_TOKEN_ISSUER MALL_SANDBOX_SESSION_PREFIX; do
  printf '%s\n' "${gateway_override}" | grep -Fq "${key}:" \
    || { echo "Sandbox Gateway override is missing ${key}" >&2; exit 1; }
done

cat > "${TEST_ROOT}/sandbox.env" <<'EOF'
COMPOSE_PROJECT_NAME=mall-sandbox
MALL_DEPLOY_ROOT=/opt/mall-sandbox
MALL_PUBLIC_BIND_ADDRESS=127.0.0.1
MALL_PUBLIC_HTTP_PORT=18080
MYSQL_APP_DATABASE=mall_sandbox
SPRING_DATA_REDIS_DATABASE=8
MALL_SANDBOX_SESSION_PREFIX=mall:sandbox:session:
NACOS_NAMESPACE=mall-sandbox
NACOS_GROUP=MALL_GROUP
MALL_EVENT_TOPIC_PREFIX=MALL_SANDBOX_
MALL_EVENT_CONSUMER_GROUP=mall_sandbox_operation_support_group
MALL_EVENT_FINANCE_CONSUMER_GROUP=mall_sandbox_finance_group
MALL_EVENT_SUPPLIER_CONSUMER_GROUP=mall_sandbox_supplier_group
MALL_EVENT_WMS_CONSUMER_GROUP=mall_sandbox_wms_group
MALL_EVENT_TRADE_CONSUMER_GROUP=mall_sandbox_trade_group
MALL_EVENT_SALE_CONSUMER_GROUP=mall_sandbox_sale_group
MALL_ROCKETMQ_ENABLED=true
MALL_MINIO_BUCKET=mall-sandbox-user-assets
MALL_MINIO_PUBLIC_ENDPOINT=http://127.0.0.1:18080
MALL_CORS_ALLOWED_ORIGINS=http://127.0.0.1:5173,http://localhost:5173
MALL_SANDBOX_ACCESS_TOKEN_SECRET=sandbox-access-token-secret-at-least-32-chars
MALL_SANDBOX_REFRESH_TOKEN_SECRET=sandbox-refresh-token-secret-at-least-32-chars
MALL_SANDBOX_RELAY_SECRET=sandbox-relay-secret-at-least-32-chars
MALL_SANDBOX_TOKEN_SECRET=sandbox-token-secret-at-least-32-chars
MALL_SANDBOX_TOKEN_ISSUER=mall-sandbox
MALL_SANDBOX_ALIAS_BUYER_A=ACC_TEST_USER_H5
MALL_TOKEN_SECRET=sandbox-token-secret-at-least-32-chars
MALL_ACCESS_TOKEN_SECRET=sandbox-access-token-secret-at-least-32-chars
MALL_REFRESH_TOKEN_SECRET=sandbox-refresh-token-secret-at-least-32-chars
MALL_INTERNAL_RELAY_SECRET=sandbox-relay-secret-at-least-32-chars
WECHAT_PAY_ENABLED=false
PAYMENT_CALLBACK_TEST_PROFILE=false
MALL_FINANCE_PAYOUT_ENABLED=false
SPRING_DATASOURCE_URL=jdbc:mysql://mall-mysql:3306/mall_sandbox?useUnicode=true
NACOS_SERVER_ADDR=mall-nacos:8848
ROCKETMQ_NAMESRV_ADDR=mall-rocketmq-namesrv:9876
SPRING_DATA_REDIS_HOST=mall-redis
EOF

cat > "${TEST_ROOT}/rendered.yml" <<'EOF'
services:
  mall-mysql:
    environment:
      MYSQL_APP_DATABASE: mall_sandbox
      MALL_LOAD_TEST_FIXTURES: "true"
      SANDBOX_FIXTURE_SQL: /sandbox-fixtures/sandbox-channel.sql
    volumes:
      - type: bind
        source: ./docker/mysql/fixtures/sandbox-channel.sql
        target: /sandbox-fixtures/sandbox-channel.sql
        read_only: true
  mall-auth-system:
    environment:
      SPRING_PROFILES_ACTIVE: sandbox
      MALL_SANDBOX_ACCESS_TOKEN_SECRET: sandbox-access-token-secret-at-least-32-chars
      MALL_SANDBOX_REFRESH_TOKEN_SECRET: sandbox-refresh-token-secret-at-least-32-chars
      MALL_SANDBOX_TOKEN_ISSUER: mall-sandbox
      MALL_SANDBOX_SESSION_PREFIX: mall:sandbox:session:
      MALL_SANDBOX_ALIAS_BUYER_A: ACC_TEST_USER_H5
      SPRING_DATASOURCE_URL: jdbc:mysql://mall-mysql:3306/mall_sandbox?useUnicode=true
      NACOS_SERVER_ADDR: mall-nacos:8848
      NACOS_NAMESPACE: mall-sandbox
      NACOS_GROUP: MALL_GROUP
      SPRING_DATA_REDIS_HOST: mall-redis
      SPRING_DATA_REDIS_DATABASE: "8"
      ROCKETMQ_NAMESRV_ADDR: mall-rocketmq-namesrv:9876
      MALL_ROCKETMQ_ENABLED: "true"
  mall-operation-support:
    environment:
      SPRING_PROFILES_ACTIVE: sandbox
      SPRING_DATASOURCE_URL: jdbc:mysql://mall-mysql:3306/mall_sandbox?useUnicode=true
      NACOS_SERVER_ADDR: mall-nacos:8848
      NACOS_NAMESPACE: mall-sandbox
      NACOS_GROUP: MALL_GROUP
      SPRING_DATA_REDIS_HOST: mall-redis
      MALL_EVENT_TOPIC_PREFIX: MALL_SANDBOX_
      MALL_EVENT_CONSUMER_GROUP: mall_sandbox_operation_support_group
      SPRING_DATA_REDIS_DATABASE: "8"
      ROCKETMQ_NAMESRV_ADDR: mall-rocketmq-namesrv:9876
      MALL_ROCKETMQ_ENABLED: "true"
  mall-catalog:
    environment:
      SPRING_PROFILES_ACTIVE: sandbox
      MALL_EVENT_TOPIC_PREFIX: MALL_SANDBOX_
      MALL_EVENT_ROCKETMQ_SALE_CONSUMER_GROUP: mall_sandbox_sale_group
      SPRING_DATASOURCE_URL: jdbc:mysql://mall-mysql:3306/mall_sandbox?useUnicode=true
      NACOS_SERVER_ADDR: mall-nacos:8848
      NACOS_NAMESPACE: mall-sandbox
      NACOS_GROUP: MALL_GROUP
      SPRING_DATA_REDIS_HOST: mall-redis
      SPRING_DATA_REDIS_DATABASE: "8"
      ROCKETMQ_NAMESRV_ADDR: mall-rocketmq-namesrv:9876
      MALL_ROCKETMQ_ENABLED: "true"
  mall-trade:
    environment:
      SPRING_PROFILES_ACTIVE: sandbox
      MALL_EVENT_TOPIC_PREFIX: MALL_SANDBOX_
      MALL_EVENT_ROCKETMQ_TRADE_CONSUMER_GROUP: mall_sandbox_trade_group
      SPRING_DATASOURCE_URL: jdbc:mysql://mall-mysql:3306/mall_sandbox?useUnicode=true
      NACOS_SERVER_ADDR: mall-nacos:8848
      NACOS_NAMESPACE: mall-sandbox
      NACOS_GROUP: MALL_GROUP
      SPRING_DATA_REDIS_HOST: mall-redis
      SPRING_DATA_REDIS_DATABASE: "8"
      ROCKETMQ_NAMESRV_ADDR: mall-rocketmq-namesrv:9876
      MALL_ROCKETMQ_ENABLED: "true"
  mall-settlement:
    environment:
      SPRING_PROFILES_ACTIVE: sandbox
      WECHAT_PAY_ENABLED: "false"
      PAYMENT_CALLBACK_TEST_PROFILE: "false"
      MALL_FINANCE_PAYOUT_ENABLED: "false"
      MALL_EVENT_TOPIC_PREFIX: MALL_SANDBOX_
      MALL_EVENT_FINANCE_CONSUMER_GROUP: mall_sandbox_finance_group
      SPRING_DATASOURCE_URL: jdbc:mysql://mall-mysql:3306/mall_sandbox?useUnicode=true
      NACOS_SERVER_ADDR: mall-nacos:8848
      NACOS_NAMESPACE: mall-sandbox
      NACOS_GROUP: MALL_GROUP
      SPRING_DATA_REDIS_HOST: mall-redis
      SPRING_DATA_REDIS_DATABASE: "8"
      ROCKETMQ_NAMESRV_ADDR: mall-rocketmq-namesrv:9876
      SANDBOX_ROCKETMQ_NAMESRV_ADDR: mall-rocketmq-namesrv:9876
      MALL_ROCKETMQ_ENABLED: "true"
      WECHAT_PAY_APP_ID: ""
      WECHAT_PAY_MCH_ID: ""
      WECHAT_PAY_MERCHANT_SERIAL_NUMBER: ""
      WECHAT_PAY_API_V3_KEY: ""
      WECHAT_PAY_NOTIFY_URL: ""
      WECHAT_PAY_PRIVATE_KEY_PATH: /run/secrets/wechat-apiclient-key.pem
    volumes:
      - type: bind
        source: ./docker/sandbox/wechat-disabled.pem
        target: /run/secrets/wechat-apiclient-key.pem
        read_only: true
  mall-supplier:
    environment:
      SPRING_PROFILES_ACTIVE: sandbox
      SPRING_DATASOURCE_URL: jdbc:mysql://mall-mysql:3306/mall_sandbox?useUnicode=true
      NACOS_SERVER_ADDR: mall-nacos:8848
      NACOS_NAMESPACE: mall-sandbox
      NACOS_GROUP: MALL_GROUP
      SPRING_DATA_REDIS_HOST: mall-redis
      MALL_EVENT_TOPIC_PREFIX: MALL_SANDBOX_
      MALL_EVENT_ROCKETMQ_SUPPLIER_CONSUMER_GROUP: mall_sandbox_supplier_group
      SPRING_DATA_REDIS_DATABASE: "8"
      ROCKETMQ_NAMESRV_ADDR: mall-rocketmq-namesrv:9876
      MALL_ROCKETMQ_ENABLED: "true"
  mall-wms:
    environment:
      SPRING_PROFILES_ACTIVE: sandbox
      SPRING_DATASOURCE_URL: jdbc:mysql://mall-mysql:3306/mall_sandbox?useUnicode=true
      NACOS_SERVER_ADDR: mall-nacos:8848
      NACOS_NAMESPACE: mall-sandbox
      NACOS_GROUP: MALL_GROUP
      SPRING_DATA_REDIS_HOST: mall-redis
      MALL_EVENT_TOPIC_PREFIX: MALL_SANDBOX_
      MALL_EVENT_ROCKETMQ_WMS_CONSUMER_GROUP: mall_sandbox_wms_group
      SPRING_DATA_REDIS_DATABASE: "8"
      ROCKETMQ_NAMESRV_ADDR: mall-rocketmq-namesrv:9876
      MALL_ROCKETMQ_ENABLED: "true"
  mall-station:
    environment:
      SPRING_PROFILES_ACTIVE: sandbox
      SPRING_DATASOURCE_URL: jdbc:mysql://mall-mysql:3306/mall_sandbox?useUnicode=true
      NACOS_SERVER_ADDR: mall-nacos:8848
      NACOS_NAMESPACE: mall-sandbox
      NACOS_GROUP: MALL_GROUP
      SPRING_DATA_REDIS_HOST: mall-redis
      SPRING_DATA_REDIS_DATABASE: "8"
      ROCKETMQ_NAMESRV_ADDR: mall-rocketmq-namesrv:9876
      MALL_ROCKETMQ_ENABLED: "true"
  mall-user-app:
    environment:
      SPRING_PROFILES_ACTIVE: sandbox
      SPRING_DATASOURCE_URL: jdbc:mysql://mall-mysql:3306/mall_sandbox?useUnicode=true
      NACOS_SERVER_ADDR: mall-nacos:8848
      NACOS_NAMESPACE: mall-sandbox
      NACOS_GROUP: MALL_GROUP
      SPRING_DATA_REDIS_HOST: mall-redis
      SPRING_DATA_REDIS_DATABASE: "8"
      ROCKETMQ_NAMESRV_ADDR: mall-rocketmq-namesrv:9876
      MALL_MINIO_ENDPOINT: http://mall-minio:9000
      MALL_MINIO_BUCKET: mall-sandbox-user-assets
      MALL_MINIO_PUBLIC_ENDPOINT: http://127.0.0.1:18080
      MALL_ROCKETMQ_ENABLED: "true"
  mall-gateway:
    environment:
      SPRING_PROFILES_ACTIVE: sandbox
      MALL_CORS_ALLOWED_ORIGINS: http://127.0.0.1:5173,http://localhost:5173
      NACOS_SERVER_ADDR: mall-nacos:8848
      NACOS_NAMESPACE: mall-sandbox
      NACOS_GROUP: MALL_GROUP
      SPRING_DATA_REDIS_HOST: mall-redis
      SPRING_DATA_REDIS_DATABASE: "8"
      MALL_SANDBOX_ACCESS_TOKEN_SECRET: sandbox-access-token-secret-at-least-32-chars
      MALL_SANDBOX_REFRESH_TOKEN_SECRET: sandbox-refresh-token-secret-at-least-32-chars
      MALL_SANDBOX_TOKEN_ISSUER: mall-sandbox
      MALL_SANDBOX_SESSION_PREFIX: mall:sandbox:session:
EOF

mkdir -p "${TEST_ROOT}/bin"
cat > "${TEST_ROOT}/bin/docker" <<'EOF'
#!/usr/bin/env bash
cat "${SANDBOX_RENDERED_CONFIG}"
EOF
chmod +x "${TEST_ROOT}/bin/docker"

run_preflight() {
  PATH="${TEST_ROOT}/bin:${PATH}" \
    SANDBOX_RENDERED_CONFIG="$2" \
    ENV_FILE="$1" \
    COMPOSE_FILE="${REPO_ROOT}/deploy/docker-compose.yml" \
    COMPOSE_OVERRIDE_FILE="${REPO_ROOT}/deploy/docker-compose.sandbox.yml" \
    bash "${REPO_ROOT}/deploy/scripts/preflight-sandbox.sh"
}

assert_rejected() {
  local env_file="$1"
  local rendered_file="$2"
  local reason="$3"
  if run_preflight "${env_file}" "${rendered_file}"; then
    echo "expected ${reason} to be rejected" >&2
    exit 1
  fi
}

if ! run_preflight "${TEST_ROOT}/sandbox.env" "${TEST_ROOT}/rendered.yml"; then
  echo "expected isolated Sandbox configuration to pass preflight" >&2
  exit 1
fi

sed 's/^MALL_ACCESS_TOKEN_SECRET=.*/MALL_ACCESS_TOKEN_SECRET=another-sandbox-access-token-secret-32-chars/' \
  "${TEST_ROOT}/sandbox.env" > "${TEST_ROOT}/mismatched-base-token.env"
assert_rejected "${TEST_ROOT}/mismatched-base-token.env" "${TEST_ROOT}/rendered.yml" \
  "base Compose token secret that differs from the Sandbox secret"

sed 's|^MALL_DEPLOY_ROOT=.*|MALL_DEPLOY_ROOT=/opt/mall-deploy|' \
  "${TEST_ROOT}/sandbox.env" > "${TEST_ROOT}/production-deploy-root.env"
assert_rejected "${TEST_ROOT}/production-deploy-root.env" "${TEST_ROOT}/rendered.yml" \
  "Sandbox storage root shared with production"

sed 's|^MALL_CORS_ALLOWED_ORIGINS=.*|MALL_CORS_ALLOWED_ORIGINS=*|' \
  "${TEST_ROOT}/sandbox.env" > "${TEST_ROOT}/wildcard-cors.env"
assert_rejected "${TEST_ROOT}/wildcard-cors.env" "${TEST_ROOT}/rendered.yml" \
  "Sandbox wildcard CORS origin"

sed '0,/SPRING_DATA_REDIS_HOST: mall-redis/s//SPRING_DATA_REDIS_HOST: prod-redis/' \
  "${TEST_ROOT}/rendered.yml" > "${TEST_ROOT}/unsafe-service-redis.yml"
assert_rejected "${TEST_ROOT}/sandbox.env" "${TEST_ROOT}/unsafe-service-redis.yml" \
  "service Redis host outside the Sandbox Compose network"

sed '0,/NACOS_NAMESPACE: mall-sandbox/s//NACOS_NAMESPACE: prod/' \
  "${TEST_ROOT}/rendered.yml" > "${TEST_ROOT}/unsafe-service-nacos-namespace.yml"
assert_rejected "${TEST_ROOT}/sandbox.env" "${TEST_ROOT}/unsafe-service-nacos-namespace.yml" \
  "service Nacos namespace outside Sandbox"

sed 's/MALL_EVENT_ROCKETMQ_WMS_CONSUMER_GROUP: mall_sandbox_wms_group/MALL_EVENT_ROCKETMQ_WMS_CONSUMER_GROUP: mall_wms_group/' \
  "${TEST_ROOT}/rendered.yml" > "${TEST_ROOT}/unsafe-wms-consumer-group.yml"
assert_rejected "${TEST_ROOT}/sandbox.env" "${TEST_ROOT}/unsafe-wms-consumer-group.yml" \
  "WMS consumer group shared with production"

sed 's/MALL_EVENT_ROCKETMQ_TRADE_CONSUMER_GROUP: mall_sandbox_trade_group/MALL_EVENT_ROCKETMQ_TRADE_CONSUMER_GROUP: mall_trade_group/' \
  "${TEST_ROOT}/rendered.yml" > "${TEST_ROOT}/unsafe-trade-consumer-group.yml"
assert_rejected "${TEST_ROOT}/sandbox.env" "${TEST_ROOT}/unsafe-trade-consumer-group.yml" \
  "Trade consumer group shared with production"

sed 's/MALL_EVENT_ROCKETMQ_SALE_CONSUMER_GROUP: mall_sandbox_sale_group/MALL_EVENT_ROCKETMQ_SALE_CONSUMER_GROUP: mall_sale_group/' \
  "${TEST_ROOT}/rendered.yml" > "${TEST_ROOT}/unsafe-sale-consumer-group.yml"
assert_rejected "${TEST_ROOT}/sandbox.env" "${TEST_ROOT}/unsafe-sale-consumer-group.yml" \
  "Sale consumer group shared with production"

awk '
  $0 == "  mall-trade:" { in_trade=1 }
  in_trade && $0 ~ /^      MALL_EVENT_TOPIC_PREFIX:/ { next }
  in_trade && $0 ~ /^  mall-settlement:/ { in_trade=0 }
  { print }
' "${TEST_ROOT}/rendered.yml" > "${TEST_ROOT}/missing-trade-topic-prefix.yml"
assert_rejected "${TEST_ROOT}/sandbox.env" "${TEST_ROOT}/missing-trade-topic-prefix.yml" \
  "Trade event topic prefix missing Sandbox isolation"

sed 's/ACC_TEST_USER_H5/buyer-a/g' "${TEST_ROOT}/sandbox.env" > "${TEST_ROOT}/alias-code.env"
sed 's/ACC_TEST_USER_H5/buyer-a/g' "${TEST_ROOT}/rendered.yml" > "${TEST_ROOT}/alias-code.yml"
assert_rejected "${TEST_ROOT}/alias-code.env" "${TEST_ROOT}/alias-code.yml" "alias value that is not an account number"

awk '
  $0 == "  mall-wms:" { in_wms=1 }
  in_wms && $0 ~ /^      SPRING_DATASOURCE_URL:/ { next }
  in_wms && $0 ~ /^  mall-station:/ { in_wms=0 }
  { print }
' "${TEST_ROOT}/rendered.yml" > "${TEST_ROOT}/missing-datasources.yml"
assert_rejected "${TEST_ROOT}/sandbox.env" "${TEST_ROOT}/missing-datasources.yml" "missing service datasource isolation"

awk '
  $0 == "  mall-gateway:" { in_gateway=1 }
  in_gateway && $0 ~ /^      MALL_SANDBOX_TOKEN_ISSUER:/ { next }
  { print }
' "${TEST_ROOT}/rendered.yml" > "${TEST_ROOT}/missing-gateway-issuer.yml"
assert_rejected "${TEST_ROOT}/sandbox.env" "${TEST_ROOT}/missing-gateway-issuer.yml" "missing Gateway Sandbox token issuer"

sed 's/^NACOS_SERVER_ADDR=.*/NACOS_SERVER_ADDR=10.20.30.40:8848/' "${TEST_ROOT}/sandbox.env" > "${TEST_ROOT}/unsafe-nacos.env"
assert_rejected "${TEST_ROOT}/unsafe-nacos.env" "${TEST_ROOT}/rendered.yml" "external Nacos endpoint"

sed 's|^SPRING_DATASOURCE_URL=.*|SPRING_DATASOURCE_URL=jdbc:mysql://10.20.30.40:3306/mall_sandbox|' "${TEST_ROOT}/sandbox.env" > "${TEST_ROOT}/unsafe-datasource-ip.env"
assert_rejected "${TEST_ROOT}/unsafe-datasource-ip.env" "${TEST_ROOT}/rendered.yml" "external datasource IP"

sed 's|^SPRING_DATASOURCE_URL=.*|SPRING_DATASOURCE_URL=jdbc:mysql://mysql.unknown.example:3306/mall_sandbox|' "${TEST_ROOT}/sandbox.env" > "${TEST_ROOT}/unsafe-datasource-domain.env"
assert_rejected "${TEST_ROOT}/unsafe-datasource-domain.env" "${TEST_ROOT}/rendered.yml" "unknown datasource domain"

sed 's/^NACOS_SERVER_ADDR=.*/NACOS_SERVER_ADDR=nacos.unknown.example:8848/' "${TEST_ROOT}/sandbox.env" > "${TEST_ROOT}/unsafe-nacos-domain.env"
assert_rejected "${TEST_ROOT}/unsafe-nacos-domain.env" "${TEST_ROOT}/rendered.yml" "unknown Nacos domain"

sed 's/^ROCKETMQ_NAMESRV_ADDR=.*/ROCKETMQ_NAMESRV_ADDR=10.20.30.40:9876/' "${TEST_ROOT}/sandbox.env" > "${TEST_ROOT}/unsafe-rocketmq-ip.env"
assert_rejected "${TEST_ROOT}/unsafe-rocketmq-ip.env" "${TEST_ROOT}/rendered.yml" "external RocketMQ IP"

sed 's/^ROCKETMQ_NAMESRV_ADDR=.*/ROCKETMQ_NAMESRV_ADDR=rocketmq.unknown.example:9876/' "${TEST_ROOT}/sandbox.env" > "${TEST_ROOT}/unsafe-rocketmq-domain.env"
assert_rejected "${TEST_ROOT}/unsafe-rocketmq-domain.env" "${TEST_ROOT}/rendered.yml" "unknown RocketMQ domain"

sed '/SANDBOX_ROCKETMQ_NAMESRV_ADDR/d' "${TEST_ROOT}/rendered.yml" > "${TEST_ROOT}/missing-settlement-rocketmq.yml"
assert_rejected "${TEST_ROOT}/sandbox.env" "${TEST_ROOT}/missing-settlement-rocketmq.yml" "missing Settlement Sandbox RocketMQ endpoint"

sed 's|source: ./docker/sandbox/wechat-disabled.pem|source: ./secrets/wechat/apiclient_key.pem|' "${TEST_ROOT}/rendered.yml" > "${TEST_ROOT}/production-wechat-key.yml"
assert_rejected "${TEST_ROOT}/sandbox.env" "${TEST_ROOT}/production-wechat-key.yml" "production WeChat private-key mount"

sed 's/WECHAT_PAY_MCH_ID: ""/WECHAT_PAY_MCH_ID: production-merchant/' "${TEST_ROOT}/rendered.yml" > "${TEST_ROOT}/production-wechat-merchant.yml"
assert_rejected "${TEST_ROOT}/sandbox.env" "${TEST_ROOT}/production-wechat-merchant.yml" "production WeChat merchant configuration"

echo "sandbox preflight checks passed"
