<template>
  <div class="app-container device-page">
    <div v-if="showAlert" class="page-tip">
      <i class="el-icon-info page-tip__icon" />
      <div class="page-tip__main">
        <div class="page-tip__item">
          <span class="page-tip__tag">{{ $t('device.tip.deviceTag') }}</span>
          <div class="page-tip__content">
            <span class="page-tip__text">{{ $t('device.tip.deviceDesc') }}</span>
          </div>
        </div>
        <div class="page-tip__item">
          <span class="page-tip__tag">{{ $t('device.tip.accessDataTag') }}</span>
          <div class="page-tip__content">
            <span class="page-tip__text">{{ $t('device.tip.accessDataDesc') }}</span>
            <el-button type="text" class="page-tip__link" @click="handleViewAccessGuide">{{ $t('device.tip.viewGuide') }}</el-button>
          </div>
        </div>
      </div>
      <i class="el-icon-close page-tip__close" @click="closeAlert" />
    </div>

    <div class="search-section">
      <el-form ref="queryForm" :inline="true" :model="queryParams" size="small" class="search-form">
        <el-form-item>
          <el-cascader
            v-model="queryParams.deptId"
            :options="deptOptions"
            :props="deptCascaderProps"
            :placeholder="$t('device.search.selectDept')"
            clearable
            filterable
            style="width: 160px"
            @change="handleDeptChange"
          />
        </el-form-item>
        <el-form-item>
          <el-input
            v-model="queryParams.deviceName"
            :placeholder="$t('device.search.deviceName')"
            clearable
            style="width: 160px"
            @keyup.enter.native="handleQuery"
          />
        </el-form-item>
        <el-form-item>
          <el-select v-model="queryParams.onlineStatus" :placeholder="$t('device.search.onlineStatus')" clearable style="width: 160px">
            <el-option v-for="item in onlineStatusOptions" :key="item.value" :label="item.label" :value="item.value" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" icon="el-icon-search" size="mini" @click="handleQuery">{{ $t('common.action.query') }}</el-button>
        </el-form-item>
      </el-form>
      <div class="search-actions">
        <el-button type="primary" size="mini" icon="el-icon-plus" @click="handleAdd" v-hasPermi="['iot:device:add']">{{ $t('common.action.add') }}</el-button>
        <el-button
          size="mini"
          :icon="sortEditing ? 'el-icon-check' : 'el-icon-sort'"
          @click="handleSortAction"
          v-hasPermi="['iot:device:edit']"
        >{{ sortEditing ? $t('device.search.saveSort') : $t('device.search.sort') }}</el-button>
      </div>
    </div>

    <div v-loading="loading" class="list-container">
      <el-table
        ref="deviceTable"
        :data="deviceList"
        highlight-current-row
        :class="{ 'is-empty-table': !deviceList.length }"
      >
        <el-table-column :label="$t('device.table.deviceNo')" prop="deviceNo" min-width="140" show-overflow-tooltip />
        <el-table-column :label="$t('device.table.deviceName')" prop="deviceName" min-width="140" show-overflow-tooltip>
          <template slot-scope="scope">
            <span
              :class="{ 'device-name-link': canViewDeviceDetail }"
              @click="canViewDeviceDetail && handleView(scope.row)"
            >{{ scope.row.deviceName }}</span>
          </template>
        </el-table-column>
        <el-table-column :label="$t('device.table.deptName')" prop="deptName" min-width="130" show-overflow-tooltip>
          <template slot-scope="scope">
            <el-popover
              v-if="getDeptDisplayName(scope.row)"
              placement="top"
              trigger="hover"
              :open-delay="180"
              :close-delay="120"
              popper-class="device-hover-popover device-dept-popover"
            >
              <div class="hover-info-popover hover-info-popover--dept">
                <div class="hover-info-popover__content">
                  <div class="dept-breadcrumb">
                    <span
                      v-for="(item, index) in getDeptPath(scope.row.deptId)"
                      :key="index"
                      class="dept-breadcrumb__segment"
                    >
                      <i v-if="index > 0" class="el-breadcrumb__separator el-icon-arrow-right" />
                      <span class="dept-breadcrumb__item">{{ item }}</span>
                    </span>
                  </div>
                </div>
              </div>
              <span slot="reference" class="dept-name-link">{{ getDeptDisplayName(scope.row) }}</span>
            </el-popover>
            <span v-else>-</span>
          </template>
        </el-table-column>
        <el-table-column :label="$t('device.table.varTemplate')" prop="varTplId" min-width="140" show-overflow-tooltip>
          <template slot-scope="scope">
            <span
              v-if="scope.row.varTplId"
              :class="{ 'device-name-link': canOpenVarTemplatePicker }"
              @click="canOpenVarTemplatePicker && handleBindVarTemplate(scope.row)"
            >{{ scope.row.varTplName || scope.row.varTplId }}</span>
            <span
              v-else
              :class="{ 'device-name-link': canOpenVarTemplatePicker, 'device-name-link--unbound': canOpenVarTemplatePicker }"
              @click="canOpenVarTemplatePicker && handleBindVarTemplate(scope.row)"
            >{{ $t('device.status.unbound') }}</span>
          </template>
        </el-table-column>
        <el-table-column :label="$t('device.table.onlineStatus')" prop="onlineStatus" min-width="130">
          <template slot-scope="scope">
            <span :class="['status-badge', onlineStatusClass(scope.row.onlineStatus)]">{{ onlineStatusLabel(scope.row.onlineStatus) }}</span>
          </template>
        </el-table-column>
        <el-table-column :label="$t('device.table.lastOnline')" prop="lastOnlineTime" min-width="150">
          <template slot-scope="scope">
            <span>{{ scope.row.lastOnlineTime ? parseTime(scope.row.lastOnlineTime) : '-' }}</span>
          </template>
        </el-table-column>
        <el-table-column v-if="checkPermi(['iot:device:edit'])" :label="$t('device.table.dataEnabled')" prop="disable" min-width="120">
          <template slot-scope="scope">
            <el-tooltip
              :content="$t('device.tip.dataEnableTooltip')"
              placement="top"
            >
              <el-switch
                v-model="scope.row.disable"
                active-value="0"
                inactive-value="1"
                :disabled="sortEditing"
                @change="handleDisableChange(scope.row)"
              />
            </el-tooltip>
          </template>
        </el-table-column>
        <el-table-column :label="$t('device.table.address')" prop="addressDetail" width="180" show-overflow-tooltip>
          <template slot-scope="scope">
            <span>{{ scope.row.addressDetail || '-' }}</span>
          </template>
        </el-table-column>
        <el-table-column
          v-if="sortEditing || checkPermi(['iot:device:details', 'iot:device:edit', 'iot:device:remove'])"
          :label="sortEditing ? $t('device.search.sort') : $t('common.prop.action')"
          align="left"
          header-align="left"
          label-class-name="scada-action-column"
          class-name="scada-action-column"
          :width="sortEditing ? 120 : ($i18n.locale === 'en' ? 168 : 176)"
          :fixed="deviceList.length ? 'right' : false"
        >
          <template slot-scope="scope">
            <div class="action-cell">
              <el-input-number
                v-if="sortEditing"
                v-model="scope.row.sort"
                controls-position="right"
                :min="0"
                size="mini"
                class="sort-input"
              />
              <template v-else>
                <el-button size="mini" type="text" icon="el-icon-view" @click="handleView(scope.row)" v-hasPermi="['iot:device:details']">{{ $t('device.table.view') }}</el-button>
                <el-button size="mini" type="text" icon="el-icon-edit" @click="handleUpdate(scope.row)" v-hasPermi="['iot:device:edit']">{{ $t('common.action.edit') }}</el-button>
                <el-button size="mini" type="text" icon="el-icon-delete" @click="handleDelete(scope.row)" v-hasPermi="['iot:device:remove']">{{ $t('common.action.delete') }}</el-button>
              </template>
            </div>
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

    <var-template-picker
      ref="varTemplatePicker"
      v-model="bindingVarTplId"
      :dept-id="bindingDeptId"
      :dept-label="bindingDeptLabel"
      :show-trigger="false"
      @change="handleVarTemplateBind"
      @close="handleVarTemplatePickerClose"
    />
  </div>
</template>

<script>
import { listDevice, updateDevice, delDevice, updateDeviceSort } from '@/api/iot/device'
import { deptTreeSelect } from '@/api/system/user'
import { parseStatusEventTime } from '@/constants/iotRealtime'
import { refreshDevicePresenceRegistry } from '@/services/iotAlert/devicePresenceService'
import { refreshVariableAlarmRegistry } from '@/services/iotAlert/variableAlarmService'
import VarTemplatePicker from '@/components/VarTemplatePicker/index.vue'

export default {
  name: 'ViewDeviceList',
  components: {
    VarTemplatePicker
  },
  data() {
    return {
      showAlert: true,
      loading: false,
      total: 0,
      deviceList: [],
      statusRefreshTimer: null,
      originalSorts: {},
      sortEditing: false,
      queryParams: {
        pageNum: 1,
        pageSize: 10,
        deptId: null,
        deviceName: null,
        deviceNo: null,
        onlineStatus: null
      },
      deptOptions: [],
      deptCascaderProps: {
        value: 'id',
        label: 'label',
        children: 'children',
        emitPath: false,
        checkStrictly: true
      },
      bindingDevice: null,
      bindingVarTplId: null
    }
  },
  computed: {
    canViewDeviceDetail() {
      return this.checkPermi(['iot:device:details'])
    },
    canOpenVarTemplatePicker() {
      return this.checkPermi(['iot:vartpl:list'])
    },
    onlineStatusOptions() {
      return [
        { value: '0', label: this.$t('device.status.offline') },
        { value: '1', label: this.$t('device.status.online') }
      ]
    },
    bindingDeptId() {
      return this.bindingDevice ? this.bindingDevice.deptId : null
    },
    bindingDeptLabel() {
      if (!this.bindingDevice) {
        return ''
      }
      return this.bindingDevice.deptName || this.findDeptLabel(this.deptOptions, this.bindingDevice.deptId) || ''
    },
    latestStatusEvent() {
      return this.$store.state.iotAlert.latestStatusEvent
    },
    statusByDeviceId() {
      return this.$store.state.iotAlert.statusByDeviceId
    }
  },
  watch: {
    latestStatusEvent(event) {
      this.applyStatusRealtime(event)
    }
  },
  created() {
    this.getList()
    this.getDeptOptions()
  },
  beforeDestroy() {
    if (this.statusRefreshTimer) {
      window.clearTimeout(this.statusRefreshTimer)
    }
  },
  methods: {
    closeAlert() {
      this.showAlert = false
    },
    handleViewAccessGuide() {
      this.$router.push('/device/ViewAccessGuide')
    },
    getList() {
      this.loading = true
      listDevice(this.queryParams).then(response => {
        this.deviceList = (response.rows || []).map(item => this.mergeRealtimeStatus({
          ...item,
          sort: item.sort != null ? Number(item.sort) : 0
        }))
        this.total = response.total
        if (this.sortEditing) {
          this.recordOriginalSorts(this.deviceList)
        }
        this.loading = false
        this.$nextTick(() => {
          if (this.$refs.deviceTable) {
            this.$refs.deviceTable.doLayout()
          }
        })
      })
    },
    getDeptOptions() {
      deptTreeSelect().then(response => {
        const deptTree = JSON.parse(JSON.stringify(response.data || []))
        this.deptOptions = this.filterDisabledDept(deptTree)
      })
    },
    handleDeptChange(deptId) {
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
    mergeRealtimeStatus(row) {
      if (!row || row.deviceId == null) return row
      const event = this.statusByDeviceId[String(row.deviceId)]
      if (!event) return row
      const eventTimestamp = parseStatusEventTime(event.eventTime)
      const rowTimestamp = Math.max(
        parseStatusEventTime(row.lastOnlineTime),
        parseStatusEventTime(row.lastOfflineTime)
      )
      if (eventTimestamp && rowTimestamp && eventTimestamp < rowTimestamp) return row
      const merged = { ...row, onlineStatus: event.onlineStatus }
      if (event.onlineStatus === '1') {
        merged.lastOnlineTime = event.eventTime || merged.lastOnlineTime
      } else {
        merged.lastOfflineTime = event.eventTime || merged.lastOfflineTime
      }
      return merged
    },
    applyStatusRealtime(event) {
      if (!event || event.deviceId == null) return
      if (this.queryParams.onlineStatus) {
        this.scheduleStatusListRefresh()
        return
      }
      const index = this.deviceList.findIndex(item => String(item.deviceId) === String(event.deviceId))
      if (index === -1) return
      const current = this.deviceList[index]
      const merged = this.mergeRealtimeStatus(current)
      this.$set(this.deviceList, index, merged)
    },
    scheduleStatusListRefresh() {
      if (this.statusRefreshTimer) {
        window.clearTimeout(this.statusRefreshTimer)
      }
      this.statusRefreshTimer = window.setTimeout(() => {
        this.statusRefreshTimer = null
        this.getList()
      }, 300)
    },
    handleQuery() {
      this.sortEditing = false
      this.queryParams.pageNum = 1
      this.getList()
    },
    resetQuery() {
      this.queryParams.deptId = null
      this.queryParams.deviceName = null
      this.queryParams.deviceNo = null
      this.queryParams.onlineStatus = null
      this.handleQuery()
    },
    handleAdd() {
      this.$router.push('/device/ViewAddDevice')
    },
    handleView(row) {
      if (!this.canViewDeviceDetail) {
        return
      }
      this.$router.push('/device/ViewDeviceDetail/' + row.deviceId)
    },
    getDeptDisplayName(row) {
      if (!row) {
        return ''
      }
      return row.deptName || this.findDeptLabel(this.deptOptions, row.deptId) || (row.deptId != null ? String(row.deptId) : '')
    },
    getDeptPath(deptId) {
      const path = this.findDeptPath(this.deptOptions, deptId)
      if (path.length) {
        return path
      }
      return deptId != null && deptId !== '' ? [String(deptId)] : []
    },
    findDeptPath(deptList, deptId, trail = []) {
      if (!deptId || !deptList || !deptList.length) {
        return []
      }
      for (const dept of deptList) {
        const nextTrail = trail.concat(dept.label)
        if (String(dept.id) === String(deptId)) {
          return nextTrail
        }
        if (dept.children && dept.children.length) {
          const childPath = this.findDeptPath(dept.children, deptId, nextTrail)
          if (childPath.length) {
            return childPath
          }
        }
      }
      return []
    },
    copyTextToClipboard(text, successMessage) {
      if (navigator.clipboard && window.isSecureContext) {
        navigator.clipboard.writeText(text).then(() => {
          this.$message.success({ message: successMessage, duration: 1200 })
        }).catch(() => {
          this.copyTextByTextarea(text, successMessage)
        })
        return
      }
      this.copyTextByTextarea(text, successMessage)
    },
    copyTextByTextarea(text, successMessage) {
      const textarea = document.createElement('textarea')
      textarea.value = text
      textarea.setAttribute('readonly', 'readonly')
      textarea.style.position = 'fixed'
      textarea.style.left = '-9999px'
      document.body.appendChild(textarea)
      textarea.select()
      const success = document.execCommand('copy')
      document.body.removeChild(textarea)
      if (success) {
        this.$message.success({ message: successMessage, duration: 1200 })
      } else {
        this.$message.error(this.$t('device.message.copyFailed'))
      }
    },
    handleViewVariables(row) {
      this.$router.push({
        path: '/device/ViewDeviceDetail/' + row.deviceId,
        query: { tab: 'variableData' }
      })
    },
    handleUpdate(row) {
      this.$router.push('/device/ViewEditDevice/' + row.deviceId)
    },
    handleDisableChange(row) {
      const enabling = row.disable === '0'
      const actionText = enabling
        ? this.$t('device.message.enableAction')
        : this.$t('device.message.disableAction')
      const confirmText = enabling
        ? this.$t('device.message.enableConfirm', { name: row.deviceName })
        : this.$t('device.message.disableConfirm', { name: row.deviceName })
      this.$modal.confirm(confirmText).then(() => {
        return updateDevice(Object.assign({}, row))
      }).then(() => {
        this.$modal.msgSuccess(this.$t('device.message.dataServiceSuccess', { action: actionText }))
      }).catch(() => {
        row.disable = row.disable === '0' ? '1' : '0'
      })
    },
    handleBindVarTemplate(row) {
      if (!this.canOpenVarTemplatePicker) {
        return
      }
      if (!row || !row.deptId) {
        this.$message.warning(this.$t('device.message.noDeptWarning'))
        return
      }
      this.bindingDevice = row
      this.bindingVarTplId = row.varTplId || null
      this.$nextTick(() => {
        if (this.$refs.varTemplatePicker) {
          this.$refs.varTemplatePicker.openPicker()
        }
      })
    },
    handleVarTemplatePickerClose() {
      this.bindingDevice = null
      this.bindingVarTplId = null
    },
    handleVarTemplateBind(payload) {
      if (!this.bindingDevice || !payload || !payload.varTplId) {
        return
      }
      const device = this.bindingDevice
      updateDevice(Object.assign({}, device, {
        varTplId: payload.varTplId
      })).then(() => {
        const target = this.deviceList.find(item => item.deviceId === device.deviceId)
        if (target) {
          target.varTplId = payload.varTplId
          target.varTplName = payload.varTplName
        }
        this.$modal.msgSuccess(this.$t('device.message.bindTemplateSuccess'))
        this.bindingDevice = null
        this.bindingVarTplId = null
      })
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
    handleDelete(row) {
      this.$modal.confirm(this.$t('common.message.confirmExecute')).then(() => {
        return delDevice(row.deviceId)
      }).then(() => {
        this.getList()
        refreshDevicePresenceRegistry(this.$store).catch(() => {})
        refreshVariableAlarmRegistry(this.$store).catch(() => {})
        this.$modal.msgSuccess(this.$t('device.message.deleteSuccess'))
      }).catch(() => {})
    },
    recordOriginalSorts(list) {
      const sorts = {}
      list.forEach(item => {
        sorts[item.deviceId] = item.sort
      })
      this.originalSorts = sorts
    },
    refreshTableLayout() {
      this.$nextTick(() => {
        if (this.$refs.deviceTable) {
          this.$refs.deviceTable.doLayout()
        }
      })
    },
    exitSortMode(reload) {
      this.sortEditing = false
      if (reload) {
        this.getList()
        return
      }
      this.deviceList.forEach(item => {
        if (Object.prototype.hasOwnProperty.call(this.originalSorts, item.deviceId)) {
          item.sort = this.originalSorts[item.deviceId]
        }
      })
      this.refreshTableLayout()
    },
    handleSortAction() {
      if (!this.sortEditing) {
        this.sortEditing = true
        this.recordOriginalSorts(this.deviceList)
        this.refreshTableLayout()
        return
      }
      // 【修】保存时先按当前 sort 排好序，再统一回写成连续的 1..N，然后全量提交。
      //
      // 原来的写法只收集"值发生了变化"的那几条，会出两个问题：
      //   ① 重复值：原顺序 A=1,B=2,C=3，把 C 改成 1 后只提交 {C:1}，
      //      落库后 A 和 C 的 sort 都是 1 —— 排序立刻错乱。
      //   ② 断号/重号：用户可能把两行改成同一个数字或留出空号，
      //      直接落库后顺序依然不可预期。
      // 现在改成：先用当前 sort 排一次，重新编号 1..N，再全量提交。
      // 这样落库的永远是干净的连续序号。
      const finalList = [...this.deviceList].sort((a, b) => {
        const sa = Number(a.sort) || 0
        const sb = Number(b.sort) || 0
        return sa - sb
      })
      finalList.forEach((item, index) => {
        item.sort = index + 1
      })

      let changed = false
      finalList.forEach(item => {
        if (String(this.originalSorts[item.deviceId]) !== String(item.sort)) {
          changed = true
        }
      })
      if (!changed) {
        this.$modal.msgWarning(this.$t('device.message.sortUnchanged'))
        this.exitSortMode(false)
        return
      }
      updateDeviceSort({
        deviceIds: finalList.map(item => item.deviceId).join(','),
        sorts: finalList.map(item => item.sort).join(',')
      }).then(() => {
        this.$modal.msgSuccess(this.$t('device.message.sortSuccess'))
        this.exitSortMode(true)
      })
    }
  }
}
</script>

<style scoped>

.action-cell {
  display: inline-flex;
  align-items: center;
  justify-content: flex-start;
  flex-wrap: nowrap;
  gap: 6px;
  min-height: 28px;
  width: 100%;
  box-sizing: border-box;
  white-space: nowrap;
}
.action-cell .sort-input {
  width: 88px;
}
.action-cell ::v-deep .el-button {
  margin-left: 0;
  white-space: nowrap;
}
.action-cell ::v-deep .el-button + .el-button {
  margin-left: 0;
}
.action-cell ::v-deep .el-dropdown {
  display: inline-flex;
  flex: 0 0 auto;
}

.status-badge {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  min-width: 56px;
  height: 24px;
  padding: 0 8px;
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
.device-name-link {
  cursor: pointer;
  text-decoration: none;
  transition: color 0.2s ease;
}
.device-name-link:hover {
  color: var(--color-primary);
  text-decoration: underline;
  text-underline-offset: 2px;
}
.device-name-link--unbound {
  color: #ff9500;
}

.dept-name-link,

.dept-name-link:hover,

::v-deep .is-empty-table {
  .el-table__body-wrapper {
    overflow-x: hidden;
  }

  .el-table__empty-block {
    width: 100% !important;
  }
}
</style>

<style lang="scss">
.device-hover-popover {
  --hover-popover-bg: rgba(255, 255, 255, 0.42);
  --hover-popover-border: rgba(255, 255, 255, 0.82);
  --hover-popover-text: #1d1d1f;
  --hover-popover-text-secondary: #8e8e93;
  --hover-popover-divider: rgba(60, 60, 67, 0.1);
  --hover-popover-copy-bg: rgba(120, 120, 128, 0.08);
  --hover-popover-copy-hover-bg: rgba(2, 103, 212, 0.12);
  --hover-popover-copy-color: #6e6e73;
  --hover-popover-copy-hover-color: var(--color-primary, #0267d4);
  --hover-popover-shadow: 0 14px 34px rgba(31, 35, 48, 0.16), 0 3px 10px rgba(31, 35, 48, 0.08);

  padding: 0;
  border: 1px solid var(--hover-popover-border);
  border-radius: 12px;
  background:
    linear-gradient(145deg, rgba(255, 255, 255, 0.52), rgba(255, 255, 255, 0.34)),
    var(--hover-popover-bg);
  box-shadow:
    var(--hover-popover-shadow),
    inset 0 1px 0 rgba(255, 255, 255, 0.75);
  backdrop-filter: blur(36px) saturate(200%);
  -webkit-backdrop-filter: blur(36px) saturate(200%);
  color: var(--hover-popover-text);
}

.device-dept-popover.el-popover {
  width: auto !important;
  min-width: 0 !important;
  max-width: min(420px, calc(100vw - 32px));
}

.device-dept-popover .hover-info-popover,
.device-dept-popover .hover-info-popover__content {
  width: auto;
}

.device-dept-popover .hover-info-popover--dept {
  display: inline-flex;
}

html[theme^='dark'] .device-hover-popover {
  --hover-popover-bg: rgba(44, 44, 46, 0.55);
  --hover-popover-border: rgba(255, 255, 255, 0.14);
  --hover-popover-text: #f5f5f7;
  --hover-popover-text-secondary: #aeaeb2;
  --hover-popover-divider: rgba(255, 255, 255, 0.1);
  --hover-popover-copy-bg: rgba(255, 255, 255, 0.06);
  --hover-popover-copy-hover-bg: rgba(83, 168, 255, 0.18);
  --hover-popover-copy-color: #aeaeb2;
  --hover-popover-copy-hover-color: #53a8ff;
  --hover-popover-shadow: 0 16px 36px rgba(0, 0, 0, 0.38), 0 3px 10px rgba(0, 0, 0, 0.22);
  background:
    linear-gradient(145deg, rgba(72, 72, 74, 0.62), rgba(44, 44, 46, 0.48)),
    var(--hover-popover-bg);
  box-shadow:
    var(--hover-popover-shadow),
    inset 0 1px 0 rgba(255, 255, 255, 0.08);
}

.hover-info-popover {
  display: flex;
  align-items: stretch;
}

.hover-info-popover--dept .hover-info-popover__content {
  flex: 0 0 auto;
  padding: 8px 14px;
}

.hover-info-popover__content {
  flex: 1;
  min-width: 0;
  padding: 10px 12px;
}

.hover-info-popover__item {
  display: flex;
  align-items: flex-start;
  gap: 10px;
  font-size: 13px;
  line-height: 1.5;
}

.hover-info-popover__item + .hover-info-popover__item {
  margin-top: 8px;
  padding-top: 8px;
  border-top: 1px solid var(--hover-popover-divider);
}

.hover-info-popover__label {
  flex: 0 0 64px;
  color: var(--hover-popover-text-secondary);
}

.hover-info-popover__value {
  flex: 1;
  min-width: 0;
  color: var(--hover-popover-text);
  word-break: break-all;
}

.dept-breadcrumb {
  display: inline-flex;
  flex-wrap: nowrap;
  align-items: center;
  gap: 0;
  font-size: 13px;
  line-height: 1.5;
  white-space: nowrap;
}

.dept-breadcrumb__segment {
  display: inline-flex;
  align-items: center;
}

.dept-breadcrumb .el-breadcrumb__separator {
  margin: 0 6px;
  color: var(--hover-popover-text-secondary);
  font-size: 12px;
  font-weight: 400;
}

.dept-breadcrumb__item {
  color: var(--hover-popover-text);
  white-space: nowrap;
}

.dept-breadcrumb__segment:last-child .dept-breadcrumb__item {
  font-weight: 600;
}

.hover-info-popover__copy {
  flex-shrink: 0;
  display: flex;
  align-items: center;
  justify-content: center;
  width: 42px;
  margin: 0;
  padding: 0;
  border: none;
  border-left: 1px solid var(--hover-popover-divider);
  border-radius: 0 12px 12px 0;
  background: var(--hover-popover-copy-bg);
  color: var(--hover-popover-copy-color);
  cursor: pointer;
  transition: background-color 0.18s ease, color 0.18s ease;
}

.hover-info-popover__copy:hover {
  background: var(--hover-popover-copy-hover-bg);
  color: var(--hover-popover-copy-hover-color);
}

.hover-info-popover__copy i {
  font-size: 16px;
}
</style>
