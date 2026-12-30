#!/usr/bin/env python3
# -*- coding: utf-8 -*-
import json
from pathlib import Path

NS, P, D = 'nexushub', 'P001', 'DEV001'

def mqtt_zh():
    PP, DP = '{产品编号}', '{设备编号}'

    def topic(suffix):
        return f'{NS}/{PP}/{DP}/{suffix}'

    return {
        'intro': {
            'title': 'Topic 命名规则',
            'content': '设备与平台通过 MQTT 通信。Topic 由五段组成，平台从路径解析产品编号与设备编号，报文体内无需重复携带身份信息。',
            'format': f'统一格式：{NS} / {{产品编号}} / {{设备编号}} / {{方向}} / {{类型}}',
            'formatTitle': '各段说明',
            'points': [
                f'固定前缀（namespace）：当前为 {NS}，由环境配置决定。',
                '产品编号：创建产品时分配，用于区分不同产品类型。',
                '设备编号：创建设备时分配，作为设备唯一路由标识。',
                '方向：up 表示设备上报，down 表示平台下发，push 表示平台推送给 Web/组态（设备无需订阅）。',
                '类型：status（上下线）、data（属性）、set（属性下发）、get（主动采集）、realtime（实时快照推送）。',
            ],
            'identityTitle': '身份与校验',
            'identity': '平台从 Topic 解析产品编号与设备编号。请勿在 JSON 中重复携带产品/设备编号。',
            'exampleTitle': '占位符说明',
            'productLabel': '产品编号', 'productExample': PP,
            'deviceLabel': '设备编号', 'deviceExample': DP,
            'exampleNote': f'下文 Topic 使用 {PP}、{DP} 占位符，对接时请替换为实际编号。',
        },
        'topicTable': {'name': '功能', 'topic': 'Topic 路径', 'retain': 'Retain', 'desc': '说明', 'fields': '报文要点'},
        'up': {
            'title': '设备上行（设备发布 · 平台订阅）',
            'content': '设备连接 Broker 后，通过以下 Topic 上报状态与变量数据。',
            'rows': [
                {'name': '状态上报', 'topic': topic('up/status'), 'retain': '关闭', 'retainOn': False,
                 'desc': '连接成功后发布 online，断开前发布 offline。',
                 'fields': '{"event":"online|offline","reason":"可选"}'},
                {'name': '属性上报', 'topic': topic('up/data'), 'retain': '关闭', 'retainOn': False,
                 'desc': 'JSON 键名必须与变量模板「变量标识符」完全一致。',
                 'fields': '{"ambient_temperature":26.6,"power_switch":true}'},
            ],
        },
        'down': {
            'title': '平台下行（平台发布 · 设备订阅）',
            'content': '设备需订阅以下 Topic。页面「下发」「主动采集」由平台发布到对应 Topic。',
            'rows': [
                {'name': '属性下发', 'topic': topic('down/set'), 'retain': '关闭', 'retainOn': False,
                 'desc': '平台写入控制值；仅直采且读写的变量。',
                 'fields': '{"变量标识符":"目标值"}'},
                {'name': '主动采集', 'topic': topic('down/get'), 'retain': '关闭', 'retainOn': False,
                 'desc': '平台请求立即读取直采变量，设备经 up/data 回传。',
                 'fields': '{"id":"变量标识符"}'},
            ],
        },
        'push': {
            'title': '平台推送（平台发布 · Web/组态订阅）',
            'content': '平台存储后向 push 频道发布，供浏览器与组态刷新；现场设备无需订阅。',
            'note': 'Web 端通过 WebSocket 订阅 push 主题；组态运行态亦依赖此机制。',
            'rows': [
                {'name': '实时变量推送', 'topic': topic('push/realtime'), 'retain': '开启', 'retainOn': True,
                 'desc': '变量写入后推送最新快照。', 'fields': '变量值数组'},
                {'name': '在线状态推送', 'topic': topic('push/status'), 'retain': '关闭', 'retainOn': False,
                 'desc': '上/下线后推送给 Web。', 'fields': 'onlineStatus 等'},
            ],
        },
        'rules': {
            'title': '规范与约束',
            'retainTitle': 'Retain 建议',
            'retainIntro': '设备侧 up/down 通常不用 Retain；push/realtime 由平台开启 Retain 保留最新快照。',
            'retainTable': {'path': 'Topic', 'status': 'Retain', 'desc': '说明'},
            'retainRows': [
                {'path': 'up/status、up/data', 'status': '关闭', 'retainOn': False, 'desc': '事件/周期上报'},
                {'path': 'down/set、down/get', 'status': '关闭', 'retainOn': False, 'desc': '指令不应 Retain'},
                {'path': 'push/realtime', 'status': '开启', 'retainOn': True, 'desc': 'Web/组态最新快照'},
            ],
            'wildcardTitle': '通配订阅（调试）',
            'wildcardIntro': f'后端订阅 {NS}/+/+/up/# 接收所有上行。',
            'wildcardTable': {'scene': '场景', 'topic': '订阅主题'},
            'wildcardRows': [
                {'scene': '某产品下所有设备上行', 'topic': f'{NS}/{PP}/+/up/#'},
                {'scene': '单台设备全部 Topic', 'topic': f'{NS}/{PP}/{DP}/#'},
            ],
            'constraintTitle': '强制约束',
            'constraints': [
                '变量标识符以字母开头，仅含字母、数字、下划线；与 MQTT JSON 键名一致。',
                '产品/设备编号不要包含斜杠。',
                '未实现 up/alarm、down/cmd、sys/*、cfg/*、ota/*，请勿依赖。',
                '禁用数据服务：仍处理 up/status，忽略 up/data。',
            ],
        },
        'debug': {
            'title': '连接与调试',
            'content': '见设备详情「设备接入」或列表「查看教程」。使用 TLS/SSL 或 WSS，Client ID 建议 device-{设备编号}；当前显示无需认证。',
            'stepsTitle': '建议步骤',
            'steps': [
                '创建产品、变量模板与设备，记录编号。',
                f'mqtts 或 wss 连接，Client ID device-{DP}。',
                f'发布 {topic("up/status")}，{{"event":"online"}}。',
                f'订阅 {topic("down/set")}、{topic("down/get")}。',
                f'发布 {topic("up/data")}，键名为变量标识符。',
                '在变量概况测试下发/采集。',
            ],
            'testTitle': '推荐验证 Topic',
            'testItems': [topic('up/status'), topic('up/data'), topic('down/set'), topic('down/get')],
            'tipTitle': '温馨提示',
            'tip': '开发环境可能使用公共测试 Broker；正式环境请使用设备详情中的专用地址。',
        },
    }


def mqtt_en():
    m = mqtt_zh()
    # reuse structure with English - built separately for clarity
    return {
        'intro': {
            'title': 'Topic Naming Rules',
            'content': 'MQTT topics have five segments. Identity is parsed from the path, not the JSON body.',
            'format': f'Format: {NS} / {{productNo}} / {{deviceNo}} / {{direction}} / {{type}}',
            'formatTitle': 'Segments',
            'points': [
                f'Namespace: {NS}.', 'Product number at creation.', 'Device number at creation.',
                'Direction: up, down, push.', 'Type: status, data, set, get, realtime.',
            ],
            'identityTitle': 'Identity', 'identity': 'Do not duplicate product/device IDs in JSON payloads.',
            'exampleTitle': 'Example IDs', 'productLabel': 'Product No.', 'productExample': P,
            'deviceLabel': 'Device No.', 'deviceExample': D,
            'exampleNote': f'Replace {P}/{D} with your actual numbers.',
        },
        'topicTable': {'name': 'Function', 'topic': 'Topic', 'retain': 'Retain', 'desc': 'Description', 'fields': 'Payload'},
        'up': {
            'title': 'Device Uplink',
            'content': 'Devices publish status and data on these topics.',
            'rows': [
                {'name': 'Status', 'topic': f'{NS}/{P}/{D}/up/status', 'retain': 'Off', 'retainOn': False,
                 'desc': 'Publish online/offline.', 'fields': '{"event":"online|offline"}'},
                {'name': 'Data', 'topic': f'{NS}/{P}/{D}/up/data', 'retain': 'Off', 'retainOn': False,
                 'desc': 'Keys must match template identifiers.', 'fields': 'Flat JSON object'},
            ],
        },
        'down': {
            'title': 'Platform Downlink',
            'content': 'Devices subscribe to receive writes and collect requests.',
            'rows': [
                {'name': 'Write', 'topic': f'{NS}/{P}/{D}/down/set', 'retain': 'Off', 'retainOn': False,
                 'desc': 'Direct RW variables only.', 'fields': '{"id":"value"}'},
                {'name': 'Collect', 'topic': f'{NS}/{P}/{D}/down/get', 'retain': 'Off', 'retainOn': False,
                 'desc': 'Request immediate read.', 'fields': '{"id":"identifier"}'},
            ],
        },
        'push': {
            'title': 'Platform Push',
            'content': 'For Web/SCADA refresh; devices do not subscribe.',
            'note': 'Web UI uses WebSocket to subscribe.',
            'rows': [
                {'name': 'Realtime', 'topic': f'{NS}/{P}/{D}/push/realtime', 'retain': 'On', 'retainOn': True,
                 'desc': 'Variable snapshot.', 'fields': 'Array'},
                {'name': 'Status', 'topic': f'{NS}/{P}/{D}/push/status', 'retain': 'Off', 'retainOn': False,
                 'desc': 'Online status push.', 'fields': 'onlineStatus'},
            ],
        },
        'rules': mqtt_zh()['rules'] | {'title': 'Rules', 'retainTitle': 'Retain', 'retainIntro': 'See table.',
            'constraintTitle': 'Constraints', 'wildcardTitle': 'Wildcards', 'wildcardIntro': 'Debug only.',
            'constraints': [
                'Identifier rules: letter-first.', 'No slashes in IDs.',
                'alarm/cmd/sys/cfg/ota not implemented.', 'Disabled service: status only.',
            ]},
        'debug': {
            'title': 'Debug', 'content': 'See Device Access tab.', 'stepsTitle': 'Steps',
            'steps': ['Create entities.', 'Connect.', 'Publish status.', 'Subscribe down.', 'Publish data.', 'Test UI.'],
            'testTitle': 'Topics', 'testItems': [f'{NS}/{P}/{D}/up/status', f'{NS}/{P}/{D}/up/data'],
            'tipTitle': 'Note', 'tip': 'Use production broker from device details.',
        },
    }

I18N = {
    'zh': {
        'title': 'Nexus 帮助文档',
        'subtitle': '物联数字化运营平台 · 用户操作指南',
        'searchPlaceholder': '搜索文档内容...',
        'tocTitle': '本页目录',
        'breadcrumb': {
            'home': '帮助文档',
        },
        'navGroup': {
            'start': '开始',
            'platform': '平台功能',
            'mqtt': 'MQTT 设备接入',
            'scada': 'SCADA 组态',
            'visual': '可视化大屏',
            'help': '帮助与支持',
        },
        'nav': {
            'overview': '平台概述',
            'workflow': '快速上手流程',
            'template': '变量模板',
            'device': '设备管理',
            'datacenter': '数据中心',
            'mqttIntro': 'Topic 命名规则',
            'mqttUp': '设备上行',
            'mqttDown': '平台下行',
            'mqttPush': '平台推送',
            'mqttRules': '规范与约束',
            'mqttDebug': '连接与调试',
            'scadaHighlight': '功能亮点',
            'quickstart': '编辑器入门',
            'components': '组件与编辑',
            'data': '数据绑定',
            'screenHighlight': '功能亮点',
            'screenAccess': '入口与项目',
            'screenEditor': '设计器入门',
            'screenData': '数据绑定',
            'screenPublish': '发布与预览',
            'guide': '组态搭建指南',
            'faq': '常见问题',
            'bestPractices': '最佳实践',
        },
        'overview': {
            'title': '平台概述',
            'content': 'Nexus 是物联数字化运营平台，覆盖产品归类、变量模板、设备注册、MQTT 接入、数据查看、SCADA 组态与可视化大屏。建议从概览页「数据接入流程」按步骤完成首次接入。',
            'highlights': [
                {
                    'name': '标准化建模',
                    'desc': '产品 + 变量模板 + 设备绑定，同规格设备共用一套变量。',
                },
                {
                    'name': 'MQTT 接入',
                    'desc': 'nexushub 命名空间，TLS/WSS，固定 Topic 规范。',
                },
                {
                    'name': '实时与历史',
                    'desc': '变量概况看实时；数据中心查历史曲线。',
                },
                {
                    'name': 'SCADA 组态',
                    'desc': '平台内组态列表与编辑器，工控图元，适合设备/产线监控画面。',
                },
                {
                    'name': '可视化大屏',
                    'desc': '独立大屏设计器，图表组件丰富，适合运营驾驶舱与展厅展示。',
                },
            ],
        },
        'workflow': {
            'title': '快速上手流程',
            'content': '与平台「概览」页一致：',
            'steps': [
                {
                    'title': '创建产品',
                    'content': '设备管理 → 产品管理。系统分配产品编号（用于 Topic）。',
                },
                {
                    'title': '配置变量模板',
                    'content': '变量模板 → 模板配置：定义变量标识符、类型、存储与读写。',
                },
                {
                    'title': '添加设备',
                    'content': '设备列表 → 新增：选择组织、产品、变量模板，获得设备编号。',
                },
                {
                    'title': '完成设备接入',
                    'content': '设备详情「设备接入」或列表「查看教程」。',
                },
                {
                    'title': '查看与应用数据',
                    'content': '变量概况 / 历史数据 / SCADA 组态 / 可视化大屏。',
                },
            ],
        },
        'template': {
            'title': '变量模板',
            'content': '统一管理设备点位变量；与产品独立，在添加设备时绑定。',
            'points': ['标识符 = MQTT JSON 键名，须以字母开头。', '已绑定设备的模板不可改组织。', '报警/导入/AI 生成开发中。'],
            'varTypes': [
                {
                    'name': '直采变量',
                    'desc': 'MQTT 上报；支持 set/get。',
                },
                {
                    'name': '运算型变量',
                    'desc': '公式计算，只读。',
                },
                {
                    'name': '录入型变量',
                    'desc': '平台手动录入。',
                },
            ],
        },
        'device': {
            'title': '设备管理',
            'content': '设备是现场硬件的数字化实体，归属产品并绑定变量模板。',
            'points': ['启用状态关闭：仍处理上下线，不更新变量数据。', '在线由 up/status 决定。', '详情含接入、日志、变量概况。'],
            'detailTitle': '设备详情 Tab',
            'detailTabs': [
                {
                    'name': '设备信息',
                    'desc': '基础资料与地图。',
                },
                {
                    'name': '设备接入',
                    'desc': '真实编号的 MQTT 参数与示例。',
                },
                {
                    'name': '设备日志',
                    'desc': '上下线记录。',
                },
                {
                    'name': '变量概况',
                    'desc': '实时值、下发、采集、录入。',
                },
                {
                    'name': '组态画面',
                    'desc': '开发中。',
                },
            ],
        },
        'datacenter': {
            'title': '数据中心',
            'content': '实时存储 + 历史分区（约 12 个月）。',
            'items': [
                {
                    'name': '变量概况',
                    'desc': '设备详情实时值，push 刷新。',
                },
                {
                    'name': '历史数据',
                    'desc': '多设备趋势与导出。',
                },
                {
                    'name': '存储策略',
                    'desc': '全部/变化/间隔存储。',
                },
                {
                    'name': '规划中',
                    'desc': '全局实时页、场景规则、OTA 等。',
                },
            ],
        },
        'mqtt': {
            'intro': {
                'title': 'Topic 命名规则',
                'content': '设备与平台通过 MQTT 通信。Topic 由五段组成，平台从路径解析产品编号与设备编号，报文体内无需重复携带身份信息。',
                'format': '统一格式：nexushub / {产品编号} / {设备编号} / {方向} / {类型}',
                'formatTitle': '各段说明',
                'points': ['固定前缀（namespace）：当前为 nexushub，由环境配置决定。', '产品编号：创建产品时分配，用于区分不同产品类型。', '设备编号：创建设备时分配，作为设备唯一路由标识。', '方向：up 表示设备上报，down 表示平台下发，push 表示平台推送给 Web/组态（设备无需订阅）。', '类型：status（上下线）、data（属性）、set（属性下发）、get（主动采集）、realtime（实时快照推送）。'],
                'identityTitle': '身份与校验',
                'identity': '平台从 Topic 解析产品编号与设备编号。请勿在 JSON 中重复携带产品/设备编号。',
                'exampleTitle': '文档示例参数',
                'productLabel': '产品编号',
                'productExample': 'P001',
                'deviceLabel': '设备编号',
                'deviceExample': 'DEV001',
                'exampleNote': '下文 Topic 均基于 nexushub/P001/DEV001/... 编写，对接时请替换为实际编号。',
            },
            'topicTable': {
                'name': '功能',
                'topic': 'Topic 路径',
                'retain': 'Retain',
                'desc': '说明',
                'fields': '报文要点',
            },
            'up': {
                'title': '设备上行（设备发布 · 平台订阅）',
                'content': '设备连接 Broker 后，通过以下 Topic 上报状态与变量数据。',
                'rows': [
                    {
                        'name': '状态上报',
                        'topic': 'nexushub/P001/DEV001/up/status',
                        'retain': '关闭',
                        'retainOn': False,
                        'desc': '连接成功后发布 online，断开前发布 offline。',
                        'fields': '{"event":"online|offline","reason":"可选"}',
                    },
                    {
                        'name': '属性上报',
                        'topic': 'nexushub/P001/DEV001/up/data',
                        'retain': '关闭',
                        'retainOn': False,
                        'desc': 'JSON 键名必须与变量模板「变量标识符」完全一致。',
                        'fields': '{"ambient_temperature":26.6,"power_switch":true}',
                    },
                ],
            },
            'down': {
                'title': '平台下行（平台发布 · 设备订阅）',
                'content': '设备需订阅以下 Topic。页面「下发」「主动采集」经 REST 触发，由平台发布到对应 Topic。',
                'rows': [
                    {
                        'name': '属性下发',
                        'topic': 'nexushub/P001/DEV001/down/set',
                        'retain': '关闭',
                        'retainOn': False,
                        'desc': '平台写入控制值；仅直采且读写的变量。',
                        'fields': '{"变量标识符":"目标值"}',
                    },
                    {
                        'name': '主动采集',
                        'topic': 'nexushub/P001/DEV001/down/get',
                        'retain': '关闭',
                        'retainOn': False,
                        'desc': '平台请求立即读取直采变量，设备经 up/data 回传。',
                        'fields': '{"id":"变量标识符"}',
                    },
                ],
            },
            'push': {
                'title': '平台推送（平台发布 · Web/组态订阅）',
                'content': '平台存储后向 push 频道发布，供浏览器与组态刷新；现场设备无需订阅。',
                'note': 'Web 端通过 WebSocket 订阅 push 主题；组态运行态亦依赖此机制。',
                'rows': [
                    {
                        'name': '实时变量推送',
                        'topic': 'nexushub/P001/DEV001/push/realtime',
                        'retain': '开启',
                        'retainOn': True,
                        'desc': '变量写入后推送最新快照。',
                        'fields': '变量值数组',
                    },
                    {
                        'name': '在线状态推送',
                        'topic': 'nexushub/P001/DEV001/push/status',
                        'retain': '关闭',
                        'retainOn': False,
                        'desc': '上/下线后推送给 Web。',
                        'fields': 'onlineStatus 等',
                    },
                ],
            },
            'rules': {
                'title': '规范与约束',
                'retainTitle': 'Retain 建议',
                'retainIntro': '设备侧 up/down 通常不用 Retain；push/realtime 由平台开启 Retain 保留最新快照。',
                'retainTable': {
                    'path': 'Topic',
                    'status': 'Retain',
                    'desc': '说明',
                },
                'retainRows': [
                    {
                        'path': 'up/status、up/data',
                        'status': '关闭',
                        'retainOn': False,
                        'desc': '事件/周期上报',
                    },
                    {
                        'path': 'down/set、down/get',
                        'status': '关闭',
                        'retainOn': False,
                        'desc': '指令不应 Retain',
                    },
                    {
                        'path': 'push/realtime',
                        'status': '开启',
                        'retainOn': True,
                        'desc': 'Web/组态最新快照',
                    },
                ],
                'wildcardTitle': '通配订阅（调试）',
                'wildcardIntro': '后端订阅 nexushub/+/+/up/# 接收所有上行。',
                'wildcardTable': {
                    'scene': '场景',
                    'topic': '订阅主题',
                },
                'wildcardRows': [
                    {
                        'scene': '某产品下所有设备上行',
                        'topic': 'nexushub/P001/+/up/#',
                    },
                    {
                        'scene': '单台设备全部 Topic',
                        'topic': 'nexushub/P001/DEV001/#',
                    },
                ],
                'constraintTitle': '强制约束',
                'constraints': ['变量标识符以字母开头，仅含字母、数字、下划线；与 MQTT JSON 键名一致。', '产品/设备编号不要包含斜杠。', '未实现 up/alarm、down/cmd、sys/*、cfg/*、ota/*，请勿依赖。', '禁用数据服务：仍处理 up/status，忽略 up/data。'],
            },
            'debug': {
                'title': '连接与调试',
                'content': '见设备详情「设备接入」或列表「查看教程」。使用 TLS/SSL 或 WSS，Client ID 建议 device-{设备编号}；当前显示无需认证。',
                'stepsTitle': '建议步骤',
                'steps': ['创建产品、变量模板与设备，记录编号。', 'mqtts 或 wss 连接，Client ID device-DEV001。', '发布 nexushub/P001/DEV001/up/status，{"event":"online"}。', '订阅 down/set、down/get。', '发布 nexushub/P001/DEV001/up/data，键名为变量标识符。', '在变量概况测试下发/采集。'],
                'testTitle': '推荐验证 Topic',
                'testItems': ['nexushub/P001/DEV001/up/status', 'nexushub/P001/DEV001/up/data', 'nexushub/P001/DEV001/down/set', 'nexushub/P001/DEV001/down/get'],
                'tipTitle': '温馨提示',
                'tip': '开发环境可能使用公共测试 Broker；正式环境请使用设备详情中的专用地址。',
            },
        },
        'scada': {
            'highlight': {
                'title': 'SCADA 组态',
                'content': '平台内置的组态编辑器，通过拖拽元件快速搭建设备监控与控制画面，适合产线、机房、站点等工控场景。菜单进入「SCADA 组态」→ 组态列表 →「设计」即可打开编辑器。',
            },
        },
        'visual': {
            'highlight': {
                'title': '可视化大屏',
                'content': '面向运营驾驶舱、指挥调度中心与展厅的全屏数据可视化。独立大屏设计器，内置丰富的 VChart 图表与装饰组件，支持多项目管理、预览发布与全屏投屏展示。',
                'compareTitle': '与 SCADA 组态的区别',
                'compare': [
                    {
                        'name': 'SCADA 组态',
                        'desc': '嵌入平台内使用；侧重工控元件与控制；PC/移动端多页面；适合设备现场监控。',
                    },
                    {
                        'name': '可视化大屏',
                        'desc': '菜单新窗口打开；侧重图表与视觉呈现；固定画布分辨率；适合驾驶舱与展示大屏。',
                    },
                ],
            },
            'access': {
                'title': '入口与项目管理',
                'content': '点击侧边栏「可视化大屏」，将在新标签页打开大屏设计器（自动携带当前登录身份）。',
                'points': ['我的项目：新建、编辑、删除大屏项目，卡片式管理全部作品。', '我的模板 / 模板市场：从模板快速创建，减少从零设计的时间。', '每个项目可进入设计、预览，以及发布或取消发布。', '已发布项目可获取预览链接，用于大屏终端或浏览器全屏展示。'],
            },
            'editor': {
                'title': '设计器界面',
                'intro': '大屏设计器采用深色专业界面：左侧浏览并搜索组件，中间为带标尺的画布，右侧配置页面属性；顶部可预览与发布，底部显示保存状态与缩放比例。',
                'figureAlt': '可视化大屏编辑器界面',
                'figureCaption': '大屏编辑器：左侧 VChart 图表等组件，中间画布，右侧页面配置（分辨率、背景、适配方式）',
                'concept': {
                    'title': '界面分区',
                    'list': [
                        {
                            'name': '左侧组件栏',
                            'desc': '顶部可搜索组件；分类包括图表（VChart 柱/折/饼/散点/漏斗/词云等）、信息、列表、小组件、图片、素材与图层。',
                        },
                        {
                            'name': '中间画布',
                            'desc': '按设定分辨率排版，带标尺与网格；可缩放比例查看整体效果（如 58%、100%）。',
                        },
                        {
                            'name': '右侧页面配置',
                            'desc': '设置画布宽度与高度、上传背景图或背景色、选择适配方式，以及是否启用滤镜。',
                        },
                        {
                            'name': '顶部与底部栏',
                            'desc': '顶部：撤销/重做、预览、发布；底部：自动保存状态、历史记录、缩放与锁定。',
                        },
                    ],
                },
                'pageSettings': {
                    'title': '页面配置要点',
                    'items': ['分辨率：默认 1920×1080，请与投屏显示器分辨率一致。', '背景：支持上传 PNG/JPG/GIF 背景图，或设置纯色/透明背景。', '适配方式：四种缩放策略，保证在不同尺寸屏幕上尽量完整显示。', '滤镜：可按需开启全局滤镜效果，统一视觉风格。'],
                },
            },
            'data': {
                'title': '数据绑定',
                'content': '大屏图表与平台设备数据打通，在组件「数据」面板里选择数据来源即可，无需了解底层通信细节。',
                'sources': [
                    {
                        'name': '实时数值',
                        'desc': '文本、仪表盘、数字翻牌等组件，绑定单个或多个设备变量的当前值。',
                    },
                    {
                        'name': '列表与轮播',
                        'desc': '表格、轮播榜等组件，展示多台设备或一组变量的实时列表。',
                    },
                    {
                        'name': '地图分布',
                        'desc': '地图类组件，按设备位置展示分布与状态。',
                    },
                    {
                        'name': '统计汇总',
                        'desc': '柱状图、折线图等，展示按时间或维度汇总后的统计数据。',
                    },
                ],
                'steps': ['选中画布上的组件', '右侧打开「数据」配置', '选择数据来源类型，并指定设备、变量或统计范围', '设置自动刷新间隔，预览确认数值更新'],
                'note': '请确保相关设备已接入平台、数据服务已启用，且变量模板中已定义对应点位。',
            },
            'publish': {
                'title': '发布与预览',
                'content': '设计完成后会自动保存；确认效果无误后点击发布，即可生成可供分享的预览链接。',
                'steps': [
                    {
                        'title': '保存',
                        'content': '编辑器内点击保存，将当前画布与配置写入项目。',
                    },
                    {
                        'title': '预览',
                        'content': '编辑态预览或项目列表「预览」，新窗口全屏查看效果。',
                    },
                    {
                        'title': '发布',
                        'content': '项目列表或编辑器发布；state=0 为已发布，可对外分享预览 URL。',
                    },
                    {
                        'title': '投屏',
                        'content': '浏览器全屏（F11）或大屏终端打开预览链接，建议按画布分辨率设计。',
                    },
                ],
            },
        },
        'quickstart': {
            'title': '编辑器界面',
            'intro': '组态编辑器采用经典三栏布局：左侧管理页面与元件，中间为带网格和标尺的画布，右侧配置页面与图层属性。顶部工具栏提供常用编辑操作。',
            'figureAlt': 'SCADA 组态编辑器界面',
            'figureCaption': '组态编辑器：左侧页面管理与元件库，中间画布，右侧基本设置与图层结构',
            'concept': {
                'title': '界面分区',
                'list': [
                    {
                        'name': '左侧面板',
                        'desc': '「页面管理」维护 PC 端/移动端页面；「元件库」提供可拖拽图元；「SVG 元件」可上传自定义 SVG；「图库」管理图片素材。',
                    },
                    {
                        'name': '中间画布',
                        'desc': '网格化编辑区，顶部和左侧带像素标尺，便于对齐与精确定位。',
                    },
                    {
                        'name': '右侧属性',
                        'desc': '「基本设置」配置整页属性；「图层结构」查看与管理元件叠放顺序。',
                    },
                    {
                        'name': '顶部工具栏',
                        'desc': '剪切、撤销/重做、删除、图层上下移动、缩放、全屏、锁定、保存与预览等。',
                    },
                ],
            },
            'toolbar': {
                'title': '常用操作',
                'items': ['撤销 / 重做 / 删除：编辑过程中随时回退或清除选中元件。', '图层顺序：将元件置于顶层或底层，避免遮挡。', '缩放与全屏：底部或顶部可调节画布显示比例，全屏获得更大编辑视野。', '锁定：一键锁定全部元件，防止误拖；保存后可通过预览查看运行效果。'],
            },
        },
        'modules': {
            'components': {
                'title': '元件库',
                'content': '左侧「元件库」按类别收纳图元，拖入画布即可使用；「SVG 元件」分类支持上传与管理自定义 SVG 文件；图片素材可切换到「图库」标签。',
                'details': [
                    {
                        'name': '基本元件',
                        'desc': '文本、链接、日历、矩形、圆形等基础图形与标注。',
                    },
                    {
                        'name': '控制元件',
                        'desc': '开关、按钮、滑块、输入框、指示灯，以及图片/视频占位。',
                    },
                    {
                        'name': '图表元件',
                        'desc': '折线图、柱状图、面积图、仪表盘、饼图等数据展示组件。',
                    },
                    {
                        'name': 'SVG 元件',
                        'desc': '支持上传自定义 SVG 文件，可在分类内管理已上传资源，拖入画布后还可调整颜色与绑定数据。',
                    },
                ],
            },
            'editor': {
                'title': '页面与画布设置',
                'content': '右侧「基本设置」用于配置当前页面的尺寸、背景与辅助显示；同一面板可切换「图层结构」管理所有元件。',
                'features': ['页面管理：支持 PC 端与移动端多页面，总览页与详情页可分开设计。', '页面尺寸：下拉选择常用分辨率（如 1920×1080），与现场屏幕保持一致。', '背景设置：可上传背景图，或分别设置画布背景色与页面背景色。', '辅助显示：可开关辅助线、对齐线与标尺，提升排版效率。', '页面密码：发布后可设置访问密码，限制查看权限。'],
            },
            'data': {
                'title': '数据绑定',
                'content': '选中画布上的元件，在右侧属性面板绑定设备与变量，数值会随平台上报自动更新；控制类元件可绑定可写变量，实现远程开关、调节等操作。',
                'steps': ['从元件库拖入图表、文本或控制元件到画布。', '选中元件，在属性面板选择要绑定的设备与变量。', '调整显示样式、单位与小数位数等展示效果。', '点击预览，确认数据刷新与控制是否正常。'],
            },
        },
        'guide': {
            'title': '搭建监控画面',
            'steps': [
                {
                    'title': '新建组态',
                    'content': '在「SCADA 组态」列表点击新增，填写名称并选择 PC 或移动端类型。',
                },
                {
                    'title': '进入设计',
                    'content': '点击「设计」打开编辑器，先在页面管理中规划需要的页面。',
                },
                {
                    'title': '布置元件',
                    'content': '从元件库拖拽图元到画布，利用网格与对齐线排版。',
                },
                {
                    'title': '绑定数据',
                    'content': '为图表与控制元件关联设备变量，配置展示与控制逻辑。',
                },
                {
                    'title': '预览保存',
                    'content': '预览确认无误后保存；需要对外展示时再发布或分享。',
                },
            ],
            'verify': {
                'title': '发布前检查',
                'steps': ['各页面元件数据是否正常刷新', '相关设备在线且已启用数据服务', '控制按钮权限与变量读写属性正确'],
            },
        },
        'faq': {
            'title': '常见问题',
            'items': [
                {
                    'q': '一直离线？',
                    'a': '检查 up/status 与 Broker 参数（见设备接入）。',
                },
                {
                    'q': '有在线无数据？',
                    'a': '检查模板绑定、标识符、启用状态。',
                },
                {
                    'q': '下发无效？',
                    'a': '须直采读写；设备订阅 down/set。',
                },
                {
                    'q': 'Topic 与旧文档不符？',
                    'a': '以 nexushub/{产品编号}/{设备编号}/up|down/... 为准，无 down/cmd。',
                },
                {
                    'q': 'SCADA 与可视化大屏选哪个？',
                    'a': '设备/产线监控选 SCADA；运营驾驶舱、展厅大屏选可视化大屏。两者可并存。',
                },
                {
                    'q': '大屏无数据？',
                    'a': '确认设备在线、已启用数据服务，组件里绑定的设备与变量正确，并检查刷新间隔是否过短。',
                },
            ],
        },
        'bestPractices': {
            'title': '最佳实践',
            'items': [
                {
                    'title': '先模板后设备',
                    'content': '统一变量定义再批量建点。',
                },
                {
                    'title': '标识符规范',
                    'content': '英文蛇形，与点表一致。',
                },
                {
                    'title': '以详情为准',
                    'content': '教程用占位符，对接复制设备接入页配置。',
                },
                {
                    'title': '组态分层',
                    'content': '总览 + 详情页。',
                },
                {
                    'title': '大屏分辨率',
                    'content': '设计前确定投屏分辨率（如 1920×1080），画布尺寸与终端一致，避免拉伸模糊。',
                },
            ],
        },
    },
    'en': {
        'title': 'Nexus Documentation',
        'subtitle': 'IoT Operations Platform',
        'searchPlaceholder': 'Search...',
        'tocTitle': 'On this page',
        'breadcrumb': {
            'home': 'Docs',
        },
        'navGroup': {
            'start': 'Start',
            'platform': 'Platform',
            'mqtt': 'MQTT',
            'scada': 'SCADA',
            'visual': 'Visual Dashboard',
            'help': 'Help',
        },
        'nav': {
            'overview': 'Overview',
            'workflow': 'Quick Start',
            'template': 'Templates',
            'device': 'Devices',
            'datacenter': 'Data',
            'mqttIntro': 'Topics',
            'mqttUp': 'Uplink',
            'mqttDown': 'Downlink',
            'mqttPush': 'Push',
            'mqttRules': 'Rules',
            'mqttDebug': 'Debug',
            'scadaHighlight': 'Highlights',
            'quickstart': 'Editor',
            'components': 'Components',
            'data': 'Binding',
            'screenHighlight': 'Highlights',
            'screenAccess': 'Projects',
            'screenEditor': 'Designer',
            'screenData': 'Data Binding',
            'screenPublish': 'Publish',
            'guide': 'Build SCADA',
            'faq': 'FAQ',
            'bestPractices': 'Practices',
        },
        'overview': {
            'title': 'Overview',
            'content': 'Nexus covers products, templates, devices, MQTT, data, SCADA, and visual dashboards.',
            'highlights': [
                {
                    'name': 'Modeling',
                    'desc': 'Product + template + device.',
                },
                {
                    'name': 'MQTT',
                    'desc': 'nexushub namespace.',
                },
                {
                    'name': 'Data',
                    'desc': 'Realtime and history.',
                },
                {
                    'name': 'SCADA',
                    'desc': 'In-platform HMI screens.',
                },
                {
                    'name': 'Visual Dashboard',
                    'desc': 'Full-screen data cockpit.',
                },
            ],
        },
        'workflow': {
            'title': 'Quick Start',
            'content': 'Same as home page flow:',
            'steps': [
                {
                    'title': 'Product',
                    'content': 'Create product.',
                },
                {
                    'title': 'Template',
                    'content': 'Configure variables.',
                },
                {
                    'title': 'Device',
                    'content': 'Add and bind template.',
                },
                {
                    'title': 'Access',
                    'content': 'MQTT connect.',
                },
                {
                    'title': 'Use data',
                    'content': 'Overview, history, SCADA, visual dashboard.',
                },
            ],
        },
        'template': {
            'title': 'Templates',
            'content': 'Standardize variables.',
            'points': ['Identifier rules.', 'Org lock when bound.', 'Alarms WIP.'],
            'varTypes': [
                {
                    'name': 'Direct',
                    'desc': 'MQTT.',
                },
                {
                    'name': 'Calc',
                    'desc': 'Formula.',
                },
                {
                    'name': 'Input',
                    'desc': 'Manual.',
                },
            ],
        },
        'device': {
            'title': 'Devices',
            'content': 'Digital entities.',
            'points': ['Enable flag.', 'up/status.', 'Detail tabs.'],
            'detailTitle': 'Tabs',
            'detailTabs': [
                {
                    'name': 'Info',
                    'desc': 'Basic.',
                },
                {
                    'name': 'Access',
                    'desc': 'MQTT.',
                },
                {
                    'name': 'Logs',
                    'desc': 'Presence.',
                },
                {
                    'name': 'Variables',
                    'desc': 'Live.',
                },
                {
                    'name': 'SCADA',
                    'desc': 'WIP.',
                },
            ],
        },
        'datacenter': {
            'title': 'Data Center',
            'content': 'Storage.',
            'items': [
                {
                    'name': 'Live',
                    'desc': 'Overview.',
                },
                {
                    'name': 'History',
                    'desc': 'Charts.',
                },
                {
                    'name': 'Storage',
                    'desc': 'Modes.',
                },
                {
                    'name': 'Planned',
                    'desc': 'More.',
                },
            ],
        },
        'mqtt': {
            'intro': {
                'title': 'Topic Naming Rules',
                'content': 'MQTT topics have five segments. Identity is parsed from the path, not the JSON body.',
                'format': 'Format: nexushub / {productNo} / {deviceNo} / {direction} / {type}',
                'formatTitle': 'Segments',
                'points': ['Namespace: nexushub.', 'Product number at creation.', 'Device number at creation.', 'Direction: up, down, push.', 'Type: status, data, set, get, realtime.'],
                'identityTitle': 'Identity',
                'identity': 'Do not duplicate product/device IDs in JSON payloads.',
                'exampleTitle': 'Example IDs',
                'productLabel': 'Product No.',
                'productExample': 'P001',
                'deviceLabel': 'Device No.',
                'deviceExample': 'DEV001',
                'exampleNote': 'Replace P001/DEV001 with your actual numbers.',
            },
            'topicTable': {
                'name': 'Function',
                'topic': 'Topic',
                'retain': 'Retain',
                'desc': 'Description',
                'fields': 'Payload',
            },
            'up': {
                'title': 'Device Uplink',
                'content': 'Devices publish status and data on these topics.',
                'rows': [
                    {
                        'name': 'Status',
                        'topic': 'nexushub/P001/DEV001/up/status',
                        'retain': 'Off',
                        'retainOn': False,
                        'desc': 'Publish online/offline.',
                        'fields': '{"event":"online|offline"}',
                    },
                    {
                        'name': 'Data',
                        'topic': 'nexushub/P001/DEV001/up/data',
                        'retain': 'Off',
                        'retainOn': False,
                        'desc': 'Keys must match template identifiers.',
                        'fields': 'Flat JSON object',
                    },
                ],
            },
            'down': {
                'title': 'Platform Downlink',
                'content': 'Devices subscribe to receive writes and collect requests.',
                'rows': [
                    {
                        'name': 'Write',
                        'topic': 'nexushub/P001/DEV001/down/set',
                        'retain': 'Off',
                        'retainOn': False,
                        'desc': 'Direct RW variables only.',
                        'fields': '{"id":"value"}',
                    },
                    {
                        'name': 'Collect',
                        'topic': 'nexushub/P001/DEV001/down/get',
                        'retain': 'Off',
                        'retainOn': False,
                        'desc': 'Request immediate read.',
                        'fields': '{"id":"identifier"}',
                    },
                ],
            },
            'push': {
                'title': 'Platform Push',
                'content': 'For Web/SCADA refresh; devices do not subscribe.',
                'note': 'Web UI uses WebSocket to subscribe.',
                'rows': [
                    {
                        'name': 'Realtime',
                        'topic': 'nexushub/P001/DEV001/push/realtime',
                        'retain': 'On',
                        'retainOn': True,
                        'desc': 'Variable snapshot.',
                        'fields': 'Array',
                    },
                    {
                        'name': 'Status',
                        'topic': 'nexushub/P001/DEV001/push/status',
                        'retain': 'Off',
                        'retainOn': False,
                        'desc': 'Online status push.',
                        'fields': 'onlineStatus',
                    },
                ],
            },
            'rules': {
                'title': 'Rules',
                'retainTitle': 'Retain',
                'retainIntro': 'See table.',
                'retainTable': {
                    'path': 'Topic',
                    'status': 'Retain',
                    'desc': '说明',
                },
                'retainRows': [
                    {
                        'path': 'up/status、up/data',
                        'status': '关闭',
                        'retainOn': False,
                        'desc': '事件/周期上报',
                    },
                    {
                        'path': 'down/set、down/get',
                        'status': '关闭',
                        'retainOn': False,
                        'desc': '指令不应 Retain',
                    },
                    {
                        'path': 'push/realtime',
                        'status': '开启',
                        'retainOn': True,
                        'desc': 'Web/组态最新快照',
                    },
                ],
                'wildcardTitle': 'Wildcards',
                'wildcardIntro': 'Debug only.',
                'wildcardTable': {
                    'scene': '场景',
                    'topic': '订阅主题',
                },
                'wildcardRows': [
                    {
                        'scene': '某产品下所有设备上行',
                        'topic': 'nexushub/P001/+/up/#',
                    },
                    {
                        'scene': '单台设备全部 Topic',
                        'topic': 'nexushub/P001/DEV001/#',
                    },
                ],
                'constraintTitle': 'Constraints',
                'constraints': ['Identifier rules: letter-first.', 'No slashes in IDs.', 'alarm/cmd/sys/cfg/ota not implemented.', 'Disabled service: status only.'],
            },
            'debug': {
                'title': 'Debug',
                'content': 'See Device Access tab.',
                'stepsTitle': 'Steps',
                'steps': ['Create entities.', 'Connect.', 'Publish status.', 'Subscribe down.', 'Publish data.', 'Test UI.'],
                'testTitle': 'Topics',
                'testItems': ['nexushub/P001/DEV001/up/status', 'nexushub/P001/DEV001/up/data'],
                'tipTitle': 'Note',
                'tip': 'Use production broker from device details.',
            },
        },
        'scada': {
            'highlight': {
                'title': 'SCADA Configuration',
                'content': 'Built-in SCADA editor: drag widgets to build device monitoring and control screens for production lines, machine rooms, and field sites. Open via SCADA list → Design.',
            },
        },
        'visual': {
            'highlight': {
                'title': 'Visual Dashboard',
                'content': 'Full-screen data visualization for command centers and exhibitions. Rich VChart components, project management, preview and publish.',
                'compareTitle': 'SCADA vs Visual Dashboard',
                'compare': [
                    {
                        'name': 'SCADA',
                        'desc': 'Embedded in Nexus; industrial widgets; PC/mobile pages; REST + push binding.',
                    },
                    {
                        'name': 'Visual Dashboard',
                        'desc': 'Separate app (new tab); chart/map/3D widgets; bind devices and variables in the property panel.',
                    },
                ],
            },
            'access': {
                'title': 'Access & Projects',
                'content': 'Open Visual Dashboard from sidebar (sys.screen.url + login token).',
                'points': ['My projects: create, edit, delete.', 'Template market / my templates.', 'Design, preview, publish from project cards.', 'Published projects get shareable preview URLs.'],
            },
            'editor': {
                'title': 'Designer layout',
                'intro': 'Dark-theme designer: components on the left, canvas with rulers in the center, page settings on the right.',
                'figureAlt': 'Visual dashboard editor',
                'figureCaption': 'Dashboard editor: VChart components, canvas, page settings (resolution, background, fit mode)',
                'concept': {
                    'title': 'Areas',
                    'list': [
                        {
                            'name': 'Components',
                            'desc': 'Searchable library: VChart charts, info, lists, widgets, images, assets, layers.',
                        },
                        {
                            'name': 'Canvas',
                            'desc': 'Design at target resolution with rulers and zoom.',
                        },
                        {
                            'name': 'Page settings',
                            'desc': 'Width/height, background, fit mode, filters.',
                        },
                        {
                            'name': 'Bars',
                            'desc': 'Top: preview/publish; bottom: autosave, history, zoom, lock.',
                        },
                    ],
                },
                'pageSettings': {
                    'title': 'Page settings',
                    'items': ['Default 1920×1080 — match your display.', 'Background image or solid color.', 'Four fit modes for different screens.', 'Optional global filter effect.'],
                },
            },
            'data': {
                'title': 'Data Binding',
                'content': 'Connect charts to platform device data in each component Data panel—no low-level setup required.',
                'sources': [
                    {
                        'name': 'Live values',
                        'desc': 'Text, gauges, counters: bind one or more device variables.',
                    },
                    {
                        'name': 'Lists & carousel',
                        'desc': 'Tables and carousels: show live lists across devices or variables.',
                    },
                    {
                        'name': 'Map',
                        'desc': 'Map widgets: show device locations and status.',
                    },
                    {
                        'name': 'Aggregates',
                        'desc': 'Bar/line charts: summarized statistics over time or dimensions.',
                    },
                ],
                'steps': ['Select a component on canvas', 'Open Data in the right panel', 'Choose source type, device, and variables', 'Set refresh interval and preview'],
                'note': 'Devices must be connected, data service enabled, and variables defined in the template.',
            },
            'publish': {
                'title': 'Publish & Preview',
                'content': 'Save project JSON, then publish for external preview links.',
                'steps': [
                    {
                        'title': 'Save',
                        'content': 'Save the canvas and configuration to the project.',
                    },
                    {
                        'title': 'Preview',
                        'content': 'In-editor or project list preview in new window.',
                    },
                    {
                        'title': 'Publish',
                        'content': 'state=0 means published; share preview URL.',
                    },
                    {
                        'title': 'Display',
                        'content': 'Use browser fullscreen; match canvas resolution to display.',
                    },
                ],
            },
        },
        'quickstart': {
            'title': 'Editor Layout',
            'intro': 'Three-column layout: left panel for pages and widgets, center canvas with grid and rulers, right panel for page and layer settings. Top toolbar for common actions.',
            'figureAlt': 'SCADA editor',
            'figureCaption': 'SCADA editor: page management and widget library on the left, canvas in the center, settings on the right',
            'concept': {
                'title': 'Areas',
                'list': [
                    {
                        'name': 'Left panel',
                        'desc': 'Page management (PC/mobile), widget library, custom SVG uploads, and image assets.',
                    },
                    {
                        'name': 'Canvas',
                        'desc': 'Grid workspace with pixel rulers for alignment.',
                    },
                    {
                        'name': 'Right panel',
                        'desc': 'Basic settings and layer structure.',
                    },
                    {
                        'name': 'Toolbar',
                        'desc': 'Cut, undo/redo, delete, layer order, zoom, fullscreen, lock, save, preview.',
                    },
                ],
            },
            'toolbar': {
                'title': 'Common actions',
                'items': ['Undo / redo / delete while editing.', 'Bring widgets to front or back.', 'Zoom and fullscreen for a larger view.', 'Lock all widgets; save and preview when done.'],
            },
        },
        'modules': {
            'components': {
                'title': 'Widget library',
                'content': 'Drag widgets from the library; upload and manage custom SVG files under SVG widgets; use the Images tab for picture assets.',
                'details': [
                    {
                        'name': 'Basic',
                        'desc': 'Text, links, calendar, rectangle, circle.',
                    },
                    {
                        'name': 'Controls',
                        'desc': 'Switch, button, slider, input, indicator, image/video.',
                    },
                    {
                        'name': 'Charts',
                        'desc': 'Line, bar, area, gauge, pie.',
                    },
                    {
                        'name': 'SVG',
                        'desc': 'Upload custom SVG files, manage uploaded assets, and drag onto the canvas with color and data binding.',
                    },
                ],
            },
            'editor': {
                'title': 'Page & canvas settings',
                'content': 'Right panel: page size, background, guides; layer tab for stacking order.',
                'features': ['Multi-page PC and mobile layouts.', 'Resolution presets (e.g. 1920×1080).', 'Background image or colors.', 'Guides, alignment lines, rulers.', 'Optional page password after publish.'],
            },
            'data': {
                'title': 'Data binding',
                'content': 'Select a widget and bind device variables in the property panel; control widgets can write to RW variables.',
                'steps': ['Drag widget to canvas', 'Bind device and variables', 'Adjust display style', 'Preview to verify'],
            },
        },
        'guide': {
            'title': 'Build',
            'steps': [
                {
                    'title': 'Create',
                    'content': 'Add a new SCADA entry in the list.',
                },
                {
                    'title': 'Design',
                    'content': 'Open editor and plan pages.',
                },
                {
                    'title': 'Layout',
                    'content': 'Drag widgets onto the canvas.',
                },
                {
                    'title': 'Bind',
                    'content': 'Link device variables.',
                },
                {
                    'title': 'Preview',
                    'content': 'Save after preview looks correct.',
                },
            ],
            'verify': {
                'title': 'Check',
                'steps': ['Data OK', 'Online', 'Auth'],
            },
        },
        'faq': {
            'title': 'FAQ',
            'items': [
                {
                    'q': 'Offline?',
                    'a': 'Check up/status.',
                },
                {
                    'q': 'No data?',
                    'a': 'Template/identifier.',
                },
                {
                    'q': 'Write fail?',
                    'a': 'RW direct only.',
                },
                {
                    'q': 'Old topics?',
                    'a': 'Use nexushub/.../set not cmd.',
                },
                {
                    'q': 'SCADA or dashboard?',
                    'a': 'SCADA for device HMI; visual dashboard for cockpit/exhibition.',
                },
                {
                    'q': 'No dashboard data?',
                    'a': 'Check device online, data service enabled, and component bindings.',
                },
            ],
        },
        'bestPractices': {
            'title': 'Tips',
            'items': [
                {
                    'title': 'Template first',
                    'content': 'Standardize.',
                },
                {
                    'title': 'Naming',
                    'content': 'snake_case.',
                },
                {
                    'title': 'Device tab',
                    'content': 'Copy real config.',
                },
                {
                    'title': 'Layers',
                    'content': 'Overview+detail.',
                },
                {
                    'title': 'Canvas size',
                    'content': 'Match target display resolution (e.g. 1920x1080).',
                },
            ],
        },
    },
}
I18N['zh']['mqtt'] = mqtt_zh()

if __name__ == '__main__':
    out = Path(__file__).resolve().parent / 'help-i18n.json'
    out.write_text(json.dumps(I18N, ensure_ascii=False, indent=2), encoding='utf-8')
    print('Wrote', out)
