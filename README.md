<div align="center">

<h1>iot-hmi</h1>

<p><b>IoT Platform Foundation</b><br>
开箱即用的物联网平台底座 · 服务端单进程部署，配套完整 Web 管理台</p>

<p>统一设备接入与数据治理 · 实时监控 · 告警联动 · 历史追溯 · 报表分析 · 多租户隔离</p>

<p><a href="http://117.72.207.113:1228/"><b>▶ 在线体验</b></a>　·　<a href="#功能一览">功能一览</a>　·　<a href="#快速开始">快速开始</a>　·　<a href="#商业模块">商业模块</a></p>

<p>
<img alt="License" src="https://img.shields.io/badge/license-AGPL--3.0-blue">
<img alt="Java" src="https://img.shields.io/badge/Java-1.8-orange">
<img alt="Spring%20Boot" src="https://img.shields.io/badge/Spring%20Boot-2.5.15-green">
<img alt="Vue" src="https://img.shields.io/badge/Vue-2.6-42b883">
<img alt="MQTT" src="https://img.shields.io/badge/MQTT-Netty%20Broker-purple">
</p>

</div>

> **在线体验**：<http://117.72.207.113:1228/>　账号 `demo`　密码 `demo123456`
> 演示环境供快速浏览，数据会定期重置，请勿存放真实业务数据。

通用物联网平台底座：统一设备接入与数据治理，提供实时监控、告警联动、历史追溯、报表分析与多租户隔离能力；Web SCADA 组态与可视化大屏为可选扩展模块，多端通用，支持私有化部署与二次开发。

**工程形态**：服务端为可直接运行的独立程序，内置 MQTT Broker 与数据库自动迁移，单进程启动即可对外提供服务，无需额外依赖与中间件拼装；前端配套完整的 Web 管理台，设备、变量、告警、报表、系统管理与多租户权限开箱可用，无需自行开发页面。

> **关于组态与大屏**
> Web SCADA 组态设计器与可视化大屏是本项目的**商业模块**，不在本仓库中；线上演示里可以直接查看两者的实际效果。
> 本仓库包含的是可直接上生产的平台本体，可以独立部署、独立使用。

![管理台首页](docs/screenshots/platform-home.png)

<sub>管理台首页：平台业务全景与数据接入流程，设备、变量、数据、告警、可视化各环节一屏可见</sub>

---

## 目录

- [这是什么](#这是什么)
- [功能一览](#功能一览)
- [技术栈](#技术栈)
- [模块结构](#模块结构)
- [快速开始](#快速开始)
- [配置说明](#配置说明)
- [MQTT 接入](#mqtt-接入)
- [目录结构](#目录结构)
- [商业模块](#商业模块)
- [协议与致谢](#协议与致谢)

---

## 这是什么

如果你要给一套设备做上位机监控系统，通常会卡在这几步：设备怎么接进来、数据怎么存、告警怎么做、界面从哪来。

`iot-hmi` 把这些做完了：

- **设备接进来**：内置 MQTT Broker（Netty 实现），设备直连上报；也可通过协议解析模块接 Modbus / 自定义二进制协议
- **数据存下来**：实时值走 Redis，历史值落 MySQL，按设备、按变量查询
- **异常能报警**：阈值、离线、恢复，告警记录可追溯
- **界面能上手**：Vue 2 + Element UI 的管理台，设备、变量、告警、报表、权限都有现成页面
- **多租户能隔离**：一套服务，多个组织，各自的库、各自的账号

**不需要手写建表脚本**：首次启动会自动执行数据库迁移，建表 + 初始化基础数据（菜单、字典、角色、管理员、根组织）一次完成。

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

### 5. 启动前端

```bash
cd iot-ui
npm install
npm run dev
```

### 6. 登录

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

```
iot-ui/
├── public/          静态资源（帮助文档、图标）
├── src/
│   ├── api/         接口封装
│   ├── views/       页面：device / data / alarm / report / system / monitor
│   ├── components/  通用组件
│   ├── lang/        多语言（简中 / 繁中 / English）
│   └── layout/      布局与菜单
└── vue.config.js    代理与打包配置
```

## 商业模块

以下能力不在本仓库，属于商业授权范围：

- **Web SCADA 组态设计器**：纯浏览器运行，无需安装任何客户端；拖拽画布、元件库与图库、变量绑定与动画配置，PC 端与移动端页面同源，可导出运行版页面或分享链接对外访问
- **可视化大屏**：大屏设计、数据源编排、发布与分享

**在线看效果**：<http://117.72.207.113:1228/>，账号 `demo`，密码 `demo123456`。登录后从左侧菜单进入「Web SCADA 组态」与「数据驾驶舱」即可体验。

**Web SCADA 组态设计器**：浏览器内完成拖拽绘制，元件库与图库、变量绑定与动画配置、鹰眼导航、多页面管理，PC 与移动端页面同源（示例画面为演示项目「BKH 生产系统」的原料罐区）

![组态设计器](docs/screenshots/scada-editor.png)

**组态运行画面**：设计成果发布后即为独立运行页，可按分享码对外访问，现场大屏、电脑、移动端均可打开（同一画面的运行态，8 个页面对应罐区、研磨、搅拌、灌装、参数、报表、日志、报警）

![组态运行画面](docs/screenshots/scada-runtime.png)

需要演示、试用或授权，可以通过仓库的 Issue 或 Discussions 联系作者。

## 参与贡献

- 发现 Bug 或有需求：提 Issue，尽量附上版本号、日志和复现步骤
- 提交代码：Fork 后新建分支，PR 里说明改动点
- 安全问题：请勿公开提交，直接私下联系

## 协议与致谢

- 本项目自有代码采用 **AGPL-3.0**，见 [LICENSE](LICENSE)
- 基于 [RuoYi-Vue](https://gitee.com/y_project/RuoYi-Vue) 搭建，其 MIT 声明见 [LICENSE-RuoYi](LICENSE-RuoYi)
- 前端依赖 Element UI、ECharts 等开源项目，遵循各自协议

> 使用 AGPL-3.0 意味着：你可以自由使用、修改、分发；但如果你把它改成对外提供的网络服务，需要同样开源你的修改。
> 商业授权可另行洽谈。
