<template>
  <div class="device-form-page">
    <div class="device-form-container">
      <div class="page-header">
      <back-button embedded />
      <span class="header-divider" />
      <h2 class="page-title">{{ pageTitle }}</h2>
    </div>

    <div class="form-body">
      <el-form ref="form" v-loading="loading" :model="form" :rules="rules" :label-position="labelPosition" :label-width="labelWidth" size="small" class="device-form">
        <section class="form-section">
          <div class="section-title">{{ $t('device.form.sectionBasic') }}</div>
          <el-row :gutter="32" class="form-row">
            <el-col :xs="24" :md="12" class="form-col">
              <el-form-item v-if="isEdit" :label="$t('device.form.labelDeviceNo')">
                <el-input v-model="form.deviceNo" class="field-control" disabled />
              </el-form-item>
              <el-form-item :label="$t('device.form.labelDeviceName')" prop="deviceName">
                <el-input v-model="form.deviceName" class="field-control" :placeholder="$t('device.form.placeholderDeviceName')" maxlength="100" />
              </el-form-item>
              <el-form-item :label="$t('device.form.labelDept')" prop="deptId">
                <el-cascader
                  v-model="form.deptId" 
                  :options="deptOptions"
                  :props="deptCascaderProps"
                  :placeholder="$t('device.form.placeholderDept')"
                  clearable
                  filterable
                  class="field-control"
                  @change="handleDeptChange"
                />
              </el-form-item>
              <el-form-item :label="$t('device.form.labelRemark')">
                <el-input v-model="form.remark" class="field-control" type="textarea" :rows="3" :placeholder="$t('device.form.placeholderRemark')" maxlength="500" show-word-limit />
              </el-form-item>
            </el-col>
            <el-col :xs="24" :md="12" class="form-col form-col--media">
              <el-form-item :label="$t('device.form.labelImage')">
                <image-upload v-model="form.imagePath" :limit="1" :is-show-tip="false" />
                <div class="upload-tip">{{ $t('device.form.uploadTip') }}</div>
              </el-form-item>
              <el-form-item :label="$t('device.form.labelMap')">
                <div class="map-field">
                  <el-input v-model="form.addressDetail" class="field-control" :placeholder="$t('device.form.placeholderAddress')" />
                  <el-button type="text" class="map-select-btn" @click="mapVisible = true">
                    <i class="el-icon-location-outline" />{{ $t('device.form.selectAddress') }}
                  </el-button>
                </div>
                <div v-if="form.longitude && form.latitude" class="location-tip">
                  {{ $t('device.form.coordinates', { lng: form.longitude, lat: form.latitude }) }}
                </div>
              </el-form-item>
            </el-col>
          </el-row>
        </section>

        <section class="form-section form-section--last">
          <div class="section-title">{{ $t('device.form.sectionVariable') }}</div>
          <div class="var-settings-row">
            <el-form-item prop="varTplId" class="var-settings-item var-settings-item--tpl">
              <template slot="label">
                <span class="label-with-help">{{ $t('device.form.labelVarTemplate') }}<el-tooltip :content="$t('device.form.varTemplateHelp')" placement="top"><i class="el-icon-question label-help" /></el-tooltip></span>
              </template>
              <var-template-picker
                v-model="form.varTplId"
                :dept-id="form.deptId"
                :dept-label="selectedDeptLabel"
                :check-bind-permi="false"
              />
            </el-form-item>
            <el-form-item :label="$t('device.form.labelDisable')" class="var-settings-item var-settings-item--disable">
              <div class="switch-field">
                <el-switch v-model="form.disable" active-value="1" inactive-value="0" />
                <span :class="['switch-status', form.disable === '1' ? 'switch-status--off' : 'switch-status--on']">
                  {{ form.disable === '1' ? $t('device.status.disabled') : $t('device.status.enabled') }}
                </span>
              </div>
            </el-form-item>
          </div>
        </section>
      </el-form>
    </div>
    </div>

    <form-footer>
      <el-button type="primary" size="small" :loading="submitLoading" @click="submitForm">{{ $t('common.action.save') }}</el-button>
    </form-footer>

    <map-selector
      :visible="mapVisible"
      :longitude="form.longitude"
      :latitude="form.latitude"
      @select="handleMapSelect"
      @close="mapVisible = false"
    />
  </div>
</template>

<script>
import { getDevice, addDevice, updateDevice } from '@/api/iot/device'
import { deptTreeSelect } from '@/api/system/user'
import { refreshDevicePresenceRegistry } from '@/services/iotAlert/devicePresenceService'
import { refreshVariableAlarmRegistry } from '@/services/iotAlert/variableAlarmService'
import MapSelector from '@/components/MapSelector/index.vue'
import VarTemplatePicker from '@/components/VarTemplatePicker/index.vue'
import BackButton from '@/components/BackButton'

export default {
  name: 'IotDeviceForm',
  components: {
    MapSelector,
    VarTemplatePicker,
    BackButton
  },
  data() {
    return {
      loading: false,
      submitLoading: false,
      mapVisible: false,
      isMobile: false,
      deptOptions: [],
      form: {},
      deptCascaderProps: {
        value: 'id',
        label: 'label',
        children: 'children',
        emitPath: false,
        checkStrictly: true
      }
    }
  },
  computed: {
    rules() {
      return {
        deviceName: [{ required: true, message: this.$t('device.message.deviceNameRequired'), trigger: 'blur' }],
        deptId: [{ required: true, message: this.$t('device.message.deptRequired'), trigger: 'change' }]
      }
    },
    onlineStatusOptions() {
      return [
        { value: '0', label: this.$t('device.status.offline') },
        { value: '1', label: this.$t('device.status.online') }
      ]
    },
    isEdit() {
      return !!this.form.deviceId
    },
    pageTitle() {
      return this.isEdit ? this.$t('device.form.editTitle') : this.$t('device.form.addTitle')
    },
    labelPosition() {
      return this.isMobile ? 'top' : 'right'
    },
    labelWidth() {
      return this.isMobile ? undefined : '130px'
    },
    selectedDeptLabel() {
      return this.findDeptLabel(this.deptOptions, this.form.deptId) || ''
    }
  },
  created() {
    this.resetFormData()
    this.getDeptOptions()
    this.loadDeviceData()
  },
  mounted() {
    this.handleResize()
    window.addEventListener('resize', this.handleResize)
  },
  beforeDestroy() {
    window.removeEventListener('resize', this.handleResize)
  },
  methods: {
    resetFormData() {
      this.form = {
        deviceId: null,
        deviceNo: null,
        deviceName: null,
        varTplId: null,
        deptId: null,
        longitude: null,
        latitude: null,
        addressDetail: null,
        imagePath: null,
        disable: '0',
        onlineStatus: '0',
        remark: null
      }
      this.$nextTick(() => {
        this.resetForm('form')
      })
    },
    loadDeviceData() {
      const deviceId = this.$route.params && this.$route.params.deviceId
      if (!deviceId) {
        return
      }
      this.loading = true
      getDevice(deviceId).then(response => {
        this.form = Object.assign({}, this.form, response.data || {})
        this.loading = false
      }).catch(() => {
        this.loading = false
        this.handleBack()
      })
    },
    getDeptOptions() {
      deptTreeSelect().then(response => {
        const deptTree = JSON.parse(JSON.stringify(response.data || []))
        this.deptOptions = this.filterDisabledDept(deptTree)
      })
    },
    handleDeptChange(deptId) {
      this.form.varTplId = null
    },
    findDeptLabel(deptList, deptId) {
      if (!deptId || !deptList || !deptList.length) {
        return ''
      }
      for (const dept of deptList) {
        if (String(dept.id) === String(deptId)) {
          return dept.label
        }
        if (dept.children && dept.children.length) {
          const childLabel = this.findDeptLabel(dept.children, deptId)
          if (childLabel) {
            return childLabel
          }
        }
      }
      return ''
    },
    handleMapSelect(location) {
      this.form.longitude = location.longitude
      this.form.latitude = location.latitude
      if (location.address) {
        this.form.addressDetail = location.address
      }
      this.mapVisible = false
    },
    filterDisabledDept(deptList) {
      return deptList.filter(dept => {
        if (dept.disabled) {
          return false
        }
        if (dept.children && dept.children.length) {
          dept.children = this.filterDisabledDept(dept.children)
        }
        return true
      })
    },
    onlineStatusLabel(value) {
      const item = this.onlineStatusOptions.find(option => option.value === value)
      return item ? item.label : this.$t('device.status.unknown')
    },
    onlineStatusClass(value) {
      return value === '1' ? 'status-online' : 'status-offline'
    },
    submitForm() {
      this.$refs.form.validate(valid => {
        if (!valid) {
          return
        }
        this.submitLoading = true
        const request = this.isEdit ? updateDevice(this.form) : addDevice(this.form)
        request.then(() => {
          refreshDevicePresenceRegistry(this.$store).catch(() => {})
          refreshVariableAlarmRegistry(this.$store).catch(() => {})
          this.$modal.msgSuccess(this.isEdit ? this.$t('device.message.editSuccess') : this.$t('device.message.addSuccess'))
          this.handleBack()
        }).finally(() => {
          this.submitLoading = false
        })
      })
    },
    handleResize() {
      this.isMobile = window.innerWidth <= 768
    },
    handleBack() {
      this.$tab.closeOpenPage({ path: '/device/ViewDeviceList' })
    }
  }
}
</script>

<style scoped>
.device-form-page {
  display: flex;
  flex-direction: column;
  font-size: 13px;
  color: #606266;
}

.device-form-container {
  flex: 1;
  width: 100%;
  max-width: 1200px;
  padding: 20px;
  box-sizing: border-box;
}

.page-header {
  display: flex;
  align-items: center;
  min-height: 32px;
  margin-bottom: 20px;
}

.header-divider {
  width: 1px;
  height: 16px;
  margin: 0 14px;
  background: #dcdfe6;
}

.page-title {
  margin: 0;
  font-size: 18px;
  font-weight: 600;
  color: #303133;
}

.form-body {
  width: 100%;
}

.device-form {
  width: 100%;
}

.form-section {
  border: 1px solid #ebeef5;
  border-radius: 6px;
  padding: 22px 28px 8px;
  margin-bottom: 20px;
  background: #fff;
}

.section-title {
  position: relative;
  padding-left: 12px;
  margin: 0 0 22px;
  font-size: 15px;
  font-weight: 600;
  color: #303133;
  line-height: 1.4;
}

.section-title::before {
  content: '';
  position: absolute;
  left: 0;
  top: 50%;
  transform: translateY(-50%);
  width: 3px;
  height: 14px;
  background: var(--color-primary);
  border-radius: 2px;
}

.form-row {
  align-items: flex-start;
}

.form-col--media {
  padding-top: 0;
}

.device-form ::v-deep .el-form-item {
  margin-bottom: 20px;
}

.device-form ::v-deep .el-form-item__label {
  font-size: 13px;
  color: #606266;
  line-height: 32px;
}

.device-form ::v-deep .el-input__inner,
.device-form ::v-deep .el-textarea__inner,
.device-form ::v-deep .el-cascader,
.device-form ::v-deep .el-select .el-input__inner {
  font-size: 14px;
}

.device-form ::v-deep .el-form-item__content .field-control.el-input,
.device-form ::v-deep .el-form-item__content .field-control.el-cascader,
.device-form ::v-deep .el-form-item__content .field-control.el-select {
  width: 100%;
  max-width: 360px;
}

.device-form ::v-deep .el-form-item__content .field-control.el-textarea {
  width: 100%;
  max-width: 480px;
}

.label-with-help {
  display: inline-flex;
  align-items: center;
  gap: 2px;
  white-space: nowrap;
}

.label-help {
  margin-left: 2px;
  color: #c0c4cc;
  cursor: help;
  vertical-align: middle;
}

.upload-tip {
  margin-top: 8px;
  color: #909399;
  font-size: 12px;
  line-height: 1.5;
}

.map-field {
  display: flex;
  align-items: flex-start;
  gap: 8px;
  width: 100%;
  max-width: 400px;
}

.map-field .field-control {
  flex: 1;
  min-width: 0;
}

.map-select-btn {
  flex-shrink: 0;
  padding: 8px 0;
  font-size: 13px;
  line-height: 1;
}

.location-tip {
  margin-top: 8px;
  color: #909399;
  font-size: 12px;
}

.var-settings-row {
  display: flex;
  flex-wrap: wrap;
  align-items: flex-start;
  gap: 0 40px;
}

.var-settings-row ::v-deep .el-form-item {
  margin-bottom: 20px;
}

.var-settings-item--tpl {
  flex: 1 1 100%;
  min-width: 280px;
  max-width: 100%;
}

.var-settings-item--tpl ::v-deep .el-form-item__content {
  line-height: 32px;
}

.var-settings-item--disable,
.var-settings-item--status {
  flex: 0 0 auto;
}

.switch-field {
  display: inline-flex;
  align-items: center;
  gap: 10px;
  min-height: 32px;
}

.switch-status {
  font-size: 13px;
  color: #606266;
}

.switch-status--on {
  color: #3b8b3b;
}

.switch-status--off {
  color: #e6a23c;
}

.form-section--last {
  margin-bottom: 0;
  padding-bottom: 0;
}


.status-badge {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  min-width: 52px;
  height: 24px;
  padding: 0 10px;
  border-radius: 12px;
  font-size: 12px;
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

.runtime-tip {
  margin-left: 10px;
  color: #909399;
  font-size: 12px;
}

@supports (height: 100dvh) {
  .device-form-page {
    min-height: calc(100dvh - 50px);
  }
}

@media screen and (max-width: 768px) {
  .device-form-container {
    padding: 16px;
  }

  .device-form-page {
    font-size: 13px;
  }

  .page-header {
    margin-bottom: 16px;
  }

  .page-title {
    font-size: 16px;
  }

  .form-section {
    padding: 16px 16px 6px;
    border-radius: 8px;
  }

  .section-title {
    margin-bottom: 16px;
    font-size: 14px;
  }

  .device-form ::v-deep .el-form-item {
    margin-bottom: 16px;
  }

  .device-form ::v-deep .el-form-item__label {
    padding-bottom: 6px;
    line-height: 22px;
  }

  .device-form ::v-deep .el-form-item__content .field-control.el-input,
  .device-form ::v-deep .el-form-item__content .field-control.el-textarea,
  .device-form ::v-deep .el-form-item__content .field-control.el-cascader,
  .device-form ::v-deep .el-form-item__content .field-control.el-select,
  .map-field {
    max-width: 100%;
  }

  .var-settings-row {
    flex-direction: column;
    gap: 0;
  }

  .var-settings-item--tpl,
  .var-settings-item--disable,
  .var-settings-item--status {
    flex: 1 1 auto;
    width: 100%;
    min-width: 0;
  }

  .map-field {
    flex-direction: column;
    gap: 4px;
  }

  .map-select-btn {
    align-self: flex-start;
    padding: 4px 0;
    min-height: 44px;
  }

}
</style>
