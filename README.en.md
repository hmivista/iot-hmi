<div align="center">

<h1>iot-hmi</h1>

<p><b>IoT Platform Foundation</b><br>
An out-of-the-box IoT platform core · single-process server deployment with a complete web console</p>

<p>Unified device access and data governance · real-time monitoring · alarm automation · history tracing · reporting · multi-tenancy</p>

<p><a href="http://117.72.207.113:1228/"><b>▶ Live Demo</b></a>　·　<a href="#features">Features</a>　·　<a href="#quick-start">Quick Start</a>　·　<a href="#commercial-modules">Commercial</a></p>

<p>
<a href="LICENSE"><img alt="License" src="https://img.shields.io/badge/license-AGPL--3.0-blue"></a>
<img alt="Version" src="https://img.shields.io/badge/version-v1.0.0-brightgreen">
<img alt="Java" src="https://img.shields.io/badge/Java-8-orange">
<img alt="Spring%20Boot" src="https://img.shields.io/badge/Spring%20Boot-2.5.15-green">
<img alt="Vue" src="https://img.shields.io/badge/Vue-2.6-42b883">
<img alt="MQTT" src="https://img.shields.io/badge/MQTT-Netty%20Broker-purple">
</p>

<p>If this project helps you, a <b>Star</b> is appreciated. For Web SCADA editor, dashboards or private deployment, see <a href="#commercial-modules">Commercial</a>.</p>

<p><a href="README.md">简体中文</a> | <b>English</b></p>

</div>

> **Live demo**: <http://117.72.207.113:1228/>　user `demo`　password `demo123456`
> The demo instance is for quick browsing; data is reset periodically, do not store real business data.

A general-purpose IoT platform core: unified device access and data governance, real-time monitoring, alarm automation, history tracing, reporting and multi-tenant isolation. The Web SCADA editor and visual dashboards are optional commercial modules — multi-device by design, available for private deployment and secondary development.

**Engineering shape**: the server is a self-contained program with an embedded MQTT broker and automatic database migration — one process serves the API. The bundled web console covers devices, variables, alarms, reports, system management and tenant permissions, so you do not have to build UI from scratch.

<img src="docs/screenshots/platform-home.png" alt="Console home" width="900">

## Architecture

```mermaid
flowchart LR
    DEV["Field devices<br/>PLC / gateway / sensor"] -->|MQTT TCP 18883| BROKER["Embedded MQTT broker"]
    BROKER --> PARSER["Protocol parsing & normalization"]
    PARSER --> RT[("Redis<br/>latest values")]
    PARSER --> HIS[("MySQL<br/>history / monthly partitions")]
    PARSER --> RULE["Alarm rule engine"]
    RULE --> NOTIFY["Alarm records & notification"]
    RT --> WEB["Web console<br/>Vue 2 + Element UI"]
    HIS --> WEB
    NOTIFY --> WEB
    BROKER -.->|WebSocket 8083| WEB
```

## Features

| Capability | Open source | Commercial |
| --- | :---: | :---: |
| Device management / thing model / variable templates | ✅ | ✅ |
| MQTT access (embedded broker, TCP + WebSocket) | ✅ | ✅ |
| Protocol parsing (Modbus / custom frames) | ✅ | ✅ |
| Real-time data, history, trend charts | ✅ | ✅ |
| Alarm rules, records, recovery notification | ✅ | ✅ |
| Reports, scheduled jobs, system monitoring | ✅ | ✅ |
| Multi-tenancy, organization and menu/button-level permissions | ✅ | ✅ |
| **Web SCADA editor** (browser-based, multi-device) | 🔒 | ✅ |
| **Visual dashboards** | 🔒 | ✅ |

## Tech stack

| Layer | Choice |
| --- | --- |
| Backend | Java 8, Spring Boot 2.5.15, MyBatis, Druid, Redis, JWT, Netty |
| Database | MySQL 5.7 / 8.0 (auto migration) |
| Messaging | Embedded MQTT broker (TCP 18883 / WebSocket 8083) |
| Frontend | Vue 2.6, Element UI 2.15, ECharts, Vuex, Vue Router |
| Build | Maven, Vue CLI |

## Quick start

Requirements: JDK 8+, Maven 3.6+, MySQL 5.7/8.0, Redis 5.0+, Node.js 14/16.

```bash
# 1. create an empty database
#    CREATE DATABASE `iot_system_db` DEFAULT CHARACTER SET utf8mb4;

# 2. configure datasource & redis in
#    iot-admin/src/main/resources/application-dev.yml

# 3. build and run the server (default port 9191)
mvn -DskipTests clean package
sh bin/start.sh            # prod profile: sh bin/start.sh prod
                           # Windows: bin\run.bat

# 4. run the console (dev server on port 80)
cd iot-ui && npm install && npm run dev
```

The first start executes `db/migration/master` automatically: schema plus seed data (menus, dictionaries, roles, admin user, root organization). Default account **admin / admin123** — change it and `token.secret` before going live.

For production, run `npm run build:prod` and serve `iot-ui/dist` with nginx, proxying `/prod-api` to port 9191. See the Chinese README for a ready-to-use nginx snippet and a troubleshooting list.

## MQTT topics

Topics are addressed by namespace, organization and device:

```
{namespace}/{orgNo}/{deviceNo}/{up|down|push}/{channel}
```

| Direction | Topic | Purpose |
| --- | --- | --- |
| device → platform | `…/up/status` | online / offline, QoS 1 |
| device → platform | `…/up/data` | variable values as key-value pairs |
| platform → device | `…/down/set` | write variables (device subscribes) |
| platform → device | `…/down/get` | read variables (device subscribes) |
| platform → browser | `…/push/realtime` | normalized latest values |
| platform → browser | `…/push/alarm` | alarm edge events |

Default namespace is `nexushub`; the device detail page in the console generates copy-ready topics for the current device.

## Commercial modules

Not included in this repository, available under commercial license:

- **Web SCADA editor** — browser-based, no client installation; drag-and-drop canvas, component and image libraries, variable binding and animation, PC and mobile pages from a single source, exportable runtime pages and share links
- **Visual dashboards** — dashboard design, data source orchestration, publishing and sharing

Contact: **2955730886@qq.com** (WeChat QR code in the Chinese README).

## License

Own code is licensed under **AGPL-3.0** (see [LICENSE](LICENSE)); parts derived from [RuoYi-Vue](https://gitee.com/y_project/RuoYi-Vue) keep their MIT notice (see [LICENSE-RuoYi](LICENSE-RuoYi)). Commercial licensing is available separately.
