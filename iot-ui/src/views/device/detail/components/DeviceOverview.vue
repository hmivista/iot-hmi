<template>
  <div class="tab-content info-tab-content device-overview">
    <div class="info-panel overview-panel">
      <div class="panel-title">{{ $t('device.detail.panelBasicInfo') }}</div>
      <el-descriptions :column="1" border>
        <el-descriptions-item :label="$t('device.form.labelDeviceName')">{{ device.deviceName || '--' }}</el-descriptions-item>
        <el-descriptions-item :label="$t('device.form.labelDeviceNo')">{{ device.deviceNo || '--' }}</el-descriptions-item>
        <el-descriptions-item :label="$t('device.form.labelDept')">{{ device.deptName || device.deptId || '--' }}</el-descriptions-item>
        <el-descriptions-item :label="$t('device.table.varTemplate')">
          <span :class="{ 'is-muted': !device.varTplName }">{{ device.varTplName || $t('device.status.unbound') }}</span>
        </el-descriptions-item>
        <el-descriptions-item :label="$t('device.table.onlineStatus')">
          <span :class="['status-badge', onlineStatusClass(device.onlineStatus)]">
            {{ onlineStatusLabel(device.onlineStatus) }}
          </span>
        </el-descriptions-item>
        <el-descriptions-item :label="$t('device.table.lastOnline')">{{ device.lastOnlineTime || '--' }}</el-descriptions-item>
        <el-descriptions-item :label="$t('device.detail.labelLastOffline')">{{ device.lastOfflineTime || '--' }}</el-descriptions-item>
        <el-descriptions-item :label="$t('device.table.address')">{{ device.addressDetail || '--' }}</el-descriptions-item>
        <el-descriptions-item :label="$t('device.form.labelRemark')">
          <span :class="{ 'is-muted': !device.remark }">{{ device.remark || $t('device.detail.noDescription') }}</span>
        </el-descriptions-item>
      </el-descriptions>
    </div>

    <div class="map-panel overview-panel">
      <div class="panel-title">{{ $t('device.detail.panelLocation') }}</div>
      <div v-if="hasLocation" ref="mapContainer" class="map-panel__canvas" />
      <div v-else class="map-panel__empty">
        <i class="el-icon-location-outline" />
        <span>{{ $t('device.detail.noCoordinates') }}</span>
      </div>
    </div>

    <div class="image-panel overview-panel">
      <div class="panel-title">{{ $t('device.form.labelImage') }}</div>
      <div class="image-panel__body">
        <image-preview
          v-if="device.imagePath"
          :src="device.imagePath"
          :width="'100%'"
          :height="'100%'"
          class="image-panel__preview"
        />
        <div v-else class="image-panel__empty">
          <i class="el-icon-picture-outline" />
          <span>{{ $t('device.detail.noImage') }}</span>
        </div>
      </div>
    </div>
  </div>
</template>

<script>
import AMapLoader from '@amap/amap-jsapi-loader'

export default {
  name: 'DeviceOverview',
  props: {
    device: {
      type: Object,
      default: () => ({})
    },
    active: {
      type: Boolean,
      default: false
    }
  },
  data() {
    return {
      mapInstance: null,
      mapMarker: null,
      isMapReady: false
    }
  },
  computed: {
    hasLocation() {
      return this.device.longitude != null && this.device.latitude != null
    },
  },
  watch: {
    active(val) {
      if (val && this.hasLocation) {
        this.$nextTick(() => this.initMap())
      }
    },
    device: {
      deep: true,
      handler() {
        if (this.active && this.hasLocation) {
          this.$nextTick(() => this.initMap())
        } else if (!this.hasLocation) {
          this.destroyMap()
        }
      }
    }
  },
  mounted() {
    if (this.active && this.hasLocation) {
      this.$nextTick(() => this.initMap())
    }
  },
  beforeDestroy() {
    this.destroyMap()
  },
  methods: {
    onlineStatusLabel(value) {
      if (value === '1') return this.$t('device.status.online')
      if (value === '0') return this.$t('device.status.offline')
      return this.$t('device.status.unknown')
    },
    onlineStatusClass(value) {
      return value === '1' ? 'status-online' : 'status-offline'
    },
    initMap() {
      if (!this.hasLocation || !this.$refs.mapContainer) {
        return
      }
      const lng = parseFloat(this.device.longitude)
      const lat = parseFloat(this.device.latitude)
      if (Number.isNaN(lng) || Number.isNaN(lat)) {
        return
      }
      const renderMap = () => {
        this.createMap(lng, lat)
      }
      if (window.AMap && window.AMap.Map) {
        renderMap()
        return
      }
      AMapLoader.load({
        key: '2bf5e6f3fa26823c9a66e31b6ed7c8b7',
        version: '2.0',
        plugins: ['AMap.ToolBar', 'AMap.Scale']
      }).then(AMap => {
        window.AMap = AMap
        renderMap()
      }).catch(() => {})
    },
    createMap(lng, lat) {
      if (!this.$refs.mapContainer) {
        return
      }
      if (!this.mapInstance) {
        this.mapInstance = new window.AMap.Map(this.$refs.mapContainer, {
          zoom: 15,
          center: [lng, lat],
          resizeEnable: true,
          viewMode: '3D',
          mapStyle: 'amap://styles/macaron'
        })
        this.mapInstance.on('complete', () => {
          this.isMapReady = true
          if (this.mapInstance && this.isMapReady) {
            this.mapInstance.addControl(new window.AMap.ToolBar({ position: 'RB' }))
            this.mapInstance.addControl(new window.AMap.Scale({ position: 'LB' }))
          }
          this.updateMapMarker(lng, lat)
        })
        return
      }
      this.mapInstance.setCenter([lng, lat])
      if (this.isMapReady) {
        this.updateMapMarker(lng, lat)
      }
    },
    updateMapMarker(lng, lat) {
      if (!this.isMapReady || !this.mapInstance || !window.AMap) {
        return
      }
      const markerContent = '<div class="location-dot-marker"><div class="dot-base"><div class="dot-inner"></div></div></div>'
      const position = [lng, lat]
      if (this.mapMarker) {
        this.mapMarker.setPosition(position)
        this.mapMarker.setContent(markerContent)
        return
      }
      this.mapMarker = new window.AMap.Marker({
        position,
        content: markerContent,
        offset: new window.AMap.Pixel(-12, -12),
        title: this.device.deviceName || ''
      })
      this.mapInstance.add(this.mapMarker)
    },
    destroyMap() {
      this.isMapReady = false
      if (this.mapMarker) {
        this.mapMarker.setMap(null)
        this.mapMarker = null
      }
      if (this.mapInstance) {
        this.mapInstance.destroy()
        this.mapInstance = null
      }
    }
  }
}
</script>

<style scoped lang="scss">
.device-overview {
  ::v-deep .panel-title {
    font-size: 15px;
    font-weight: 600;
    color: #1d1d1f;
    line-height: 22px;
    margin: 0 0 16px;
  }
}

.info-tab-content {
  display: flex;
  flex-direction: row;
  gap: 16px;
  align-items: stretch;
  min-height: 420px;
}

.overview-panel {
  background-color: #fff;
  box-shadow: 0 2px 12px 0 rgba(0, 0, 0, 0.05);
  border: 1px solid #ebeef5;
  border-radius: 8px;
  display: flex;
  flex-direction: column;
  min-width: 0;
}

.info-panel {
  flex: 0 0 360px;
  padding: 20px;
  overflow: auto;

  ::v-deep .el-descriptions {
    .el-descriptions-item__label {
      font-size: 13px;
      color: #86868b;
      font-weight: 400;
      width: 100px;
    }

    .el-descriptions-item__content {
      font-size: 13px;
      color: #1d1d1f;
      font-weight: 500;
    }
  }
}

.map-panel {
  flex: 1 1 0;
  overflow: hidden;

  .panel-title {
    padding: 20px 20px 0;
    margin-bottom: 16px;
  }
}

.image-panel {
  flex: 0 0 300px;
  align-self: flex-start;
  overflow: hidden;

  .panel-title {
    padding: 20px 20px 0;
    margin-bottom: 12px;
  }
}

.image-panel__body {
  height: 180px;
  min-height: 180px;
  margin: 0 20px 20px;
  border: 1px solid #ebeef5;
  border-radius: 6px;
  overflow: hidden;
  background: #fafbfc;
}

.image-panel__preview {
  display: block;
  width: 100%;
  height: 100%;

  ::v-deep .el-image {
    width: 100% !important;
    height: 100% !important;
    border-radius: 0;
    box-shadow: none;
    background: #f5f7fa;
  }

  ::v-deep .el-image__inner {
    width: 100%;
    height: 100%;
    object-fit: cover;
  }

  ::v-deep .el-image__inner:hover {
    transform: none;
  }
}

.image-panel__empty {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 10px;
  height: 100%;
  min-height: 180px;
  color: #c0c4cc;
  background: linear-gradient(180deg, #fafbfc 0%, #f5f7fa 100%);

  i {
    font-size: 36px;
  }

  span {
    font-size: 13px;
    color: #909399;
  }
}

.map-panel__canvas {
  flex: 1;
  min-height: 280px;
  margin: 0 20px 20px;
  border: 1px solid #ebeef5;
  border-radius: 6px;
  overflow: hidden;

  ::v-deep {
    .amap-logo,
    .amap-copyright {
      display: none !important;
      visibility: hidden !important;
    }

    .location-dot-marker {
      position: relative;
      width: 24px;
      height: 24px;
      display: flex;
      justify-content: center;
      align-items: center;

      .dot-base {
        width: 16px;
        height: 16px;
        background: #fff;
        border-radius: 50%;
        display: flex;
        justify-content: center;
        align-items: center;
        box-shadow: 0 2px 6px rgba(0, 0, 0, 0.15);
        z-index: 2;

        .dot-inner {
          width: 10px;
          height: 10px;
          background: var(--color-primary);
          border-radius: 50%;
          box-shadow: 0 0 6px var(--color-primary-light-5);
          animation: device-overview-dot-breathing 2.5s ease-in-out infinite;
        }
      }
    }
  }
}

@keyframes device-overview-dot-breathing {
  0% { transform: scale(1); }
  35% { transform: scale(1.15); }
  70% { transform: scale(1); }
  100% { transform: scale(1); }
}

.map-panel__empty {
  flex: 1;
  min-height: 280px;
  margin: 0 20px 20px;
  border: 1px dashed #e4e7ed;
  border-radius: 6px;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 12px;
  background: linear-gradient(180deg, #fafbfc 0%, #f5f7fa 100%);

  i {
    display: flex;
    align-items: center;
    justify-content: center;
    width: 56px;
    height: 56px;
    border-radius: 50%;
    background: #f0f2f5;
    color: #c0c4cc;
    font-size: 28px;
  }

  span {
    color: #909399;
    font-size: 13px;
    line-height: 20px;
    letter-spacing: 0.2px;
  }
}

.is-muted {
  color: #c0c4cc !important;
}

.status-badge {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  min-width: 54px;
  height: 24px;
  padding: 0 10px;
  border-radius: 12px;
  font-size: 12px;
  flex-shrink: 0;
}

.status-online {
  color: #047857;
  background: #d1fae5;
  border: 1px solid #6ee7b7;
  font-weight: 600;
}

.status-offline {
  color: #64748b;
  background: #f1f5f9;
  border: 1px solid #cbd5e1;
  font-weight: 500;
}

::v-deep .el-descriptions__header {
  margin-bottom: 0 !important;
}

@media (max-width: 1400px) {
  .info-panel {
    flex-basis: 320px;
  }

  .image-panel {
    flex-basis: 260px;
  }
}

@media (max-width: 1100px) {
  .info-tab-content {
    flex-wrap: wrap;
  }

  .info-panel {
    flex: 1 1 100%;
  }

  .map-panel {
    flex: 1 1 calc(60% - 8px);
    min-height: 320px;
  }

  .image-panel {
    flex: 1 1 calc(40% - 8px);
    align-self: stretch;
  }

  .image-panel__body {
    height: 200px;
    min-height: 200px;
  }
}

@media (max-width: 768px) {
  .info-tab-content {
    flex-direction: column;
  }

  .info-panel,
  .map-panel,
  .image-panel {
    flex: 1 1 auto;
    width: 100%;
  }
}
</style>
