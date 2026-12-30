<template>
  <div class="variable-overview" :class="{ 'variable-overview--embedded': embedded }">
    <el-alert
      v-if="isDeviceDisabled"
      class="variable-disabled-tip"
      type="warning"
      :closable="false"
      show-icon
:title="$t('device.variable.disabledAlert')"
    />
    <div class="variable-panel">
      <div class="variable-panel__header">
        <div class="variable-panel__intro">
          <div class="panel-title">{{ $t('device.variable.title') }}</div>
          <div class="variable-panel__desc">{{ device.varTplId ? '' : $t('device.variable.noTemplateBound') }}</div>
        </div>
        <div class="variable-toolbar">
          <el-select
            v-model="variableQuery.varType"
            :placeholder="$t('device.variable.allTypes')"
            clearable
            size="small"
            class="variable-toolbar__select"
          >
            <el-option :label="$t('device.variable.allTypes')" :value="null" />
            <el-option v-for="item in varTypeOptions" :key="item.value" :label="item.label" :value="item.value" />
          </el-select>
          <el-input
            v-model="variableQuery.varName"
            :placeholder="$t('device.variable.placeholderVarName')"
            clearable
            size="small"
            class="variable-toolbar__input"
            @keyup.enter.native="handleVariableQuery"
          />
          <el-input
            v-model="variableQuery.dataIdentifier"
            :placeholder="$t('device.variable.placeholderIdentifier')"
            clearable
            size="small"
            class="variable-toolbar__input variable-toolbar__input--identifier"
            @keyup.enter.native="handleVariableQuery"
          />
          <el-button type="primary" size="small" icon="el-icon-search" @click="handleVariableQuery">{{ $t('common.action.query') }}</el-button>
        </div>
      </div>

      <div v-if="showGroupTabs" class="variable-group-tabs">
        <div
          class="variable-group-tab"
          :class="{ 'is-active': activeGroupId == null }"
          @click="handleSelectGroup(null)"
        >{{ $t('device.variable.allVariables') }}</div>
        <div
          v-for="group in groupList"
          :key="group.varGroupId"
          class="variable-group-tab"
          :class="{ 'is-active': String(activeGroupId) === String(group.varGroupId) }"
          @click="handleSelectGroup(group.varGroupId)"
        >{{ group.groupName }}</div>
      </div>

      <el-table
        ref="variableTable"
        v-loading="variableLoading"
        :data="variableList"
        class="variable-table"
        size="small"
        :empty-text="device.varTplId ? $t('device.variable.emptyNoData') : $t('device.variable.emptyNoTemplate')"
      >
        <el-table-column :label="$t('device.templatePicker.index')" type="index" width="60" :index="variableIndexMethod" />
        <el-table-column :label="$t('device.templatePicker.variableName')" prop="varName" min-width="150" show-overflow-tooltip />
        <el-table-column :label="$t('device.templatePicker.identifier')" prop="dataIdentifier" min-width="150" show-overflow-tooltip />
        <el-table-column :label="$t('device.templatePicker.variableType')" min-width="120">
          <template slot-scope="scope">{{ varTypeLabel(scope.row.varType) }}</template>
        </el-table-column>
        <el-table-column :label="$t('device.templatePicker.dataFormat')" min-width="120">
          <template slot-scope="scope">{{ dataFormatLabel(scope.row) }}</template>
        </el-table-column>
        <el-table-column :label="$t('device.templatePicker.readWrite')" min-width="100">
          <template slot-scope="scope">{{ rwModeLabel(scope.row) }}</template>
        </el-table-column>
        <el-table-column :label="$t('device.templatePicker.storageMode')" min-width="120">
          <template slot-scope="scope">{{ storageLabel(scope.row) }}</template>
        </el-table-column>
        <el-table-column :label="$t('device.variable.currentValue')" min-width="140">
          <template slot-scope="scope">
            <div v-if="isSwitchVariable(scope.row)" class="switch-value-wrap">
              <span v-if="!hasCurrentValue(scope.row)" class="value-empty-tag" :class="{ 'value-empty-tag--input': isInputVariable(scope.row) }">
                {{ emptyValueLabel(scope.row) }}
              </span>
              <template v-else-if="hasCurrentValue(scope.row)">
                <el-tooltip :disabled="!switchDisabledTip(scope.row)" :content="switchDisabledTip(scope.row)" placement="top">
                  <span class="switch-tooltip-wrap">
                    <el-switch
                      :value="switchControlValue(scope.row)"
                      :active-value="switchRawValues(scope.row).on"
                      :inactive-value="switchRawValues(scope.row).off"
                      :disabled="isDeviceDisabled || isDeviceOffline || !isDirectWritable(scope.row) || isSwitchSubmitting(scope.row) || !checkPermi(['data:runtime:write'])"
                      @change="handleSwitchChange(scope.row, $event)"
                    />
                  </span>
                </el-tooltip>
                <el-tooltip
                  :disabled="!showValueRawTooltip(scope.row)"
                  :content="formatCurrentValueDetail(scope.row)"
                  placement="top"
                  :open-delay="200"
                >
                  <span class="switch-value-label" :class="currentValueClass(scope.row)">{{ formatCurrentValue(scope.row) }}</span>
                </el-tooltip>
                <el-tooltip
                  v-if="showAlarmValueTooltip(scope.row)"
                  :content="alarmTooltipContent(scope.row)"
                  placement="top"
                  :open-delay="200"
                  :enterable="false"
                  :append-to-body="true"
                  popper-class="alarm-value-tooltip"
                >
                  <i class="el-icon-question label-help" />
                </el-tooltip>
                <span v-if="isSwitchSubmitting(scope.row)" class="switch-status">{{ $t('device.variable.submitting') }}</span>
              </template>
              <el-button
                v-if="canWriteInCell(scope.row)"
                type="text"
                icon="el-icon-edit"
                class="value-write-btn"
                @click="openWriteDialog(scope.row)"
                v-hasPermi="['data:runtime:write']"
              />
            </div>
            <span v-else class="value-with-unit">
              <span v-if="!hasCurrentValue(scope.row)" class="value-empty-tag" :class="{ 'value-empty-tag--input': isInputVariable(scope.row) }">
                {{ emptyValueLabel(scope.row) }}
              </span>
              <template v-else>
                <el-tooltip
                  :disabled="!showValueRawTooltip(scope.row)"
                  :content="formatCurrentValueDetail(scope.row)"
                  placement="top"
                  :open-delay="200"
                >
                  <span class="cell-value cell-value--large" :class="currentValueClass(scope.row)">{{ formatCurrentValue(scope.row) }}</span>
                </el-tooltip>
                <span v-if="shouldShowUnit(scope.row)" class="cell-unit">{{ scope.row.varUnit }}</span>
                <el-tooltip
                  v-if="showAlarmValueTooltip(scope.row)"
                  :content="alarmTooltipContent(scope.row)"
                  placement="top"
                  :open-delay="200"
                  :enterable="false"
                  :append-to-body="true"
                  popper-class="alarm-value-tooltip"
                >
                  <i class="el-icon-question label-help" />
                </el-tooltip>
              </template>
              <el-button
                v-if="canWriteInCell(scope.row)"
                type="text"
                icon="el-icon-edit"
                class="value-write-btn"
                @click="openWriteDialog(scope.row)"
                v-hasPermi="['data:runtime:write']"
              />
            </span>
          </template>
        </el-table-column>
        <el-table-column :label="$t('device.variable.updateTime')" min-width="150">
          <template slot-scope="scope">
            <span :class="scope.row.realtimeUpdateTime ? '' : 'cell-placeholder'">
              {{ scope.row.realtimeUpdateTime ? parseTime(scope.row.realtimeUpdateTime) : '-' }}
            </span>
          </template>
        </el-table-column>
        <el-table-column label-class-name="scada-action-column" v-if="checkPermi(['data:runtime:collect', 'data:runtime:write', 'iot:deviceLog:list'])" :label="$t('common.prop.action')" align="left" header-align="left" class-name="scada-action-column" :width="actionColumnWidth" fixed="right">
          <template slot-scope="scope">
            <el-button size="mini" type="text" icon="el-icon-refresh" :disabled="!canCollect(scope.row)" @click="handleCollect(scope.row)" v-hasPermi="['data:runtime:collect']">{{ $t('device.variable.collect') }}</el-button>
            <el-button v-if="scope.row.varType === 'INPUT'" size="mini" type="text" icon="el-icon-edit-outline" :disabled="isDeviceDisabled" @click="openInputDialog(scope.row)" v-hasPermi="['data:runtime:write']">{{ $t('device.variable.manualInput') }}</el-button>
            <el-button size="mini" type="text" icon="el-icon-data-line" :disabled="!canViewHistory(scope.row)" @click="handleViewHistory(scope.row)" v-hasPermi="['iot:deviceLog:list']">{{ $t('device.variable.historyData') }}</el-button>
          </template>
        </el-table-column>
      </el-table>
      <pagination
        v-show="variableTotal > 0"
        :total="variableTotal"
        :page.sync="variableQuery.pageNum"
        :limit.sync="variableQuery.pageSize"
        @pagination="loadVariableOverview"
      />
    </div>

    <el-dialog :title="$t('device.variable.writeDialogTitle')" :visible.sync="writeDialogVisible" width="480px" append-to-body :close-on-click-modal="false">
      <el-form label-width="auto" size="small">
        <el-form-item :label="$t('device.templatePicker.variableName')">{{ activeVariable ? activeVariable.varName : '-' }}</el-form-item>
        <el-form-item :label="$t('device.variable.labelWriteValue')" required>
          <el-input-number v-if="activeVariable && activeVariable.dataType === 'NUMBER'" v-model="runtimeValue" controls-position="right" style="width: 100%" />
          <el-select v-else-if="activeVariable && activeVariable.dataType === 'SWITCH'" v-model="runtimeValue" style="width: 100%">
            <el-option v-for="option in switchOptions(activeVariable)" :key="option.value" :label="option.label" :value="option.value" />
          </el-select>
          <el-select v-else-if="activeVariable && activeVariable.dataType === 'ENUM'" v-model="runtimeValue" style="width: 100%">
            <el-option v-for="option in enumOptions(activeVariable)" :key="option.value" :label="option.label + ' (' + option.value + ')'" :value="option.value" />
          </el-select>
          <el-input v-else v-model="runtimeValue" maxlength="500" :placeholder="$t('device.variable.placeholderWrite')" />
        </el-form-item>
      </el-form>
      <div slot="footer" class="dialog-footer">
        <el-button @click="writeDialogVisible = false">{{ $t('common.action.cancel') }}</el-button>
        <el-button type="primary" :loading="runtimeSubmitting" @click="submitWrite">{{ $t('device.variable.confirmWrite') }}</el-button>
      </div>
    </el-dialog>

    <el-dialog :title="$t('device.variable.inputDialogTitle')" :visible.sync="inputDialogVisible" width="480px" append-to-body :close-on-click-modal="false">
      <el-form label-width="auto" size="small">
        <el-form-item :label="$t('device.templatePicker.variableName')">{{ activeVariable ? activeVariable.varName : '-' }}</el-form-item>
        <el-form-item :label="$t('device.variable.labelInputValue')" required>
          <el-input-number v-if="activeVariable && activeVariable.inputDataType === 'NUMBER'" v-model="runtimeValue" controls-position="right" style="width: 100%" />
          <el-input v-else v-model="runtimeValue" maxlength="500" :placeholder="$t('device.variable.placeholderInputText')" />
        </el-form-item>
      </el-form>
      <div slot="footer" class="dialog-footer">
        <el-button @click="inputDialogVisible = false">{{ $t('common.action.cancel') }}</el-button>
        <el-button type="primary" :loading="runtimeSubmitting" @click="submitInput">{{ $t('device.variable.confirmInput') }}</el-button>
      </div>
    </el-dialog>
  </div>
</template>

<script>
import mqtt from 'mqtt'
import { listVarTplGroup } from '@/api/iot/varTplGroup'
import { fetchDeviceVariableOverview, writeDeviceVariable, collectDeviceVariable, inputDeviceVariable } from '@/api/iot/deviceRealtime'
import { getAlarmingVariables } from '@/api/alarm/rule'
import { checkPermi } from '@/utils/permission'
import {
  buildDeviceRealtimePushTopic,
  parseRealtimePushPayload,
  splitMqttTopic,
  resolveMqttWsUrl,
  MQTT_WEB_USERNAME,
  MQTT_WEB_PASSWORD
} from '@/constants/iotRealtime'
import { formatNumberByPrecision } from '@/utils/iotVarValue'

// 浏览器直连内置 Broker：同域 /mqtt 由 Nginx 反代到 WebSocket 端口，
// 地址在运行时解析，禁止连接公共 Broker 泄露设备数据。

/** 操作列兜底宽度（px）：表格渲染后按真实按钮内容测量并覆盖 */
const ACTION_COLUMN_DEFAULT_WIDTH = 150
/** 操作列测量余量（px）：按钮与列边框之间保留的呼吸空间，同时避免亚像素取整导致换行 */
const ACTION_COLUMN_WIDTH_BUFFER = 10
/** 操作列测量重试：最多次数与每次间隔（ms），首屏表格行异步渲染，量不到时有限次重试 */
const ACTION_COLUMN_MEASURE_MAX_ATTEMPT = 5
const ACTION_COLUMN_MEASURE_RETRY_DELAY = 120

export default {
  name: 'VariableOverview',
  props: {
    device: {
      type: Object,
      default: () => ({})
    },
    embedded: {
      type: Boolean,
      default: false
    }
  },
  data() {
    return {
      variableLoading: false,
      variableList: [],
      variableTotal: 0,
      /** 操作列宽度：由 measureActionColumnWidth() 按真实按钮内容测量后校正 */
      actionColumnWidth: ACTION_COLUMN_DEFAULT_WIDTH,
      /** 是否已完成首次测量：首测直接取精确值，之后只增不减，保证翻页不抖动 */
      actionColumnWidthMeasured: false,
      /** 变量概览请求序号，用于丢弃过期响应 */
      overviewRequestSeq: 0,
      realtimeMap: {},
      mqttClient: null,
      writeDialogVisible: false,
      inputDialogVisible: false,
      runtimeSubmitting: false,
      switchSubmittingMap: {},
      activeVariable: null,
      runtimeValue: null,
      variableQuery: {
        pageNum: 1,
        pageSize: 10,
        varType: null,
        varName: null,
        dataIdentifier: null,
        varGroupId: null
      },
      groupEnabled: false,
      groupList: [],
      activeGroupId: null,
      alarmingVariableSet: {},
      alarmingVariableTips: {},
      /** lower-case identifier -> canonical key in alarmingVariableSet */
      alarmingVariableKeyIndex: {},
      /** pending realtime fields awaiting rAF flush */
      pendingRealtimeMap: null,
      realtimeFlushRaf: null,
      /** 定时兜底：MQTT 断线/漏包时按当前页重新对齐一次实时值 */
      realtimeSyncTimer: null,
      alarmingReloadTimer: null
    }
  },
  computed: {
    varTypeOptions() {
      return [
        { value: 'DIRECT', key: 'direct' },
        { value: 'CALC', key: 'calculated' },
        { value: 'INPUT', key: 'input' }
      ].map(item => ({ value: item.value, key: item.key, label: this.$t(`device.templatePicker.${item.key}`) }))
    },
    isDeviceDisabled() {
      return this.device && this.device.disable === '1'
    },
    isDeviceOffline() {
      // 直采 MQTT 下发要求设备在线；录入型走平台数据库，不受在线状态影响。
      return !this.device || this.device.onlineStatus !== '1'
    },
    showGroupTabs() {
      return this.groupEnabled && this.groupList.length > 0
    }
  },
  watch: {
    variableList() {
      this.scheduleActionColumnMeasure()
    },
    '$i18n.locale'() {
      this.resetActionColumnWidth()
    },
    'device.deviceId'(val) {
      this.stopRealtimeSync()
      this.disconnectRealtime()
      this.resetActionColumnWidth()
      if (val) {
        this.init()
      }
    },
    'device.varTplId'() {
      if (this.device && this.device.deviceId) {
        this.realtimeMap = {}
        this.activeGroupId = null
        this.variableQuery.varGroupId = null
        this.variableQuery.pageNum = 1
        this.loadGroupContext().then(() => this.loadVariableOverview())
      }
    },
    'device.groupEnabled'() {
      if (this.device && this.device.deviceId) {
        this.loadGroupContext().then(() => {
          if (!this.groupEnabled) {
            this.activeGroupId = null
            this.variableQuery.varGroupId = null
          }
          this.variableQuery.pageNum = 1
          this.loadVariableOverview()
        })
      }
    },
    'device.disable'() {
      this.disconnectRealtime()
      this.loadVariableOverview()
      if (!this.isDeviceDisabled) {
        this.connectRealtime()
      }
    },
    '$store.state.iotAlert.latestAlarmEvent'(event) {
      if (!event || !this.device || !this.device.deviceNo) {
        return
      }
      const sameDevice = String(event.deviceNo || '') === String(this.device.deviceNo)
        || (event.deviceId != null && String(event.deviceId) === String(this.device.deviceId))
      if (!sameDevice) {
        return
      }
      if (!event.recovered && event.event !== 'recovery' && event.alarmState !== 'RECOVERED') {
        this.patchAlarmingFromEvent(event)
      }
      // HTTP 全量对齐节流：即时 UI 靠 patch，避免告警风暴叠请求
      this.scheduleAlarmingVariablesReload()
    }
  },
  mounted() {
    if (this.device && this.device.deviceId) {
      this.init()
    }
    // 数据可能早于本组件挂载就已就绪，挂载后再量一次，确保操作列宽度贴合实际按钮
    this.scheduleActionColumnMeasure()
  },
  beforeDestroy() {
    this.clearRealtimeFlush()
    this.clearAlarmingReloadTimer()
    this.stopRealtimeSync()
    this.disconnectRealtime()
  },
  methods: {
    // 暴露权限校验给模板使用（import 的函数不会自动挂到实例上）
    checkPermi,
    init() {
      this.variableQuery.pageNum = 1
      this.activeGroupId = null
      this.variableQuery.varGroupId = null
      // 切设备时清空上一台设备的实时值缓存，避免同名标识串值
      this.realtimeMap = {}
      this.loadGroupContext().then(() => {
        this.loadVariableOverview()
      })
      if (!this.isDeviceDisabled) {
        this.connectRealtime()
      }
      this.startRealtimeSync()
    },
    loadGroupContext() {
      const varTplId = this.device && this.device.varTplId
      const enabled = this.device && (this.device.groupEnabled === '1' || this.device.groupEnabled === 1 || this.device.groupEnabled === true)
      this.groupEnabled = !!enabled
      if (!varTplId || !this.groupEnabled) {
        this.groupList = []
        this.activeGroupId = null
        this.variableQuery.varGroupId = null
        return Promise.resolve()
      }
      return listVarTplGroup({ varTplId: Number(varTplId) }).then(response => {
        this.groupList = response.rows || response.data || []
        if (this.activeGroupId != null) {
          const exists = this.groupList.some(item => String(item.varGroupId) === String(this.activeGroupId))
          if (!exists) {
            this.activeGroupId = null
            this.variableQuery.varGroupId = null
          }
        }
      }).catch(() => {
        this.groupList = []
      })
    },
    handleSelectGroup(varGroupId) {
      const nextId = varGroupId == null ? null : varGroupId
      const same = (this.activeGroupId == null && nextId == null)
        || (this.activeGroupId != null && nextId != null && String(this.activeGroupId) === String(nextId))
      if (same) {
        return
      }
      this.activeGroupId = nextId
      this.variableQuery.varGroupId = nextId
      this.variableQuery.pageNum = 1
      this.loadVariableOverview()
    },
    ensureDeviceEnabled() {
      if (!this.isDeviceDisabled) return true
      this.$message.warning(this.$t('device.variable.disabledOperation'))
      return false
    },
    ensureDeviceOnline() {
      if (!this.isDeviceOffline) return true
      this.$message.warning(this.$t('device.variable.offlineOperation'))
      return false
    },
    loadVariableOverview() {
      // 丢弃上一次未完成的请求，避免切设备/快速翻页时旧响应覆盖新数据
      const requestSeq = ++this.overviewRequestSeq
      if (!this.device.varTplId) {
        this.variableList = []
        this.variableTotal = 0
        this.realtimeMap = {}
        this.alarmingVariableSet = {}
        this.alarmingVariableTips = {}
        this.alarmingVariableKeyIndex = {}
        this.groupEnabled = false
        this.groupList = []
        this.activeGroupId = null
        this.variableQuery.varGroupId = null
        return
      }
      this.variableLoading = true
      const deviceId = this.device.deviceId
      Promise.all([
        // 分页聚合接口：变量定义 + 当前页实时值一次返回，不再全量拉设备 2000+ 条实时值
        fetchDeviceVariableOverview({
          deviceId,
          varGroupId: this.groupEnabled ? this.variableQuery.varGroupId : null,
          varType: this.variableQuery.varType,
          varName: this.variableQuery.varName,
          dataIdentifier: this.variableQuery.dataIdentifier,
          pageNum: this.variableQuery.pageNum,
          pageSize: this.variableQuery.pageSize
        }),
        this.device.deviceNo ? getAlarmingVariables(this.device.deviceNo) : Promise.resolve({ data: [] })
      ]).then(([varRes, alarmRes]) => {
        if (requestSeq !== this.overviewRequestSeq) {
          return
        }
        const rows = varRes.rows || []
        const realtimeMap = {}
        rows.forEach(row => {
          if (!row || !row.dataIdentifier) {
            return
          }
          // 快照查询期间可能已有 MQTT 推送到达，按更新时间保留更新的那一条，避免回退成旧值。
          const cached = this.realtimeMap && this.realtimeMap[row.dataIdentifier]
          if (cached && cached.updateTime
            && (!row.realtimeUpdateTime || String(cached.updateTime) > String(row.realtimeUpdateTime))) {
            row.currentValue = cached.currentValue
            row.realtimeUpdateTime = cached.updateTime
          }
          realtimeMap[row.dataIdentifier] = {
            dataIdentifier: row.dataIdentifier,
            currentValue: row.currentValue,
            updateTime: row.realtimeUpdateTime
          }
        })
        this.realtimeMap = realtimeMap
        this.applyAlarmingVariableStatuses(alarmRes && alarmRes.data)
        this.variableTotal = varRes.total || 0
        this.variableList = rows.map(row => ({
          ...row,
          parsedEnumOptions: this.parseEnumOptions(row.enumOptions)
        }))
        this.variableLoading = false
      }).catch(() => {
        if (requestSeq === this.overviewRequestSeq) {
          this.variableLoading = false
        }
      })
    },
    handleVariableQuery() {
      this.variableQuery.pageNum = 1
      this.loadVariableOverview()
    },
    variableIndexMethod(index) {
      return (this.variableQuery.pageNum - 1) * this.variableQuery.pageSize + index + 1
    },
    connectRealtime() {
      if (this.isDeviceDisabled || this.mqttClient || !this.device.varTplId) {
        return
      }
      const deviceNo = this.device.deviceNo
      if (!deviceNo) {
        return
      }
      // 订阅平台归一化实时值：{namespace}/{deptNo}/{deviceNo}/push/realtime
      // 数值已按变量模板 number_format 格式化，前端不再重复取舍入规则
      const topic = buildDeviceRealtimePushTopic(deviceNo)
      if (!topic) {
        return
      }
      const clientId = 'iot-web-' + Math.random().toString(16).slice(2, 10)
      const client = mqtt.connect(resolveMqttWsUrl(), {
        clientId,
        clean: true,
        reconnectPeriod: 4000,
        connectTimeout: 10000,
        keepalive: 60,
        username: MQTT_WEB_USERNAME || undefined,
        password: MQTT_WEB_PASSWORD || undefined
      })
      this.mqttClient = client
      client.on('connect', () => {
        client.subscribe(topic, { qos: 0 })
      })
      client.on('message', (t, payload) => {
        // deptNo 缺失时会退化成通配订阅，这里按设备编号过滤，
        // 避免其它设备的同名点位被刷进当前表格；方向段也校验一遍，防止误收到其它推送。
        const parts = splitMqttTopic(t)
        if (parts.length !== 5 || parts[2] !== String(deviceNo)
          || parts[3] !== 'push' || parts[4] !== 'realtime') {
          return
        }
        this.enqueueRealtime(parseRealtimePushPayload(payload.toString()))
      })
      client.on('error', () => {})
    },
    disconnectRealtime() {
      this.clearRealtimeFlush()
      if (this.mqttClient) {
        try {
          this.mqttClient.end(true)
        } catch (e) {
          // 忽略关闭异常
        }
        this.mqttClient = null
      }
    },
    startRealtimeSync() {
      this.stopRealtimeSync()
      // MQTT 负责实时增量，这里只做低频兜底：断线重连后把当前页最快对齐到 MySQL 权威值。
      this.realtimeSyncTimer = window.setInterval(() => {
        this.syncVisibleRealtime()
      }, 60000)
    },
    stopRealtimeSync() {
      if (this.realtimeSyncTimer != null) {
        window.clearInterval(this.realtimeSyncTimer)
        this.realtimeSyncTimer = null
      }
    },
    syncVisibleRealtime() {
      if (document.hidden || this.variableLoading || !this.device.varTplId || this.isDeviceDisabled) {
        return
      }
      const pageNum = this.variableQuery.pageNum
      const deviceId = this.device.deviceId
      const querySignature = [
        deviceId,
        pageNum,
        this.variableQuery.pageSize,
        this.groupEnabled ? this.variableQuery.varGroupId : '',
        this.variableQuery.varType || '',
        this.variableQuery.varName || '',
        this.variableQuery.dataIdentifier || ''
      ].join('|')
      fetchDeviceVariableOverview({
        deviceId,
        varGroupId: this.groupEnabled ? this.variableQuery.varGroupId : null,
        varType: this.variableQuery.varType,
        varName: this.variableQuery.varName,
        dataIdentifier: this.variableQuery.dataIdentifier,
        pageNum,
        pageSize: this.variableQuery.pageSize
      }).then(res => {
        // 翻页/筛选/切设备后丢弃本次兜底结果，避免把上一台设备的数据刷到当前页面。
        const currentSignature = [
          this.device.deviceId,
          this.variableQuery.pageNum,
          this.variableQuery.pageSize,
          this.groupEnabled ? this.variableQuery.varGroupId : '',
          this.variableQuery.varType || '',
          this.variableQuery.varName || '',
          this.variableQuery.dataIdentifier || ''
        ].join('|')
        if (querySignature !== currentSignature) {
          return
        }
        const values = {}
        (res.rows || []).forEach(row => {
          if (row && row.dataIdentifier) {
            values[row.dataIdentifier] = row
          }
        })
        const rows = this.variableList
        for (let i = 0; i < rows.length; i++) {
          const row = rows[i]
          const latest = values[row.dataIdentifier]
          if (!latest) {
            continue
          }
          if (row.currentValue !== latest.currentValue) {
            this.$set(row, 'currentValue', latest.currentValue)
          }
          if (latest.realtimeUpdateTime && row.realtimeUpdateTime !== latest.realtimeUpdateTime) {
            this.$set(row, 'realtimeUpdateTime', latest.realtimeUpdateTime)
          }
          this.$set(this.realtimeMap, row.dataIdentifier, {
            dataIdentifier: row.dataIdentifier,
            currentValue: latest.currentValue,
            updateTime: latest.realtimeUpdateTime
          })
        }
      }).catch(() => {
        // 兜底失败不打扰用户，下一轮或 MQTT 推送会继续对齐
      })
    },
    /**
     * 合并同一动画帧内的多条 MQTT 推送，再增量写入行数据，避免整表 map 触发 el-table 全量重绘。
     */
    enqueueRealtime(list) {
      if (!Array.isArray(list) || !list.length) {
        return
      }
      if (!this.pendingRealtimeMap) {
        this.pendingRealtimeMap = Object.create(null)
      }
      list.forEach(item => {
        if (item && item.dataIdentifier) {
          this.pendingRealtimeMap[item.dataIdentifier] = item
        }
      })
      if (this.realtimeFlushRaf != null) {
        return
      }
      this.realtimeFlushRaf = window.requestAnimationFrame(() => {
        this.realtimeFlushRaf = null
        this.flushRealtime()
      })
    },
    flushRealtime() {
      const pending = this.pendingRealtimeMap
      this.pendingRealtimeMap = null
      if (!pending) {
        return
      }
      const rows = this.variableList
      const pageIdentifiers = Object.create(null)
      for (let i = 0; i < rows.length; i++) {
        if (rows[i].dataIdentifier) {
          pageIdentifiers[rows[i].dataIdentifier] = true
        }
      }
      // 只缓存当前页变量的实时值，避免设备 2000+ 变量时 realtimeMap 无限增长
      Object.keys(pending).forEach(id => {
        if (pageIdentifiers[id]) {
          this.$set(this.realtimeMap, id, pending[id])
        }
      })
      for (let i = 0; i < rows.length; i++) {
        const row = rows[i]
        const realtime = pending[row.dataIdentifier]
        if (!realtime) {
          continue
        }
        if (row.currentValue !== realtime.currentValue) {
          this.$set(row, 'currentValue', realtime.currentValue)
        }
        // 上行报文里没有时间戳时保持原值，避免把已知的更新时间刷成空
        if (realtime.updateTime && row.realtimeUpdateTime !== realtime.updateTime) {
          this.$set(row, 'realtimeUpdateTime', realtime.updateTime)
        }
      }
    },
    clearRealtimeFlush() {
      if (this.realtimeFlushRaf != null) {
        window.cancelAnimationFrame(this.realtimeFlushRaf)
        this.realtimeFlushRaf = null
      }
      this.pendingRealtimeMap = null
    },
    normalizeVariableKey(value) {
      if (value == null || value === '') {
        return ''
      }
      return String(value).trim()
    },
    resolveAlarmStateKey(dataIdentifier) {
      const key = this.normalizeVariableKey(dataIdentifier)
      if (!key) {
        return ''
      }
      if (this.alarmingVariableSet[key]) {
        return key
      }
      return this.alarmingVariableKeyIndex[key.toLowerCase()] || ''
    },
    rebuildAlarmingVariableKeyIndex(set) {
      const index = Object.create(null)
      Object.keys(set || {}).forEach(key => {
        index[String(key).toLowerCase()] = key
      })
      this.alarmingVariableKeyIndex = index
    },
    applyAlarmingVariableStatuses(list) {
      const set = {}
      const tipLines = {}
      ;(list || []).forEach(item => {
        if (typeof item === 'string') {
          const key = this.normalizeVariableKey(item)
          if (key) {
            set[key] = true
          }
          return
        }
        if (!item) {
          return
        }
        const key = this.normalizeVariableKey(item.variable || item.dataIdentifier)
        if (!key) {
          return
        }
        set[key] = true
        const line = item.content || item.ruleName || ''
        if (!line) {
          return
        }
        if (!tipLines[key]) {
          tipLines[key] = []
        }
        if (tipLines[key].indexOf(line) === -1) {
          tipLines[key].push(line)
        }
      })
      const tips = {}
      Object.keys(tipLines).forEach(key => {
        tips[key] = tipLines[key].join('\n')
      })
      this.alarmingVariableSet = set
      this.alarmingVariableTips = tips
      this.rebuildAlarmingVariableKeyIndex(set)
    },
    patchAlarmingFromEvent(event) {
      if (!event) {
        return
      }
      const message = event.message || event.ruleName
      if (!message) {
        return
      }
      const variables = Array.isArray(event.alarmVariables) ? event.alarmVariables.slice() : []
      if (event.varName) {
        variables.push(event.varName)
      }
      if (!variables.length) {
        return
      }
      const set = Object.assign({}, this.alarmingVariableSet)
      const tips = Object.assign({}, this.alarmingVariableTips)
      variables.forEach(variable => {
        const key = this.normalizeVariableKey(variable)
        if (!key) {
          return
        }
        set[key] = true
        tips[key] = message
      })
      this.alarmingVariableSet = set
      this.alarmingVariableTips = tips
      this.rebuildAlarmingVariableKeyIndex(set)
    },
    mergeStoreAlarmMessage() {
      const event = this.$store.state.iotAlert.latestAlarmEvent
      if (!event || !this.device || !this.device.deviceNo) {
        return
      }
      const sameDevice = String(event.deviceNo || '') === String(this.device.deviceNo)
        || (event.deviceId != null && String(event.deviceId) === String(this.device.deviceId))
      if (!sameDevice || event.recovered || event.event === 'recovery' || event.alarmState === 'RECOVERED') {
        return
      }
      const message = event.message || event.ruleName
      if (!message) {
        return
      }
      if (Array.isArray(event.alarmVariables) && event.alarmVariables.length) {
        this.patchAlarmingFromEvent(event)
        return
      }
      const tips = Object.assign({}, this.alarmingVariableTips)
      Object.keys(this.alarmingVariableSet).forEach(key => {
        if (!tips[key]) {
          tips[key] = message
        }
      })
      this.alarmingVariableTips = tips
    },
    scheduleAlarmingVariablesReload() {
      if (this.alarmingReloadTimer != null) {
        window.clearTimeout(this.alarmingReloadTimer)
      }
      this.alarmingReloadTimer = window.setTimeout(() => {
        this.alarmingReloadTimer = null
        this.loadAlarmingVariables()
      }, 400)
    },
    clearAlarmingReloadTimer() {
      if (this.alarmingReloadTimer != null) {
        window.clearTimeout(this.alarmingReloadTimer)
        this.alarmingReloadTimer = null
      }
    },
    loadAlarmingVariables() {
      if (!this.device || !this.device.deviceNo) {
        this.alarmingVariableSet = {}
        this.alarmingVariableTips = {}
        this.alarmingVariableKeyIndex = {}
        return Promise.resolve()
      }
      return getAlarmingVariables(this.device.deviceNo).then(response => {
        this.applyAlarmingVariableStatuses(response.data)
        this.mergeStoreAlarmMessage()
      }).catch(() => {
        this.alarmingVariableSet = {}
        this.alarmingVariableTips = {}
        this.alarmingVariableKeyIndex = {}
      })
    },
    isVariableInAlarm(row) {
      return !!(row && row.dataIdentifier && this.resolveAlarmStateKey(row.dataIdentifier))
    },
    alarmTooltipContent(row) {
      const stateKey = row && row.dataIdentifier ? this.resolveAlarmStateKey(row.dataIdentifier) : ''
      if (!stateKey) {
        return ''
      }
      return this.alarmingVariableTips[stateKey] || ''
    },
    showAlarmValueTooltip(row) {
      return this.isVariableInAlarm(row) && !!this.alarmTooltipContent(row)
    },
    currentValueClass(row) {
      if (!this.hasCurrentValue(row)) {
        return 'cell-value--normal'
      }
      return this.isVariableInAlarm(row) ? 'cell-value--alarm' : 'cell-value--normal'
    },
    hasCurrentValue(row) {
      return row.currentValue !== undefined && row.currentValue !== null && row.currentValue !== ''
    },
    shouldShowUnit(row) {
      if (!row.varUnit || !this.hasCurrentValue(row)) return false
      if (row.dataType === 'SWITCH' || row.dataFormat === 'BOOL') return false
      if (row.dataType === 'ENUM') return false
      return true
    },
    isDirectWritable(row) {
      return !!row && row.varType === 'DIRECT'
        && (row.rwMode === 'RW' || row.rwMode === 'WO')
    },
    canWriteInCell(row) {
      if (this.isDeviceDisabled) return false
      if (!this.isDirectWritable(row)) return false
      if (this.isSwitchVariable(row)) return !this.hasCurrentValue(row)
      return true
    },
    switchDisabledTip(row) {
      if (this.isDeviceDisabled) return this.$t('device.variable.disabledOperation')
      if (this.isDeviceOffline) return this.$t('device.variable.offlineOperation')
      if (!this.isDirectWritable(row)) return this.$t('device.variable.readonlyOperation')
      if (!checkPermi(['data:runtime:write'])) return this.$t('device.variable.readonlyOperation')
      return ''
    },
    resolveMappedValue(row) {
      if (!this.hasCurrentValue(row)) {
        return { raw: '', label: '', detail: '' }
      }
      const raw = String(row.currentValue)
      let option = null
      if (row.dataType === 'SWITCH' || row.dataFormat === 'BOOL') {
        option = this.switchOptions(row).find(item => String(item.value).toLowerCase() === raw.toLowerCase())
      } else if (row.dataType === 'ENUM') {
        option = this.enumOptions(row).find(item => String(item.value) === raw)
      }
      if (!option) {
        return { raw, label: raw, detail: raw }
      }
      return {
        raw,
        label: option.label,
        detail: option.label + ' (' + raw + ')'
      }
    },
    formatCurrentValue(row) {
      if (!this.hasCurrentValue(row)) return this.$t('device.variable.notReported')
      if (row.dataType === 'SWITCH' || row.dataFormat === 'BOOL' || row.dataType === 'ENUM') {
        return this.resolveMappedValue(row).label
      }
      if (row.dataType === 'NUMBER') {
        // 精度口径与历史曲线、下发回显共用 utils/iotVarValue 的实现
        return formatNumberByPrecision(row.currentValue, row.numberFormat)
      }
      return String(row.currentValue)
    },
    formatCurrentValueDetail(row) {
      return this.resolveMappedValue(row).detail
    },
    showValueRawTooltip(row) {
      if (!this.hasCurrentValue(row)) return false
      if (!(row.dataType === 'ENUM' || row.dataType === 'SWITCH' || row.dataFormat === 'BOOL')) return false
      const mapped = this.resolveMappedValue(row)
      return Boolean(mapped.label) && mapped.label !== mapped.detail
    },
    isSwitchVariable(row) {
      return row.varType === 'DIRECT' && (row.dataType === 'SWITCH' || row.dataFormat === 'BOOL')
    },
    switchRawValues(row) {
      const values = {
        BOOLEAN: { on: 'true', off: 'false' },
        NUMBER: { on: '1', off: '0' },
        ON_OFF: { on: 'ON', off: 'OFF' }
      }
      return values[row.switchValueMode || 'BOOLEAN'] || values.BOOLEAN
    },
    switchControlValue(row) {
      const values = this.switchRawValues(row)
      if (!this.hasCurrentValue(row)) return values.off
      const current = String(row.currentValue).toLowerCase()
      return current === values.on.toLowerCase() ? values.on : values.off
    },
    isSwitchOn(row) {
      const values = this.switchRawValues(row)
      if (!this.hasCurrentValue(row)) return false
      return String(row.currentValue).toLowerCase() === values.on.toLowerCase()
    },
    isSwitchSubmitting(row) {
      return Boolean(this.switchSubmittingMap[row.varItemId])
    },
    handleSwitchChange(row, targetValue) {
      if (!this.ensureDeviceEnabled() || !this.ensureDeviceOnline()
          || !this.isDirectWritable(row) || this.isSwitchSubmitting(row) || !checkPermi(['data:runtime:write'])) {
        this.$forceUpdate()
        return
      }
      const option = this.switchOptions(row).find(item => item.value === targetValue)
      const targetLabel = option ? option.label : targetValue
      this.$confirm(
        this.$t('device.variable.switchConfirm', { name: row.varName, label: targetLabel, value: targetValue }),
        this.$t('device.variable.switchConfirmTitle'),
        {
          confirmButtonText: this.$t('device.variable.confirmWrite'),
          cancelButtonText: this.$t('common.action.cancel'),
          type: 'warning'
        }
      ).then(() => {
        this.$set(this.switchSubmittingMap, row.varItemId, true)
        return writeDeviceVariable({
          deviceId: this.device.deviceId,
          varItemId: row.varItemId,
          value: String(targetValue)
        }).then(() => {
          this.$message.success(this.$t('device.variable.switchCommandSent'))
        }).finally(() => {
          this.$delete(this.switchSubmittingMap, row.varItemId)
        })
      }).catch(() => {
        this.$forceUpdate()
      })
    },
    varTypeLabel(value) {
      const item = this.varTypeOptions.find(option => option.value === value)
      return item ? this.$t(`device.templatePicker.${item.key}`) : (value || '-')
    },
    /**
     * 操作列自适应宽度。
     *
     * 操作列里的按钮个数随变量类型变化（录入型多一个「手动录入」）、
     * 文案宽度随语言变化，写死宽度只能按最宽情况取值，结果在绝大多数行里留出一大片空白。
     * 这里直接量当前页渲染出来的按钮，取单行所需的最大宽度：
     * 首次测量直接取精确值，之后只增不减，翻页时列宽保持稳定、不会左右抖动。
     *
     * @returns {boolean} 是否量到了有效内容（false 表示表格还没渲染出数据行，需要重试）
     */
    measureActionColumnWidth() {
      const table = this.$refs.variableTable
      const tableEl = table && table.$el
      if (!tableEl) {
        return false
      }
      const cells = Array.prototype.slice.call(tableEl.querySelectorAll('.scada-action-column .cell'))
      let maxContentWidth = 0
      let horizontalPadding = 0
      cells.forEach(cell => {
        const buttons = Array.prototype.slice.call(cell.querySelectorAll('.el-button'))
        if (!buttons.length) {
          // 表头单元格 / 固定列占位单元格没有按钮，跳过
          return
        }
        const contentWidth = buttons.reduce((total, button) => {
          const style = window.getComputedStyle(button)
          return total
            + button.getBoundingClientRect().width
            + (parseFloat(style.marginLeft) || 0)
            + (parseFloat(style.marginRight) || 0)
        }, 0)
        if (contentWidth <= maxContentWidth) {
          return
        }
        // 取最宽那一行自身的单元格内边距，表头与数据行的 padding 并不相同
        const cellStyle = window.getComputedStyle(cell)
        maxContentWidth = contentWidth
        horizontalPadding = (parseFloat(cellStyle.paddingLeft) || 0) + (parseFloat(cellStyle.paddingRight) || 0)
      })
      if (!maxContentWidth) {
        return false
      }
      // 内容 + 单元格左右内边距 + 呼吸余量
      const fittedWidth = Math.ceil(maxContentWidth + horizontalPadding) + ACTION_COLUMN_WIDTH_BUFFER
      if (fittedWidth > this.actionColumnWidth || !this.actionColumnWidthMeasured) {
        this.actionColumnWidth = fittedWidth
      }
      this.actionColumnWidthMeasured = true
      return true
    },
    /**
     * 等表格把新数据渲染完成后再量。
     * el-table 的行是异步渲染的，页面首次进入时可能还量不到按钮，这里做有限次重试。
     * 用 setTimeout 而不是 requestAnimationFrame：后台标签页里 rAF 会被挂起，测量会一直不生效。
     */
    scheduleActionColumnMeasure(attempt = 0) {
      if (this._isDestroyed) {
        return
      }
      this.$nextTick(() => {
        window.setTimeout(() => {
          if (this.measureActionColumnWidth() || this._isDestroyed) {
            return
          }
          if (attempt >= ACTION_COLUMN_MEASURE_MAX_ATTEMPT) {
            return
          }
          window.setTimeout(() => {
            this.scheduleActionColumnMeasure(attempt + 1)
          }, ACTION_COLUMN_MEASURE_RETRY_DELAY)
        }, 0)
      })
    },
    /** 语言 / 设备切换后按新文案重新测量 */
    resetActionColumnWidth() {
      this.actionColumnWidth = ACTION_COLUMN_DEFAULT_WIDTH
      this.actionColumnWidthMeasured = false
      this.scheduleActionColumnMeasure()
    },
    dataFormatLabel(row) {
      if (row.varType === 'INPUT') return row.inputDataType === 'TEXT' ? this.$t('device.templatePicker.text') : this.$t('device.templatePicker.number')
      if (row.varType === 'CALC') return this.$t('device.templatePicker.number')
      const type = row.dataType || (row.dataFormat === 'STRING' ? 'TEXT' : row.dataFormat === 'BOOL' ? 'SWITCH' : 'NUMBER')
      const key = { NUMBER: 'number', TEXT: 'text', SWITCH: 'switch', ENUM: 'enum' }[type]
      return key ? this.$t(`device.templatePicker.${key}`) : '-'
    },
    /**
     * 「读写」列的展示文案。
     *
     * 不能只按 rwMode 判断，因为三种变量的语义完全不同：
     *   INPUT  录入型 —— 平台写入、设备不读，本质是【只写】
     *                   （接口按变量类型展示，不依赖库里的 rw_mode 字段）
     *   CALC   运算型 —— 平台算出来的，天然【只读】
     *   DIRECT 直采型 —— 按配置的 rwMode：RW=读写，WO=只写，RO=只读
     */
    rwModeLabel(row) {
      if (!row) return '-'
      if (row.varType === 'INPUT') return this.$t('device.templatePicker.writeOnly')
      if (row.varType === 'CALC') return this.$t('device.templatePicker.readonly')
      if (row.rwMode === 'WO') return this.$t('device.templatePicker.writeOnly')
      return row.rwMode === 'RW'
        ? this.$t('device.templatePicker.writable')
        : this.$t('device.templatePicker.readonly')
    },
    storageLabel(row) {
      if (row.varType === 'CALC') {
        return row.calcStorageMode === 'ALL' || row.storageAll === '1'
          ? this.$t('device.templatePicker.storeAll')
          : this.$t('device.templatePicker.storeChange')
      }
      if (row.varType === 'INPUT') return this.$t('device.templatePicker.storeAll')
      const mode = row.storageMode || (row.storageAll === '1' ? 'ALL' : row.storageTimed === '1' ? 'INTERVAL' : 'CHANGE')
      const key = { ALL: 'storeAll', CHANGE: 'storeChange', INTERVAL: 'storeInterval' }[mode]
      const label = key ? this.$t(`device.templatePicker.${key}`) : '-'
      if (mode === 'INTERVAL' && row.storageIntervalSeconds) {
        return `${label} (${this.$t('device.templatePicker.seconds', { count: row.storageIntervalSeconds })})`
      }
      return label
    },
    parseEnumOptions(raw) {
      try {
        const options = typeof raw === 'string' ? JSON.parse(raw) : raw
        return Array.isArray(options) ? options : []
      } catch (e) {
        return []
      }
    },
    enumOptions(row) {
      if (!row) {
        return []
      }
      if (Array.isArray(row.parsedEnumOptions)) {
        return row.parsedEnumOptions
      }
      const parsed = this.parseEnumOptions(row.enumOptions)
      this.$set(row, 'parsedEnumOptions', parsed)
      return parsed
    },
    switchOptions(row) {
      const values = this.switchRawValues(row)
      return [
        { value: values.on, label: row.switchOnLabel || this.$t('device.variable.switchOn') },
        { value: values.off, label: row.switchOffLabel || this.$t('device.variable.switchOff') }
      ]
    },
    openWriteDialog(row) {
      if (!this.ensureDeviceEnabled()) return
      if (!this.ensureDeviceOnline()) return
      this.activeVariable = row
      if (this.hasCurrentValue(row)) {
        if (row.dataType === 'NUMBER') {
          this.runtimeValue = Number(row.currentValue)
        } else if (row.dataType === 'ENUM' || row.dataType === 'TEXT') {
          this.runtimeValue = row.currentValue
        } else if (row.dataType === 'SWITCH' || row.dataFormat === 'BOOL') {
          this.runtimeValue = this.switchControlValue(row)
        } else {
          this.runtimeValue = null
        }
      } else if (this.isSwitchVariable(row)) {
        this.runtimeValue = this.switchRawValues(row).off
      } else {
        this.runtimeValue = null
      }
      this.writeDialogVisible = true
    },
    openInputDialog(row) {
      if (!this.ensureDeviceEnabled()) return
      this.activeVariable = row
      if (this.hasCurrentValue(row)) {
        this.runtimeValue = row.inputDataType === 'NUMBER' ? Number(row.currentValue) : row.currentValue
      } else {
        this.runtimeValue = row.inputDataType === 'NUMBER' && row.defaultValue != null ? Number(row.defaultValue) : row.defaultValue
      }
      this.inputDialogVisible = true
    },
    submitWrite() {
      if (!this.ensureDeviceEnabled()) return
      if (!this.ensureDeviceOnline()) return
      if (!this.activeVariable || this.runtimeValue === null || this.runtimeValue === '') {
        this.$message.warning(this.$t('device.variable.writeValueRequired'))
        return
      }
      this.runtimeSubmitting = true
      writeDeviceVariable({ deviceId: this.device.deviceId, varItemId: this.activeVariable.varItemId, value: String(this.runtimeValue) }).then(() => {
        this.$message.success(this.$t('device.variable.writeCommandSent'))
        this.writeDialogVisible = false
      }).finally(() => { this.runtimeSubmitting = false })
    },
    /** 主动采集仅支持直采变量。 */
    canCollect(row) {
      return !this.isDeviceDisabled && !!row && row.varType === 'DIRECT'
    },
    handleCollect(row) {
      if (!this.canCollect(row)) return
      if (!this.ensureDeviceEnabled()) return
      if (!this.ensureDeviceOnline()) return
      const varName = row.varName || row.dataIdentifier || this.$t('device.variable.defaultVariableName')
      this.$confirm(
        this.$t('device.variable.collectConfirm', { name: varName }),
        this.$t('device.variable.collectConfirmTitle'),
        {
          confirmButtonText: this.$t('device.variable.confirmCollect'),
          cancelButtonText: this.$t('common.action.cancel'),
          type: 'warning'
        }
      ).then(() => {
        return collectDeviceVariable({ deviceId: this.device.deviceId, varItemId: row.varItemId })
      }).then(() => {
        this.$message.success(this.$t('device.variable.collectCommandSent'))
      }).catch(() => {})
    },
    submitInput() {
      if (!this.ensureDeviceEnabled()) return
      if (!this.activeVariable || this.runtimeValue === null || this.runtimeValue === '') {
        this.$message.warning(this.$t('device.variable.inputValueRequired'))
        return
      }
      this.runtimeSubmitting = true
      inputDeviceVariable({ deviceId: this.device.deviceId, varItemId: this.activeVariable.varItemId, value: String(this.runtimeValue) }).then(response => {
        // ★ 顺序很重要：先给反馈、先关窗，再刷新表格。
        //
        // 原来这里把 applyRealtime() 放在最前面，一旦它内部抛错
        //（比如表格还没渲染完、行数据缺失、某个字段是 undefined），
        // 后面的"成功提示"和"关闭弹窗"就都被跳过了 ——
        // 表现就是"录入其实成功了，但弹窗一直不关、也没提示"。
        this.$message.success(this.$t('device.variable.inputSuccess'))
        this.inputDialogVisible = false

        // 刷新列表，把最新值显示出来。
        //
        // 说明：这里原来调的是 this.applyRealtime(...)，但组件里【没有这个方法】，
        // 调用时直接抛 "applyRealtime is not a function"，被 try/catch 吃掉，
        // 结果就是"录入成功了、弹窗也关了，但表格里的当前值不变"。
        //
        // 组件里真正负责加载的是 loadVariableOverview()：
        // 它一次性拉「当前页变量 + 当前页实时值 + 告警」，
        // 并把 currentValue / realtimeUpdateTime 组装进 variableList，
        // 所以录完之后直接调它就能拿到最新值。
        this.loadVariableOverview()
      }).catch(() => {
        // 失败时保持弹窗打开，方便用户改值重试。
        // 错误提示由 request 拦截器统一弹出，这里不再重复提示。
      }).finally(() => { this.runtimeSubmitting = false })
    },
    /**
     * 历史曲线仅支持：直采数值型、录入数值型、运算变量。
     */
    /** 是否是录入型变量（INPUT：靠人工录入，不是设备上报） */
    isInputVariable(row) {
      return !!row && row.varType === 'INPUT'
    },
    /**
     * 当前值"空"的时候显示什么。
     *
     * 直采/运算类变量没值是"设备还没上报"，显示「未上报」；
     * 但录入型变量本来是靠人工录入的，说"未上报"不准确，
     * 显示「录入」更符合它的实际含义 —— 提示用户去点"手动录入"。
     */
    emptyValueLabel(row) {
      return this.isInputVariable(row)
        ? this.$t('device.variable.emptyInputHint')
        : this.$t('device.variable.notReported')
    },
    canViewHistory(row) {
      if (!row) {
        return false
      }
      if (row.varType === 'CALC') {
        return true
      }
      if (row.varType === 'INPUT') {
        return row.inputDataType === 'NUMBER'
      }
      if (row.varType === 'DIRECT') {
        const dataType = row.dataType
          || (row.dataFormat === 'STRING' ? 'TEXT' : row.dataFormat === 'BOOL' ? 'SWITCH' : 'NUMBER')
        return dataType === 'NUMBER'
      }
      return false
    },
    handleViewHistory(row) {
      if (!this.canViewHistory(row)) {
        return
      }
      if (!this.device || !this.device.deviceId) {
        this.$message.warning(this.$t('device.variable.deviceInfoMissing'))
        return
      }
      if (!row || !row.dataIdentifier) {
        this.$message.warning(this.$t('device.variable.identifierMissing'))
        return
      }
      const query = {
        deviceId: String(this.device.deviceId),
        dataIdentifier: row.dataIdentifier
      }
      if (this.device.deptId != null && this.device.deptId !== '') {
        query.deptId = String(this.device.deptId)
      }
      const resolved = this.$router.resolve({ name: 'ViewHistoryData', query })
      if (resolved.route.matched.length) {
        this.$router.push({ name: 'ViewHistoryData', query })
      } else {
        this.$router.push({ path: '/data/ViewHistoryData', query })
      }
    }
  }
}
</script>

<style scoped lang="scss">
.variable-overview {
  padding: 0;
}

.variable-overview--embedded .variable-panel {
  padding: 0;
  border: none;
  box-shadow: none;
  border-radius: 0;
}

.variable-overview--embedded .variable-panel__header {
  margin-bottom: 12px;
}

.variable-overview--embedded .panel-title {
  display: none;
}

.variable-disabled-tip {
  margin-bottom: 12px;
}

.variable-panel {
  background: #fff;
  padding: 20px;
  box-shadow: 0 2px 12px 0 rgba(0, 0, 0, 0.05);
  border: 1px solid #ebeef5;
  border-radius: 8px;
}

.variable-panel__header {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 16px;
  margin-bottom: 10px;

  .panel-title {
    margin-bottom: 0;
  }
}

.variable-panel__desc {
  margin-top: 6px;
  color: #909399;
  font-size: 12px;
  line-height: 18px;
}

.variable-toolbar {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 8px;
  justify-content: flex-end;
}

.variable-toolbar__select {
  width: 128px;
}

.variable-toolbar__input {
  width: 200px;
}

.variable-toolbar__input--identifier {
  width: 160px;
}

.variable-panel ::v-deep .pagination-container {
  margin-top: 12px;
}

/* 分组切换：整条连成一段的分段控件，组与组之间不留缝。
   每格自带 1px 边框、相邻格用 -1px 外边距叠成一条线，
   因此左右分隔线与上下外框同色同粗细，选中格与未选中格外形尺寸完全一致。
   分组多时整条横向滚动，不换行、不把表格往下顶 */
.variable-group-tabs {
  display: inline-flex;
  align-items: center;
  gap: 0;
  max-width: 100%;
  margin-bottom: 12px;
  overflow-x: auto;
  overflow-y: hidden;
  scrollbar-width: thin;
}
.variable-group-tabs::-webkit-scrollbar {
  height: 6px;
}
.variable-group-tabs::-webkit-scrollbar-thumb {
  background: #dcdfe6;
  border-radius: 3px;
}
.variable-group-tab {
  position: relative;
  display: inline-flex;
  align-items: center;
  flex: 0 0 auto;
  max-width: 180px;
  height: 28px;
  padding: 0 14px;
  /* 相邻格边框重叠成一条，避免出现 2px 双线 */
  margin-left: -1px;
  border: 1px solid #dcdfe6;
  border-radius: 0;
  background: #fff;
  color: #606266;
  font-size: 13px;
  line-height: 1;
  cursor: pointer;
  user-select: none;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  transition: background-color .15s ease, color .15s ease, border-color .15s ease;
}
.variable-group-tab:first-child {
  margin-left: 0;
  border-radius: 6px 0 0 6px;
}
.variable-group-tab:last-child {
  border-radius: 0 6px 6px 0;
}
/* 只有一个分组时两端都是圆角 */
.variable-group-tab:only-child {
  border-radius: 6px;
}
.variable-group-tab:hover {
  z-index: 1;
  border-color: var(--color-primary, #0267d4);
  background: var(--color-primary-light-9, #f2f6fc);
  color: var(--color-primary, #0267d4);
}
/* 选中态只用底色 + 文字色区分。
   不要改 font-weight：字重变化会让该段变宽，相邻分组整体位移，切换时出现抖动 */
.variable-group-tab.is-active {
  z-index: 2;
  border-color: var(--color-primary, #0267d4);
  background: var(--color-primary, #0267d4);
  color: #fff;
}

.variable-table {
  border: 1px solid #ebeef5;
  border-top: none;
  border-radius: 6px;
  overflow: hidden;
}

.variable-table ::v-deep .el-table__header th {
  padding: 8px 0;
  background: #fafbfc;
  color: #606266;
  font-size: 13px;
  font-weight: 600;
  border-top: 1px solid #ebeef5;
}

.variable-table ::v-deep .el-table__body td {
  padding: 8px 0;
  color: #303133;
  font-size: 13px;
  border-bottom: 1px solid #f0f2f5;
}

.variable-table ::v-deep .el-table__body tr:hover > td {
  background-color: var(--color-primary-light-9) !important;
}

.variable-table ::v-deep .el-table::before {
  display: none;
}

.switch-value-wrap {
  display: flex;
  align-items: center;
  gap: 8px;
  min-height: 28px;
}

.switch-value-label {
  color: #303133;
  font-size: 14px;
  font-weight: 600;
  white-space: nowrap;
}

.switch-tooltip-wrap {
  display: inline-flex;
  vertical-align: middle;
}

.value-empty-tag {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  height: 24px;
  padding: 0 10px;
  border: 1px dashed #dcdfe6;
  border-radius: 12px;
  background: #fafafa;
  color: #909399;
  font-size: 12px;
  line-height: 1;
  white-space: nowrap;
}

/* 录入型变量没值时显示「录入」：用主色调，暗示这是人工录入的入口，
   和直采变量的「未上报」（灰色）区分开。 */
.value-empty-tag--input {
  color: var(--el-color-primary, #409eff) !important;
}


.value-empty-tag i {
  font-size: 14px;
  color: #c0c4cc;
}

.switch-status {
  color: #909399;
  font-size: 12px;
  white-space: nowrap;
}

.cell-value {
  color: #303133;
}

.cell-value--large {
  display: inline-block;
  font-size: 18px;
  font-weight: 600;
  line-height: 28px;
}

.cell-value--alarm {
  color: #ff0080;
}

.cell-value--recovery {
  color: #00c896;
}

.cell-value--normal {
  color: #303133;
}

.switch-value-label.cell-value--alarm,
.switch-value-label.cell-value--normal {
  font-size: 18px;
  font-weight: 600;
  line-height: 28px;
}

.label-help {
  margin-left: 2px;
  color: #c0c4cc;
  cursor: help;
  vertical-align: middle;
  flex-shrink: 0;
}

.value-with-unit {
  display: inline-flex;
  align-items: center;
  gap: 4px;
}

.value-write-btn {
  margin-left: 2px;
  padding: 0;
  font-size: 16px;
  color: #909399;
}

.value-write-btn:hover,
.value-write-btn:focus {
  color: var(--color-primary);
}

.cell-unit {
  color: #909399;
  font-size: 13px;
  font-weight: 500;
  white-space: nowrap;
}

.cell-placeholder {
  color: #c0c4cc !important;
}

@media (max-width: 992px) {
  .variable-panel__header {
    flex-direction: column;
  }

  .variable-toolbar {
    justify-content: flex-start;
    width: 100%;
  }

  .variable-toolbar__input {
    flex: 1;
    min-width: 160px;
  }
}
</style>
