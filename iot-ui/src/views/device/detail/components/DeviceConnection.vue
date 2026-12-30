<template>
  <div class="device-connection">
    <el-alert
      v-if="isDeviceDisabled"
:title="$t('device.connection.disabledAlert')"
      type="warning"
      :closable="false"
      show-icon
      class="connection-alert"
    />

    <el-alert
      v-if="isPublicBroker"
:title="$t('device.connection.publicBrokerAlert')"
      type="warning"
      :closable="false"
      show-icon
      class="connection-alert"
    />

    <section class="connection-card endpoint-card">
      <div class="connection-card__header">
        <div>
          <h3>{{ $t('device.connection.mqttTitle') }}</h3>
          <p>{{ $t('device.connection.mqttDesc') }}</p>
        </div>
        <div class="protocol-switch" role="group" :aria-label="$t('device.connection.protocolAria')">
          <button
            v-for="item in protocols"
            :key="item.value"
            type="button"
            :class="{ 'is-active': protocol === item.value }"
            @click="protocol = item.value"
          >
            {{ item.label }}
          </button>
        </div>
      </div>

      <div class="broker-address">
        <div class="broker-address__label">{{ $t('device.connection.brokerAddress') }}</div>
        <code>{{ brokerUri }}</code>
        <el-button type="primary" size="small" icon="el-icon-copy-document" @click="copyText(brokerUri)">{{ $t('device.connection.copyAddress') }}</el-button>
      </div>

      <div class="connection-params">
        <div v-for="item in connectionParams" :key="item.label" class="param-row">
          <span class="param-row__label">{{ item.label }}</span>
          <code :class="{ 'is-muted': item.muted }">{{ item.value }}</code>
          <button v-if="item.copyable" type="button" class="copy-icon" :aria-label="$t('device.connection.copyLabel', { label: item.label })" @click="copyText(item.value)">
            <i class="el-icon-copy-document" />
          </button>
        </div>
      </div>

      <div class="connection-actions">
        <el-button
          size="small"
          :loading="testing"
          :disabled="!webSocketUrl || isDeviceDisabled"
          icon="el-icon-connection"
          @click="testConnection"
        >
          {{ $t('device.connection.testBroker') }}
        </el-button>
        <span v-if="testStatus" :class="['test-status', `is-${testStatus}`]">
          <i :class="testStatus === 'success' ? 'el-icon-success' : 'el-icon-error'" />
          {{ testMessage }}
        </span>
        <span v-else class="connection-actions__tip">{{ $t('device.connection.testTip') }}</span>
      </div>
    </section>

    <section class="connection-card topic-pattern-card">
      <div class="section-title">
        <div>
          <h3>{{ $t('device.connection.topicRulesTitle') }}</h3>
          <p>{{ $t('device.connection.topicRulesDesc') }}</p>
        </div>
        <el-button size="mini" icon="el-icon-copy-document" @click="copyAllConfig">{{ $t('device.connection.copyAllConfig') }}</el-button>
      </div>
      <div class="topic-pattern">
        <code>{{ topicPatternText }}</code>
      </div>
      <div class="topic-pattern__legend">
        <div class="legend-chip">
          <span class="legend-chip__label">{{ $t('device.connection.fixedPrefix') }}</span>
          <code class="legend-chip__value">{{ mqttNamespace }}</code>
        </div>
        <div class="legend-chip">
          <span class="legend-chip__label">{{ $t('device.connection.deviceNo') }}</span>
          <code class="legend-chip__value" :class="{ 'is-empty': !device.deviceNo }">{{ device.deviceNo || $t('device.connection.placeholderDeviceNo') }}</code>
        </div>
        <div class="legend-chip-group">
          <div class="legend-chip legend-chip--direction">
            <span class="legend-chip__label">{{ $t('device.connection.direction') }}</span>
            <div class="legend-chip__directions">
              <span class="direction-hint direction-hint--up">{{ $t('device.connection.directionUp') }}</span>
              <span class="direction-hint direction-hint--down">{{ $t('device.connection.directionDown') }}</span>
            </div>
          </div>
          <div class="legend-chip legend-chip--types">
            <span class="legend-chip__label">{{ $t('device.connection.messageType') }}</span>
            <div class="legend-chip__directions">
              <span class="type-hint type-hint--status">{{ $t('device.connection.typeStatus') }}</span>
              <span class="type-hint type-hint--data">{{ $t('device.connection.typeData') }}</span>
              <span class="type-hint type-hint--set">{{ $t('device.connection.typeSet') }}</span>
              <span class="type-hint type-hint--get">{{ $t('device.connection.typeGet') }}</span>
            </div>
          </div>
        </div>
      </div>
    </section>

    <section
      v-for="guide in topicGuides"
      :key="guide.id"
      class="connection-card topic-guide-card"
    >
      <div class="topic-guide__header">
        <div class="topic-guide__title">
          <span :class="['direction-tag', guide.direction]">{{ guide.directionLabel }}</span>
          <h3>{{ guide.label }}</h3>
          <span class="topic-guide__qos">QoS {{ guide.qos }}</span>
        </div>
        <p class="topic-guide__summary">{{ guide.summary }}</p>
      </div>

      <div class="topic-guide__topic">
        <span class="topic-guide__topic-label">Topic</span>
        <div class="topic-guide__topic-value">
          <code>{{ guide.topic }}</code>
          <button type="button" class="copy-icon" :aria-label="$t('device.connection.copyTopic', { label: guide.label })" @click="copyText(guide.topic)">
            <i class="el-icon-copy-document" />
          </button>
        </div>
      </div>

      <div v-if="guide.fields && guide.fields.length" class="topic-guide__section">
        <div class="topic-guide__section-title">{{ $t('device.connection.payloadFields') }}</div>
        <div class="field-table">
          <div class="field-table__head">
            <span>{{ $t('device.connection.fieldName') }}</span>
            <span>{{ $t('device.connection.required') }}</span>
            <span>{{ $t('device.connection.fieldType') }}</span>
            <span>{{ $t('device.connection.fieldDesc') }}</span>
          </div>
          <div v-for="field in guide.fields" :key="field.name" class="field-table__row">
            <div class="field-table__cell" :data-label="$t('device.connection.fieldName')">
              <code>{{ field.name }}</code>
            </div>
            <div class="field-table__cell field-table__cell--required" :data-label="$t('device.connection.required')">
              <span :class="['field-required', field.required ? 'is-yes' : 'is-no']">{{ field.required ? $t('device.connection.yes') : $t('device.connection.no') }}</span>
            </div>
            <div class="field-table__cell" :data-label="$t('device.connection.fieldType')">
              <span>{{ field.type || '-' }}</span>
            </div>
            <div class="field-table__cell field-table__desc" :data-label="$t('device.connection.fieldDesc')" v-html="formatFieldDesc(field.desc)" />
          </div>
        </div>
      </div>

      <div v-if="guide.examples && guide.examples.length" class="topic-guide__section">
        <div class="topic-guide__section-title">{{ $t('device.connection.jsonExample') }}</div>
        <div
          v-for="example in guide.examples"
          :key="example.title"
          class="payload-example"
        >
          <div class="payload-example__header">
            <div>
              <strong>{{ example.title }}</strong>
              <p v-if="example.note">{{ example.note }}</p>
            </div>
            <el-button type="text" icon="el-icon-copy-document" @click="copyText(example.json)">{{ $t('device.connection.copyJson') }}</el-button>
          </div>
          <pre><code>{{ example.json }}</code></pre>
        </div>
      </div>
    </section>

    <section class="connection-card steps-card">
      <div class="section-title">
        <div>
          <h3>{{ $t('device.connection.stepsTitle') }}</h3>
          <p>{{ $t('device.connection.stepsDesc') }}</p>
        </div>
      </div>
      <div class="steps-list">
        <div v-for="(step, index) in steps" :key="step.title" class="step-item">
          <span class="step-item__index">{{ index + 1 }}</span>
          <div>
            <strong>{{ step.title }}</strong>
            <p>{{ step.description }}</p>
          </div>
        </div>
      </div>
    </section>
  </div>
</template>

<script>
import mqtt from 'mqtt'
import { getCurrentDeptNo, getBrokerInfo } from '@/constants/iotRealtime'

// 平台默认用内置 Broker（mqtt.connection-mode=internal）：
// 设备接入地址与网页订阅共用同一个 WebSocket 入口 ws://<当前主机>:8083/mqtt，
// 不指向公网 EMQX。只有显式配置 VUE_APP_MQTT_DEVICE_HOST 指向外部 EMQX 时才用外部地址。
const MQTT_HOST = process.env.VUE_APP_MQTT_DEVICE_HOST || ''
const MQTT_WS_PORT = process.env.VUE_APP_MQTT_DEVICE_WS_PORT || '8083'
const MQTT_WS_PATH = process.env.VUE_APP_MQTT_DEVICE_WS_PATH || '/mqtt'
const MQTT_WSS_PORT = process.env.VUE_APP_MQTT_DEVICE_WSS_PORT || '8083'
const MQTT_WSS_PATH = process.env.VUE_APP_MQTT_DEVICE_WSS_PATH || '/mqtt'
const MQTT_WS_URL = process.env.VUE_APP_MQTT_WS_URL || ''
const MQTT_NAMESPACE = process.env.VUE_APP_MQTT_NAMESPACE || 'nexushub'

export default {
  name: 'DeviceConnection',
  props: {
    device: {
      type: Object,
      default: () => ({})
    }
  },
  data() {
    return {
      protocol: 'ws',
      protocols: [
        { label: 'WS', value: 'ws' },
        { label: 'WSS', value: 'wss' }
      ],
      testing: false,
      testStatus: '',
      testMessage: '',
      testClient: null,

    }
  },
  computed: {
    isDeviceDisabled() {
      return this.device.disable === '1'
    },
    isPublicBroker() {
      return MQTT_HOST === 'broker.emqx.io'
    },
    brokerHost() {
      // 没显式配置外部 Broker 时，设备接入直接用当前访问的主机（本地就是 127.0.0.1）
      return MQTT_HOST || window.location.hostname
    },
    mqttNamespace() {
      return MQTT_NAMESPACE
    },
    webSocketUrl() {
      if (MQTT_WS_URL) {
        return MQTT_WS_URL
      }
      return this.brokerUri
    },
    brokerPort() {
      // 内置 Broker 的 WebSocket 端口以后端 yml 为准（mqtt.broker.web-socket-port）
      const info = getBrokerInfo()
      if (this.protocol !== 'wss' && info && info.connectionMode === 'internal' && info.webSocketPort) {
        return String(info.webSocketPort)
      }
      return this.protocol === 'wss' ? MQTT_WSS_PORT : MQTT_WS_PORT
    },
    brokerPath() {
      const info = getBrokerInfo()
      if (this.protocol !== 'wss' && info && info.connectionMode === 'internal' && info.webSocketPath) {
        return info.webSocketPath
      }
      return this.protocol === 'wss' ? MQTT_WSS_PATH : MQTT_WS_PATH
    },
    brokerUri() {
      if (MQTT_WS_URL) {
        return MQTT_WS_URL
      }
      const proto = this.protocol === 'wss' ? 'wss' : 'ws'
      return `${proto}://${this.brokerHost}:${this.brokerPort}${this.brokerPath}`
    },
    clientId() {
      if (this.device.deviceNo) {
        return `device-${this.device.deviceNo}`
      }
      return this.$t('device.connection.placeholderClientId')
    },
    connectionParams() {
      const params = [
        { label: this.$t('device.connection.paramMqttHost'), value: this.brokerHost, copyable: true },
        { label: this.$t('device.connection.paramEncryptProtocol'), value: this.protocol === 'wss' ? 'WSS' : 'WS' },
        { label: this.$t('device.connection.paramMqttPort'), value: this.brokerPort, copyable: true }
      ]
      params.push({ label: this.$t('device.connection.paramWsPath'), value: this.brokerPath, copyable: true })
      params.push(
        { label: this.$t('device.connection.paramClientId'), value: this.clientId, copyable: Boolean(this.device.deviceNo) },
        { label: 'Username', value: this.$t('device.connection.noAuth'), muted: true },
        { label: 'Password', value: this.$t('device.connection.noAuth'), muted: true }
      )
      return params
    },
    topicPrefix() {
      const deptNo = getCurrentDeptNo() || this.$t('device.connection.placeholderDeptNo')
      const deviceNo = this.device.deviceNo || this.$t('device.connection.placeholderDeviceNo')
      return `${MQTT_NAMESPACE}/${deptNo}/${deviceNo}`
    },
    topicPatternText() {
      return `${MQTT_NAMESPACE}/${this.$t('device.connection.placeholderDeptNo')}/${this.$t('device.connection.placeholderDeviceNo')}/${this.$t('device.connection.placeholderTopicSuffix')}`
    },
    steps() {
      return [
        { title: this.$t('device.connection.stepConnectTitle'), description: this.$t('device.connection.stepConnectDesc') },
        { title: this.$t('device.connection.stepOnlineTitle'), description: this.$t('device.connection.stepOnlineDesc') },
        { title: this.$t('device.connection.stepSubscribeTitle'), description: this.$t('device.connection.stepSubscribeDesc') },
        { title: this.$t('device.connection.stepReportTitle'), description: this.$t('device.connection.stepReportDesc') }
      ]
    },
    topicGuides() {
      const prefix = this.topicPrefix
      return [
        {
          id: 'status',
          label: this.$t('device.connection.topicLabelStatus'),
          direction: 'up',
          directionLabel: this.$t('device.connection.publishByDevice'),
          qos: 1,
          topic: `${prefix}/up/status`,
          summary: this.$t('device.connection.statusSummary'),
          fields: [
            { name: this.$t('device.connection.fieldEvent'), required: true, type: 'string', desc: this.$t('device.connection.descEvent') },
            { name: this.$t('device.connection.fieldReason'), required: false, type: 'string', desc: this.$t('device.connection.descReason') }
          ],
          examples: [
            {
              title: this.$t('device.connection.exampleOnlineTitle'),
              note: this.$t('device.connection.exampleOnlineNote'),
              json: this.formatJson({ event: 'online', reason: 'connected' })
            },
            {
              title: this.$t('device.connection.exampleOfflineTitle'),
              note: this.$t('device.connection.exampleOfflineNote'),
              json: this.formatJson({ event: 'offline', reason: 'normal_disconnect' })
            },
          ]
        },
        {
          id: 'data',
          label: this.$t('device.connection.topicLabelData'),
          direction: 'up',
          directionLabel: this.$t('device.connection.publishByDevice'),
          qos: 1,
          topic: `${prefix}/up/data`,
          summary: this.$t('device.connection.dataSummary'),
          fields: [
            { name: this.$t('device.connection.fieldIdentifier'), required: true, type: 'string', desc: this.$t('device.connection.descIdentifier') },
            { name: this.$t('device.connection.fieldValue'), required: true, type: 'any', desc: this.$t('device.connection.descValue') }
          ],
          examples: [
            {
              title: this.$t('device.connection.exampleFlatTitle'),
              note: this.$t('device.connection.exampleFlatNote'),
              json: this.formatJson({
                power_switch: true,
                ambient_temperature: 26.6,
                device_temperature: 27.6
              })
            },
           
          ]
        },
        {
          id: 'set',
          label: this.$t('device.connection.topicLabelSet'),
          direction: 'down',
          directionLabel: this.$t('device.connection.subscribeByDevice'),
          qos: 1,
          topic: `${prefix}/down/set`,
          summary: this.$t('device.connection.setSummary'),
          fields: [
            { name: this.$t('device.connection.fieldKeyIdentifier'), required: true, type: 'string', desc: this.$t('device.connection.descSetKey') },
            { name: this.$t('device.connection.fieldValue'), required: true, type: 'string/number/bool', desc: this.$t('device.connection.descSetValue') }
          ],
          examples: [
            {
              title: this.$t('device.connection.exampleSetSwitchTitle'),
              note: this.$t('device.connection.exampleSetSwitchNote'),
              json: this.formatJson({ power_switch: 'true' })
            },
            {
              title: this.$t('device.connection.exampleSetNumberTitle'),
              note: this.$t('device.connection.exampleSetNumberNote'),
              json: this.formatJson({ target_temperature: '24' })
            }
          ]
        },
        {
          id: 'get',
          label: this.$t('device.connection.topicLabelGet'),
          direction: 'down',
          directionLabel: this.$t('device.connection.subscribeByDevice'),
          qos: 1,
          topic: `${prefix}/down/get`,
          summary: this.$t('device.connection.getSummary'),
          fields: [
            { name: this.$t('device.connection.fieldId'), required: true, type: 'string', desc: this.$t('device.connection.descGetId') }
          ],
          examples: [
            {
              title: this.$t('device.connection.exampleGetTitle'),
              note: this.$t('device.connection.exampleGetNote'),
              json: this.formatJson({ id: 'ambient_temperature' })
            }
          ]
        }
      ]
    }
  },
  beforeDestroy() {
    this.closeTestClient()
  },
  methods: {
    escapeHtml(text) {
      return String(text || '')
        .replace(/&/g, '&amp;')
        .replace(/</g, '&lt;')
        .replace(/>/g, '&gt;')
        .replace(/"/g, '&quot;')
    },
    formatFieldDesc(text) {
      return this.escapeHtml(text).replace(/\[([^\]]+)\]/g, '<span class="field-term">$1</span>')
    },
    escapeHtml(text) {
      return String(text || '')
        .replace(/&/g, '&amp;')
        .replace(/</g, '&lt;')
        .replace(/>/g, '&gt;')
        .replace(/"/g, '&quot;')
    },
    formatFieldDesc(text) {
      return this.escapeHtml(text).replace(/\[([^\]]+)\]/g, '<span class="field-term">$1</span>')
    },
    escapeHtml(text) {
      return String(text || '')
        .replace(/&/g, '&amp;')
        .replace(/</g, '&lt;')
        .replace(/>/g, '&gt;')
        .replace(/"/g, '&quot;')
    },
    formatFieldDesc(text) {
      return this.escapeHtml(text).replace(/\[([^\]]+)\]/g, '<span class="field-term">$1</span>')
    },
    formatJson(value) {
      return JSON.stringify(value, null, 2)
    },
    copyText(value) {
      const text = String(value == null ? '' : value)
      if (navigator.clipboard && window.isSecureContext) {
        navigator.clipboard.writeText(text).then(() => this.showCopySuccess()).catch(() => this.copyByTextarea(text))
        return
      }
      this.copyByTextarea(text)
    },
    copyByTextarea(text) {
      const textarea = document.createElement('textarea')
      textarea.value = text
      textarea.style.position = 'fixed'
      textarea.style.opacity = '0'
      document.body.appendChild(textarea)
      textarea.select()
      const success = document.execCommand('copy')
      document.body.removeChild(textarea)
      if (success) this.showCopySuccess()
    },
    showCopySuccess() {
      this.$message.success({ message: this.$t('device.connection.copied'), duration: 1200 })
    },
    copyAllConfig() {
      const lines = [
        `${this.$t('device.connection.copyConfigBroker')} ${this.brokerUri}`,
        `${this.$t('device.connection.copyConfigClientId')} ${this.clientId}`,
        ''
      ]
      this.topicGuides.forEach(guide => {
        lines.push(`[${guide.label}] ${guide.directionLabel} | QoS ${guide.qos}`)
        lines.push(`Topic: ${guide.topic}`)
        if (guide.examples && guide.examples.length) {
          lines.push(`${this.$t('device.connection.copyExamplePrefix')} ${guide.examples[0].json}`)
        }
        lines.push('')
      })
      this.copyText(lines.join('\n'))
    },
    testConnection() {
      if (!this.webSocketUrl || this.testing || this.isDeviceDisabled) return
      this.closeTestClient()
      this.testing = true
      this.testStatus = ''
      this.testMessage = ''
      const client = mqtt.connect(this.webSocketUrl, {
        clientId: `iot-connect-test-${Math.random().toString(16).slice(2, 10)}`,
        clean: true,
        reconnectPeriod: 0,
        connectTimeout: 8000,
        keepalive: 30,
        // 内置 Broker 默认开启认证，测试连接用网页只读账号，否则会被拒（Bad username or password）
        username: process.env.VUE_APP_MQTT_USERNAME || 'web',
        password: process.env.VUE_APP_MQTT_PASSWORD || 'web123456'
      })
      this.testClient = client
      client.once('connect', () => {
        this.testing = false
        this.testStatus = 'success'
        this.testMessage = this.$t('device.connection.testSuccess')
        this.closeTestClient()
      })
      client.once('error', error => {
        this.testing = false
        this.testStatus = 'error'
        this.testMessage = error && error.message ? this.$t('device.connection.testFailedWithMsg', { message: error.message }) : this.$t('device.connection.testFailed')
        this.closeTestClient()
      })
    },
    closeTestClient() {
      if (!this.testClient) return
      try {
        this.testClient.end(true)
      } catch (e) {
        // ignore
      }
      this.testClient = null
    }
  }
}
</script>

<style scoped lang="scss">
.device-connection {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.connection-alert {
  margin-bottom: 0;
}

.connection-card {
  padding: 20px;
  border: 1px solid #ebeef5;
  border-radius: 8px;
  background: #fff;
}

.connection-card__header,
.section-title {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 16px;

  h3 {
    margin: 0;
    color: #303133;
    font-size: 16px;
    line-height: 24px;
  }

  p {
    margin: 5px 0 0;
    color: #909399;
    font-size: 13px;
    line-height: 20px;
  }
}

.protocol-switch {
  display: inline-flex;
  flex-shrink: 0;
  padding: 3px;
  border-radius: 6px;
  background: #f2f3f5;

  button {
    min-width: 70px;
    height: 30px;
    padding: 0 12px;
    border: 0;
    border-radius: 4px;
    background: transparent;
    color: #606266;
    cursor: pointer;
    font-size: 12px;

    &.is-active {
      background: #fff;
      color: var(--color-primary);
      box-shadow: 0 1px 4px rgba(0, 0, 0, 0.08);
      font-weight: 600;
    }
  }
}

.broker-address {
  position: relative;
  margin-top: 18px;
  padding: 14px 136px 14px 16px;
  border-radius: 6px;
  background: #303133;
  color: #fff;

  &__label {
    margin-bottom: 6px;
    color: #bfc3c9;
    font-size: 11px;
    letter-spacing: 0.8px;
  }

  code {
    display: block;
    overflow: hidden;
    font-size: 16px;
    line-height: 24px;
    text-overflow: ellipsis;
    white-space: nowrap;
  }

  .el-button {
    position: absolute;
    top: 50%;
    right: 14px;
    transform: translateY(-50%);
  }
}

.connection-params {
  margin-top: 14px;
  border: 1px solid #ebeef5;
  border-radius: 6px;
  overflow: hidden;
}

.param-row {
  display: grid;
  grid-template-columns: 140px minmax(0, 1fr) 38px;
  align-items: center;
  min-height: 46px;
  padding: 0 10px 0 16px;
  border-bottom: 1px solid #ebeef5;

  &:last-child {
    border-bottom: 0;
  }

  &__label {
    color: #606266;
    font-size: 13px;
    font-weight: 500;
  }

  code {
    overflow: hidden;
    color: #303133;
    font-size: 13px;
    text-overflow: ellipsis;
    white-space: nowrap;
  }

  .is-muted {
    color: #909399;
    font-family: inherit;
  }
}

.copy-icon {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 30px;
  height: 30px;
  border: 0;
  border-radius: 4px;
  background: transparent;
  color: #909399;
  cursor: pointer;

  &:hover {
    background: #f5f7fa;
    color: var(--color-primary);
  }
}

.connection-actions {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-top: 14px;

  &__tip {
    color: #909399;
    font-size: 12px;
  }
}

.test-status {
  font-size: 13px;

  &.is-success { color: #67c23a; }
  &.is-error { color: #f56c6c; }
}

.topic-pattern {
  margin-top: 14px;
  padding: 12px 14px;
  border-radius: 6px;
  background: #f5f7fa;
  border: 1px dashed #dcdfe6;

  code {
    color: #303133;
    font-size: 13px;
    line-height: 20px;
    word-break: break-all;
  }
}

.topic-pattern__legend {
  display: flex;
  flex-wrap: wrap;
  align-items: stretch;
  gap: 10px;
  margin-top: 12px;
}

.legend-chip {
  display: inline-flex;
  flex-direction: column;
  gap: 6px;
  flex: 0 0 auto;
  min-width: 132px;
  padding: 10px 12px;
  border: 1px solid #ebeef5;
  border-radius: 8px;
  background: linear-gradient(180deg, #fff 0%, #fafbfc 100%);
  box-shadow: 0 1px 2px rgba(31, 35, 48, 0.04);

  &--wide {
    min-width: 220px;
    flex: 1 1 220px;
  }
}

.legend-chip__label {
  color: #909399;
  font-size: 11px;
  font-weight: 600;
  line-height: 16px;
  letter-spacing: 0.2px;
}

.legend-chip__value {
  color: #303133;
  font-size: 13px;
  font-weight: 600;
  line-height: 20px;
  word-break: break-all;

  &.is-empty {
    color: #c0c4cc;
    font-weight: 500;
    font-family: inherit;
  }
}

.legend-chip__directions {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
}

.direction-hint {
  display: inline-flex;
  align-items: center;
  height: 24px;
  padding: 0 10px;
  border-radius: 12px;
  font-size: 12px;
  font-weight: 600;
  line-height: 1;
  white-space: nowrap;

  &--up {
    color: #409eff;
    background: #ecf5ff;
    border: 1px solid #d9ecff;
  }

  &--down {
    color: #67c23a;
    background: #f0f9eb;
    border: 1px solid #e1f3d8;
  }
}

.legend-chip-group {
  display: flex;
  flex: 1 1 320px;
  gap: 10px;
  min-width: 0;
}

.legend-chip--direction {
  flex: 0 0 auto;
}

.legend-chip--types {
  flex: 1 1 auto;
  min-width: 0;
}

.type-hint {
  display: inline-flex;
  align-items: center;
  height: 24px;
  padding: 0 10px;
  border-radius: 12px;
  font-size: 12px;
  font-weight: 600;
  line-height: 1;
  white-space: nowrap;

  &--status {
    color: #e6a23c;
    background: #fdf6ec;
    border: 1px solid #faecd8;
  }

  &--data {
    color: #409eff;
    background: #ecf5ff;
    border: 1px solid #d9ecff;
  }

  &--set {
    color: #67c23a;
    background: #f0f9eb;
    border: 1px solid #e1f3d8;
  }

  &--get {
    color: #909399;
    background: #f4f4f5;
    border: 1px solid #e9e9eb;
  }
}

.topic-guide__header {
  margin-bottom: 14px;
}

.topic-guide__title {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 8px;

  h3 {
    margin: 0;
    color: #303133;
    font-size: 16px;
    line-height: 24px;
  }
}

.topic-guide__qos {
  color: #a8abb2;
  font-size: 12px;
}

.topic-guide__summary {
  margin: 8px 0 0;
  color: #606266;
  font-size: 13px;
  line-height: 20px;
}

.topic-guide__topic {
  display: grid;
  grid-template-columns: 52px minmax(0, 1fr);
  gap: 10px;
  align-items: center;
  margin-bottom: 14px;
}

.topic-guide__topic-label {
  color: #909399;
  font-size: 12px;
  font-weight: 600;
}

.topic-guide__topic-value {
  display: flex;
  align-items: center;
  gap: 8px;
  min-height: 42px;
  padding: 0 8px 0 12px;
  border: 1px solid #e4e7ed;
  border-radius: 5px;
  background: #fafafa;

  code {
    flex: 1;
    min-width: 0;
    overflow: hidden;
    color: #303133;
    font-size: 12px;
    text-overflow: ellipsis;
    white-space: nowrap;
  }
}

.topic-guide__section + .topic-guide__section {
  margin-top: 14px;
  padding-top: 14px;
  border-top: 1px solid #ebeef5;
}

.topic-guide__section-title {
  margin-bottom: 8px;
  color: #303133;
  font-size: 13px;
  font-weight: 600;
  line-height: 20px;
}

.field-table {
  border: 1px solid #ebeef5;
  border-radius: 6px;
  overflow: hidden;
  font-size: 12px;
}

.field-table__head,
.field-table__row {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 16px;
  align-items: center;
  padding: 12px 16px;
}

.field-table__head {
  background: #fafafa;
  color: #909399;
  font-weight: 600;

  span:nth-child(2) {
    text-align: center;
  }
}

.field-table__row {
  border-top: 1px solid #ebeef5;
  color: #606266;
  line-height: 18px;
  align-items: start;
}

.field-table__cell {
  min-width: 0;

  &::before {
    display: none;
  }

  code {
    color: #303133;
    font-size: 12px;
    word-break: break-word;
  }
}

.field-table__cell--required {
  display: flex;
  justify-content: center;
}

.field-required {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  min-width: 28px;
  height: 22px;
  padding: 0 8px;
  border-radius: 11px;
  font-size: 12px;
  font-weight: 600;
  line-height: 1;

  &.is-yes {
    color: #409eff;
    background: #ecf5ff;
    border: 1px solid #d9ecff;
  }

  &.is-no {
    color: #909399;
    background: #f4f4f5;
    border: 1px solid #e9e9eb;
  }
}

.field-table__desc {
  min-width: 0;
  line-height: 20px;
  word-break: break-word;
}

.field-term {
  display: inline-flex;
  align-items: center;
  height: 20px;
  margin: 0 2px;
  padding: 0 8px;
  border-radius: 10px;
  border: 1px solid #d9ecff;
  background: #ecf5ff;
  color: #409eff;
  font-size: 11px;
  font-weight: 600;
  line-height: 1;
  white-space: nowrap;
  vertical-align: middle;
}

.direction-tag {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  min-width: 58px;
  height: 22px;
  padding: 0 8px;
  border-radius: 3px;
  font-size: 11px;
  font-weight: 600;

  &.up {
    color: #409eff;
    background: #ecf5ff;
  }

  &.down {
    color: #67c23a;
    background: #f0f9eb;
  }
}

.payload-example {
  & + & {
    margin-top: 12px;
  }

  &__header {
    display: flex;
    align-items: flex-start;
    justify-content: space-between;
    gap: 12px;
    margin-bottom: 6px;

    strong {
      color: #303133;
      font-size: 13px;
      line-height: 20px;
    }

    p {
      margin: 2px 0 0;
      color: #909399;
      font-size: 12px;
      line-height: 18px;
    }
  }

  pre {
    margin: 0;
    padding: 12px 14px;
    overflow: auto;
    border-radius: 6px;
    background: #282c34;
    color: #d9e0ee;
    font-size: 12px;
    line-height: 1.6;
  }
}

.steps-list {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 24px;
  margin-top: 18px;
}

.step-item {
  display: flex;
  align-items: flex-start;
  gap: 12px;

  &__index {
    display: inline-flex;
    align-items: center;
    justify-content: center;
    flex: 0 0 28px;
    height: 28px;
    border-radius: 50%;
    background: var(--color-primary-light-9);
    color: var(--color-primary);
    font-size: 13px;
    font-weight: 600;
  }

  strong {
    color: #303133;
    font-size: 13px;
    line-height: 22px;
  }

  p {
    margin: 3px 0 0;
    color: #909399;
    font-size: 12px;
    line-height: 18px;
  }
}

@media (max-width: 900px) {
  .steps-list {
    grid-template-columns: 1fr 1fr;
  }

  .connection-card__header,
  .section-title {
    flex-direction: column;
  }

  .field-table__head {
    display: none;
  }

  .field-table__row {
    display: flex;
    flex-direction: column;
    gap: 10px;
    padding: 12px 14px;
  }

  .field-table__cell {
    display: grid;
    grid-template-columns: 64px minmax(0, 1fr);
    gap: 10px;
    align-items: start;

    &::before {
      display: block;
      content: attr(data-label);
      color: #909399;
      font-size: 12px;
      font-weight: 600;
      line-height: 20px;
    }
  }

  .field-table__cell--required {
    text-align: left;
  }
}

@media (max-width: 600px) {
  .connection-card {
    padding: 16px;
  }

  .broker-address {
    padding-right: 16px;

    .el-button {
      position: static;
      margin-top: 12px;
      transform: none;
    }
  }

  .param-row {
    grid-template-columns: 1fr 32px;
    padding: 8px 8px 8px 12px;

    &__label {
      grid-column: 1 / 3;
      margin-bottom: 4px;
      color: #909399;
      font-size: 11px;
    }
  }

  .connection-actions {
    align-items: flex-start;
    flex-direction: column;
  }

  .steps-list {
    grid-template-columns: 1fr;
  }

  .topic-guide__topic {
    grid-template-columns: 1fr;
  }
}
</style>
