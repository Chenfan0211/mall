import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';
import test from 'node:test';

const read = (path) => readFileSync(new URL(`../../${path}`, import.meta.url), 'utf8');

test('Sandbox persistent storage and public port cannot reuse production defaults', () => {
  const env = read('deploy/.env.sandbox.example');
  const compose = read('deploy/docker-compose.yml');
  const preflight = read('deploy/scripts/preflight-sandbox.sh');

  assert.match(env, /^MALL_DEPLOY_ROOT=\/opt\/mall-sandbox$/m);
  assert.match(env, /^MALL_PUBLIC_BIND_ADDRESS=127\.0\.0\.1$/m);
  assert.match(env, /^MALL_PUBLIC_HTTP_PORT=18080$/m);
  assert.match(compose, /\$\{MALL_PUBLIC_BIND_ADDRESS:-0\.0\.0\.0\}:\$\{MALL_PUBLIC_HTTP_PORT:-80\}:80/);
  assert.match(preflight, /MALL_DEPLOY_ROOT.*\/opt\/mall-sandbox/s);
  assert.match(preflight, /MALL_PUBLIC_BIND_ADDRESS.*127\.0\.0\.1/s);
  assert.match(preflight, /MALL_PUBLIC_HTTP_PORT.*18080/s);
});

test('Sandbox CORS and MinIO public path are explicitly constrained', () => {
  const env = read('deploy/.env.sandbox.example');
  const nginx = read('deploy/nginx/conf.d/mall.conf');
  const preflight = read('deploy/scripts/preflight-sandbox.sh');

  assert.match(env, /^MALL_MINIO_PUBLIC_ENDPOINT=http:\/\/127\.0\.0\.1:18080$/m);
  assert.match(
    nginx,
    /location \^~ \/mall-sandbox-user-assets\/ \{[\s\S]*?proxy_set_header Host \$http_host;/,
  );
  assert.match(preflight, /MALL_CORS_ALLOWED_ORIGINS/);
  assert.match(preflight, /wildcard|\*/i);
  assert.match(preflight, /mall-sandbox-user-assets/);
});

test('Nacos publishing accepts the Sandbox env file and verifies published dataIds', () => {
  const publisher = read('deploy/scripts/publish-nacos-configs.sh');
  const readme = read('deploy/README.md');

  assert.match(publisher, /ENV_FILE="\$\{ENV_FILE:-deploy\/\.env\}"/);
  assert.match(publisher, /NACOS_CONTAINER/);
  assert.match(publisher, /verify_config/);
  assert.doesNotMatch(publisher, /allowed-headers:\s*"\*"/);
  assert.match(publisher, /X-Idempotent-Key/);
  assert.match(readme, /ENV_FILE=deploy\/\.env\.sandbox/);
  assert.match(readme, /NACOS_CONTAINER=mall-sandbox-nacos/);
});

test('Sandbox preflight requires RocketMQ for every backend service', () => {
  const env = read('deploy/.env.sandbox.example');
  const preflight = read('deploy/scripts/preflight-sandbox.sh');

  assert.match(env, /^MALL_ROCKETMQ_ENABLED=true$/m);
  assert.match(preflight, /get_env MALL_ROCKETMQ_ENABLED[\s\S]*?must be true/i);
  assert.match(
    preflight,
    /for service in \$\{backend_services}; do[\s\S]*?require_rendered_value "\$\{rendered}" "\$\{service}" MALL_ROCKETMQ_ENABLED true/,
  );
});

test('Sandbox preflight Bash fixture keeps RocketMQ enabled for its positive environment and services', () => {
  const fixture = read('deploy/scripts/sandbox-preflight.test.sh');
  const backendServices = [
    'mall-auth-system',
    'mall-operation-support',
    'mall-catalog',
    'mall-trade',
    'mall-settlement',
    'mall-supplier',
    'mall-wms',
    'mall-station',
    'mall-user-app',
  ];

  assert.match(fixture, /^MALL_ROCKETMQ_ENABLED=true$/m);
  for (const service of backendServices) {
    assert.match(
      fixture,
      new RegExp(`  ${service}:\\n[\\s\\S]*?      MALL_ROCKETMQ_ENABLED: "true"`),
      `${service} positive rendered fixture must enable RocketMQ`,
    );
  }
});
