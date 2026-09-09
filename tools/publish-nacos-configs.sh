#!/usr/bin/env bash
set -euo pipefail

# 兼容入口：Nacos 发布逻辑唯一维护在 deploy/scripts 中。
# 该包装不再自行指定地址或绕过认证，生产地址、命名空间和凭证均由 deploy/.env 提供。
script_dir="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
exec bash "${script_dir}/../deploy/scripts/publish-nacos-configs.sh" "$@"
