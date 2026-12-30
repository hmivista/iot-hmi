<template>
  <div class="app-container alarm-log-page">
    <div v-if="showAlert" class="page-tip">
      <i class="el-icon-info page-tip__icon" />
      <div class="page-tip__main">
        <div class="page-tip__item">
          <span class="page-tip__tag">{{ $t('alarm.log.tipTag') }}</span>
          <span class="page-tip__text">{{ $t('alarm.log.tipText') }}</span>
        </div>
      </div>
      <i class="el-icon-close page-tip__close" @click="closeAlert" />
    </div>

    <div class="search-section">
      <el-form ref="queryForm" :inline="true" :model="queryParams" size="small" class="search-form">
        <el-form-item prop="ruleName">
          <el-input
            v-model="queryParams.ruleName"
            :placeholder="$t('alarm.log.placeholderRuleName')"
            clearable
            style="width: 160px"
            @keyup.enter.native="handleQuery"
          />
        </el-form-item>
        <el-form-item prop="deviceNo">
          <el-input
            v-model="queryParams.deviceNo"
            :placeholder="$t('alarm.log.placeholderDeviceNo')"
            clearable
            style="width: 160px"
            @keyup.enter.native="handleQuery"
          />
        </el-form-item>
        <el-form-item prop="eventType">
          <el-select v-model="queryParams.eventType" :placeholder="$t('alarm.log.placeholderEventType')" clearable style="width: 160px">
            <el-option :label="$t('alarm.log.eventAlarm')" :value="1" />
            <el-option :label="$t('alarm.log.eventRecovery')" :value="2" />
          </el-select>
        </el-form-item>
        <el-form-item prop="alarmLevel">
          <el-select v-model="queryParams.alarmLevel" :placeholder="$t('alarm.log.placeholderAlarmLevel')" clearable style="width: 160px">
            <el-option :label="$t('alarm.level.normal')" :value="0" />
            <el-option :label="$t('alarm.level.important')" :value="1" />
            <el-option :label="$t('alarm.level.severe')" :value="2" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-date-picker
            v-model="dateRange"
            type="daterange"
            value-format="yyyy-MM-dd HH:mm:ss"
            range-separator="-"
            :start-placeholder="$t('alarm.log.startTime')"
            :end-placeholder="$t('alarm.log.endTime')"
            :default-time="['00:00:00', '23:59:59']"
            style="width: 340px"
          />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" icon="el-icon-search" size="mini" @click="handleQuery">{{ $t('common.action.query') }}</el-button>
        </el-form-item>
      </el-form>
    </div>

    <el-table v-loading="loading" :data="eventList" highlight-current-row>
      <el-table-column :label="$t('alarm.log.colRuleName')" prop="ruleName" min-width="140" show-overflow-tooltip />
      <el-table-column :label="$t('alarm.log.colDeviceNo')" prop="deviceNo" min-width="120" show-overflow-tooltip>
        <template slot-scope="scope">
          <span>{{ scope.row.deviceNo || '-' }}</span>
        </template>
      </el-table-column>
      <el-table-column :label="$t('alarm.log.colDeviceName')" prop="deviceName" min-width="140" show-overflow-tooltip>
        <template slot-scope="scope">
          <span>{{ scope.row.deviceName || '-' }}</span>
        </template>
      </el-table-column>
      <el-table-column :label="$t('alarm.log.colEventType')" prop="eventType" min-width="120">
        <template slot-scope="scope">
          <el-tag :type="scope.row.eventType === 2 ? 'success' : 'danger'">
            {{ eventTypeLabel(scope.row.eventType) }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column :label="$t('alarm.log.colAlarmLevel')" prop="alarmLevel" min-width="120">
        <template slot-scope="scope">
          <el-tag :type="alarmLevelType(scope.row.alarmLevel)">
            {{ alarmLevelLabel(scope.row.alarmLevel) }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column :label="$t('alarm.notification.alarmValue')" prop="alarmValue" min-width="120" show-overflow-tooltip>
        <template slot-scope="scope">
          <span :class="alarmValueClass(scope.row)">{{ scope.row.alarmValue || '-' }}</span>
        </template>
      </el-table-column>
      <el-table-column :label="$t('alarm.log.colPushContent')" prop="content" min-width="220" show-overflow-tooltip>
        <template slot-scope="scope">
          <span>{{ scope.row.content || '-' }}</span>
        </template>
      </el-table-column>
      <el-table-column :label="$t('alarm.log.colEventTime')" prop="eventTime" width="160">
        <template slot-scope="scope">
          <span>{{ parseTime(scope.row.eventTime) }}</span>
        </template>
      </el-table-column>
    </el-table>

    <pagination
      v-show="total > 0"
      :total="total"
      :page.sync="queryParams.pageNum"
      :limit.sync="queryParams.pageSize"
      @pagination="getList"
    />
  </div>
</template>

<script>
import { listAlarmEvent } from '@/api/alarm/event'

export default {
  name: 'ViewAlarmLog',
  data() {
    return {
      showAlert: true,
      loading: true,
      total: 0,
      eventList: [],
      dateRange: [],
      queryParams: {
        pageNum: 1,
        pageSize: 10,
        ruleId: undefined,
        ruleName: undefined,
        deviceNo: undefined,
        eventType: undefined,
        alarmLevel: undefined
      }
    }
  },
  created() {
    this.applyRouteQuery()
    this.getList()
  },
  watch: {
    '$route.query': {
      deep: true,
      handler() {
        this.applyRouteQuery()
        this.queryParams.pageNum = 1
        this.getList()
      }
    }
  },
  methods: {
    closeAlert() {
      this.showAlert = false
    },
    applyRouteQuery() {
      const query = this.$route.query || {}
      if (query.ruleId != null && query.ruleId !== '') {
        this.queryParams.ruleId = query.ruleId
      }
      if (query.ruleName) {
        this.queryParams.ruleName = query.ruleName
      }
      if (query.deviceNo) {
        this.queryParams.deviceNo = query.deviceNo
      }
      if (query.eventType != null && query.eventType !== '') {
        this.queryParams.eventType = Number(query.eventType)
      }
    },
    getList() {
      this.loading = true
      const params = this.addDateRange({ ...this.queryParams }, this.dateRange)
      listAlarmEvent(params).then(response => {
        this.eventList = response.rows || []
        this.total = Number(response.total) || 0
      }).catch(() => {
        this.eventList = []
        this.total = 0
      }).finally(() => {
        this.loading = false
      })
    },
    eventTypeLabel(type) {
      return Number(type) === 2
        ? this.$t('alarm.log.eventRecovery')
        : this.$t('alarm.log.eventAlarm')
    },
    alarmLevelLabel(level) {
      const keys = { 0: 'alarm.level.normal', 1: 'alarm.level.important', 2: 'alarm.level.severe' }
      return this.$t(keys[Number(level)] || 'alarm.level.normal')
    },
    alarmLevelType(level) {
      const types = { 0: '', 1: 'warning', 2: 'danger' }
      return types[Number(level)] || ''
    },
    alarmValueClass(row) {
      if (!row || !row.alarmValue) {
        return 'cell-value cell-value--large cell-value--normal'
      }
      return Number(row.eventType) === 2
        ? 'cell-value cell-value--large cell-value--recovery'
        : 'cell-value cell-value--large cell-value--alarm'
    },
    handleQuery() {
      this.queryParams.pageNum = 1
      this.getList()
    },
    resetQuery() {
      this.dateRange = []
      this.resetForm('queryForm')
      this.queryParams.ruleId = undefined
      this.queryParams.ruleName = undefined
      this.queryParams.deviceNo = undefined
      this.queryParams.eventType = undefined
      this.queryParams.alarmLevel = undefined
      this.handleQuery()
    }
  }
}
</script>

<style scoped>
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
</style>
