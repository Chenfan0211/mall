# npm 依赖漏洞风险台账

## 当前结论

- 记录日期：2026-08-07
- 复查期限：2026-09-06（30 天）
- 适用范围：`web/user-h5`、`web/role-workbench-h5`、`web/warehouse-h5`
- DCloud 版本：`3.0.0-5020320260806002`（Compiler 5.23，Vue 3）
- 审计结果：完整依赖 28 项（12 Low、5 Moderate、11 High、0 Critical）；生产依赖 19 项（9 Low、2 Moderate、8 High、0 Critical）
- 处置结论：剩余漏洞均位于 DCloud 官方精确依赖链。继续覆盖升级会造成 `npm ls` invalid、peer 冲突或 H5 构建失败，不使用 `npm audit fix --force`。

## 漏洞清单

| 依赖链 | 漏洞编号 | 级别 | 影响面 |
|---|---|---|---|
| `@dcloudio/vite-plugin-uni -> vite@5.2.8` | GHSA-9cwx-2883-4wfx、GHSA-64vr-g452-qvp3、GHSA-vg6x-rcgg-rjx6、GHSA-x574-m823-4x7w、GHSA-356w-63v5-8wf4、GHSA-859w-5945-r5v3、GHSA-xcj6-pq6g-qj4x、GHSA-g4jq-h2w9-997c、GHSA-jqfw-vq24-v9c3、GHSA-93m4-6634-74q7、GHSA-4r4m-qw57-chr8、GHSA-4w7w-66w2-5vf9、GHSA-c27g-q93r-2cwf、GHSA-v6wh-96g9-6wx3、GHSA-fx2h-pf6j-xcff | Low / Moderate / High | 仅 H5 开发服务器和构建工具；不进入生产运行时服务。主要风险为开发服务器文件读取、跨站请求、Windows 命令执行或凭据泄露。 |
| `vite -> esbuild` | GHSA-67mh-4wv8-2f99 | Moderate | 仅开发服务器跨源请求风险。 |
| `@dcloudio/uni-cli-shared -> @babel/core@7.25.2` | GHSA-4x5r-pxfx-6jf8 | Low | 仅构建时处理攻击者可控 source map 时可能读取文件。 |
| `@dcloudio/uni-cli-shared -> @intlify/*@9.1.9` | GHSA-p2ph-7g93-hw3m、GHSA-x8qp-wqqm-57ph | Moderate / High | 构建工具中的国际化消息处理；项目不向构建链输入不受信任的 locale 数据。 |
| `@dcloudio/uni-cli-shared -> adm-zip@0.5.16` | GHSA-xcpc-8h2w-3j85 | High | 仅构建时处理恶意 ZIP 可能导致内存耗尽；构建不接收用户上传 ZIP。 |
| `@dcloudio/uni-nvue-styler -> postcss@8.5.6` | GHSA-qx2v-qp2m-jg93、GHSA-6g55-p6wh-862q、GHSA-r28c-9q8g-f849、GHSA-fxqj-rqcc-2cmp | Moderate / High | 仅构建时处理恶意 CSS/source map；源码和 source map 只来自受控仓库。 |
| `@dcloudio/vite-plugin-uni -> express@4.20.0` | GHSA-rhx6-c78j-4q9w、GHSA-37ch-88jc-xwx2、GHSA-pxg6-pf52-xh8x、GHSA-v422-hmwv-36x6、GHSA-w7fw-mjwx-w883、GHSA-6rw7-vpxm-498p、GHSA-q8mj-m7cp-5q26、GHSA-m6fv-jmcg-4jfg | Low / Moderate / High | 仅 H5 本地开发服务器路由、参数和静态文件处理，不作为生产 Web Server。 |

## 缓解措施

1. 三套 H5 的 Vite `server.host` 固定为 `127.0.0.1`，禁止监听局域网或公网地址。
2. 生产环境只发布 `uni build` 生成的静态文件，不运行 Vite/Express 开发服务器。
3. CI 和本地统一在 `web` 根目录执行 `npm ci`，禁止工作区独立生成锁文件。
4. 构建输入只允许来自受控 Git 仓库，不处理用户上传的 CSS、source map、locale 或 ZIP。
5. 禁止 `npm audit fix --force`、`--legacy-peer-deps` 和强制 DCloud peer 覆盖。
6. 每次复查先升级整套 DCloud Vue 3 依赖，再执行 `npm ls`、五端生产构建和浏览器回归；任一失败即回退该次 DCloud 升级。

## 复查责任

- 负责人：@Dev
- 安全复核：@QA-06
- 截止日：2026-09-06
- 关闭标准：DCloud 发布兼容版本后，完整与生产审计均无 Critical，且不再存在可兼容升级的 High；五端构建和浏览器回归全部通过。
