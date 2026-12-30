<template>
  <div class="app-container history-page">
    <div v-if="showTip" class="page-tip">
      <i class="el-icon-info page-tip__icon" />
      <div class="page-tip__main">
        <div class="page-tip__item">
          <span class="page-tip__tag">{{ $t('history.tipTag') }}</span>
          <span class="page-tip__text">{{ $t('history.tipDesc') }}</span>
        </div>
      </div>
      <i class="el-icon-close page-tip__close" @click="closeQuickTip" />
    </div>

    <!-- 查询构建区 -->
    <el-card shadow="never" class="query-card">
      <div v-for="(row, index) in rows" :key="index" class="query-row">
        <el-cascader
          v-model="row.deptId"
          :options="deptOptions"
          :props="deptCascaderProps"
          :placeholder="$t('history.placeholderDept')"
          size="small"
          clearable
          filterable
          class="query-row__dept"
          @change="handleDeptChange(row)"
        />
        <el-select
          v-model="row.deviceId"
          :placeholder="$t('history.placeholderDevice')"
          size="small"
          clearable
          filterable
          class="query-row__device"
          @change="handleDeviceChange(row)"
        >
          <el-option
            v-for="item in row.deviceOptions"
            :key="item.deviceId"
            :label="item.deviceName"
            :value="item.deviceId"
          />
        </el-select>
        <grouped-variable-select
          v-model="row.varItems"
          :options="row.varOptions"
          :groups="row.groupList"
          :group-enabled="row.groupEnabled"
          :placeholder="$t('history.placeholderVariable')"
          :search-placeholder="$t('history.varSelectSearch')"
          :empty-text="$t('history.varSelectEmpty')"
          size="small"
          class="query-row__var"
        />
        <el-button
          v-if="rows.length > 1"
          type="text"
          class="query-row__remove"
          @click="removeRow(index)"
        >{{ $t('history.remove') }}</el-button>
      </div>

      <div class="query-actions">
        <el-date-picker
          v-model="timeRange"
          type="datetimerange"
          :range-separator="$t('history.rangeSeparator')"
          :start-placeholder="$t('history.startTime')"
          :end-placeholder="$t('history.endTime')"
          value-format="yyyy-MM-dd HH:mm:ss"
          :picker-options="timePickerOptions"
          :clearable="false"
          size="small"
          class="query-actions__time"
        />
        <el-button type="success" plain size="mini" icon="el-icon-plus" @click="addRow">{{ $t('history.addDevice') }}</el-button>
        <el-button type="primary" size="mini" icon="el-icon-search" :loading="loading" @click="handleQuery">{{ $t('common.action.query') }}</el-button>
        <el-button type="warning" size="mini" icon="el-icon-download" @click="handleExport" v-hasPermi="['iot:deviceLog:export']">{{ $t('history.export') }}</el-button>
      </div>
    </el-card>

    <!-- 图表 + 设备信息 -->
    <div class="content-row">
      <el-card shadow="never" class="chart-card">
        <div slot="header" class="chart-card__header">
          <div class="chart-card__title">
            <span>{{ $t('history.chartTitle') }}</span>
            <el-tooltip placement="top" effect="dark" popper-class="chart-card__tooltip-popper">
              <div slot="content" class="chart-card__tooltip">
                <p>{{ $t('history.chartTipAgg', { max: maxPoints }) }}</p>
                <p>{{ $t('history.chartTipNonNumeric') }}</p>
              </div>
              <i class="el-icon-question chart-card__help" />
            </el-tooltip>
          </div>
        </div>
        <div class="chart-card__body">
          <div ref="chart" class="chart-canvas" />
          <div v-if="!hasData" class="chart-empty">
            <span class="chart-empty__text">{{ $t('history.noData') }}</span>
          </div>
        </div>
      </el-card>

      <div v-if="singleDevice && currentDevice" class="side-cards">
        <el-card shadow="never" class="info-card">
          <div slot="header" class="info-card__title">{{ $t('history.deviceInfo') }}</div>
          <el-descriptions :column="1" size="small" :colon="false" class="info-desc">
            <el-descriptions-item :label="$t('history.labelDept')">{{ currentDevice.deptName || '--' }}</el-descriptions-item>
            <el-descriptions-item :label="$t('history.labelDeviceNo')">{{ currentDevice.deviceNo || '--' }}</el-descriptions-item>
            <el-descriptions-item :label="$t('history.labelDeviceName')">{{ currentDevice.deviceName || '--' }}</el-descriptions-item>
            <el-descriptions-item :label="$t('history.labelTemplate')">{{ currentDevice.varTplName || $t('history.unbound') }}</el-descriptions-item>
            <el-descriptions-item :label="$t('history.labelAddress')">{{ currentDevice.addressDetail || '--' }}</el-descriptions-item>
          </el-descriptions>
        </el-card>

        <el-card shadow="never" class="image-card">
          <div slot="header" class="image-card__title">{{ $t('history.labelImage') }}</div>
          <div class="image-card__body">
            <image-preview
              v-if="currentDevice.imagePath"
              :src="currentDevice.imagePath"
              :width="'100%'"
              :height="'100%'"
              class="image-card__preview"
            />
            <div v-else class="image-card__empty">
              <i class="el-icon-picture-outline" />
              <span>{{ $t('history.noImage') }}</span>
            </div>
          </div>
        </el-card>
      </div>
    </div>

    <el-card shadow="never" class="table-card">
      <div slot="header" class="table-card__header">
        <span class="table-card__title">{{ $t('history.tableTitle') }}</span>
        <span v-if="tableTotal > 0" class="table-card__count">{{ $t('history.tableCount', { count: tableTotal }) }}</span>
      </div>
      <el-tabs
        v-if="tableVarOptions.length"
        v-model="activeTableVar"
        class="table-card__tabs"
        @tab-click="handleTableVarChange"
      >
        <el-tab-pane
          v-for="item in tableVarOptions"
          :key="item.key"
          :label="item.label"
          :name="item.key"
        />
      </el-tabs>
      <el-table
        v-loading="loading"
        :data="tablePageData"
        size="small"
        stripe
        border
        :empty-text="$t('history.tableEmpty')"
      >
        <el-table-column :label="$t('history.colTime')" prop="ts" min-width="170" show-overflow-tooltip />
        <el-table-column v-if="tableMultiDevice" :label="$t('history.colDevice')" prop="deviceName" min-width="140" show-overflow-tooltip />
        <el-table-column :label="$t('history.colValue')" prop="value" min-width="120" show-overflow-tooltip />
        <el-table-column :label="$t('history.colQuality')" width="90">
          <template slot-scope="scope">
            <el-tag :type="scope.row.qualityCode === '1' ? 'danger' : 'success'" size="mini">{{ scope.row.quality }}</el-tag>
          </template>
        </el-table-column>
      </el-table>
      <pagination
        v-show="tableTotal > 0"
        :total="tableTotal"
        :page.sync="tablePageNum"
        :limit.sync="tablePageSize"
      />
    </el-card>
  </div>
</template>

<script>
import * as echarts from 'echarts'
import * as XLSX from 'xlsx'
import { debounce } from '@/utils'
import { formatNumberByPrecision, DEFAULT_NUMBER_FORMAT } from '@/utils/iotVarValue'
import { deptTreeSelect } from '@/api/system/user'
import { listDevice, getDevice } from '@/api/iot/device'
import { listVarTplItem } from '@/api/iot/varTplItem'
import { listVarTplGroup } from '@/api/iot/varTplGroup'
import { fetchDeviceHistoryValues } from '@/api/iot/deviceRealtime'
import GroupedVariableSelect from '@/components/GroupedVariableSelect'

// 图表单条曲线最大渲染点数，超出做聚合降采样
const MAX_POINTS = 500
const HISTORY_QUICK_TIP_KEY = 'iot-history-quick-tip-closed'

// Apple 系统色板
const CURVE_COLORS = [
  '#007AFF', '#34C759', '#FF9500', '#AF52DE', '#FF2D55',
  '#5AC8FA', '#5856D6', '#FF3B30', '#00C7BE', '#FFCC00'
]

export default {
  name: 'ViewHistoryData',
  components: { GroupedVariableSelect },
  data() {
    return {
      maxPoints: MAX_POINTS,
      showTip: true,
      loading: false,
      deptOptions: [],
      deptCascaderProps: {
        value: 'id',
        label: 'label',
        children: 'children',
        emitPath: false,
        checkStrictly: true
      },
      rows: [this.createRow()],
      timeRange: this.buildDefaultTimeRange(),
      chart: null,
      _resizeObserver: null,
      _resizeHandler: null,
      _sidebarElm: null,
      _sidebarTransitionHandler: null,
      _chartInitScheduled: false,
      seriesColorMap: {},
      seriesFormatMap: {},
      seriesUnitMap: {},
      hasData: false,
      tableDataMap: {},
      tableVarOptions: [],
      activeTableVar: '',
      tablePageNum: 1,
      tablePageSize: 20,
      tableMultiDevice: false,
      // 最近一次查询的原始结果，供下载使用
      lastQuery: null
    }
  },
  computed: {
    singleDevice() {
      return this.rows.length === 1
    },
    currentDevice() {
      return this.rows.length ? this.rows[0].device : null
    },
    activeTableData() {
      return this.tableDataMap[this.activeTableVar] || []
    },
    tableTotal() {
      return this.activeTableData.length
    },
    tablePageData() {
      const start = (this.tablePageNum - 1) * this.tablePageSize
      return this.activeTableData.slice(start, start + this.tablePageSize)
    },
    timePickerOptions() {
      return {
        shortcuts: [
          { text: this.$t('history.recent5m'), onClick: picker => this.pickRecentRange(picker, 5 * 60 * 1000) },
          { text: this.$t('history.recent30m'), onClick: picker => this.pickRecentRange(picker, 30 * 60 * 1000) },
          { text: this.$t('history.recent1h'), onClick: picker => this.pickRecentRange(picker, 60 * 60 * 1000) },
          { text: this.$t('history.recent2h'), onClick: picker => this.pickRecentRange(picker, 2 * 60 * 60 * 1000) },
          { text: this.$t('history.recent1d'), onClick: picker => this.pickRecentRange(picker, 24 * 60 * 60 * 1000) },
          { text: this.$t('history.recent3d'), onClick: picker => this.pickRecentRange(picker, 3 * 24 * 60 * 60 * 1000) },
          { text: this.$t('history.recent7d'), onClick: picker => this.pickRecentRange(picker, 7 * 24 * 60 * 60 * 1000) },
          { text: this.$t('history.recent30d'), onClick: picker => this.pickRecentRange(picker, 30 * 24 * 60 * 60 * 1000) }
        ]
      }
    }
  },
  created() {
    this.initQuickTip()
    this.loadDeptOptions()
  },
  mounted() {
    this.$nextTick(() => this.initResizeListener())
  },
  activated() {
    this.initQuickTip()
    this.initResizeListener()
    this.$nextTick(() => this.resizeChart())
  },
  deactivated() {
    this.destroyResizeListener()
  },
  beforeDestroy() {
    this.destroyResizeListener()
    if (this.chart) {
      this.chart.dispose()
      this.chart = null
    }
  },
  methods: {
    initQuickTip() {
      this.showTip = localStorage.getItem(HISTORY_QUICK_TIP_KEY) !== '1'
    },
    closeQuickTip() {
      this.showTip = false
      localStorage.setItem(HISTORY_QUICK_TIP_KEY, '1')
    },
    createRow() {
      return {
        deptId: null,
        deviceId: null,
        device: null,
        varItems: [],
        deviceOptions: [],
        varOptions: [],
        groupList: [],
        groupEnabled: false
      }
    },
    buildDefaultTimeRange() {
      return this.buildRecentTimeRange(2 * 60 * 60 * 1000)
    },
    buildRecentTimeRange(ms) {
      const end = new Date()
      const begin = new Date(end.getTime() - ms)
      const fmt = '{y}-{m}-{d} {h}:{i}:{s}'
      return [this.parseTime(begin, fmt), this.parseTime(end, fmt)]
    },
    pickRecentRange(picker, ms) {
      const end = new Date()
      const start = new Date(end.getTime() - ms)
      picker.$emit('pick', [start, end])
    },
    loadDeptOptions() {
      deptTreeSelect().then(response => {
        this.deptOptions = this.filterDisabledDept(JSON.parse(JSON.stringify(response.data || [])))
        this.initFromRoute()
      })
    },
    initFromRoute() {
      const query = this.$route.query || {}
      const deviceId = query.deviceId ? Number(query.deviceId) : null
      const dataIdentifier = query.dataIdentifier
      if (!deviceId || !dataIdentifier) {
        return
      }
      const identifiers = String(dataIdentifier).split(',').map(item => item.trim()).filter(Boolean)
      if (!identifiers.length) {
        return
      }
      const row = this.createRow()
      getDevice(deviceId).then(response => {
        const device = response.data || {}
        row.deptId = query.deptId ? Number(query.deptId) : device.deptId
        row.deviceId = deviceId
        row.device = device
        const tasks = []
        if (row.deptId) {
          tasks.push(
            listDevice({ pageNum: 1, pageSize: 999, deptId: row.deptId }).then(res => {
              row.deviceOptions = res.rows || []
              if (!row.deviceOptions.some(item => item.deviceId === deviceId)) {
                row.deviceOptions.unshift(device)
              }
            })
          )
        } else {
          row.deviceOptions = [device]
        }
        if (device.varTplId) {
          tasks.push(this.loadVariables(row, device.varTplId, device))
        }
        return Promise.all(tasks).then(() => {
          const available = new Set((row.varOptions || []).map(item => item.dataIdentifier))
          row.varItems = identifiers.filter(id => available.size === 0 || available.has(id))
          if (!row.varItems.length) {
            row.varItems = identifiers
          }
          this.rows = [row]
          this.$nextTick(() => this.handleQuery())
        })
      }).catch(() => {})
    },
    filterDisabledDept(list) {
      return (list || []).filter(dept => {
        if (dept.disabled) {
          return false
        }
        if (dept.children && dept.children.length) {
          dept.children = this.filterDisabledDept(dept.children)
        }
        return true
      })
    },
    addRow() {
      this.rows.push(this.createRow())
    },
    removeRow(index) {
      this.rows.splice(index, 1)
    },
    handleDeptChange(row) {
      row.deviceId = null
      row.device = null
      row.varItems = []
      row.varOptions = []
      row.groupList = []
      row.groupEnabled = false
      this.loadDevices(row)
    },
    loadDevices(row) {
      if (!row.deptId) {
        row.deviceOptions = []
        return
      }
      listDevice({ pageNum: 1, pageSize: 999, deptId: row.deptId }).then(response => {
        row.deviceOptions = response.rows || []
      }).catch(() => {
        row.deviceOptions = []
      })
    },
    handleDeviceChange(row) {
      row.varItems = []
      row.varOptions = []
      row.groupList = []
      row.groupEnabled = false
      row.device = row.deviceOptions.find(item => item.deviceId === row.deviceId) || null
      if (row.device && row.device.varTplId) {
        this.loadVariables(row, row.device.varTplId, row.device)
      }
    },
    loadVariables(row, varTplId, device) {
      const source = device || row.device || {}
      const enabled = source.groupEnabled === '1' || source.groupEnabled === 1 || source.groupEnabled === true
      row.groupEnabled = !!enabled
      const tasks = [
        listVarTplItem({ varTplId, pageNum: 1, pageSize: 9999 }).then(response => {
          row.varOptions = response.rows || []
        })
      ]
      if (row.groupEnabled) {
        tasks.push(
          listVarTplGroup({ varTplId: Number(varTplId) }).then(response => {
            row.groupList = response.rows || response.data || []
          }).catch(() => {
            row.groupList = []
          })
        )
      } else {
        row.groupList = []
      }
      return Promise.all(tasks).catch(() => {
        row.varOptions = row.varOptions || []
        row.groupList = row.groupList || []
      })
    },
    handleQuery() {
      const [begin, end] = this.timeRange || []
      if (!begin || !end) {
        this.$message.warning(this.$t('history.warnSelectTime'))
        return
      }
      const targets = this.rows.filter(row => row.deviceId && row.varItems.length)
      if (!targets.length) {
        this.$message.warning(this.$t('history.warnSelectDeviceVar'))
        return
      }
      this.loading = true
      const tasks = targets.map(row =>
        fetchDeviceHistoryValues({
          deviceId: row.deviceId,
          dataIdentifier: row.varItems.join(','),
          beginTime: begin,
          endTime: end
        }).then(res => ({ row, data: res.data || [] })).catch(() => ({ row, data: [] }))
      )
      Promise.all(tasks).then(results => {
        const multiDevice = targets.length > 1
        this.lastQuery = { targets, begin, end }
        this.buildChart(results, multiDevice)
        this.buildTableData(results, multiDevice)
        this.loading = false
      }).catch(() => {
        this.resetTableData()
        this.loading = false
      })
    },
    buildChart(results, multiDevice) {
      const series = []
      const seriesFormatMap = {}
      const seriesUnitMap = {}
      results.forEach(({ row, data }) => {
        const nameMap = this.buildVarNameMap(row)
        const formatMap = this.buildVarFormatMap(row)
        const unitMap = this.buildVarUnitMap(row)
        const grouped = {}
        data.forEach(item => {
          if (item.valueDouble === null || item.valueDouble === undefined) {
            return
          }
          const ts = item.ts ? Date.parse(item.ts.replace(/-/g, '/')) : null
          if (!ts) {
            return
          }
          if (!grouped[item.dataIdentifier]) {
            grouped[item.dataIdentifier] = []
          }
          grouped[item.dataIdentifier].push([ts, this.normalizeValue(item.valueDouble)])
        })
        Object.keys(grouped).forEach(identifier => {
          const points = grouped[identifier].sort((a, b) => a[0] - b[0])
          const varName = nameMap[identifier] || identifier
          const seriesName = multiDevice && row.device ? `${row.device.deviceName}-${varName}` : varName
          seriesFormatMap[seriesName] = formatMap[identifier]
          seriesUnitMap[seriesName] = unitMap[identifier]
          series.push({
            name: seriesName,
            type: 'line',
            data: this.downsample(points)
          })
        })
      })
      this.applyCurveStyle(series)
      this.seriesColorMap = series.reduce((map, item, index) => {
        map[item.name] = CURVE_COLORS[index % CURVE_COLORS.length]
        return map
      }, {})
      this.seriesFormatMap = seriesFormatMap
      this.seriesUnitMap = seriesUnitMap
      this.hasData = series.length > 0
      this.$nextTick(() => this.renderChart(series))
    },
    resetTableData() {
      this.tableDataMap = {}
      this.tableVarOptions = []
      this.activeTableVar = ''
      this.tablePageNum = 1
    },
    buildTableData(results, multiDevice) {
      const dataMap = {}
      const optionList = []
      results.forEach(({ row, data }) => {
        const deviceName = row.device ? row.device.deviceName : String(row.deviceId)
        const nameMap = this.buildVarNameMap(row)
        const formatMap = this.buildVarFormatMap(row)
        const unitMap = this.buildVarUnitMap(row)
        const grouped = {}
        ;(data || []).forEach(item => {
          const varName = nameMap[item.dataIdentifier] || item.varName || item.dataIdentifier
          const varKey = multiDevice && row.device ? `${deviceName}-${varName}` : varName
          if (!grouped[varKey]) {
            grouped[varKey] = []
          }
          const raw = item.valueDouble !== null && item.valueDouble !== undefined
            ? item.valueDouble
            : (item.valueText != null ? item.valueText : '')
          let value = typeof raw === 'number'
            ? this.formatNumberText(raw, formatMap[item.dataIdentifier])
            : String(raw == null ? '' : raw)
          const unit = unitMap[item.dataIdentifier]
          if (unit && value !== '') {
            value += ` ${unit}`
          }
          const tsText = item.ts ? String(item.ts) : ''
          grouped[varKey].push({
            ts: tsText,
            deviceName,
            varName,
            value,
            quality: item.quality === '1' ? this.$t('history.qualityAbnormal') : this.$t('history.qualityNormal'),
            qualityCode: item.quality,
            _ts: tsText ? Date.parse(tsText.replace(/-/g, '/')) : 0
          })
        })
        Object.keys(grouped).forEach(varKey => {
          if (!dataMap[varKey]) {
            dataMap[varKey] = []
          }
          dataMap[varKey].push(...grouped[varKey])
        })
      })
      Object.keys(dataMap).forEach(varKey => {
        dataMap[varKey].sort((a, b) => b._ts - a._ts)
        optionList.push({
          key: varKey,
          label: `${varKey}（${dataMap[varKey].length}）`
        })
      })
      this.tableDataMap = dataMap
      this.tableVarOptions = optionList
      this.activeTableVar = optionList.length ? optionList[0].key : ''
      this.tablePageNum = 1
      this.tableMultiDevice = multiDevice
    },
    handleTableVarChange() {
      this.tablePageNum = 1
    },
    applyCurveStyle(series) {
      const single = series.length === 1
      series.forEach((item, index) => {
        const color = CURVE_COLORS[index % CURVE_COLORS.length]
        const pointCount = (item.data || []).length
        const dense = pointCount > 120
        item.smooth = 0.35
        item.symbol = 'circle'
        item.symbolSize = dense ? 5 : 7
        item.showSymbol = true
        item.showAllSymbol = true
        item.connectNulls = true
        item.clip = true
        item.progressive = 400
        item.progressiveThreshold = 800
        item.lineStyle = { width: 2.5, color, cap: 'round', join: 'round' }
        item.itemStyle = { color: '#ffffff', borderColor: color, borderWidth: 2 }
        item.emphasis = {
          scale: true,
          lineStyle: { width: 3 },
          itemStyle: { color: '#ffffff', borderColor: color, borderWidth: 2.5 }
        }
        if (single && pointCount <= 200) {
          item.areaStyle = {
            color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
              { offset: 0, color: this.hexToRgba(color, 0.2) },
              { offset: 1, color: this.hexToRgba(color, 0) }
            ])
          }
        } else {
          item.areaStyle = null
        }
      })
    },
    normalizeValue(value) {
      const num = Number(value)
      if (Number.isNaN(num)) {
        return value
      }
      return num
    },
    formatDisplayValue(value, numberFormat) {
      const num = this.normalizeValue(value)
      if (typeof num !== 'number' || Number.isNaN(num)) {
        return value == null ? '--' : String(value)
      }
      return this.formatNumberText(num, numberFormat || 'DECIMAL_2')
    },
    formatTooltipMarker(color) {
      return `<span style="display:inline-block;flex-shrink:0;width:10px;height:10px;border-radius:50%;background-color:${color};"></span>`
    },
    formatTooltip(params) {
      if (!params || !params.length) {
        return ''
      }
      const time = this.parseTime(params[0].axisValue, '{y}-{m}-{d} {h}:{i}:{s}')
      const rows = params.map(item => {
        const raw = Array.isArray(item.value) ? item.value[1] : item.value
        const numberFormat = this.seriesFormatMap[item.seriesName]
        const unit = this.seriesUnitMap[item.seriesName]
        let value = this.formatNumberText(raw, numberFormat)
        if (unit) {
          value += ` ${unit}`
        }
        const color = this.seriesColorMap[item.seriesName]
          || CURVE_COLORS[item.seriesIndex % CURVE_COLORS.length]
        const marker = this.formatTooltipMarker(color)
        return `<div style="display:flex;align-items:center;gap:8px;margin-top:6px;line-height:1.4;">`
          + marker
          + `<span style="flex:1;color:#6e6e73;font-size:12px;">${item.seriesName}</span>`
          + `<span style="font-weight:600;color:#1d1d1f;font-size:13px;font-variant-numeric:tabular-nums;">${value}</span>`
          + `</div>`
      }).join('')
      return `<div style="font-size:11px;color:#86868b;letter-spacing:0.02em;">${time}</div>${rows}`
    },
    hexToRgba(hex, alpha) {
      const value = hex.replace('#', '')
      const r = parseInt(value.substring(0, 2), 16)
      const g = parseInt(value.substring(2, 4), 16)
      const b = parseInt(value.substring(4, 6), 16)
      return `rgba(${r}, ${g}, ${b}, ${alpha})`
    },
    buildVarNameMap(row) {
      const map = {}
      row.varOptions.forEach(item => {
        map[item.dataIdentifier] = item.varName
      })
      return map
    },
    buildVarUnitMap(row) {
      const map = {}
      row.varOptions.forEach(item => {
        map[item.dataIdentifier] = item.varUnit
      })
      return map
    },
    /**
     * 精度格式化统一走 utils/iotVarValue，历史曲线不再单独维护一套规则。
     * 未配置精度时按后端口径（DECIMAL_ALL）保留全部有效小数。
     */
    formatNumberText(value, numberFormat) {
      const num = Number(value)
      if (Number.isNaN(num)) {
        return value == null ? '--' : String(value)
      }
      return formatNumberByPrecision(num, numberFormat || DEFAULT_NUMBER_FORMAT)
    },
    downsample(points) {
      if (points.length <= MAX_POINTS) {
        return points
      }
      const bucket = Math.ceil(points.length / MAX_POINTS)
      const out = []
      for (let i = 0; i < points.length; i += bucket) {
        const slice = points.slice(i, i + bucket)
        const mid = slice[Math.floor(slice.length / 2)][0]
        const avg = slice.reduce((sum, p) => sum + p[1], 0) / slice.length
        out.push([mid, this.normalizeValue(avg)])
      }
      return out
    },
    initChart() {
      const el = this.$refs.chart
      if (!el) {
        return
      }
      if (el.clientWidth < 2 || el.clientHeight < 2) {
        if (!this._chartInitScheduled) {
          this._chartInitScheduled = true
          requestAnimationFrame(() => {
            this._chartInitScheduled = false
            this.initChart()
          })
        }
        return
      }
      if (this.chart) {
        this.chart.dispose()
        this.chart = null
      }
      this.chart = echarts.init(el)
    },
    initResizeListener() {
      if (this._resizeHandler) {
        return
      }
      const el = this.$refs.chart
      if (!el) {
        return
      }
      this._resizeHandler = debounce(() => this.resizeChart(), 100)
      window.addEventListener('resize', this._resizeHandler)
      this._sidebarElm = document.getElementsByClassName('sidebar-container')[0]
      if (this._sidebarElm) {
        this._sidebarTransitionHandler = (e) => {
          if (e.propertyName === 'width') {
            this._resizeHandler()
          }
        }
        this._sidebarElm.addEventListener('transitionend', this._sidebarTransitionHandler)
      }
      if (typeof ResizeObserver !== 'undefined') {
        this._resizeObserver = new ResizeObserver(() => {
          this._resizeHandler()
        })
        this._resizeObserver.observe(el)
        if (el.parentElement) {
          this._resizeObserver.observe(el.parentElement)
        }
      }
    },
    destroyResizeListener() {
      if (this._resizeHandler) {
        window.removeEventListener('resize', this._resizeHandler)
        this._resizeHandler = null
      }
      if (this._sidebarElm && this._sidebarTransitionHandler) {
        this._sidebarElm.removeEventListener('transitionend', this._sidebarTransitionHandler)
        this._sidebarTransitionHandler = null
      }
      if (this._resizeObserver) {
        this._resizeObserver.disconnect()
        this._resizeObserver = null
      }
    },
    resizeChart() {
      const el = this.$refs.chart
      if (!el || !this.chart) {
        return
      }
      if (el.clientWidth < 2 || el.clientHeight < 2) {
        return
      }
      this.chart.resize()
    },
    /** 把任意间隔收敛成 1/2/5×10^n 的「好看刻度」，用作坐标轴分段 */
    niceStep(raw) {
      if (!(raw > 0)) {
        return 1
      }
      const exp = Math.floor(Math.log10(raw))
      const base = Math.pow(10, exp)
      const ratio = raw / base
      const mult = ratio <= 1 ? 1 : ratio <= 2 ? 2 : ratio <= 5 ? 5 : 10
      return mult * base
    },
    getSeriesTimeExtent(series) {      let min = Infinity
      let max = -Infinity
      series.forEach(item => {
        (item.data || []).forEach(point => {
          const ts = point[0]
          if (ts < min) min = ts
          if (ts > max) max = ts
        })
      })
      if (!isFinite(min) || !isFinite(max)) {
        return {}
      }
      // 只有一个数据点（时间跨度接近 0）时左右各留 30 秒，把点放正中；
      // 否则按 2% / 8% 留白，点靠左、右侧留出趋势发展空间。
      if (max - min < 1000) {
        const half = 30 * 1000
        return {
          min: min - half,
          max: max + half
        }
      }
      const span = Math.max(max - min, 60 * 1000)
      return {
        min: min - span * 0.02,
        max: max + span * 0.08
      }
    },
    renderChart(series) {
      if (!this.chart) {
        this.initChart()
      }
      if (!this.chart) {
        return
      }
      const timeExtent = this.getSeriesTimeExtent(series)
      // dataZoom 滑块的数据区间是「所有点的最小/最大时间」，只有 1 个点时区间退化成零，
      // ECharts 6 的滑块会失去定位基准，把两层 dataBackground 画到绘图区中间
      // （表现为一条横跨半屏的灰带 + 图例后面一条浅蓝带）。少于 2 个点就不出滑块，
      // 单点也没有缩放的意义；多点的滑块保持原样。
      const totalPoints = series.reduce((count, item) => count + (item.data || []).length, 0)
      const dataZoom = totalPoints > 1
        ? [
            { type: 'inside' },
            {
              type: 'slider',
              left: 16,
              right: 32,
              bottom: 24,
              height: 20,
              handleSize: 12,
              showDetail: false,
              borderColor: 'transparent',
              backgroundColor: '#f2f2f7',
              fillerColor: 'rgba(0, 122, 255, 0.12)',
              handleStyle: { color: '#ffffff', borderColor: '#d1d1d6', borderWidth: 1 },
              moveHandleStyle: { color: '#d1d1d6' },
              textStyle: { color: '#86868b', fontSize: 10 },
              dataBackground: { lineStyle: { color: '#d1d1d6' }, areaStyle: { color: 'rgba(0, 122, 255, 0.06)' } },
              selectedDataBackground: { lineStyle: { color: '#007AFF' }, areaStyle: { color: 'rgba(0, 122, 255, 0.14)' } }
            }
          ]
        : [{ type: 'inside' }]
      // 单点没有纵向参照，yAxis 的 scale 会退化成从 0 铺到最大值（4300 的读数却拉到 7000），
      // 一个点孤零零悬在中间。单点时按数值上下各留 8%，让它落在图表正中。
      let singleValue = null
      let singleValuePad = 0
      if (totalPoints === 1 && series[0] && series[0].data && series[0].data[0]) {
        const point = series[0].data[0]
        const num = Array.isArray(point) ? Number(point[1]) : Number(point)
        if (!Number.isNaN(num)) {
          singleValue = num
          // 上下留 8%，并取整到「好看的刻度」，避免出现 3956.00 / 4172.00 这种零碎坐标
          const step = this.niceStep(Math.max(Math.abs(num) * 0.16, 1) / 4)
          singleValuePad = step * 2
        }
      }
      this.chart.setOption({
        backgroundColor: '#ffffff',
        color: CURVE_COLORS,
        textStyle: {
          fontFamily: '-apple-system, BlinkMacSystemFont, "SF Pro Text", "Helvetica Neue", "PingFang SC", Arial, sans-serif',
          color: '#303133'
        },
        tooltip: {
          trigger: 'axis',
          confine: true,
          appendToBody: true,
          order: 'valueDesc',
          formatter: params => this.formatTooltip(params),
          axisPointer: {
            type: 'line',
            snap: true,
            lineStyle: { color: 'rgba(0, 122, 255, 0.35)', width: 1.5, type: 'solid' },
            label: { backgroundColor: '#007AFF', color: '#ffffff', borderRadius: 6, padding: [4, 8], fontSize: 11 }
          },
          backgroundColor: 'rgba(255, 255, 255, 0.72)',
          borderColor: 'rgba(0, 0, 0, 0.06)',
          borderWidth: 1,
          padding: [12, 14],
          textStyle: { color: '#1d1d1f', fontSize: 12 },
          extraCssText: 'border-radius: 12px; backdrop-filter: saturate(180%) blur(20px); -webkit-backdrop-filter: saturate(180%) blur(20px); box-shadow: 0 2px 8px rgba(0,0,0,0.04), 0 12px 32px rgba(0,0,0,0.08);'
        },
        legend: {
          type: 'scroll',
          top: 8,
          left: 'center',
          right: 40,
          icon: 'circle',
          itemWidth: 8,
          itemHeight: 8,
          itemGap: 20,
          textStyle: { color: '#6e6e73', fontSize: 12, fontFamily: '-apple-system, BlinkMacSystemFont, "SF Pro Text", "PingFang SC", sans-serif' },
          inactiveColor: '#d1d1d6',
          pageTextStyle: { color: '#6e6e73' }
        },
        grid: { left: 16, right: 32, top: 52, bottom: totalPoints > 1 ? 56 : 36, containLabel: true },
        xAxis: {
          type: 'time',
          min: timeExtent.min,
          max: timeExtent.max,
          axisTick: { show: false },
          axisLine: { show: true, lineStyle: { color: '#c0c4cc' } },
          axisLabel: { color: '#86868b', fontSize: 11, hideOverlap: true, margin: 7 },
          splitLine: { show: true, lineStyle: { color: '#dcdfe6', type: 'dashed' } }
        },
        yAxis: {
          type: 'value',
          scale: true,
          min: singleValue === null ? undefined : singleValue - singleValuePad,
          max: singleValue === null ? undefined : singleValue + singleValuePad,
          axisTick: { show: false },
          axisLine: { show: true, lineStyle: { color: '#c0c4cc' } },
          axisLabel: {
            color: '#86868b',
            fontSize: 11,
            formatter: value => this.formatDisplayValue(value)
          },
          splitLine: { show: true, lineStyle: { color: '#dcdfe6', type: 'dashed' } }
        },
        dataZoom,
        toolbox: {
          right: 16,
          top: 8,
          iconStyle: { borderColor: '#86868b' },
          emphasis: { iconStyle: { borderColor: '#007AFF' } },
          feature: {
            saveAsImage: { title: this.$t('history.saveImage'), backgroundColor: '#ffffff', pixelRatio: 2 }
          }
        },
        animation: true,
        animationDuration: 600,
        animationEasing: 'cubicOut',
        animationDurationUpdate: 300,
        series
      }, true)
      this.$nextTick(() => {
        requestAnimationFrame(() => {
          this.resizeChart()
          requestAnimationFrame(() => {
            this.resizeChart()
          })
        })
      })
    },
    handleExport() {
      if (!this.lastQuery) {
        this.$message.warning(this.$t('history.warnQueryFirst'))
        return
      }
      const { targets, begin, end } = this.lastQuery
      const loading = this.$loading({ lock: true, text: this.$t('history.exporting') })
      // 下载走 raw=true，导出原始全量数据（非聚合）
      const tasks = targets.map(row =>
        fetchDeviceHistoryValues({
          deviceId: row.deviceId,
          dataIdentifier: row.varItems.join(','),
          beginTime: begin,
          endTime: end,
          raw: true
        }).then(res => ({ row, data: res.data || [] })).catch(() => ({ row, data: [] }))
      )
      Promise.all(tasks).then(results => {
        this.exportExcel(results)
      }).finally(() => {
        loading.close()
      })
    },
    exportExcel(results) {
      const workbook = XLSX.utils.book_new()
      const usedSheetNames = new Set()
      let rowCount = 0
      results.forEach(({ row, data }) => {
        const deviceName = row.device ? row.device.deviceName : String(row.deviceId)
        const nameMap = this.buildVarNameMap(row)
        const formatMap = this.buildVarFormatMap(row)
        const grouped = {}
        data.forEach(item => {
          if (!grouped[item.dataIdentifier]) {
            grouped[item.dataIdentifier] = []
          }
          grouped[item.dataIdentifier].push(item)
        })
        Object.keys(grouped).forEach(identifier => {
          const varName = nameMap[identifier] || identifier
          const sheetName = this.buildSheetName(deviceName, varName, usedSheetNames)
          const rows = grouped[identifier].map(item => {
            const raw = item.valueDouble !== null && item.valueDouble !== undefined
              ? item.valueDouble
              : (item.valueText != null ? item.valueText : '')
            const value = typeof raw === 'number'
              ? this.formatNumberByPrecision(raw, formatMap[identifier])
              : raw
            return {
              [this.$t('history.colTime')]: item.ts,
              [this.$t('history.colValue')]: value,
              [this.$t('history.colQuality')]: item.quality === '1' ? this.$t('history.qualityAbnormal') : this.$t('history.qualityNormal')
            }
          })
          if (!rows.length) {
            return
          }
          rowCount += rows.length
          const worksheet = XLSX.utils.json_to_sheet(rows)
          XLSX.utils.book_append_sheet(workbook, worksheet, sheetName)
        })
      })
      if (!rowCount) {
        this.$message.warning(this.$t('history.warnNoExportData'))
        return
      }
      XLSX.writeFile(workbook, this.$t('history.exportFilePrefix') + this.parseTime(new Date(), '{y}{m}{d}{h}{i}{s}') + '.xlsx')
    },
    buildSheetName(deviceName, varName, usedSheetNames) {
      const raw = `${deviceName}_${varName}`
      let name = raw.replace(/[\\/?*\[\]]/g, '_').trim().slice(0, 31)
      if (!name) {
        name = 'Sheet'
      }
      let finalName = name
      let index = 1
      while (usedSheetNames.has(finalName)) {
        const suffix = `_${index}`
        finalName = `${name.slice(0, Math.max(1, 31 - suffix.length))}${suffix}`
        index += 1
      }
      usedSheetNames.add(finalName)
      return finalName
    },
    buildVarFormatMap(row) {
      const map = {}
      row.varOptions.forEach(item => {
        map[item.dataIdentifier] = item.numberFormat
      })
      return map
    },
    formatNumberByPrecision(value, numberFormat) {
      const text = this.formatNumberText(value, numberFormat)
      const num = Number(text)
      return Number.isNaN(num) ? text : num
    }
  }
}
</script>

<style lang="scss" scoped>
.history-page {
  display: flex;
  flex-direction: column;
  gap: 16px;
  padding-bottom: 24px;
  box-sizing: border-box;

  // page-tip already has margin-bottom; rely on gap only
  ::v-deep .page-tip {
    margin-bottom: 0;
  }
}

.query-card {
  flex-shrink: 0;
  overflow: visible;

  ::v-deep .el-card__body {
    overflow: visible;
  }
}

.query-card {
  .query-row {
    display: flex;
    align-items: center;
    flex-wrap: wrap;
    gap: 12px;
    margin-bottom: 12px;

    &__dept {
      width: 220px;
    }

    &__device {
      width: 240px;
    }

    &__var {
      width: 300px;
    }

    &__remove {
      color: #ff0080;
      font-size: 13px;

      &.el-button--text {
        color: #ff0080;
        font-size: 13px;

        &:hover,
        &:focus {
          color: #ff0080;
        }
      }
    }
  }

  .query-actions {
    display: flex;
    align-items: center;
    flex-wrap: wrap;
    gap: 12px;

    // 清除 Element 相邻按钮默认的 margin-left，间距统一由 gap 控制
    ::v-deep .el-button + .el-button {
      margin-left: 0;
    }

    &__time {
      width: 380px;
    }
  }
}

.content-row {
  display: flex;
  gap: 16px;
  align-items: flex-start;
}

.chart-card {
  flex: 1;
  min-width: 0;
  width: 100%;

  ::v-deep .el-card__body {
    overflow: visible;
    padding-bottom: 20px;
    width: 100%;
    box-sizing: border-box;
  }

  &__header {
    display: flex;
    align-items: center;
    justify-content: space-between;
  }

  &__title {
    display: inline-flex;
    align-items: center;
    gap: 6px;
    font-size: 15px;
    font-weight: 600;
    color: #303133;
  }

  &__help {
    font-size: 14px;
    color: #c0c4cc;
    cursor: pointer;
    font-weight: 400;

    &:hover {
      color: #909399;
    }
  }

  &__tooltip {
    p {
      margin: 0;
      line-height: 1.6;

      & + p {
        margin-top: 4px;
      }
    }
  }

  &__body {
    position: relative;
    overflow: hidden;
    width: 100%;
    box-sizing: border-box;
    min-height: 470px;
  }
}

.chart-canvas {
  display: block;
  width: 100% !important;
  max-width: 100%;
  min-width: 0;
  height: 470px;
  box-sizing: border-box;
  background: #ffffff;
}

.chart-empty {
  position: absolute;
  top: 0;
  left: 0;
  z-index: 1;
  width: 100%;
  height: 100%;
  display: flex;
  align-items: center;
  justify-content: center;
  background: #ffffff;
  box-sizing: border-box;

  &__text {
    font-size: 14px;
    color: #909399;
  }

  &__tag {
    display: inline-flex;
    align-items: center;
    height: 22px;
    padding: 0 10px;
    border-radius: 4px;
    border: 1px solid var(--color-primary-light-7);
    background: var(--color-primary-light-9);
    color: var(--color-primary);
    font-size: 12px;
    font-weight: 600;
    line-height: 1;
  }

  &__flow {
    display: flex;
    align-items: center;
    flex-wrap: wrap;
    justify-content: center;
    gap: 8px;
  }

  &__step {
    display: inline-flex;
    align-items: center;
    height: 28px;
    padding: 0 12px;
    border-radius: 6px;
    background: #f0f2f5;
    color: #606266;
    font-size: 13px;
    white-space: nowrap;

    &--primary {
      background: var(--color-primary-light-9);
      color: var(--color-primary);
      font-weight: 600;
    }
  }

  &__arrow {
    color: #c0c4cc;
    font-size: 12px;
  }

}

.side-cards {
  width: 300px;
  flex-shrink: 0;
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.info-card,
.image-card {
  width: 100%;

  &__title {
    font-size: 15px;
    font-weight: 600;
    color: #303133;
  }
}

.image-card {
  &__body {
    height: 180px;
    border-radius: 6px;
    overflow: hidden;
    background: #fafbfc;
  }

  &__preview {
    display: block;
    width: 100%;
    height: 100%;
    border-radius: 0;
    box-shadow: none;

    ::v-deep .el-image__inner {
      width: 100%;
      height: 100%;
      object-fit: cover;
    }

    ::v-deep .el-image__inner:hover {
      transform: none;
    }
  }

  &__empty {
    display: flex;
    flex-direction: column;
    align-items: center;
    justify-content: center;
    gap: 8px;
    height: 100%;
    color: #c0c4cc;
    background: linear-gradient(180deg, #fafbfc 0%, #f5f7fa 100%);

    i {
      font-size: 32px;
    }

    span {
      font-size: 12px;
      color: #909399;
    }
  }
}

.table-card {
  &__header {
    display: flex;
    align-items: center;
    justify-content: space-between;
  }

  &__title {
    font-size: 15px;
    font-weight: 600;
    color: #303133;
  }

  &__count {
    font-size: 12px;
    color: #909399;
  }

  &__tabs {
    margin-bottom: 12px;

    ::v-deep .el-tabs__header {
      margin: 0;
    }

    ::v-deep .el-tabs__item {
      height: 36px;
      line-height: 36px;
      font-size: 13px;
    }
  }
}

@media (max-width: 1200px) {
  .content-row {
    flex-direction: column;
  }

  .side-cards {
    width: 100%;
  }
}

</style>

<style lang="scss">
.chart-card__tooltip-popper {
  max-width: 320px;
}
</style>
