# 常见问题

## 启动与建表

**启动报错 `Table 'xxx' doesn't exist`**

确认 `migration.enabled=true`，并在日志里核对 `db/migration/master` 各版本号的执行结果。

如果是手工建过表再启动，基线脚本会判定"已存在"而跳过，用全新空库重来最快。

**迁移脚本执行失败**

`migration.fail-fast=true` 时会直接中止启动，先看日志定位失败的脚本；核对结构变更可临时打开 `migration.dry-run=true`，只打印 SQL 不执行。

## 前端

**页面空白或接口 404**

- 开发环境：确认后端已在 9191 运行，`vue.config.js` 的代理生效
- 生产环境：检查 nginx 是否把 `/prod-api` 反代到后端，以及是否做了 `try_files $uri $uri/ /index.html` 的 history 回退

**登录提示验证码错误**

验证码开关在 `sys_config` 的 `sys.account.captchaEnabled`。内网或演示环境可关闭，公网建议保留。

## 设备接入

**设备连不上 Broker**

1. 放行 18883（TCP）与 8083（WebSocket）
2. 核对 `mqtt.broker.auth-enabled` 与 `mqtt.users` 里的账号密码
3. 同一 ClientId 不要被多台设备复用，会被互相踢下线

**浏览器收不到实时数据**

- `VUE_APP_MQTT_WS_URL` 指向 Broker 的 WebSocket 端口，例如 `ws://平台IP:8083/mqtt`
- HTTPS 页面必须用 `wss://`，否则浏览器会拦截
- 页面只读账号默认只放行 `up` 主题，要订阅 `push` 主题需在 `mqtt.users` 里按同样格式追加权限

## 依赖与端口

**Redis 未启动**

登录态与实时值热缓存都依赖 Redis，未启动会直接启动失败或功能异常；Redis 有密码时同步 `spring.redis.password`。

**端口被占用**

| 端口 | 用途 |
| --- | --- |
| 9191 | 平台 HTTP |
| 18883 | MQTT over TCP |
| 8083 | MQTT over WebSocket |
| 9201 | Broker 配置页 |

改 `application-dev.yml` 里对应项即可，改完记得同步前端的 WebSocket 地址。
