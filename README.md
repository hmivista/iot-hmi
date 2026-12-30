<div align="center">

<p><b>简体中文</b> | <a href="README.en.md">English</a></p>

<h1>iot-hmi</h1>

<p><b>IoT Platform Foundation</b><br>
开箱即用的物联网平台底座</p>

<p>设备接入 · 实时监控 · 告警联动 · 历史追溯 · 报表 · 多租户</p>

<p><a href="http://117.72.207.113:1228/"><b>▶ 在线体验</b></a>　·　<a href="#功能一览">功能一览</a>　·　<a href="#快速开始">快速开始</a>　·　<a href="#常见问题">常见问题</a>　·　<a href="#商业模块">商业合作</a></p>

<p>
<a href="LICENSE"><img alt="License" src="https://img.shields.io/badge/license-AGPL--3.0-blue"></a>
<img alt="Version" src="https://img.shields.io/badge/version-v1.0.0-brightgreen">
<img alt="Java" src="https://img.shields.io/badge/Java-8-orange">
<img alt="Spring%20Boot" src="https://img.shields.io/badge/Spring%20Boot-2.5.15-green">
<img alt="Vue" src="https://img.shields.io/badge/Vue-2.6-42b883">
<img alt="MQTT" src="https://img.shields.io/badge/MQTT-Netty%20Broker-purple">
</p>

<p>如果对你有用，欢迎 Star；需要组态、大屏或私有化交付，见 <a href="#商业模块">商业合作</a>。</p>

</div>

> **在线体验**：<http://117.72.207.113:1228/>　账号 `demo`　密码 `demo123456`
> 数据定期重置，请勿存放真实业务数据。

服务端单进程部署，自带完整 Web 管理台。设备接入、数据存储、告警、报表、多租户隔离开箱可用。

Web SCADA 组态与可视化大屏是可选商业模块，多端通用，支持私有化部署与二次开发。

<img src="docs/screenshots/console-home.png" alt="管理台首页" width="900">

<sub>管理台首页：业务全景与数据接入流程</sub>

---

## 目录

- [这是什么](#这是什么)
- [架构](#架构)
- [功能一览](#功能一览)
- [技术栈](#技术栈)
- [模块结构](#模块结构)
- [快速开始](#快速开始)
- [配置说明](#配置说明)
- [MQTT 接入](#mqtt-接入)
- [目录结构](#目录结构)
- [常见问题](#常见问题)
- [商业模块](#商业模块)
- [版本与路线](#版本与路线)
- [参与贡献](#参与贡献)
- [协议与致谢](#协议与致谢)

---

## 这是什么

给设备做监控，通常卡在四件事：设备怎么接、数据怎么存、异常怎么报警、界面从哪来。这套平台都做完了：

- **接入**：内置 MQTT Broker，设备直连上报；协议解析支持 Modbus 与自定义报文
- **存储**：实时值进 Redis，历史值进 MySQL，一设备一表、按月分区
- **告警**：阈值、离线、恢复三类规则，记录可追溯
- **界面**：Vue 2 + Element UI 管理台，设备、变量、数据、告警、报表、权限都是现成页面
- **多租户**：一套服务承载多个组织，各自独立的库与账号

**不用手写建表脚本**：首次启动自动迁移，建表与基础数据（菜单、字典、角色、管理员、根组织）一次完成。

## 架构

```mermaid
flowchart LR
    DEV["现场设备<br/>PLC / 网关 / 传感器"] -->|MQTT TCP 18883| BROKER["内置 MQTT Broker"]
    BROKER --> PARSER["协议解析与数据归一化"]
    PARSER --> RT[("Redis<br/>实时值")]
    PARSER --> HIS[("MySQL<br/>历史值 / 按月分区")]
    PARSER --> RULE["告警规则引擎"]
    RULE --> NOTIFY["告警记录与通知"]
    RT --> WEB["Web 管理台<br/>Vue 2 + Element UI"]
    HIS --> WEB
    NOTIFY --> WEB
    BROKER -.->|WebSocket 8083| WEB
    WEB --> TENANT["多租户<br/>组织 / 租户库 / 权限"]
```

设备只要实现 MQTT 客户端、按约定主题收发报文，解析、入库、告警、展示都由平台完成。

## 功能一览

| 能力 | 开源版（本仓库） | 商业版 |
| --- | :---: | :---: |
| 设备管理 / 物模型 / 变量模板 | ✅ | ✅ |
| MQTT 接入（TCP + WebSocket） | ✅ | ✅ |
| 协议解析（Modbus / 自定义） | ✅ | ✅ |
| 实时数据、历史数据、趋势曲线 | ✅ | ✅ |
| 告警规则与记录 | ✅ | ✅ |
| 报表、定时任务、系统监控 | ✅ | ✅ |
| 多租户、组织与权限（菜单/按钮级） | ✅ | ✅ |
| **Web SCADA 组态设计器**（浏览器内拖拽，多端通用） | 🔒 | ✅ |
| **可视化大屏**（拖拽设计、数据源、发布分享） | 🔒 | ✅ |

## 技术栈

| 层 | 选型 |
| --- | --- |
| 后端 | Java 8、Spring Boot 2.5.15、MyBatis、Druid、Redis、JWT、Netty |
| 数据库 | MySQL 5.7 / 8.0（自动迁移） |
| 消息 | 内置 MQTT Broker（TCP 18883 / WebSocket 8083），兼容标准客户端 |
| 前端 | Vue 2.6、Element UI 2.15、ECharts、Vuex、Vue Router |
| 构建 | Maven、Vue CLI |

## 模块结构

```
iot-hmi
├── iot-admin        启动模块：配置、迁移脚本、打包入口
├── iot-common       公共能力：结果封装、常量、工具、迁移引擎
├── iot-framework    框架层：安全、Web、多数据源、拦截器
├── iot-system       系统管理：用户、角色、菜单、字典、参数
├── iot-tenant       多租户：组织、租户库、数据隔离
├── iot-device       设备与物模型：设备、产品、变量模板
├── iot-data         数据：实时值、历史值、聚合查询
├── iot-alarm        告警：规则、记录、通知
├── iot-parser       协议解析入口
├── iot-server       MQTT Broker 与服务端能力
├── iot-quartz       定时任务
└── iot-ui           管理端前端（Vue 2）
```

## 快速开始

### 1. 环境要求

| 依赖 | 版本 |
| --- | --- |
| JDK | 8+ |
| Maven | 3.6+ |
| MySQL | 5.7 / 8.0 |
| Redis | 5.0+ |
| Node.js | 14 / 16（前端构建） |

### 2. 建库

建一个空库即可，表由程序自动创建：

```sql
CREATE DATABASE `iot_system_db` DEFAULT CHARACTER SET utf8mb4;
```

### 3. 改配置

编辑 `iot-admin/src/main/resources/application-dev.yml`：

```yaml
spring:
  datasource:
    druid:
      master:
        url: jdbc:mysql://127.0.0.1:3306/iot_system_db?...
        username: root
        password: 123456      # 改成你的
  redis:
    host: 127.0.0.1
    port: 6379
    password:               # 有密码就填
```

生产环境另建 `application-prod.yml`（仓库不提供），敏感项用环境变量注入。

### 4. 启动后端

```bash
mvn -DskipTests clean package
sh bin/start.sh          # 默认 dev；生产：sh bin/start.sh prod
```

Windows 用 `bin\run.bat`。JVM 参数通过 `JAVA_OPTS` 覆盖。

首次启动自动建表并写入基础数据，日志可查每个版本号。默认端口 **9191**。

### 5. 启动前端（开发）

```bash
cd iot-ui
npm install
npm run dev
```

默认端口 **80**，打开 <http://localhost>。接口经 `vue.config.js` 代理到 9191，无需配跨域。

### 6. 前端生产部署

```bash
cd iot-ui
npm install
npm run build:prod        # 产物在 iot-ui/dist
```

`dist` 交给 nginx，`/prod-api` 反代到后端：

```nginx
server {
    listen 80;
    server_name your-domain.com;
    root /var/www/iot-hmi/dist;
    index index.html;

    location / {
        try_files $uri $uri/ /index.html;   # history 路由必须回退
    }
    location /prod-api/ {
        proxy_pass http://127.0.0.1:9191/;
        proxy_set_header Host $host;
        proxy_set_header X-Real-IP $remote_addr;
    }
}
```

标题、接口前缀、WS 地址在 `iot-ui/.env.production` 里改，改完重新构建。

### 7. 登录

默认账号 **admin / admin123**。登录后立即改密码，上线前替换 `token.secret`。

## 配置说明

服务端配置在 `iot-admin/src/main/resources/application.yml`：

| 配置 | 说明 |
| --- | --- |
| `server.port` | HTTP 端口，默认 9191 |
| `token.secret` | JWT 签名密钥，**上线必须替换** |
| `token.expireTime` | 登录有效期（分钟） |
| `migration.enabled` | 启动时自动迁移，默认 `true` |
| `migration.dry-run` | 只打印 SQL 不执行 |
| `migration.fail-fast` | 脚本失败即中止启动，建议保持 `true` |

前端变量在 `iot-ui/.env.*`：

| 变量 | 说明 |
| --- | --- |
| `VUE_APP_BASE_API` | 后端接口前缀 |
| `VUE_APP_AMAP_SECURITY_CODE` | 高德 JS API 密钥，用地图时填 |
| `VUE_APP_MQTT_WS_URL` | 浏览器订阅用的 WebSocket 地址 |
| `VUE_APP_MQTT_USERNAME` / `PASSWORD` | 页面只读账号，别用管理员 |

## MQTT 接入

内置 Broker 默认监听：

| 用途 | 协议 | 端口 |
| --- | --- | --- |
| 设备接入 | MQTT over TCP | 18883 |
| 浏览器订阅 | MQTT over WebSocket | 8083 |

主题按「命名空间 / 组织 / 设备」定位，再按方向分 `up`（上行）、`down`（下行）、`push`（推送）：

```
{命名空间}/{组织编号}/{设备编号}/{up|down|push}/{通道}
```

| 方向 | 主题 | 说明 |
| --- | --- | --- |
| 设备上报 | `…/up/status` | 在线状态，`{"event":"online","reason":"connected"}` |
| 设备上报 | `…/up/data` | 变量数据，「变量标识: 值」键值对 |
| 平台下发 | `…/down/set` | 写变量，`{"变量标识":"设定值"}` |
| 平台下发 | `…/down/get` | 读变量，`{"id":"变量标识"}` |
| 平台推送 | `…/push/realtime` | 归一化实时值，浏览器订阅 |
| 平台推送 | `…/push/alarm` | 告警边沿事件 |
| 平台推送 | `…/push/status` | 在线状态广播，retained |

命名空间默认 `nexushub`，改 `application.yml` 与 `VUE_APP_MQTT_NAMESPACE` 即可。设备详情页「设备接入」会生成当前设备可复制的完整 Topic。

示例（组织 `100001`、设备 `DEV0001`）：

```
nexushub/100001/DEV0001/up/data        设备发布
nexushub/100001/DEV0001/up/status      设备发布
nexushub/100001/DEV0001/down/set       设备订阅
nexushub/100001/DEV0001/down/get       设备订阅
```

账号在 `mqtt.users` 配置：页面只读账号默认只放行 `up` 主题，要订阅 `push` 按同样格式追加。

## 目录结构

业务模块见上文，以下是非业务目录：

```
iot-hmi/
├── bin/            启动脚本：start.sh / run.bat
├── config/         外部化配置样例
├── docs/           截图与文档素材
├── iot-files/      上传文件落盘目录（运行期生成）
├── .github/        CI 守卫、Issue 模板
├── .githooks/      提交前守卫（拦截商业模块与敏感文件）
└── iot-ui/
    ├── public/     静态资源（帮助文档、图标）
    ├── src/api/    接口封装
    ├── src/views/  页面：device / data / alarm / report / system / monitor
    └── src/lang/   多语言（简中 / 繁中 / English）
```

## 常见问题

**报错 `Table 'xxx' doesn't exist`**
确认 `migration.enabled=true` 并看启动日志；手工建过表会让基线脚本跳过，建议用空库重来。

**前端空白或接口 404**
开发时确认后端在 9191；线上检查 nginx 的 `/prod-api` 反代与 `try_files` 回退。

**设备连不上 Broker**
放行 18883 与 8083；核对 `mqtt.users` 账号，ClientId 不要重复。

**浏览器收不到实时数据**
`VUE_APP_MQTT_WS_URL` 指向 `ws://平台IP:8083/mqtt`，HTTPS 页面用 `wss://`；页面账号默认只放行 `up` 主题。

**登录提示验证码错误**
开关在 `sys_config` 的 `sys.account.captchaEnabled`。

**Redis 未启动**
登录态与实时值依赖 Redis，会直接启动失败；有密码要同步配置。

**端口被占用**
默认 9191、18883、8083、9201，改配置后记得同步前端 WS 地址。

## 商业模块

以下不在本仓库，需商业授权：

- **Web SCADA 组态设计器**：纯浏览器运行，拖拽画布、元件与图库、变量绑定、动画、多页面，PC 与移动端同源，可导出运行版或分享链接
- **可视化大屏**：大屏设计、数据源编排、发布分享

在线看效果：<http://117.72.207.113:1228/>，账号 `demo`，密码 `demo123456`，左侧菜单「Web SCADA 组态」与「数据驾驶舱」。

**设计态**：演示项目「BKH 生产系统」原料罐区

![组态设计器](docs/screenshots/web-scada-editor.png)

**运行态**：同一画面发布后的独立运行页，可按分享码访问

![组态运行画面](docs/screenshots/web-scada-runtime.png)

### 商业合作与咨询

组态、大屏、多租户私有化与定制开发均提供商业授权，含源码授权、部署文档与技术支持。

- 邮箱：**2955730886@qq.com**
- 微信：扫码添加，备注「iot-hmi」

<img src="docs/contact-wechat.jpg" alt="微信联系" width="220">

> 商业模块源码不在本仓库，请勿通过 Issue 索取。

## 版本与路线

当前 **v1.0.0**（2026-12-30 首次开源），变更记录见 [CHANGELOG.md](CHANGELOG.md)。

近期规划：

- 接入：MQTT 5.0 属性、网关子设备
- 数据：历史存储支持可插拔时序库
- 运维：容器化部署样例、健康检查
- 文档：接口示例补齐

优先级由 Issue 的 👍 与商业客户反馈决定。

## 参与贡献

- 报 Bug 或提需求：走 [Issue](.github/ISSUE_TEMPLATE/bug_report.yml)，附版本、日志与复现步骤
- 提交代码：Fork 后新建分支，详见 [CONTRIBUTING.md](CONTRIBUTING.md)
- 安全问题：勿公开提交，按 [SECURITY.md](SECURITY.md) 私下反馈

## 协议与致谢

- 自有代码采用 **AGPL-3.0**，见 [LICENSE](LICENSE)
- 基于 [RuoYi-Vue](https://gitee.com/y_project/RuoYi-Vue)，MIT 声明见 [LICENSE-RuoYi](LICENSE-RuoYi)
- 前端依赖 Element UI、ECharts 等开源项目，遵循各自协议

> AGPL-3.0：可自由使用、修改、分发；若作为网络服务对外提供，需同样开源你的修改。商业授权可另谈。
