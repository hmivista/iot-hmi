<template>
  <div class="app-container device-detail-page" :class="{ 'is-scada-fill': activeTab === 'scada' }">
    <div class="detail-header">
      <div class="detail-header__left">
        <back-button embedded />
        <span class="detail-header__divider" />
        <div class="detail-header__text">
          <h2 class="detail-header__title">{{ $t('device.detail.title') }}</h2>
        </div>
      </div>
    </div>

    <el-card v-loading="loading" shadow="never" class="details-card">
      <el-tabs v-model="activeTab" tab-position="top" class="details-tabs">
        <el-tab-pane name="overview">
          <span slot="label"><i class="el-icon-info" /> {{ $t('device.detail.tabOverview') }}</span>
          <device-overview
            v-if="checkPermi(['device:details:info'])"
            :device="device"
            :active="activeTab === 'overview'"
          />
          <div v-else class="tab-content no-permission-tip">
            <i class="el-icon-lock" />
            <span>{{ $t('common.message.noPermissionTip') }}</span>
          </div>
        </el-tab-pane>

        <el-tab-pane name="connection">
          <span slot="label"><i class="el-icon-connection" /> {{ $t('device.detail.tabConnection') }}</span>
          <div v-if="checkPermi(['iot:device:access'])" class="tab-content">
            <device-connection v-if="activeTab === 'connection'" :device="device" />
          </div>
          <div v-else class="tab-content no-permission-tip">
            <i class="el-icon-lock" />
            <span>{{ $t('common.message.noPermissionTip') }}</span>
          </div>
        </el-tab-pane>

        <el-tab-pane name="presenceLog">
          <span slot="label"><i class="el-icon-document" /> {{ $t('device.detail.tabPresenceLog') }}</span>
          <div v-if="checkPermi(['iot:device:logs'])" class="tab-content">
            <device-presence-log v-if="activeTab === 'presenceLog'" :device="device" />
          </div>
          <div v-else class="tab-content no-permission-tip">
            <i class="el-icon-lock" />
            <span>{{ $t('common.message.noPermissionTip') }}</span>
          </div>
        </el-tab-pane>

        <el-tab-pane name="variables">
          <span slot="label"><i class="el-icon-s-data" /> {{ $t('device.detail.tabVariables') }}</span>
          <div v-if="checkPermi(['device:variable:data'])" class="tab-content">
            <variable-overview v-if="activeTab === 'variables'" :device="device" />
          </div>
          <div v-else class="tab-content no-permission-tip">
            <i class="el-icon-lock" />
            <span>{{ $t('common.message.noPermissionTip') }}</span>
          </div>
        </el-tab-pane>

      </el-tabs>
    </el-card>
  </div>
</template>

<script>
import { getDevice } from '@/api/iot/device'
import { parseStatusEventTime } from '@/constants/iotRealtime'
import { checkPermi } from '@/utils/permission'
import BackButton from '@/components/BackButton'
import DeviceOverview from './components/DeviceOverview'
import VariableOverview from './components/VariableOverview'
import DeviceConnection from './components/DeviceConnection'
import DevicePresenceLog from './components/DevicePresenceLog'

export default {
  name: 'IotDeviceDetail',
  components: {
    BackButton,
    DeviceOverview,
    VariableOverview,
    DeviceConnection,
    DevicePresenceLog
  },
  data() {
    return {
      activeTab: 'overview',
      loading: false,
      device: {}
    }
  },
  computed: {
    latestStatusEvent() {
      return this.$store.state.iotAlert.latestStatusEvent
    },
    statusByDeviceId() {
      return this.$store.state.iotAlert.statusByDeviceId
    }
  },
  watch: {
    '$route.query.tab'() {
      this.initActiveTab()
    },
    '$route.query.activeTab'() {
      this.initActiveTab()
    },
    latestStatusEvent(event) {
      this.applyStatusRealtime(event)
    }
  },
  created() {
    this.initActiveTab()
    this.loadDevice()
  },
  methods: {
    checkPermi,
    initActiveTab() {
      const tab = this.$route.query.tab || this.$route.query.activeTab
      const tabMap = {
        variable: 'variables',
        variables: 'variables',
        variableOverview: 'variables',
        variableData: 'variables',
        '变量数据': 'variables',
        '变量概况': 'variables',
        connection: 'connection',
        access: 'connection',
        '设备接入': 'connection',
        scada: 'scada',
        '组态': 'scada',
        presenceLog: 'presenceLog',
        log: 'presenceLog',
        logs: 'presenceLog',
        '设备日志': 'presenceLog'
      }
      if (tabMap[tab]) {
        this.activeTab = tabMap[tab]
      }
    },
    loadDevice() {
      const deviceId = this.$route.params.deviceId
      if (!deviceId) {
        return
      }
      this.loading = true
      getDevice(deviceId).then(response => {
        this.device = this.mergeRealtimeStatus(response.data || {})
        this.loading = false
      }).catch(() => {
        this.loading = false
      })
    },
    mergeRealtimeStatus(device) {
      if (!device || device.deviceId == null) return device
      const event = this.statusByDeviceId[String(device.deviceId)]
      if (!event) return device
      const eventTimestamp = parseStatusEventTime(event.eventTime)
      const deviceTimestamp = Math.max(
        parseStatusEventTime(device.lastOnlineTime),
        parseStatusEventTime(device.lastOfflineTime)
      )
      if (eventTimestamp && deviceTimestamp && eventTimestamp < deviceTimestamp) return device
      const merged = { ...device, onlineStatus: event.onlineStatus }
      if (event.onlineStatus === '1') {
        merged.lastOnlineTime = event.eventTime || merged.lastOnlineTime
      } else {
        merged.lastOfflineTime = event.eventTime || merged.lastOfflineTime
      }
      return merged
    },
    applyStatusRealtime(event) {
      if (!event || event.deviceId == null || this.device.deviceId == null) return
      if (String(event.deviceId) !== String(this.device.deviceId)) return
      const merged = this.mergeRealtimeStatus(this.device)
      // 仅更新状态字段，避免替换整个 device 对象导致变量页连带全量重渲染
      if (merged.onlineStatus !== this.device.onlineStatus) {
        this.$set(this.device, 'onlineStatus', merged.onlineStatus)
      }
      if (merged.lastOnlineTime !== this.device.lastOnlineTime) {
        this.$set(this.device, 'lastOnlineTime', merged.lastOnlineTime)
      }
      if (merged.lastOfflineTime !== this.device.lastOfflineTime) {
        this.$set(this.device, 'lastOfflineTime', merged.lastOfflineTime)
      }
    },
  }
}
</script>

<style scoped lang="scss">
.device-detail-page {
  padding-bottom: 20px;
  color: #303133;
}

.detail-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  min-height: 32px;
  margin-bottom: 20px;
}

.detail-header__left {
  display: flex;
  align-items: center;
  min-width: 0;
}

.detail-header__divider {
  width: 1px;
  height: 18px;
  margin: 0 14px;
  background: #e4e7ed;
}

.detail-header__title {
  margin: 0;
  color: #303133;
  font-size: 18px;
  font-weight: 600;
  line-height: 24px;
}

.details-card {
  border: none;
  box-shadow: 0 4px 20px rgba(0, 0, 0, 0.05);
  margin-bottom: 16px;

  ::v-deep .el-card__body {
    padding: 15px;
  }
}

/* 组态页签：整页做成不滚动的弹性布局，画布吃掉所有剩余高度。
   只在这个页签生效，概览、变量等长内容页签照常随页面滚动。 */
.device-detail-page.is-scada-fill {
  display: flex;
  flex-direction: column;
  /* 只放大不压缩：可视区够高时铺满，不够高时由内容把页面顶高、整页可上下滚动 */
  flex: 1 0 auto;
  height: auto;
  min-height: 0;
  box-sizing: border-box;
  /* 画布要贴到可视区底部，底部留白交给卡片内边距 */
  padding-bottom: 0;

  .details-card {
    display: flex;
    flex: 1 0 auto;
    flex-direction: column;
    min-height: 0;
    margin-bottom: 0;
  }

  ::v-deep .el-card__body {
    display: flex;
    flex: 1 0 auto;
    flex-direction: column;
    min-height: 0;
  }

  .details-tabs {
    display: flex;
    flex: 1 0 auto;
    flex-direction: column;
    min-height: 0;

    ::v-deep .el-tabs__content {
      flex: 1 0 auto;
      min-height: 0;
    }

    ::v-deep .el-tab-pane {
      height: 100%;
    }
  }

  .tab-content {
    height: 100%;
    min-height: 0;
  }
}

.details-tabs {
  ::v-deep .el-tabs__header {
    margin-bottom: 20px;
    background-color: #fff;
    border-radius: 8px;
    padding: 0 10px;
  }

  ::v-deep .el-tabs__item {
    display: inline-flex;
    align-items: center;
    height: 50px;
    line-height: 22px;
    font-size: 15px;
    font-weight: 500;
    padding: 0 20px !important;

    i {
      width: 16px;
      margin-right: 8px;
      font-size: 15px;
      text-align: center;
    }

    // 选中态不加字重：400/500→600 会改变文字宽度，切换页签时文字会左右抖一下。
    // 改用 0.3px 描边做等效加粗，描边不参与排版，文字宽度和位置恒定。
    -webkit-text-stroke: 0 transparent;
    transition: color 0.2s ease, -webkit-text-stroke-color 0.2s ease;

    &.is-active {
      color: var(--color-primary);
      -webkit-text-stroke: 0.3px currentColor;

      i {
        color: var(--color-primary);
      }
    }
  }

  ::v-deep .el-tabs__active-bar {
    height: 3px !important;
    background-color: var(--color-primary);
  }

  ::v-deep .el-tabs__nav-wrap::after {
    display: none;
  }
}

.tab-content {
  min-height: 360px;
}

.tab-placeholder {
  min-height: 320px;
  display: flex;
  align-items: center;
  justify-content: center;
  color: #909399;
  font-size: 14px;
  background: #fafbfc;
  border: 1px dashed #e4e7ed;
  border-radius: 8px;
}

.no-permission-tip {
  min-height: 240px;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 12px;
  color: #909399;
  font-size: 14px;
  background: #fafbfc;
  border: 1px dashed #e4e7ed;
  border-radius: 8px;

  i {
    font-size: 32px;
    color: #c0c4cc;
  }

  span {
    line-height: 22px;
  }
}
</style>

<style lang="scss">
/**
 * 组态页签需要「整页不滚动、画布贴到可视区底部」。
 * 靠 CSS 而不是 JS 算像素：把主内容区变成弹性列，面包屑占固定高度，
 * 页面自己 flex 撑满剩余空间。窗口缩放、侧栏收起、页签切换都由浏览器自动重排。
 * 只在组态页签生效（:has），其他页面布局不受影响；
 * app-main 仍是 overflow-y:auto，小屏下真放不开时照样能滚。
 */
.app-main:has(> .device-detail-page.is-scada-fill) {
  display: flex;
  flex-direction: column;
}

.app-main:has(> .device-detail-page.is-scada-fill) > .device-detail-page {
  flex: 1 1 auto;
  min-height: 0;
}
</style>
