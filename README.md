<div align="center">

<p><b>简体中文</b> | <a href="README.en.md">English</a></p>

<h1>iot-hmi</h1>

<p><b>IoT Platform Foundation</b><br>
开箱即用的物联网平台底座 · 服务端单进程部署，配套完整 Web 管理台</p>

<p>统一设备接入与数据治理 · 实时监控 · 告警联动 · 历史追溯 · 报表分析 · 多租户隔离</p>

<p><a href="http://117.72.207.113:1228/"><b>▶ 在线体验</b></a>　·　<a href="#功能一览">功能一览</a>　·　<a href="#快速开始">快速开始</a>　·　<a href="#常见问题">常见问题</a>　·　<a href="#商业模块">商业合作</a></p>

<p>
<a href="LICENSE"><img alt="License" src="https://img.shields.io/badge/license-AGPL--3.0-blue"></a>
<img alt="Version" src="https://img.shields.io/badge/version-v1.0.0-brightgreen">
<img alt="Java" src="https://img.shields.io/badge/Java-8-orange">
<img alt="Spring%20Boot" src="https://img.shields.io/badge/Spring%20Boot-2.5.15-green">
<img alt="Vue" src="https://img.shields.io/badge/Vue-2.6-42b883">
<img alt="MQTT" src="https://img.shields.io/badge/MQTT-Netty%20Broker-purple">
</p>

<p>如果这个项目对你有用，欢迎 <b>Star</b> 支持；需要 Web SCADA 组态、可视化大屏或私有化交付，见 <a href="#商业模块">商业合作</a>。</p>

</div>

> **在线体验**：<http://117.72.207.113:1228/>　账号 `demo`　密码 `demo123456`
> 演示环境供快速浏览，数据会定期重置，请勿存放真实业务数据。

通用物联网平台底座：统一设备接入与数据治理，提供实时监控、告警联动、历史追溯、报表分析与多租户隔离能力；Web SCADA 组态与可视化大屏为可选扩展模块，多端通用，支持私有化部署与二次开发。

**工程形态**：服务端为可直接运行的独立程序，内置 MQTT Broker 与数据库自动迁移，单进程启动即可对外提供服务，无需额外依赖与中间件拼装；前端配套完整的 Web 管理台，设备、变量、告警、报表、系统管理与多租户权限开箱可用，无需自行开发页面。

> **关于组态与大屏**
> Web SCADA 组态设计器与可视化大屏是本项目的**商业模块**，不在本仓库中；线上演示里可以直接查看两者的实际效果。
> 本仓库包含的是可直接上生产的平台本体，可以独立部署、独立使用。

<img src="docs/screenshots/console-home.png" alt="管理台首页" width="900">

<sub>管理台首页：平台业务全景与数据接入流程，设备、变量、数据、告警、可视化各环节一屏可见</sub>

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

为一套设备建设上位机监控系统，需要先解决四个问题：设备如何接入、数据如何存储、异常如何告警、界面从何而来。`iot-hmi` 把这些问题做成了可直接部署的完整平台：

- **设备接入**：内置 MQTT Broker（Netty 实现），设备直连上报；另提供协议解析模块，可扩展 Modbus 与自定义二进制报文
- **数据存储**：实时值走 Redis 热缓存，历史值落 MySQL 并按设备、变量建索引，一设备一表、按月分区
- **告警联动**：阈值、离线、恢复三类规则，告警记录可追溯，支持通知与定时任务
- **管理台**：Vue 2 + Element UI 的完整后台，设备、物模型、变量模板、实时/历史数据、告警、报表、系统监控、组织权限均为现成页面
- **多租户隔离**：一套服务承载多个组织，各自独立的租户库与账号体系，菜单与按钮级权限可控

**无需手写建表脚本**：首次启动自动执行数据库迁移，建表与初始化基础数据（菜单、字典、角色、管理员、根组织）一次完成，版本号与执行结果在日志中可查。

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

设备只需实现 MQTT 客户端并按约定主题收发报文，平台侧负责解析、落库、告警与展示；管理台通过 HTTP 取数、通过 MQTT WebSocket 订阅实时刷新。

## 功能一览

| 能力 | 开源版（本仓库） | 商业版 |
| --- | :---: | :---: |
| 设备管理 / 物模型 / 变量模板 | ✅ | ✅ |
| MQTT 接入（内置 Broker，TCP + WebSocket） | ✅ | ✅ |
| 协议解析（Modbus / 自定义报文） | ✅ | ✅ |
| 实时数据、历史数据、趋势曲线 | ✅ | ✅ |
| 告警规则、告警记录、恢复通知 | ✅ | ✅ |
| 报表、定时任务、系统监控 | ✅ | ✅ |
| 多租户、组织与权限（菜单/按钮级） | ✅ | ✅ |
| **Web SCADA 组态设计器**（浏览器内拖拽绘制，多端通用，实时绑定，导出运行版） | 🔒 | ✅ |
| **可视化大屏**（拖拽大屏、数据源、发布分享） | 🔒 | ✅ |

## 技术栈

| 层 | 选型 |
| --- | --- |
| 后端 | Java 8、Spring Boot 2.5.15、MyBatis、Druid、Redis、JWT、Netty |
| 数据库 | MySQL 5.7 / 8.0（自动迁移） |
| 消息 | 内置 MQTT Broker（TCP 18883 / WebSocket 8083），兼容标准 MQTT 客户端 |
| 前端 | Vue 2.6、Element UI 2.15、ECharts、Vuex、Vue Router |
| 构建 | Maven、Vue CLI |

## 模块结构

```
iot-hmi
├── iot-admin        启动模块：配置、数据库迁移脚本、打包入口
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

只需要建一个空库，表结构由程序自动创建：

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

> 生产环境请另建 `application-prod.yml`（本仓库不提供，避免误提交真实凭据），
> 通过 `--spring.profiles.active=prod` 启动，敏感项用环境变量注入。

### 4. 启动后端

```bash
mvn -DskipTests clean package
sh bin/start.sh          # 默认 dev 环境；生产环境：sh bin/start.sh prod
```

Windows 直接运行 `bin\run.bat`，参数相同。启动参数（JVM 堆大小等）通过环境变量 `JAVA_OPTS` 覆盖。

首次启动会自动执行 `db/migration/master` 下的脚本，建表并写入基础数据，日志里能看到每个版本号的执行结果。

默认端口 **9191**。

### 5. 启动前端（开发）

```bash
cd iot-ui
npm install
npm run dev
```

开发服务器默认端口 **80**，打开 <http://localhost> 即可；接口通过 `vue.config.js` 的代理转发到 9191 的后端，无需额外配置跨域。

### 6. 前端生产部署

```bash
cd iot-ui
npm install
npm run build:prod        # 产物在 iot-ui/dist
```

把 `dist` 交给 nginx，并把 `/prod-api` 反代到后端：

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

页面标题、接口前缀、MQTT WebSocket 地址都在 `iot-ui/.env.production` 里改，改完重新 `build:prod`。

### 7. 登录

浏览器打开前端地址，默认账号 **admin / admin123**。

> 登录后请立刻改密码；生产环境务必同步修改 `application.yml` 里的 `token.secret`。

## 配置说明

常用配置都在 `iot-admin/src/main/resources/application.yml`：

| 配置 | 说明 |
| --- | --- |
| `server.port` | HTTP 端口，默认 9191 |
| `token.secret` | JWT 签名密钥，**上线必须替换** |
| `token.expireTime` | 登录有效期（分钟） |
| `migration.enabled` | 是否启动时自动迁移，默认 `true` |
| `migration.dry-run` | 只打印 SQL 不执行，核对结构变更时临时打开 |
| `migration.fail-fast` | 主库脚本失败即中止启动，建议保持 `true` |

前端环境变量在 `iot-ui/.env.*`：

| 变量 | 说明 |
| --- | --- |
| `VUE_APP_BASE_API` | 后端接口前缀 |
| `VUE_APP_AMAP_SECURITY_CODE` | 高德 JS API 安全密钥，用地图时填 |
| `VUE_APP_MQTT_WS_URL` | 浏览器订阅用的 MQTT WebSocket 地址 |
| `VUE_APP_MQTT_USERNAME` / `PASSWORD` | 页面只读账号，别用管理员 |

## MQTT 接入

内置 Broker 默认监听：

| 用途 | 协议 | 端口 |
| --- | --- | --- |
| 设备接入 | MQTT over TCP | 18883 |
| 浏览器订阅 | MQTT over WebSocket | 8083 |

主题按「命名空间 / 组织编号 / 设备编号」三级定位，第四级区分方向（`up` 设备上行、`down` 平台下行、`push` 平台推送），第五级是通道：

```
{命名空间}/{组织编号}/{设备编号}/{up|down|push}/{通道}
```

| 方向 | 主题 | 说明 |
| --- | --- | --- |
| 设备上报 | `{ns}/{orgNo}/{deviceNo}/up/status` | 在线状态，QoS 1，报文 `{"event":"online","reason":"connected"}` |
| 设备上报 | `{ns}/{orgNo}/{deviceNo}/up/data` | 变量数据，QoS 1，报文为「变量标识: 值」的键值对 |
| 平台下发 | `{ns}/{orgNo}/{deviceNo}/down/set` | 写变量，设备订阅，报文 `{"变量标识":"设定值"}` |
| 平台下发 | `{ns}/{orgNo}/{deviceNo}/down/get` | 读变量，设备订阅，报文 `{"id":"变量标识"}` |
| 平台推送 | `{ns}/{orgNo}/{deviceNo}/push/realtime` | 归一化后的实时值，浏览器订阅 |
| 平台推送 | `{ns}/{orgNo}/{deviceNo}/push/alarm` | 告警边沿事件，浏览器订阅 |
| 平台推送 | `{ns}/{orgNo}/{deviceNo}/push/status` | 平台侧在线状态广播，retained |

命名空间默认 `nexushub`，可在 `application.yml` 的 `iot.alarm-notification` / `iot.realtime-push` 与前端 `VUE_APP_MQTT_NAMESPACE` 中统一改。设备详情页「设备接入」会按当前设备和所属组织直接生成可复制的完整 Topic，接入时照抄即可。

示例（组织 `100001`、设备 `DEV0001`）：

```
nexushub/100001/DEV0001/up/data        设备发布
nexushub/100001/DEV0001/up/status      设备发布
nexushub/100001/DEV0001/down/set       设备订阅
nexushub/100001/DEV0001/down/get       设备订阅
```

账号在 `application-dev.yml` 的 `mqtt.users` 里配置：页面只读账号默认只放行上行主题（`+/+/up/#`），需要浏览器订阅 `push` 主题时按同样格式追加即可。

## 目录结构

业务模块见上文「模块结构」，以下是非业务目录：

```
iot-hmi/
├── bin/            启动脚本：start.sh（Linux/macOS）、run.bat（Windows）
├── config/         外部化配置样例
├── docs/           截图与文档素材
├── iot-files/      上传文件落盘目录（运行期生成）
├── .github/        CI 守卫工作流、Issue 模板
├── .githooks/      提交前守卫（拦截商业模块与敏感文件）
└── iot-ui/
    ├── public/     静态资源（帮助文档、图标）
    ├── src/api/    接口封装
    ├── src/views/  页面：device / data / alarm / report / system / monitor
    └── src/lang/   多语言（简中 / 繁中 / English）
```

## 常见问题

**启动报错 `Table 'xxx' doesn't exist`**
确认 `migration.enabled=true`，并查看启动日志里 `db/migration/master` 各版本号的执行结果；手工建过表会导致基线脚本跳过，建议用全新空库重来。

**前端页面空白或接口 404**
`npm run dev` 时确认后端已在 9191 端口运行；生产环境检查 nginx 是否把 `/prod-api` 反代到后端，以及 `dist` 是否按 history 路由做了 `try_files` 回退。

**设备连不上 Broker**
先确认 18883（TCP）与 8083（WebSocket）在防火墙/安全组已放行；再核对 `mqtt.broker.auth-enabled` 与 `mqtt.users` 里的账号是否匹配，设备端 ClientId 不要重复。

**浏览器收不到实时数据**
`VUE_APP_MQTT_WS_URL` 要指向 Broker 的 WebSocket 端口（如 `ws://平台IP:8083/mqtt`）；HTTPS 页面必须用 `wss://`；另外页面账号默认只放行 `up` 主题，订阅 `push` 主题需按 MQTT 接入一节的说明追加权限。

**登录提示验证码错误**
验证码开关在 `sys_config` 的 `sys.account.captchaEnabled`，演示/内网环境可关掉，公网环境建议保留。

**Redis 未启动会怎样**
登录态与实时值热缓存依赖 Redis，未启动会直接启动失败或功能异常；Redis 有密码时记得同步 `spring.redis.password`。

**端口被占用**
默认占用 9191（HTTP）、18883（MQTT TCP）、8083（MQTT WS）、9201（Broker 配置页）；改 `application-dev.yml` 里对应项即可，注意前端 `VUE_APP_MQTT_WS_URL` 也要同步。

## 商业模块

以下能力不在本仓库，属于商业授权范围：

- **Web SCADA 组态设计器**：纯浏览器运行，无需安装任何客户端；拖拽画布、元件库与图库、变量绑定与动画配置，PC 端与移动端页面同源，可导出运行版页面或分享链接对外访问
- **可视化大屏**：大屏设计、数据源编排、发布与分享

**在线看效果**：<http://117.72.207.113:1228/>，账号 `demo`，密码 `demo123456`。登录后从左侧菜单进入「Web SCADA 组态」与「数据驾驶舱」即可体验。

**Web SCADA 组态设计器**：浏览器内完成拖拽绘制，元件库与图库、变量绑定与动画配置、鹰眼导航、多页面管理，PC 与移动端页面同源（示例画面为演示项目「BKH 生产系统」的原料罐区）

![组态设计器](docs/screenshots/web-scada-editor.png)

**组态运行画面**：设计成果发布后即为独立运行页，可按分享码对外访问，现场大屏、电脑、移动端均可打开（同一画面的运行态，8 个页面对应罐区、研磨、搅拌、灌装、参数、报表、日志、报警）

![组态运行画面](docs/screenshots/web-scada-runtime.png)

### 商业合作与咨询

Web SCADA 组态、可视化大屏、多租户私有化部署与定制开发均提供商业授权，交付内容包含源码授权、部署文档与技术支持；教学、个人项目、同行交流同样欢迎。

- 邮箱：**2955730886@qq.com**
- 微信：扫码添加，备注「iot-hmi」

<img src="docs/contact-wechat.jpg" alt="微信联系" width="220">

> 商业模块源码不在本仓库，请勿通过 Issue 索取；需求沟通建议直接走上述渠道，描述清楚现场规模、设备协议与交付形式。

## 版本与路线

当前版本 **v1.0.0**（2026-12-30 首次开源），变更记录见 [CHANGELOG.md](CHANGELOG.md)。

近期规划：

- 设备接入侧：补充 MQTT 5.0 属性支持与网关子设备模型
- 数据侧：历史存储支持可插拔时序库（保留 MySQL 默认实现）
- 管理与运维：容器化部署样例、健康检查与指标导出
- 文档：英文 README 与接口示例补齐

需求优先级由 Issue 的 👍 与商业客户反馈共同决定。

## 参与贡献

- 发现 Bug 或有需求：提 [Issue](.github/ISSUE_TEMPLATE/bug_report.yml)，尽量附上版本号、日志和复现步骤
- 提交代码：Fork 后新建分支，说明改动点，详见 [CONTRIBUTING.md](CONTRIBUTING.md)
- 安全问题：请勿公开提交，按 [SECURITY.md](SECURITY.md) 的方式私下反馈

## 协议与致谢

- 本项目自有代码采用 **AGPL-3.0**，见 [LICENSE](LICENSE)
- 基于 [RuoYi-Vue](https://gitee.com/y_project/RuoYi-Vue) 搭建，其 MIT 声明见 [LICENSE-RuoYi](LICENSE-RuoYi)
- 前端依赖 Element UI、ECharts 等开源项目，遵循各自协议

> 使用 AGPL-3.0 意味着：你可以自由使用、修改、分发；但如果你把它改成对外提供的网络服务，需要同样开源你的修改。
> 商业授权可另行洽谈。
