# 用户端 H5 本地联调说明

## 后端 mall-user

默认使用远端 MySQL 数据库联调，不要求本机安装 MySQL。

```powershell
$env:SPRING_DATASOURCE_URL="jdbc:mysql://192.168.28.242:3306/mall?useUnicode=true&characterEncoding=utf8&useSSL=false&serverTimezone=Asia/Shanghai&allowPublicKeyRetrieval=true"
$env:SPRING_DATASOURCE_USERNAME="root"
$env:SPRING_DATASOURCE_PASSWORD="MallRoot_242_20260701"
$env:MALL_USER_UPLOAD_ROOT="E:/项目/mall/.codex-logs/user-h5-uploads"
mvn -pl mall-user -am spring-boot:run
```

图片上传接口会把图片保存到 `mall.user.upload.root` 指定目录，默认是 `uploads/user-h5`，并在 `sys_file_asset` 记录元数据。

## 前端 user-h5

复制示例配置：

```powershell
Copy-Item web/user-h5/.env.local.example web/user-h5/.env.local
```

默认优先访问本地后端：

```env
VITE_API_BASE_URL=http://localhost:18092/api/user
VITE_USER_H5_PROXY_TARGET=http://localhost:18092
```

未启动本地后端时，把 `.env.local` 改为远端：

```env
VITE_API_BASE_URL=http://192.168.28.242/api/user
VITE_USER_H5_PROXY_TARGET=http://192.168.28.242
```

启动 H5：

```powershell
npm --workspace user-h5 run dev:h5
```

## 数据原则

- 商品、购物车、订单、评价、收藏、通知、售后、支付结果等业务数据必须来自后端接口。
- 接口返回空列表时前端展示空态，不再塞本地演示记录。
- 前端仅保留图片缺省占位，避免接口无图时页面破图。
- 订单评价和售后申请图片通过 `/api/user/files/images` 上传，提交业务表单时传上传接口返回的 `fileUrl` 数组 JSON。
