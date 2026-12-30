#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""Patch public/help.html to align with current Nexus IoT architecture."""

import re
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
HELP = ROOT / 'public' / 'help.html'

PLATFORM_SECTIONS = r'''
                        <section id="workflow" class="doc-section" data-nav="workflow">
                            <span class="doc-section-label">{{ t('navGroup.platform') }}</span>
                            <h2>{{ t('workflow.title') }}</h2>
                            <p class="doc-lead">{{ t('workflow.content') }}</p>
                            <div class="doc-steps">
                                <div class="doc-step" v-for="(step, index) in t('workflow.steps')" :key="index">
                                    <div class="doc-step-num">{{ index + 1 }}</div>
                                    <div class="doc-step-body">
                                        <div class="doc-step-title">{{ step.title }}</div>
                                        <div class="doc-step-desc">{{ step.content }}</div>
                                    </div>
                                </div>
                            </div>
                        </section>

                        <section id="template" class="doc-section" data-nav="template">
                            <h2>{{ t('template.title') }}</h2>
                            <p>{{ t('template.content') }}</p>
                            <ul class="doc-list">
                                <li v-for="item in t('template.points')" :key="item">{{ item }}</li>
                            </ul>
                            <div class="doc-grid">
                                <div class="doc-card" v-for="item in t('template.varTypes')" :key="item.name">
                                    <span class="doc-card-title">{{ item.name }}</span>
                                    <span class="doc-card-desc">{{ item.desc }}</span>
                                </div>
                            </div>
                        </section>

                        <section id="device" class="doc-section" data-nav="device">
                            <h2>{{ t('device.title') }}</h2>
                            <p>{{ t('device.content') }}</p>
                            <ul class="doc-list">
                                <li v-for="item in t('device.points')" :key="item">{{ item }}</li>
                            </ul>
                            <h3 id="device-detail-tabs">{{ t('device.detailTitle') }}</h3>
                            <div class="doc-grid">
                                <div class="doc-card" v-for="item in t('device.detailTabs')" :key="item.name">
                                    <span class="doc-card-title">{{ item.name }}</span>
                                    <span class="doc-card-desc">{{ item.desc }}</span>
                                </div>
                            </div>
                        </section>

                        <section id="datacenter" class="doc-section" data-nav="datacenter">
                            <h2>{{ t('datacenter.title') }}</h2>
                            <p>{{ t('datacenter.content') }}</p>
                            <div class="doc-grid">
                                <div class="doc-card" v-for="item in t('datacenter.items')" :key="item.name">
                                    <span class="doc-card-title">{{ item.name }}</span>
                                    <span class="doc-card-desc">{{ item.desc }}</span>
                                </div>
                            </div>
                        </section>
'''

SCADA_SECTIONS = r'''                        <section id="scada" class="doc-section" data-nav="scada">
                            <span class="doc-section-label">{{ t('navGroup.scada') }}</span>
                            <h2>{{ t('scada.highlight.title') }}</h2>
                            <div class="doc-callout doc-callout--highlight">
                                <p>{{ t('scada.highlight.content') }}</p>
                            </div>
                        </section>

                        <section id="quickstart" class="doc-section" data-nav="quickstart">
                            <h2>{{ t('quickstart.title') }}</h2>
                            <p>{{ t('quickstart.intro') }}</p>
                            <div class="doc-figure">
                                <img :alt="t('quickstart.figureAlt')" src="./images/scada-editor.png">
                                <p class="doc-figure-caption">{{ t('quickstart.figureCaption') }}</p>
                            </div>
                            <h3 id="quickstart-concept">{{ t('quickstart.concept.title') }}</h3>
                            <div class="doc-grid">
                                <div class="doc-card" v-for="concept in t('quickstart.concept.list')" :key="concept.name">
                                    <span class="doc-card-title">{{ concept.name }}</span>
                                    <span class="doc-card-desc">{{ concept.desc }}</span>
                                </div>
                            </div>
                            <h3 id="quickstart-toolbar">{{ t('quickstart.toolbar.title') }}</h3>
                            <ul class="doc-list">
                                <li v-for="item in t('quickstart.toolbar.items')" :key="item">{{ item }}</li>
                            </ul>
                        </section>

                        <section id="components" class="doc-section" data-nav="components">
                            <h2>{{ t('modules.components.title') }}</h2>
                            <p>{{ t('modules.components.content') }}</p>
                            <div class="doc-grid">
                                <div class="doc-card" v-for="item in t('modules.components.details')" :key="item.name">
                                    <span class="doc-card-title">{{ item.name }}</span>
                                    <span class="doc-card-desc">{{ item.desc }}</span>
                                </div>
                            </div>
                            <h3 id="editor-features">{{ t('modules.editor.title') }}</h3>
                            <p>{{ t('modules.editor.content') }}</p>
                            <ul class="doc-list">
                                <li v-for="item in t('modules.editor.features')" :key="item">{{ item }}</li>
                            </ul>
                        </section>

                        <section id="scada-bind" class="doc-section" data-nav="scada-bind">
                            <h2>{{ t('modules.data.title') }}</h2>
                            <p>{{ t('modules.data.content') }}</p>
                            <ol class="doc-list">
                                <li v-for="step in t('modules.data.steps')" :key="step">{{ step }}</li>
                            </ol>
                        </section>
'''

VISUAL_SECTIONS = r'''                        <section id="screen" class="doc-section" data-nav="screen">
                            <span class="doc-section-label">{{ t('navGroup.visual') }}</span>
                            <h2>{{ t('visual.highlight.title') }}</h2>
                            <div class="doc-callout doc-callout--highlight">
                                <p>{{ t('visual.highlight.content') }}</p>
                            </div>
                            <h3 id="screen-compare">{{ t('visual.highlight.compareTitle') }}</h3>
                            <div class="doc-grid">
                                <div class="doc-card" v-for="item in t('visual.highlight.compare')" :key="item.name">
                                    <span class="doc-card-title">{{ item.name }}</span>
                                    <span class="doc-card-desc">{{ item.desc }}</span>
                                </div>
                            </div>
                        </section>

                        <section id="screen-access" class="doc-section" data-nav="screen-access">
                            <h2>{{ t('visual.access.title') }}</h2>
                            <p>{{ t('visual.access.content') }}</p>
                            <ul class="doc-list">
                                <li v-for="item in t('visual.access.points')" :key="item">{{ item }}</li>
                            </ul>
                        </section>

                        <section id="screen-editor" class="doc-section" data-nav="screen-editor">
                            <h2>{{ t('visual.editor.title') }}</h2>
                            <p>{{ t('visual.editor.intro') }}</p>
                            <div class="doc-figure">
                                <img :alt="t('visual.editor.figureAlt')" src="./images/visual-screen-editor.png">
                                <p class="doc-figure-caption">{{ t('visual.editor.figureCaption') }}</p>
                            </div>
                            <h3 id="screen-editor-layout">{{ t('visual.editor.concept.title') }}</h3>
                            <div class="doc-grid">
                                <div class="doc-card" v-for="concept in t('visual.editor.concept.list')" :key="concept.name">
                                    <span class="doc-card-title">{{ concept.name }}</span>
                                    <span class="doc-card-desc">{{ concept.desc }}</span>
                                </div>
                            </div>
                            <h3 id="screen-page-settings">{{ t('visual.editor.pageSettings.title') }}</h3>
                            <ul class="doc-list">
                                <li v-for="item in t('visual.editor.pageSettings.items')" :key="item">{{ item }}</li>
                            </ul>
                        </section>

                        <section id="screen-data" class="doc-section" data-nav="screen-data">
                            <h2>{{ t('visual.data.title') }}</h2>
                            <p>{{ t('visual.data.content') }}</p>
                            <div class="doc-grid">
                                <div class="doc-card" v-for="item in t('visual.data.sources')" :key="item.name">
                                    <span class="doc-card-title">{{ item.name }}</span>
                                    <span class="doc-card-desc">{{ item.desc }}</span>
                                </div>
                            </div>
                            <ol class="doc-list">
                                <li v-for="step in t('visual.data.steps')" :key="step">{{ step }}</li>
                            </ol>
                            <div class="doc-callout doc-callout--info">
                                <p>{{ t('visual.data.note') }}</p>
                            </div>
                        </section>

                        <section id="screen-publish" class="doc-section" data-nav="screen-publish">
                            <h2>{{ t('visual.publish.title') }}</h2>
                            <p>{{ t('visual.publish.content') }}</p>
                            <div class="doc-steps">
                                <div class="doc-step" v-for="(step, index) in t('visual.publish.steps')" :key="index">
                                    <div class="doc-step-num">{{ index + 1 }}</div>
                                    <div class="doc-step-body">
                                        <div class="doc-step-title">{{ step.title }}</div>
                                        <div class="doc-step-desc">{{ step.content }}</div>
                                    </div>
                                </div>
                            </div>
                        </section>
'''

MQTT_PUSH_SECTION = r'''
                        <section id="mqtt-push" class="doc-section" data-nav="mqtt-push">
                            <h2>{{ t('mqtt.push.title') }}</h2>
                            <p>{{ t('mqtt.push.content') }}</p>
                            <div class="doc-callout doc-callout--info">
                                <p>{{ t('mqtt.push.note') }}</p>
                            </div>
                            <div class="doc-table-wrap">
                            <table class="doc-table doc-table--topic doc-table--responsive">
                                <thead>
                                    <tr>
                                        <th>{{ t('mqtt.topicTable.name') }}</th>
                                        <th>{{ t('mqtt.topicTable.topic') }}</th>
                                        <th>{{ t('mqtt.topicTable.retain') }}</th>
                                        <th>{{ t('mqtt.topicTable.desc') }}</th>
                                        <th>{{ t('mqtt.topicTable.fields') }}</th>
                                    </tr>
                                </thead>
                                <tbody>
                                    <tr v-for="row in t('mqtt.push.rows')" :key="row.topic">
                                        <td><strong>{{ row.name }}</strong></td>
                                        <td><span class="doc-topic">{{ row.topic }}</span></td>
                                        <td><span class="doc-tag" :class="row.retainOn ? 'doc-tag--on' : 'doc-tag--off'">{{ row.retain }}</span></td>
                                        <td>{{ row.desc }}</td>
                                        <td>{{ row.fields }}</td>
                                    </tr>
                                </tbody>
                            </table>
                            </div>
                        </section>

'''

NAV_GROUPS = '''                navGroups: [
                    {
                        id: 'start',
                        labelKey: 'navGroup.start',
                        items: [{ id: 'overview', labelKey: 'nav.overview' }]
                    },
                    {
                        id: 'platform',
                        labelKey: 'navGroup.platform',
                        items: [
                            { id: 'workflow', labelKey: 'nav.workflow', child: true },
                            { id: 'template', labelKey: 'nav.template', child: true },
                            { id: 'device', labelKey: 'nav.device', child: true },
                            { id: 'datacenter', labelKey: 'nav.datacenter', child: true }
                        ]
                    },
                    {
                        id: 'mqtt',
                        labelKey: 'navGroup.mqtt',
                        items: [
                            { id: 'mqtt-spec', labelKey: 'nav.mqttIntro', child: true },
                            { id: 'mqtt-up', labelKey: 'nav.mqttUp', child: true },
                            { id: 'mqtt-down', labelKey: 'nav.mqttDown', child: true },
                            { id: 'mqtt-push', labelKey: 'nav.mqttPush', child: true },
                            { id: 'mqtt-rules', labelKey: 'nav.mqttRules', child: true },
                            { id: 'mqttx', labelKey: 'nav.mqttDebug', child: true }
                        ]
                    },
                    {
                        id: 'scada',
                        labelKey: 'navGroup.scada',
                        items: [
                            { id: 'scada', labelKey: 'nav.scadaHighlight', child: true },
                            { id: 'quickstart', labelKey: 'nav.quickstart', child: true },
                            { id: 'components', labelKey: 'nav.components', child: true },
                            { id: 'scada-bind', labelKey: 'nav.data', child: true }
                        ]
                    },
                    {
                        id: 'visual',
                        labelKey: 'navGroup.visual',
                        items: [
                            { id: 'screen', labelKey: 'nav.screenHighlight', child: true },
                            { id: 'screen-access', labelKey: 'nav.screenAccess', child: true },
                            { id: 'screen-editor', labelKey: 'nav.screenEditor', child: true },
                            { id: 'screen-data', labelKey: 'nav.screenData', child: true },
                            { id: 'screen-publish', labelKey: 'nav.screenPublish', child: true }
                        ]
                    },
                    {
                        id: 'help',
                        labelKey: 'navGroup.help',
                        items: [
                            { id: 'guide', labelKey: 'nav.guide', child: true },
                            { id: 'faq', labelKey: 'nav.faq', child: true },
                            { id: 'best-practices', labelKey: 'nav.bestPractices', child: true }
                        ]
                    }
                ],
                sectionIds: ['overview', 'workflow', 'template', 'device', 'datacenter', 'mqtt-spec', 'mqtt-up', 'mqtt-down', 'mqtt-push', 'mqtt-rules', 'mqttx', 'scada', 'quickstart', 'components', 'scada-bind', 'screen', 'screen-access', 'screen-editor', 'screen-data', 'screen-publish', 'guide', 'faq', 'best-practices']'''


def load_i18n():
    import json
    path = Path(__file__).with_name('help-i18n.json')
    with path.open(encoding='utf-8') as f:
        return json.load(f)


def render_i18n_block(i18n):
    import json

    def lang_block(lang_key):
        payload = json.dumps(i18n[lang_key], ensure_ascii=False, indent=4)
        lines = payload.splitlines()
        head = '            %s: %s' % (lang_key, lines[0])
        tail = '\n'.join('            ' + line for line in lines[1:])
        return head + ('\n' + tail if tail else '')

    return '        const i18n = {\n' + lang_block('zh') + ',\n' + lang_block('en') + '\n        };'


def patch_html(text):
    # Replace platform sections (device + integration)
    text = re.sub(
        r'<section id="device" class="doc-section"[\s\S]*?<section id="mqtt-spec"',
        PLATFORM_SECTIONS + '\n                        <section id="mqtt-spec"',
        text,
        count=1,
    )

    # Remove unimplemented MQTT sections
    for sec_id in ('mqtt-sys', 'mqtt-cfg', 'mqtt-ota'):
        text = re.sub(
            rf'\s*<section id="{sec_id}" class="doc-section"[\s\S]*?</section>\n',
            '\n',
            text,
            count=1,
        )

    # Insert push section before rules
    if 'id="mqtt-push"' not in text:
        text = text.replace(
            '\n                        <section id="mqtt-rules"',
            MQTT_PUSH_SECTION + '                        <section id="mqtt-rules"',
            1,
        )



    # Replace SCADA sections (scada through scada-bind)
    text = re.sub(
        r'<section id="scada" class="doc-section"[\s\S]*?<section id="screen"',
        SCADA_SECTIONS + '\n                        <section id="screen"',
        text,
        count=1,
    )

    # Replace visual screen sections
    text = re.sub(
        r'<section id="screen" class="doc-section"[\s\S]*?<section id="guide"',
        VISUAL_SECTIONS + '\n                        <section id="guide"',
        text,
        count=1,
    )

    # Insert visual screen sections after scada-bind (legacy)
    if 'id="screen"' not in text:
        text = text.replace(
            '\n                        <section id="guide"',
            VISUAL_SECTIONS + '\n                        <section id="guide"',
            1,
        )

    # Fix visual data binding field name (apis -> sources)
    text = text.replace(
        "t('visual.data.apis')",
        "t('visual.data.sources')",
    )

    # Rename scada data binding section id
    text = text.replace(
        '<section id="data" class="doc-section" data-nav="data">',
        '<section id="scada-bind" class="doc-section" data-nav="scada-bind">',
        1,
    )

    # Brand logo
    text = text.replace('<div class="doc-logo">IoT</div>', '<div class="doc-logo">NX</div>', 1)

    # Replace navGroups + sectionIds
    text = re.sub(
        r'navGroups: \[[\s\S]*?sectionIds: \[[^\]]+\]',
        NAV_GROUPS,
        text,
        count=1,
    )

    return text


def patch_i18n(text, i18n):
    block = render_i18n_block(i18n)
    return re.sub(r'const i18n = \{[\s\S]*?\n        \};', block, text, count=1)


def main():
    i18n = load_i18n()
    text = HELP.read_text(encoding='utf-8')
    text = patch_html(text)
    text = patch_i18n(text, i18n)
    HELP.write_text(text, encoding='utf-8')
    print(f'Patched {HELP}')


if __name__ == '__main__':
    main()
