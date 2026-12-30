<template>
  <div class="app-container device-access-guide-page">
    <div class="guide-header">
      <div class="guide-header__left">
        <back-button embedded />
        <span class="guide-header__divider" />
        <div class="guide-header__text">
          <h2 class="guide-header__title">{{ $t('device.accessGuide.title') }}</h2>
        </div>
      </div>
    </div>

    <el-alert
      class="guide-intro"
      type="info"
      :closable="false"
      show-icon
      :title="$t('device.accessGuide.intro')"
    />

    <el-card shadow="never" class="guide-card">
      <device-connection :device="guideDevice" />
    </el-card>
  </div>
</template>

<script>
import BackButton from '@/components/BackButton'
import DeviceConnection from '../detail/components/DeviceConnection'

export default {
  name: 'IotDeviceAccessGuide',
  components: {
    BackButton,
    DeviceConnection
  },
  computed: {
    guideDevice() {
      return { disable: '0' }
    }
  }
}
</script>

<style scoped lang="scss">
.guide-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 16px;
}

.guide-header__left {
  display: flex;
  align-items: center;
  min-width: 0;
}

.guide-header__divider {
  width: 1px;
  height: 18px;
  margin: 0 14px;
  background: #e4e7ed;
}

.guide-header__title {
  margin: 0;
  color: #303133;
  font-size: 18px;
  font-weight: 600;
  line-height: 24px;
}

.guide-intro {
  margin-bottom: 16px;
}

.guide-card {
  border: none;
  box-shadow: 0 4px 20px rgba(0, 0, 0, 0.05);

  ::v-deep .el-card__body {
    padding: 20px;
  }
}
</style>
