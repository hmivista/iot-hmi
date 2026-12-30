<template>
  <div class="var-template-picker">
    <div v-if="showTrigger" class="var-tpl-picker-field">
      <el-button
        type="primary"
        plain
        size="small"
        class="var-tpl-pick-btn"
        @click="openPicker"
      >{{ $t('device.templatePicker.selectTemplate') }}</el-button>
      <div v-if="selectedVarTplName" class="var-tpl-selection">
        <span class="var-tpl-selected-name" :title="selectedVarTplName">{{ selectedVarTplName }}</span>
        <el-button
          v-if="value"
          type="text"
          size="small"
          class="var-tpl-clear-btn"
          @click="handleClear"
        >{{ $t('device.templatePicker.clear') }}</el-button>
      </div>
    </div>

    <el-dialog
      :title="$t('device.templatePicker.selectTemplate')"
      :visible.sync="dialogVisible"
      :width="dialogWidth"
      append-to-body
      :close-on-click-modal="false"
      class="var-template-picker-dialog"
      @close="handleDialogClose"
    >
      <div class="picker-mode-switch">
        <button
          type="button"
          :class="['mode-btn', pickerMode === 'new' ? 'mode-btn--active' : '', !canCreateTemplate ? 'mode-btn--disabled' : '']"
          @click="switchMode('new')"
        >{{ $t('device.templatePicker.createTemplate') }}</button>
        <button
          type="button"
          :class="['mode-btn', pickerMode === 'existing' ? 'mode-btn--active' : '']"
          @click="switchMode('existing')"
        >{{ $t('device.templatePicker.existingTemplate') }}</button>
      </div>

      <div v-if="pickerMode === 'existing'" v-loading="listLoading" class="picker-body">
        <div class="picker-panel picker-panel--list">
          <div v-if="!templateList.length" class="panel-empty">{{ $t('device.templatePicker.emptyTemplate') }}</div>
          <template v-else>
            <el-radio-group v-model="selectedVarTplId" class="template-radio-group" @change="handleTemplateChange">
              <div
                v-for="item in templateList"
                :key="item.varTplId"
                class="template-list-item"
                :class="{ 'template-list-item--active': String(selectedVarTplId) === String(item.varTplId) }"
              >
                <el-tooltip
                  class="template-name-tooltip"
                  effect="dark"
                  placement="top"
                  :open-delay="200"
                  :disabled="!isTemplateNameOverflow(item.varTplId)"
                  :content="item.varTplName"
                >
                  <div
                    class="template-radio-wrap"
                    @mouseenter="checkTemplateNameOverflow($event, item.varTplId)"
                  >
                    <el-radio :label="item.varTplId" class="template-radio-item">
                      <span class="template-radio-label">{{ item.varTplName }}</span>
                    </el-radio>
                  </div>
                </el-tooltip>
                <span
                  class="template-item-config"
                  :class="{ 'template-item-config--disabled': !canConfigureTemplate }"
                  :title="$t('device.templatePicker.configureTemplate')"
                  @click.stop="handleOpenTemplateConfig(item.varTplId)"
                >{{ $t('device.templatePicker.configure') }}</span>
              </div>
            </el-radio-group>
          </template>
        </div>
        <div class="picker-panel picker-panel--detail" v-loading="varItemLoading">
          <div class="detail-header">
            <span>{{ $t('device.templatePicker.variableCount', { count: varItemTotal }) }}</span>
          </div>
          <el-table :data="varItemList" height="280" size="small" :empty-text="$t('device.templatePicker.emptyVariable')">
            <el-table-column :label="$t('device.templatePicker.index')" type="index" width="60" :index="varItemIndexMethod" />
            <el-table-column :label="$t('device.templatePicker.variableName')" prop="varName" min-width="120" show-overflow-tooltip />
            <el-table-column :label="$t('device.templatePicker.identifier')" prop="dataIdentifier" min-width="120" show-overflow-tooltip />
            <el-table-column :label="$t('device.templatePicker.variableType')" min-width="100">
              <template slot-scope="scope">{{ varTypeLabel(scope.row.varType) }}</template>
            </el-table-column>
            <el-table-column :label="$t('device.templatePicker.dataFormat')" min-width="100">
              <template slot-scope="scope">{{ dataFormatLabel(scope.row) }}</template>
            </el-table-column>
            <el-table-column :label="$t('device.templatePicker.readWrite')" min-width="90">
              <template slot-scope="scope">{{ rwModeLabel(scope.row) }}</template>
            </el-table-column>
            <el-table-column :label="$t('device.templatePicker.storageMode')" min-width="120">
              <template slot-scope="scope">{{ storageLabel(scope.row) }}</template>
            </el-table-column>
          </el-table>
          <pagination
            v-show="varItemTotal > 0"
            :total="varItemTotal"
            :page.sync="varItemQuery.pageNum"
            :limit.sync="varItemQuery.pageSize"
            @pagination="handleVarItemPagination"
          />
        </div>
      </div>

      <div v-else class="picker-new-form">
        <el-form ref="newForm" :model="newTemplateForm" :rules="newTemplateRules" label-width="auto" size="small">
          <el-form-item :label="$t('device.templatePicker.templateName')" prop="varTplName">
            <el-input v-model="newTemplateForm.varTplName" :placeholder="$t('device.templatePicker.templateNamePlaceholder')" maxlength="100" />
          </el-form-item>
          <el-form-item :label="$t('device.templatePicker.dept')">
            <el-input :value="deptLabel" disabled />
          </el-form-item>
        </el-form>
      </div>

      <div slot="footer" class="dialog-footer">
        <el-button @click="dialogVisible = false">{{ $t('device.templatePicker.cancel') }}</el-button>
        <el-button
          v-if="showConfirmButton"
          type="primary"
          :loading="confirmLoading"
          @click="handleConfirm"
        >{{ $t('device.templatePicker.confirm') }}</el-button>
      </div>
    </el-dialog>
  </div>
</template>

<script>
import { listVarTemplate, addVarTemplate, getVarTemplate } from '@/api/iot/varTemplate'
import { listVarTplItem } from '@/api/iot/varTplItem'

const VAR_TYPE_OPTIONS = [
  { value: 'DIRECT', key: 'direct' },
  { value: 'CALC', key: 'calculated' },
  { value: 'INPUT', key: 'input' }
]

export default {
  name: 'VarTemplatePicker',
  props: {
    value: {
      type: [Number, String],
      default: null
    },
    deptId: {
      type: [Number, String],
      default: null
    },
    deptLabel: {
      type: String,
      default: ''
    },
    showTrigger: {
      type: Boolean,
      default: true
    },
    /** When true, confirming an existing template requires iot:device:edit */
    checkBindPermi: {
      type: Boolean,
      default: true
    }
  },
  data() {
    return {
      dialogVisible: false,
      templateNameOverflowMap: {},
      pickerMode: 'existing',
      listLoading: false,
      varItemLoading: false,
      confirmLoading: false,
      templateList: [],
      selectedVarTplId: null,
      selectedVarTplName: '',
      varItemList: [],
      varItemTotal: 0,
      varItemQuery: {
        pageNum: 1,
        pageSize: 10
      },
      newTemplateForm: {
        varTplName: ''
      }
    }
  },
  computed: {
    canCreateTemplate() {
      return this.checkPermi(['iot:vartpl:add'])
    },
    canConfigureTemplate() {
      return this.checkPermi(['vartpl:variable:list'])
    },
    canBindTemplate() {
      return !this.checkBindPermi || this.checkPermi(['iot:device:edit'])
    },
    showConfirmButton() {
      if (this.pickerMode === 'new') {
        return this.canCreateTemplate
      }
      return this.canBindTemplate
    },
    newTemplateRules() {
      return {
        varTplName: [{ required: true, message: this.$t('device.templatePicker.nameRequired'), trigger: 'blur' }]
      }
    },
    dialogWidth() {
      return this.pickerMode === 'new' ? '520px' : '1080px'
    }
  },
  watch: {
    value: {
      immediate: true,
      handler(val) {
        this.syncSelectedName(val)
      }
    },
    deptId(newVal, oldVal) {
      if (oldVal != null && String(newVal) !== String(oldVal)) {
        this.handleClear(false)
      }
    }
  },
  methods: {
    openPicker() {
      if (!this.deptId) {
        this.$message.warning(this.$t('device.templatePicker.selectDeptFirst'))
        return
      }
      this.initPicker()
      this.dialogVisible = true
    },
    initPicker() {
      this.pickerMode = 'existing'
      this.selectedVarTplId = this.value || null
      this.newTemplateForm.varTplName = ''
      this.varItemList = []
      this.varItemTotal = 0
      this.varItemQuery.pageNum = 1
      this.loadTemplateList()
    },
    switchMode(mode) {
      if (mode === 'new' && !this.canCreateTemplate) {
        this.$message.warning(this.$t('common.message.noPermissionTip'))
        return
      }
      this.pickerMode = mode
    },
    loadTemplateList() {
      if (!this.deptId) {
        this.templateList = []
        return
      }
      this.listLoading = true
      listVarTemplate({ pageNum: 1, pageSize: 999, deptId: this.deptId }).then(response => {
        this.templateList = response.rows || []
        if (this.selectedVarTplId && !this.templateList.some(item => item.varTplId === this.selectedVarTplId)) {
          this.selectedVarTplId = null
          this.varItemList = []
        }
        if (this.selectedVarTplId) {
          this.loadVarItems(this.selectedVarTplId)
        } else if (this.templateList.length) {
          this.selectedVarTplId = this.templateList[0].varTplId
          this.loadVarItems(this.selectedVarTplId)
        }
      }).finally(() => {
        this.listLoading = false
      })
    },
    handleTemplateChange(varTplId) {
      this.varItemQuery.pageNum = 1
      this.loadVarItems(varTplId)
    },
    checkTemplateNameOverflow(event, varTplId) {
      const label = event.currentTarget && event.currentTarget.querySelector('.template-radio-label')
      const overflow = !!(label && label.scrollWidth > label.clientWidth)
      if (this.templateNameOverflowMap[varTplId] !== overflow) {
        this.$set(this.templateNameOverflowMap, varTplId, overflow)
      }
    },
    isTemplateNameOverflow(varTplId) {
      return Boolean(this.templateNameOverflowMap[varTplId])
    },
    handleOpenTemplateConfig(varTplId) {
      if (!this.canConfigureTemplate) {
        this.$message.warning(this.$t('common.message.noPermissionTip'))
        return
      }
      if (varTplId == null || varTplId === '') {
        this.$message.warning(this.$t('device.templatePicker.templateInfoMissing'))
        return
      }
      this.dialogVisible = false
      this.$router.push('/device/ViewVariableTemplateItems/' + varTplId)
    },
    handleVarItemPagination() {
      this.loadVarItems(this.selectedVarTplId)
    },
    loadVarItems(varTplId) {
      if (!varTplId) {
        this.varItemList = []
        this.varItemTotal = 0
        return
      }
      this.varItemLoading = true
      listVarTplItem({
        pageNum: this.varItemQuery.pageNum,
        pageSize: this.varItemQuery.pageSize,
        varTplId: varTplId
      }).then(response => {
        this.varItemList = response.rows || []
        this.varItemTotal = response.total || 0
      }).finally(() => {
        this.varItemLoading = false
      })
    },
    varItemIndexMethod(index) {
      return (this.varItemQuery.pageNum - 1) * this.varItemQuery.pageSize + index + 1
    },
    syncSelectedName(varTplId) {
      if (!varTplId) {
        this.selectedVarTplName = ''
        return
      }
      getVarTemplate(varTplId).then(response => {
        const data = response.data || {}
        if (String(data.varTplId) === String(varTplId)) {
          this.selectedVarTplName = data.varTplName || ''
        }
      }).catch(() => {})
    },
    varTypeLabel(value) {
      const item = VAR_TYPE_OPTIONS.find(option => option.value === value)
      return item ? this.$t(`device.templatePicker.${item.key}`) : (value || '-')
    },
    dataFormatLabel(row) {
      if (row.varType === 'INPUT') {
        return row.inputDataType === 'TEXT' ? this.$t('device.templatePicker.text') : this.$t('device.templatePicker.number')
      }
      if (row.varType === 'CALC') {
        return this.$t('device.templatePicker.number')
      }
      const dataType = row.dataType || (row.dataFormat === 'STRING' ? 'TEXT' : row.dataFormat === 'BOOL' ? 'SWITCH' : 'NUMBER')
      const key = { NUMBER: 'number', TEXT: 'text', SWITCH: 'switch', ENUM: 'enum' }[dataType]
      return key ? this.$t(`device.templatePicker.${key}`) : '-'
    },
    rwModeLabel(row) {
      if (row.varType !== 'DIRECT') return '-'
      if (row.rwMode === 'WO') return this.$t('device.templatePicker.writeOnly')
      return row.rwMode === 'RW' ? this.$t('device.templatePicker.writable') : this.$t('device.templatePicker.readonly')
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
    handleConfirm() {
      if (this.pickerMode === 'new') {
        if (!this.canCreateTemplate) {
          return
        }
        this.confirmCreate()
        return
      }
      if (!this.canBindTemplate) {
        return
      }
      if (!this.selectedVarTplId) {
        this.$message.warning(this.$t('device.templatePicker.selectOne'))
        return
      }
      const selected = this.templateList.find(item => item.varTplId === this.selectedVarTplId)
      this.applySelection(this.selectedVarTplId, selected ? selected.varTplName : '')
      this.dialogVisible = false
    },
    confirmCreate() {
      if (!this.canCreateTemplate) {
        return
      }
      this.$refs.newForm.validate(valid => {
        if (!valid) {
          return
        }
        const varTplName = this.newTemplateForm.varTplName
        this.confirmLoading = true
        addVarTemplate({
          varTplName: varTplName,
          deptId: this.deptId
        }).then(() => {
          return listVarTemplate({ pageNum: 1, pageSize: 999, deptId: this.deptId })
        }).then(response => {
          const rows = response.rows || []
          const created = rows.find(item => item.varTplName === varTplName)
          if (!created || !created.varTplId) {
            this.$message.error(this.$t('device.templatePicker.createFetchFailed'))
            return
          }
          this.pickerMode = 'existing'
          this.newTemplateForm.varTplName = ''
          this.templateList = rows
          this.selectedVarTplId = created.varTplId
          this.loadVarItems(created.varTplId)
          this.$message.success(this.$t('device.templatePicker.createSuccess'))
        }).finally(() => {
          this.confirmLoading = false
        })
      })
    },
    applySelection(varTplId, varTplName) {
      this.selectedVarTplName = varTplName || ''
      this.$emit('input', varTplId)
      this.$emit('change', {
        varTplId: varTplId,
        varTplName: varTplName || ''
      })
    },
    handleClear(emitChange = true) {
      this.selectedVarTplName = ''
      if (emitChange) {
        this.$emit('input', null)
        this.$emit('change', {
          varTplId: null,
          varTplName: ''
        })
      }
    },
    handleDialogClose() {
      this.pickerMode = 'existing'
      this.$emit('close')
    }
  }
}
</script>

<style scoped>
.var-template-picker {
  width: 100%;
  max-width: 360px;
}

.var-tpl-picker-field {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 12px;
  min-height: 32px;
}

.var-tpl-pick-btn {
  flex-shrink: 0;
  height: 32px;
  padding: 0 15px;
}

.var-tpl-selection {
  display: flex;
  align-items: center;
  flex: 1;
  min-width: 0;
  max-width: 100%;
  height: 32px;
  padding: 0 4px 0 12px;
  background: #f5f7fa;
  border: 1px solid #e4e7ed;
  border-radius: 4px;
}

.var-tpl-selected-name {
  flex: 1;
  min-width: 0;
  color: #606266;
  font-size: 13px;
  line-height: 30px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.var-tpl-clear-btn {
  flex-shrink: 0;
  padding: 0 8px;
  margin-left: 4px;
  color: #909399;
  font-size: 12px;
}

.var-tpl-clear-btn:hover {
  color: var(--color-primary);
}

.picker-mode-switch {
  display: inline-flex;
  margin-bottom: 16px;
  border: 1px solid #dcdfe6;
  border-radius: 4px;
  overflow: hidden;
}

.mode-btn {
  min-width: 96px;
  height: 32px;
  padding: 0 16px;
  border: none;
  background: #fff;
  color: #606266;
  font-size: 13px;
  cursor: pointer;
  outline: none;
}

.mode-btn + .mode-btn {
  border-left: 1px solid #dcdfe6;
}

.mode-btn--active {
  background: var(--color-primary);
  color: #fff;
}

.mode-btn--disabled {
  color: #c0c4cc;
  background: #f5f7fa;
  cursor: not-allowed;
}

.picker-body {
  display: flex;
  gap: 0;
  min-height: 360px;
  border: 1px solid #ebeef5;
  border-radius: 4px;
  overflow: hidden;
}

.picker-panel {
  flex: 1;
  min-width: 0;
}

.picker-panel--list {
  flex: 0 0 240px;
  display: flex;
  flex-direction: column;
  border-right: 1px solid #ebeef5;
  background: #fafafa;
  overflow: hidden;
}

.picker-panel--detail {
  display: flex;
  flex-direction: column;
  background: #fff;
}

.template-radio-group {
  display: block;
  flex: 1;
  width: 100%;
  padding: 8px 0;
  overflow-y: auto;
}

.template-list-item {
  display: flex;
  align-items: center;
  gap: 4px;
  padding-right: 8px;
}

.template-list-item:hover,
.template-list-item--active {
  background: var(--color-primary-light-9);
}

.template-name-tooltip {
  flex: 1;
  min-width: 0;
  display: block !important;
  overflow: hidden;
}

.template-radio-wrap {
  width: 100%;
  min-width: 0;
  overflow: hidden;
}

.template-radio-item {
  width: 100%;
  display: flex;
  align-items: center;
  margin: 0;
  padding: 10px 8px 10px 16px;
  line-height: 1.4;
  overflow: hidden;
}

.template-item-config {
  flex-shrink: 0;
  color: var(--color-primary);
  font-size: 12px;
  line-height: 1.4;
  cursor: pointer;
  white-space: nowrap;
}

.template-item-config:hover {
  text-decoration: underline;
}

.template-item-config--disabled {
  color: #c0c4cc;
  cursor: not-allowed;
}

.template-item-config--disabled:hover {
  text-decoration: none;
}

.template-radio-item ::v-deep .el-radio__input {
  flex-shrink: 0;
}

.template-radio-item ::v-deep .el-radio__label {
  flex: 1;
  min-width: 0;
  padding-left: 8px;
  overflow: hidden;
}

.template-radio-label {
  display: block;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.panel-empty {
  padding: 40px 16px;
  color: #909399;
  font-size: 13px;
  text-align: center;
}

.detail-header {
  padding: 12px 16px;
  border-bottom: 1px solid #ebeef5;
  font-size: 13px;
  color: #303133;
  font-weight: 500;
}

.picker-panel--detail ::v-deep .el-table {
  flex: 1;
}

.picker-panel--detail ::v-deep .pagination-container {
  padding: 0px 0px 10px;
}

.picker-new-form {
  min-height: 200px;
  padding: 8px 12px 0;
}

.var-template-picker-dialog ::v-deep .el-dialog__body {
  padding-top: 16px;
}
</style>
