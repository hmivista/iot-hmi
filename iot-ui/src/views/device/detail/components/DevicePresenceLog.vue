<template>
  <div class="device-presence-log">
    <div class="presence-log-panel">
      <div class="presence-log-panel__header">
        <div class="presence-log-panel__intro">
          <div class="panel-title">{{ $t('device.presenceLog.title') }}</div>
          <div class="presence-log-panel__desc">{{ $t('device.presenceLog.desc') }}</div>
        </div>
        <div class="presence-log-toolbar">
          <el-select
            v-model="queryParams.eventType"
            :placeholder="$t('device.presenceLog.allEvents')"
            clearable
            size="small"
            class="presence-log-toolbar__select"
          >
            <el-option :label="$t('device.presenceLog.allEvents')" :value="null" />
            <el-option v-for="item in eventTypeOptions" :key="item.value" :label="item.label" :value="item.value" />
          </el-select>
          <el-date-picker
            v-model="dateRange"
            type="daterange"
            size="small"
            value-format="yyyy-MM-dd HH:mm:ss"
            range-separator="-"
            :start-placeholder="$t('device.presenceLog.startTime')"
            :end-placeholder="$t('device.presenceLog.endTime')"
            :default-time="['00:00:00', '23:59:59']"
            class="presence-log-toolbar__daterange"
          />
          <el-button type="primary" size="small" icon="el-icon-search" @click="handleQuery">{{ $t('common.action.query') }}</el-button>
        </div>
      </div>

      <el-table
        v-loading="loading"
        :data="logList"
        class="presence-log-table"
        size="small"
        :empty-text="$t('device.presenceLog.empty')"
      >
        <el-table-column :label="$t('device.templatePicker.index')" type="index" min-width="80" :index="indexMethod" />
        <el-table-column :label="$t('device.table.deviceNo')" prop="deviceNo" min-width="120" show-overflow-tooltip />
        <el-table-column :label="$t('device.table.deviceName')" prop="deviceName" min-width="150" show-overflow-tooltip>
          <template slot-scope="scope">
            <span :class="{ 'cell-placeholder': !scope.row.deviceName }">{{ scope.row.deviceName || '-' }}</span>
          </template>
        </el-table-column>
        <el-table-column :label="$t('device.presenceLog.colEventType')" min-width="120">
          <template slot-scope="scope">
            <span :class="['presence-event-badge', eventBadgeClass(scope.row)]">
              {{ eventTypeLabel(scope.row.eventType) }}
            </span>
          </template>
        </el-table-column>
        <el-table-column :label="$t('device.presenceLog.colEventTime')" prop="eventTime" min-width="170">
          <template slot-scope="scope">
            <span>{{ scope.row.eventTime ? parseTime(scope.row.eventTime) : '-' }}</span>
          </template>
        </el-table-column>
        <el-table-column :label="$t('device.presenceLog.colReason')" prop="reason" min-width="180" show-overflow-tooltip>
          <template slot-scope="scope">
            <span :class="{ 'cell-placeholder': !scope.row.reason }">{{ scope.row.reason || '-' }}</span>
          </template>
        </el-table-column>
      </el-table>

      <pagination
        v-show="total > 0"
        :total="total"
        :page.sync="queryParams.pageNum"
        :limit.sync="queryParams.pageSize"
        @pagination="loadLogList"
      />
    </div>
  </div>
</template>

<script>
import { listDevicePresenceLog } from '@/api/iot/devicePresenceLog'

export default {
  name: 'DevicePresenceLog',
  props: {
    device: {
      type: Object,
      default: () => ({})
    }
  },
  data() {
    return {
      loading: false,
      logList: [],
      total: 0,
      dateRange: [],

      queryParams: {
        pageNum: 1,
        pageSize: 10,
        deviceId: null,
        eventType: null
      }
    }
  },
  computed: {
    eventTypeOptions() {
      return [
        { label: this.$t('device.presenceLog.eventOnline'), value: 'online' },
        { label: this.$t('device.presenceLog.eventOffline'), value: 'offline' }
      ]
    },
    latestStatusEvent() {
      return this.$store.state.iotAlert.latestStatusEvent
    }
  },
  watch: {
    'device.deviceId': {
      immediate: true,
      handler(deviceId) {
        this.queryParams.deviceId = deviceId || null
        if (deviceId) {
          this.loadLogList()
        } else {
          this.logList = []
          this.total = 0
        }
      }
    },
    latestStatusEvent(event) {
      if (!event || !this.queryParams.deviceId) {
        return
      }
      if (String(event.deviceId) !== String(this.queryParams.deviceId)) {
        return
      }
      this.loadLogList()
    }
  },
  methods: {
    loadLogList() {
      if (!this.queryParams.deviceId) {
        return
      }
      this.loading = true
      listDevicePresenceLog(this.addDateRange(this.queryParams, this.dateRange)).then(response => {
        this.logList = response.rows || []
        this.total = response.total || 0
        this.loading = false
      }).catch(() => {
        this.loading = false
      })
    },
    handleQuery() {
      this.queryParams.pageNum = 1
      this.loadLogList()
    },
    resetQuery() {
      this.dateRange = []
      this.queryParams.eventType = null
      this.queryParams.pageNum = 1
      this.loadLogList()
    },
    indexMethod(index) {
      return (this.queryParams.pageNum - 1) * this.queryParams.pageSize + index + 1
    },
    eventTypeLabel(value) {
      const item = this.eventTypeOptions.find(option => option.value === value)
      return item ? item.label : value || '-'
    },
    eventBadgeClass(row) {
      if (row.eventType === 'online' || row.onlineStatus === '1') {
        return 'is-online'
      }
      if (row.eventType === 'offline' || row.onlineStatus === '0') {
        return 'is-offline'
      }
      return 'is-unknown'
    }
  }
}
</script>

<style scoped lang="scss">
.device-presence-log {
  color: #303133;
}

.presence-log-panel {
  background-color: #fff;
  padding: 20px;
  box-shadow: 0 2px 12px 0 rgba(0, 0, 0, 0.05);
  border: 1px solid #ebeef5;
  border-radius: 8px;
}

.presence-log-panel__header {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 16px;
  margin-bottom: 16px;
}

.presence-log-panel__intro {
  min-width: 0;
}

.presence-log-panel__desc {
  margin-top: 4px;
  color: #909399;
  font-size: 13px;
  line-height: 20px;
}

.presence-log-toolbar {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  justify-content: flex-end;
  gap: 8px;
}

.presence-log-toolbar__select {
  width: 130px;
}

.presence-log-toolbar__daterange {
  width: 320px;
}

.presence-log-table {
  width: 100%;
}

.presence-log-table ::v-deep .el-table__header th {
  background-color: #fafafa;
  color: #606266;
  font-weight: 600;
}

.presence-log-table ::v-deep .el-table__body tr:hover > td {
  background-color: var(--color-primary-light-9) !important;
}

.presence-event-badge {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  min-width: 72px;
  height: 24px;
  padding: 0 10px;
  border-radius: 12px;
  font-size: 12px;
  font-weight: 500;
  line-height: 1;
}

.presence-event-badge.is-online {
  color: #2e8b2e;
  background: #e8f5e8;
  border: 1px solid #b8ddb9;
}

.presence-event-badge.is-offline {
  color: #b26a00;
  background: #fff4e5;
  border: 1px solid #f5d7a8;
}

.presence-event-badge.is-unknown {
  color: #6e7278;
  background: #eceef2;
  border: 1px solid #d5d8de;
}

.cell-placeholder {
  color: #c0c4cc;
}

@media (max-width: 992px) {
  .presence-log-panel__header {
    flex-direction: column;
  }

  .presence-log-toolbar {
    width: 100%;
    justify-content: flex-start;
  }

  .presence-log-toolbar__daterange {
    width: 100%;
  }
}
</style>
