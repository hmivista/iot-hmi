<template>
  <div class="app-container var-tpl-form-page">
    <div class="page-header">
      <back-button embedded />
      <span class="header-divider" />
      <h2 class="page-title">{{ $t('varTemplate.config.pageTitle') }}</h2>
    </div>

    <section class="template-info-section">
      <el-alert
        v-if="isDeviceBound"
        class="template-info-tip"
        type="warning"
        :closable="false"
        show-icon
        :title="$t('varTemplate.config.boundDeptAlert')"
      />
      <el-form ref="templateForm" :model="templateForm" :rules="templateRules" label-width="auto" size="small" class="template-info-form">
        <el-form-item :label="$t('varTemplate.form.labelTemplateName')" prop="varTplName">
          <el-input v-model="templateForm.varTplName" class="template-field" :placeholder="$t('varTemplate.form.placeholderTemplateName')" maxlength="100" />
        </el-form-item>
        <el-form-item :label="$t('varTemplate.form.labelDept')" prop="deptId">
          <div class="dept-field-wrap" :class="{ 'dept-field-wrap--locked': isDeviceBound }" @click="handleDeptFieldClick">
            <el-cascader
              v-model="templateForm.deptId"
              :options="deptOptions"
              :props="deptCascaderProps"
              class="template-field"
              :placeholder="$t('varTemplate.form.placeholderDept')"
              :clearable="!isDeviceBound"
              filterable
              :disabled="isDeviceBound"
            />
          </div>
        </el-form-item>
      </el-form>
    </section>

    <div class="group-section" :class="{ 'is-enabled': groupEnabled, 'has-group-form': showGroupNameForm }">
      <div class="group-section__header">
        <div v-if="groupEnabled" class="group-section__tabs">
          <div
            class="group-tab"
            :class="{ 'is-active': activeGroupId == null }"
            @click="handleSelectGroup(null)"
          >{{ $t('varTemplate.config.allVariables') }}</div>
          <div
            v-for="group in groupList"
            :key="group.varGroupId"
            class="group-tab"
            :class="{ 'is-active': activeGroupId != null && String(activeGroupId) === String(group.varGroupId) }"
            @click="handleSelectGroup(group)"
          >
            <span class="group-tab__name">{{ group.groupName }}</span>
            <i
              v-if="canEditGroup && groupList.length > 1 && !sortEditing"
              class="el-icon-close group-tab__close"
              @click.stop="handleDeleteGroup(group)"
            />
          </div>
          <el-button
            v-if="canEditGroup"
            type="text"
            class="group-section__add"
            :disabled="sortEditing"
            @click="handleAddGroup"
          >{{ $t('varTemplate.config.addGroup') }}</el-button>
        </div>
        <div class="group-mode-switch" v-hasPermi="['vartpl:variable:edit']">
          <el-tooltip :content="$t('varTemplate.config.groupModeTip')" placement="top">
            <i class="el-icon-question group-mode-switch__help" />
          </el-tooltip>
          <span class="group-mode-switch__label">{{ $t('varTemplate.config.groupMode') }}</span>
          <el-switch
            v-model="groupEnabled"
            :disabled="sortEditing || groupModeLoading"
            @change="handleGroupModeChange"
          />
        </div>
      </div>
      <el-form
        v-if="showGroupNameForm"
        size="small"
        label-width="auto"
        class="group-section__form"
        @submit.native.prevent
      >
        <el-form-item :label="$t('varTemplate.config.groupName')" required>
          <div class="group-name-row">
            <el-input
              v-model="activeGroupName"
              class="group-name-field"
              maxlength="100"
              :disabled="sortEditing || groupNameSaving"
              :placeholder="$t('varTemplate.config.groupNamePlaceholder')"
              @keyup.enter.native="handleGroupNameSave"
            />
            <el-button
              type="primary"
              size="small"
              :loading="groupNameSaving"
              :disabled="sortEditing || !canSaveGroupName"
              @click="handleGroupNameSave"
            >{{ $t('common.action.save') }}</el-button>
          </div>
        </el-form-item>
      </el-form>
    </div>

    <div class="toolbar-section">
      <div class="toolbar-left">
        <el-button type="primary" size="mini" icon="el-icon-plus" :disabled="sortEditing" @click="handleAdd" v-hasPermi="['vartpl:variable:add']">{{ $t('varTemplate.config.addVariable') }}</el-button>
        <el-button size="mini" icon="el-icon-delete" :disabled="sortEditing || !selectedRows.length" @click="handleBatchDelete" v-hasPermi="['vartpl:variable:remove']">{{ $t('varTemplate.config.batchDelete') }}</el-button>
        <el-dropdown
          v-if="groupEnabled"
          trigger="click"
          class="move-group-dropdown"
          :disabled="sortEditing || !canEditGroup || !selectedRows.length || groupList.length < 2"
          @command="handleMoveToGroup"
          v-hasPermi="['vartpl:variable:edit']"
        >
          <el-button size="mini" icon="el-icon-rank" :disabled="sortEditing || !canEditGroup || !selectedRows.length || groupList.length < 2">
            {{ $t('varTemplate.config.moveToGroup') }}<i class="el-icon-arrow-down el-icon--right" />
          </el-button>
          <el-dropdown-menu slot="dropdown">
            <el-dropdown-item
              v-for="group in groupList"
              :key="group.varGroupId"
              :command="group.varGroupId"
            >{{ group.groupName }}</el-dropdown-item>
          </el-dropdown-menu>
        </el-dropdown>
        <el-button size="mini" icon="el-icon-upload2" :disabled="sortEditing" @click="handleImport">{{ $t('varTemplate.config.importVariable') }}</el-button>
        <el-button size="mini" icon="el-icon-download" :disabled="sortEditing" @click="handleExport">{{ $t('varTemplate.config.exportVariable') }}</el-button>
        <el-button
          size="mini"
          :icon="sortEditing ? 'el-icon-check' : 'el-icon-sort'"
          @click="handleSortAction"
          v-hasPermi="['vartpl:variable:edit']"
        >{{ sortEditing ? $t('varTemplate.search.saveSort') : $t('varTemplate.search.sort') }}</el-button>
        <!-- <el-button size="mini" class="ai-btn" icon="el-icon-magic-stick" :disabled="sortEditing" @click="handleAiGenerate">{{ $t('varTemplate.config.aiGenerate') }}</el-button> -->
      </div>
      <div class="toolbar-right">
        <el-select v-model="queryParams.varType" :placeholder="$t('varTemplate.config.allVariables')" clearable size="mini" :disabled="sortEditing" style="width: 120px">
          <el-option :label="$t('varTemplate.config.allVariables')" :value="null" />
          <el-option v-for="item in varTypeOptions" :key="item.value" :label="item.label" :value="item.value" />
        </el-select>
        <el-input v-model="queryParams.varName" :placeholder="$t('device.variable.placeholderVarName')" clearable size="mini" :disabled="sortEditing" class="toolbar-field" @keyup.enter.native="handleQuery" />
        <el-input v-model="queryParams.dataIdentifier" :placeholder="$t('device.variable.placeholderIdentifier')" clearable size="mini" :disabled="sortEditing" class="toolbar-field toolbar-field--identifier" @keyup.enter.native="handleQuery" />
        <el-button type="primary" size="mini" icon="el-icon-search" :disabled="sortEditing" @click="handleQuery">{{ $t('common.action.query') }}</el-button>
      </div>
    </div>

    <el-table ref="itemTable" v-loading="loading" :data="itemList" highlight-current-row @selection-change="handleSelectionChange">
      <el-table-column v-if="!sortEditing" type="selection" width="48" />
      <el-table-column v-else width="48" />
      <el-table-column :label="$t('device.templatePicker.index')" type="index" width="80" :index="indexMethod" />
      <el-table-column :label="$t('device.templatePicker.variableName')" prop="varName" min-width="150" show-overflow-tooltip />
      <el-table-column :label="$t('device.templatePicker.identifier')" prop="dataIdentifier" min-width="150" show-overflow-tooltip />
      <el-table-column :label="$t('device.templatePicker.variableType')" prop="varType" min-width="120">
        <template slot-scope="scope">{{ varTypeLabel(scope.row.varType) }}</template>
      </el-table-column>
      <el-table-column :label="$t('device.templatePicker.dataFormat')" min-width="120" show-overflow-tooltip>
        <template slot-scope="scope">{{ dataFormatLabel(scope.row) }}</template>
      </el-table-column>
      <el-table-column :label="$t('device.templatePicker.readWrite')" prop="rwMode" min-width="120">
        <template slot-scope="scope">{{ rwModeLabel(scope.row.rwMode) }}</template>
      </el-table-column>
      <el-table-column :label="$t('device.templatePicker.storageMode')" min-width="120">
        <template slot-scope="scope">{{ storageLabel(scope.row) }}</template>
      </el-table-column>
      <!-- 备注：库里存的是 remark 字段，内容被包了一层 {"_v":1,"userRemark":"..."}，
           所以必须用 remarkLabel() 解析后再显示，不能直接绑定 row.remark，
           否则列表里会露出 JSON 原文。 -->
      <el-table-column :label="$t('varTemplate.form.labelRemark')" min-width="160" show-overflow-tooltip>
        <template slot-scope="scope">{{ remarkLabel(scope.row) }}</template>
      </el-table-column>
      <el-table-column label-class-name="scada-action-column" header-align="left"
 v-if="sortEditing || checkPermi(['vartpl:variable:edit', 'vartpl:variable:remove'])"
 :label="sortEditing ? $t('varTemplate.search.sort') : $t('common.prop.action')"
 align="left"
 class-name="scada-action-column"
 :width="$i18n.locale === 'en' ? 132 : 124" fixed="right"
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
              @change="handleSortValueChange"
            />
            <template v-else>
              <el-button size="mini" type="text" icon="el-icon-edit" @click="handleUpdate(scope.row)" v-hasPermi="['vartpl:variable:edit']">{{ $t('common.action.edit') }}</el-button>
              <!-- <el-button size="mini" type="text" icon="el-icon-plus" @click="handleAlarmAdd(scope.row)">{{ $t('varTemplate.config.addAlarmRule') }}</el-button> -->
              <!-- <el-button size="mini" type="text" icon="el-icon-view" @click="handleAlarmView(scope.row)">{{ $t('varTemplate.config.viewAlarmRule') }}</el-button> -->
              <el-button size="mini" type="text" icon="el-icon-delete" @click="handleDelete(scope.row)" v-hasPermi="['vartpl:variable:remove']">{{ $t('common.action.delete') }}</el-button>
            </template>
          </div>
        </template>
      </el-table-column>
    </el-table>

    <pagination v-show="total > 0 && !sortEditing" :total="total" :page.sync="queryParams.pageNum" :limit.sync="queryParams.pageSize" @pagination="getList" />

    <form-footer>
      <el-button type="primary" size="small" :loading="templateSaving" @click="handleFinish">{{ $t('varTemplate.config.finish') }}</el-button>
    </form-footer>

    <el-dialog :title="title" :visible.sync="open" :width="form.varType === 'CALC' ? '760px' : '640px'" append-to-body destroy-on-close :close-on-click-modal="false" class="var-item-dialog" @closed="handleDialogClosed">
      <el-form ref="form" :model="form" :rules="rules" label-width="auto" size="small" class="var-item-form">
        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item :label="$t('device.templatePicker.variableName')" prop="varName">
              <el-input v-model="form.varName" :placeholder="$t('device.variable.placeholderVarName')" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item :label="$t('varTemplate.config.labelVarUnit')">
              <el-input v-model="form.varUnit" :placeholder="$t('varTemplate.config.placeholderVarUnit')" />
            </el-form-item>
          </el-col>
          <el-col v-if="groupEnabled" :span="24">
            <el-form-item :label="$t('varTemplate.config.labelBelongGroup')" prop="varGroupId">
              <el-select v-model="form.varGroupId" style="width: 100%" :placeholder="$t('varTemplate.config.belongGroupRequired')">
                <el-option
                  v-for="group in groupList"
                  :key="group.varGroupId"
                  :label="group.groupName"
                  :value="group.varGroupId"
                />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item prop="dataIdentifier">
              <span slot="label">
                {{ $t('device.templatePicker.identifier') }}
                <el-tooltip :content="$t('varTemplate.config.tooltipDataIdentifier')" placement="top">
                  <i class="el-icon-question field-help" />
                </el-tooltip>
              </span>
              <el-input v-model="form.dataIdentifier" :placeholder="$t('device.variable.placeholderIdentifier')" />
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item :label="$t('device.templatePicker.variableType')" prop="varType">
              <el-select v-model="form.varType" style="width: 100%" @change="handleVarTypeChange">
                <el-option v-for="item in varTypeOptions" :key="item.value" :label="item.label" :value="item.value" />
              </el-select>
            </el-form-item>
          </el-col>

          <template v-if="form.varType === 'DIRECT'">
            <el-col :span="24">
              <el-form-item :label="$t('varTemplate.config.labelDataType')" prop="dataType">
                <el-select v-model="form.dataType" style="width: 100%" @change="handleDataTypeChange">
                  <el-option v-for="item in directDataTypeOptions" :key="item.value" :label="item.label" :value="item.value" />
                </el-select>
              </el-form-item>
            </el-col>
            <el-col v-if="form.dataType === 'NUMBER'" :span="24">
              <el-form-item :label="$t('varTemplate.config.labelNumberFormat')" prop="numberFormat">
                <el-select v-model="form.numberFormat" style="width: 100%">
                  <el-option v-for="item in numberFormatOptions" :key="item.value" :label="item.label" :value="item.value" />
                </el-select>
              </el-form-item>
            </el-col>

            <template v-if="form.dataType === 'SWITCH'">
              <el-col :span="24">
                <el-form-item prop="switchValueMode">
                  <span slot="label">
                    {{ $t('varTemplate.config.labelSwitchValueMode') }}
                    <el-tooltip :content="$t('varTemplate.config.tooltipSwitchValueMode')" placement="top">
                      <i class="el-icon-question field-help" />
                    </el-tooltip>
                  </span>
                  <el-select v-model="form.switchValueMode" style="width: 100%">
                    <el-option label="true/false" value="BOOLEAN" />
                    <el-option label="1/0" value="NUMBER" />
                    <el-option label="ON/OFF" value="ON_OFF" />
                  </el-select>
                </el-form-item>
              </el-col>
              <el-col :span="12">
                <el-form-item :label="switchOnRawValue + $t('varTemplate.config.switchLabelSuffix')" prop="switchOnLabel">
                  <el-input v-model="form.switchOnLabel" maxlength="64" :placeholder="$t('varTemplate.config.placeholderSwitchOn')" />
                </el-form-item>
              </el-col>
              <el-col :span="12">
                <el-form-item :label="switchOffRawValue + $t('varTemplate.config.switchLabelSuffix')" prop="switchOffLabel">
                  <el-input v-model="form.switchOffLabel" maxlength="64" :placeholder="$t('varTemplate.config.placeholderSwitchOff')" />
                </el-form-item>
              </el-col>
            </template>

            <el-col v-if="form.dataType === 'ENUM'" :span="24">
              <el-form-item :label="$t('varTemplate.config.labelEnumOptions')" prop="enumOptions">
                <div class="enum-editor">
                  <div class="enum-editor__header">
                    <span>{{ $t('varTemplate.config.enumValue') }}</span>
                    <span>{{ $t('varTemplate.config.enumLabel') }}</span>
                    <span>{{ $t('common.prop.action') }}</span>
                  </div>
                  <div v-for="(option, index) in form.enumOptions" :key="index" class="enum-editor__row">
                    <el-input v-model="option.value" maxlength="32" :placeholder="$t('varTemplate.config.enumValuePlaceholder')" />
                    <el-input v-model="option.label" maxlength="64" :placeholder="$t('varTemplate.config.enumLabelPlaceholder')" />
                    <el-button type="text" class="danger-text" @click="removeEnumOption(index)">{{ $t('varTemplate.config.remove') }}</el-button>
                  </div>
                  <el-button size="small" icon="el-icon-plus" @click="addEnumOption">{{ $t('varTemplate.config.addEnumOption') }}</el-button>
                </div>
              </el-form-item>
            </el-col>

            <el-col :span="24">
              <el-form-item :label="$t('device.templatePicker.storageMode')" prop="storageMode">
                <el-radio-group v-model="form.storageMode">
                  <el-radio label="ALL">{{ $t('device.templatePicker.storeAll') }}</el-radio>
                  <el-radio label="CHANGE">{{ $t('device.templatePicker.storeChange') }}</el-radio>
                  <el-radio label="INTERVAL">{{ $t('device.templatePicker.storeInterval') }}</el-radio>
                </el-radio-group>
                <template v-if="form.storageMode === 'INTERVAL'">
                  <el-input-number v-model="form.storageIntervalSeconds" :min="1" :max="86400" size="mini" class="storage-interval" />
                  <span class="inline-unit">{{ $t('varTemplate.config.unitSeconds') }}</span>
                </template>
              </el-form-item>
            </el-col>
            <el-col :span="24">
              <el-form-item :label="$t('varTemplate.config.labelRwMode')" prop="rwMode">
                <el-radio-group v-model="form.rwMode">
                  <el-radio label="RO">{{ $t('device.templatePicker.readonly') }}</el-radio>
                  <el-radio label="RW" :disabled="form.dataType === 'ENUM'">{{ $t('device.templatePicker.writable') }}</el-radio>
                  <el-radio label="WO" :disabled="form.dataType === 'ENUM'">{{ $t('device.templatePicker.writeOnly') }}</el-radio>
                </el-radio-group>
                <div v-if="form.dataType === 'ENUM'" class="form-item-tip">枚举类型仅支持只读</div>
              </el-form-item>
            </el-col>
          </template>

          <template v-if="form.varType === 'CALC'">
            <el-col :span="24">
              <el-alert
                class="calc-tip"
                type="info"
                :closable="false"
                show-icon
                :title="$t('varTemplate.config.calcTip')"
              />
            </el-col>
            <el-col :span="24">
              <el-form-item prop="calcExpression">
                <span slot="label">
                  {{ $t('varTemplate.config.labelCalcExpression') }}
                  <el-tooltip :content="$t('varTemplate.config.tooltipCalcExpression')" placement="top">
                    <i class="el-icon-question field-help" />
                  </el-tooltip>
                </span>
                <div class="formula-box">
                  <el-input v-model="form.calcExpression" :placeholder="$t('varTemplate.config.calcExpressionPlaceholder')" />
                  <div class="formula-insert">
                    <el-select v-model="selectedCalcVarId" filterable clearable :placeholder="$t('varTemplate.config.insertVarPlaceholder')">
                      <el-option
                        v-for="item in calcVarOptions"
                        :key="item.varItemId"
                        :label="'V' + item.varItemId + ' · ' + item.varName"
                        :value="item.varItemId"
                      />
                    </el-select>
                    <el-button icon="el-icon-plus" :disabled="!selectedCalcVarId" @click="insertCalcVariable">{{ $t('varTemplate.config.insertVarNo') }}</el-button>
                  </div>
                  <div class="formula-reference-list">
                    <span v-for="item in calcVarOptions" :key="item.varItemId" class="formula-reference">
                      <b>V{{ item.varItemId }}</b>{{ item.varName }}
                    </span>
                  </div>
                </div>
              </el-form-item>
            </el-col>
            <el-col :span="24">
              <el-form-item :label="$t('varTemplate.config.labelNumberFormat')" prop="numberFormat">
                <el-select v-model="form.numberFormat" style="width: 100%">
                  <el-option v-for="item in numberFormatOptions" :key="item.value" :label="item.label" :value="item.value" />
                </el-select>
              </el-form-item>
            </el-col>
            <el-col :span="24">
              <el-form-item :label="$t('device.templatePicker.storageMode')" prop="calcStorageMode">
                <el-radio-group v-model="form.calcStorageMode">
                  <el-radio label="ALL">{{ $t('device.templatePicker.storeAll') }}</el-radio>
                  <el-radio label="CHANGE">{{ $t('device.templatePicker.storeChange') }}</el-radio>
                </el-radio-group>
              </el-form-item>
            </el-col>
          </template>

          <template v-if="form.varType === 'INPUT'">
            <el-col :span="24">
              <el-form-item :label="$t('varTemplate.config.labelDataType')" prop="inputDataType">
                <el-select v-model="form.inputDataType" style="width: 100%" @change="handleInputDataTypeChange">
                  <el-option :label="$t('varTemplate.config.inputNumber')" value="NUMBER" />
                  <el-option :label="$t('varTemplate.config.inputText')" value="TEXT" />
                </el-select>
              </el-form-item>
            </el-col>
            <el-col :span="24">
              <el-form-item :label="$t('varTemplate.config.labelDefaultValue')">
                <el-input-number v-if="form.inputDataType === 'NUMBER'" v-model="form.defaultValue" controls-position="right" style="width: 100%" />
                <el-input v-else v-model="form.defaultValue" maxlength="500" :placeholder="$t('varTemplate.config.placeholderDefaultText')" />
              </el-form-item>
            </el-col>
            <el-col :span="24">
              <el-form-item :label="$t('device.templatePicker.storageMode')">
                <el-tag type="success" size="small">{{ $t('device.templatePicker.storeAll') }}</el-tag>
              </el-form-item>
            </el-col>
          </template>
            <el-col :span="24">
              <div class="advanced-toggle" @click="showAdvanced = !showAdvanced">
                <span>{{ $t('varTemplate.config.moreOptions') }}</span>
                <i :class="showAdvanced ? 'el-icon-arrow-up' : 'el-icon-arrow-down'" />
              </div>
              <div v-show="showAdvanced" class="advanced-panel">
                <el-form-item :label="$t('varTemplate.config.labelSort')">
                  <el-input-number v-model="form.sort" :min="0" controls-position="right" style="width: 160px" />
                </el-form-item>
                <el-form-item :label="$t('varTemplate.form.labelRemark')">
                  <el-input v-model="form.userRemark" type="textarea" :rows="2" :placeholder="$t('varTemplate.form.placeholderRemark')" />
                </el-form-item>
              </div>
            </el-col>
        </el-row>
      </el-form>
      <div slot="footer" class="dialog-footer">
        <el-button @click="cancel">{{ $t('device.templatePicker.cancel') }}</el-button>
        <el-button type="primary" @click="submitForm">{{ $t('device.templatePicker.confirm') }}</el-button>
      </div>
    </el-dialog>
  </div>
</template>

<script>
import { getVarTemplate, updateVarTemplate } from '@/api/iot/varTemplate'
import { deptTreeSelect } from '@/api/system/user'
import BackButton from '@/components/BackButton'
import { listVarTplItem, getVarTplItem, addVarTplItem, updateVarTplItem, delVarTplItem, updateVarTplItemSort, moveVarTplItemGroup } from '@/api/iot/varTplItem'
import { listVarTplGroup, addVarTplGroup, updateVarTplGroup, delVarTplGroup, enableVarTplGroup, disableVarTplGroup } from '@/api/iot/varTplGroup'
import { NUMBER_FORMAT_OPTIONS, resolveDataFormat } from '@/utils/iotVarValue'

const defaultForm = () => ({
  varItemId: null,
  varTplId: null,
  varGroupId: null,
  varName: null,
  dataIdentifier: null,
  varUnit: null,
  varType: 'DIRECT',
  dataType: 'NUMBER',
  dataFormat: 'DOUBLE',
  numberFormat: 'INTEGER',
  thousandsSep: '0',
  switchValueMode: 'BOOLEAN',
  switchOnLabel: null,
  switchOffLabel: null,
  enumOptions: [{ value: '', label: '' }],
  storageMode: 'CHANGE',
  storageIntervalSeconds: 60,
  rwMode: 'RO',
  calcExpression: '',
  calcStorageMode: 'CHANGE',
  inputDataType: 'NUMBER',
  defaultValue: null,
  sort: 0,
  disable: '0',
  userRemark: null
})

function parseUserRemark(remark) {
  if (!remark) return null
  try {
    const parsed = JSON.parse(remark)
    return parsed && parsed._v === 1 ? (parsed.userRemark || null) : remark
  } catch (e) {
    return remark
  }
}

function buildRemark(form) {
  return JSON.stringify({ _v: 1, userRemark: form.userRemark || null })
}

export default {
  name: 'IotVarTemplateForm',
  components: {
    BackButton
  },
  data() {
    return {
      loading: false,
      open: false,
      showAdvanced: false,
      selectedCalcVarId: null,
      formSessionId: 0,
      title: '',
      total: 0,
      varTplId: null,
      templateInfo: {},
      templateForm: {
        varTplId: null,
        varTplName: null,
        deptId: null,
        remark: null,
        deviceBindCount: 0
      },
      deptOptions: [],
      deptCascaderProps: {
        value: 'id',
        label: 'label',
        children: 'children',
        emitPath: false,
        checkStrictly: true
      },
      originalDeptId: null,
      templateSaving: false,
      sortEditing: false,
      originalSorts: {},
      sortBackupParams: null,
      itemList: [],
      allVariableOptions: [],
      selectedRows: [],
      queryParams: {
        pageNum: 1,
        pageSize: 10,
        varTplId: null,
        varGroupId: null,
        varName: null,
        dataIdentifier: null,
        varType: null
      },
      groupEnabled: false,
      groupModeLoading: false,
      groupList: [],
      activeGroupId: null,
      activeGroupName: '',
      groupNameSaving: false,
      form: defaultForm()
    }
  },
  computed: {
    canEditGroup() {
      return this.checkPermi(['vartpl:variable:edit'])
    },
    showGroupNameForm() {
      return this.groupEnabled && this.canEditGroup && this.activeGroupId != null
    },
    canSaveGroupName() {
      if (!this.activeGroupId || this.sortEditing || this.groupNameSaving) {
        return false
      }
      const name = (this.activeGroupName || '').trim()
      if (!name) {
        return false
      }
      const current = this.groupList.find(item => item.varGroupId === this.activeGroupId)
      return !current || current.groupName !== name
    },
    templateRules() {
      return {
        varTplName: [{ required: true, message: this.$t('varTemplate.message.templateNameRequired'), trigger: 'blur' }],
        deptId: [{ required: true, message: this.$t('varTemplate.message.deptRequired'), trigger: 'change' }]
      }
    },
    rules() {
      return {
        varName: [{ required: true, message: this.$t('varTemplate.config.varNameRequired'), trigger: 'blur' }],
        varGroupId: this.groupEnabled
          ? [{ required: true, message: this.$t('varTemplate.config.belongGroupRequired'), trigger: 'change' }]
          : [],
        dataIdentifier: [
          { required: true, message: this.$t('varTemplate.config.dataIdentifierRequired'), trigger: 'blur' },
          { pattern: /^[A-Za-z][A-Za-z0-9_]{0,99}$/, message: this.$t('varTemplate.config.dataIdentifierPattern'), trigger: 'blur' }
        ],
        varType: [{ required: true, message: this.$t('varTemplate.config.varTypeRequired'), trigger: 'change' }],
        dataType: [{ required: true, message: this.$t('varTemplate.config.dataTypeRequired'), trigger: 'change' }],
        numberFormat: [{ validator: this.validateNumberFormat, trigger: 'change' }],
        switchValueMode: [{ required: true, message: this.$t('varTemplate.config.switchValueModeRequired'), trigger: 'change' }],
        switchOnLabel: [{ required: true, message: this.$t('varTemplate.config.switchOnLabelRequired'), trigger: 'blur' }],
        switchOffLabel: [{ required: true, message: this.$t('varTemplate.config.switchOffLabelRequired'), trigger: 'blur' }],
        enumOptions: [{ validator: this.validateEnumOptions, trigger: 'change' }],
        storageMode: [{ required: true, message: this.$t('varTemplate.config.storageModeRequired'), trigger: 'change' }],
        rwMode: [{ required: true, message: this.$t('varTemplate.config.rwModeRequired'), trigger: 'change' }],
        calcExpression: [{ validator: this.validateCalcExpression, trigger: 'blur' }],
        calcStorageMode: [{ required: true, message: this.$t('varTemplate.config.storageModeRequired'), trigger: 'change' }],
        inputDataType: [{ required: true, message: this.$t('varTemplate.config.dataTypeRequired'), trigger: 'change' }]
      }
    },
    varTypeOptions() {
      return [
        { value: 'DIRECT', label: this.$t('device.templatePicker.direct') },
        { value: 'CALC', label: this.$t('device.templatePicker.calculated') },
        { value: 'INPUT', label: this.$t('device.templatePicker.input') }
      ]
    },
    directDataTypeOptions() {
      return [
        { value: 'NUMBER', label: this.$t('varTemplate.config.numberType') },
        { value: 'TEXT', label: this.$t('varTemplate.config.textType') },
        { value: 'SWITCH', label: this.$t('varTemplate.config.switchType') },
        { value: 'ENUM', label: this.$t('varTemplate.config.enumType') }
      ]
    },
    /** 精度选项由 utils/iotVarValue 统一维护，避免这里和展示端各写一套取值 */
    numberFormatOptions() {
      return NUMBER_FORMAT_OPTIONS.map(item => ({
        value: item.value,
        label: this.$t(item.labelKey)
      }))
    },
    calcVarOptions() {
      return this.allVariableOptions.filter(item => item.varItemId !== this.form.varItemId)
    },
    switchOnRawValue() {
      return { BOOLEAN: 'true', NUMBER: '1', ON_OFF: 'ON' }[this.form.switchValueMode] || 'true'
    },
    switchOffRawValue() {
      return { BOOLEAN: 'false', NUMBER: '0', ON_OFF: 'OFF' }[this.form.switchValueMode] || 'false'
    },
    isDeviceBound() {
      return Number(this.templateForm.deviceBindCount) > 0
    }
  },
  created() {
    this.getDeptOptions()
    this.initPage()
  },
  watch: {
    '$route.params.varTplId'() {
      this.initPage()
    }
  },
  methods: {
    validateCalcExpression(rule, value, callback) {
      if (this.form.varType !== 'CALC') return callback()
      if (!value || !value.trim()) return callback(new Error(this.$t('varTemplate.config.calcExpressionRequired')))
      if (!/V\d+/.test(value)) return callback(new Error(this.$t('varTemplate.config.calcExpressionVarRequired')))
      if (!/^[Vv0-9+\-*/().\s]+$/.test(value)) return callback(new Error(this.$t('varTemplate.config.calcExpressionInvalid')))
      callback()
    },
    validateNumberFormat(rule, value, callback) {
      const needsPrecision = this.form.varType === 'CALC' ||
        (this.form.varType === 'DIRECT' && this.form.dataType === 'NUMBER')
      if (needsPrecision && !value) return callback(new Error(this.$t('varTemplate.config.numberFormatRequired')))
      callback()
    },
    validateEnumOptions(rule, value, callback) {
      if (this.form.varType !== 'DIRECT' || this.form.dataType !== 'ENUM') return callback()
      if (!Array.isArray(value) || !value.length) return callback(new Error(this.$t('varTemplate.config.enumOptionsRequired')))
      const values = new Set()
      for (const option of value) {
        if (!/^[A-Za-z0-9_-]{1,32}$/.test(option.value || '')) {
          return callback(new Error(this.$t('varTemplate.config.enumValueInvalid')))
        }
        if (!option.label || !option.label.trim()) return callback(new Error(this.$t('varTemplate.config.enumLabelRequired')))
        if (values.has(option.value)) return callback(new Error(this.$t('varTemplate.config.enumValueDuplicate')))
        values.add(option.value)
      }
      callback()
    },
    applySwitchDefaults() {
      this.form.switchOnLabel = this.$t('device.variable.switchOn')
      this.form.switchOffLabel = this.$t('device.variable.switchOff')
    },
    initPage() {
      this.varTplId = this.$route.params && this.$route.params.varTplId
      if (!this.varTplId) {
        this.handleBack()
        return
      }
      this.queryParams.varTplId = Number(this.varTplId)
      this.loadTemplateInfo().finally(() => {
        this.getList()
        this.loadAllVariableOptions()
      })
    },
    getDeptOptions() {
      deptTreeSelect().then(response => {
        const deptTree = JSON.parse(JSON.stringify(response.data || []))
        this.deptOptions = this.filterDisabledDept(deptTree)
      })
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
    loadTemplateInfo() {
      return getVarTemplate(this.varTplId).then(response => {
        const data = response.data || {}
        this.templateInfo = data
        this.templateForm = {
          varTplId: data.varTplId,
          varTplName: data.varTplName,
          deptId: data.deptId,
          remark: data.remark,
          deviceBindCount: data.deviceBindCount || 0
        }
        this.originalDeptId = data.deptId
        this.groupEnabled = data.groupEnabled === '1' || data.groupEnabled === 1 || data.groupEnabled === true
        if (this.groupEnabled) {
          return this.loadGroups()
        }
        this.groupList = []
        this.activeGroupId = null
        this.activeGroupName = ''
        this.queryParams.varGroupId = null
      })
    },
    loadGroups(preferGroupId) {
      if (!this.varTplId) {
        return Promise.resolve()
      }
      return listVarTplGroup({ varTplId: Number(this.varTplId) }).then(response => {
        const rows = response.rows || response.data || []
        this.groupList = rows
        if (!rows.length) {
          this.activeGroupId = null
          this.activeGroupName = ''
          this.queryParams.varGroupId = null
          return
        }
        if (preferGroupId != null) {
          const target = rows.find(item => String(item.varGroupId) === String(preferGroupId))
          if (target) {
            this.activeGroupId = target.varGroupId
            this.activeGroupName = target.groupName || ''
            this.queryParams.varGroupId = target.varGroupId
            return
          }
        }
        if (this.activeGroupId != null) {
          const current = rows.find(item => String(item.varGroupId) === String(this.activeGroupId))
          if (current) {
            this.activeGroupName = current.groupName || ''
            this.queryParams.varGroupId = current.varGroupId
            return
          }
        }
        this.activeGroupId = null
        this.activeGroupName = ''
        this.queryParams.varGroupId = null
      })
    },
    handleGroupModeChange(enabled) {
      if (!this.varTplId || this.groupModeLoading) {
        return
      }
      this.groupModeLoading = true
      const request = enabled
        ? enableVarTplGroup(this.varTplId)
        : disableVarTplGroup(this.varTplId)
      request.then(() => {
        this.$modal.msgSuccess(enabled
          ? this.$t('varTemplate.config.enableGroupSuccess')
          : this.$t('varTemplate.config.disableGroupSuccess'))
        if (enabled) {
          return this.loadGroups().then(() => {
            this.queryParams.pageNum = 1
            this.getList()
          })
        }
        this.groupList = []
        this.activeGroupId = null
        this.activeGroupName = ''
        this.queryParams.varGroupId = null
        this.queryParams.pageNum = 1
        this.getList()
      }).catch(() => {
        this.groupEnabled = !enabled
      }).finally(() => {
        this.groupModeLoading = false
      })
    },
    handleSelectGroup(groupOrId) {
      if (this.sortEditing) {
        return
      }
      const nextId = groupOrId == null
        ? null
        : (typeof groupOrId === 'object' ? groupOrId.varGroupId : groupOrId)
      const same = (this.activeGroupId == null && nextId == null)
        || (this.activeGroupId != null && nextId != null && String(this.activeGroupId) === String(nextId))
      if (same) {
        return
      }
      this.activeGroupId = nextId
      if (nextId == null) {
        this.activeGroupName = ''
        this.queryParams.varGroupId = null
      } else {
        const group = typeof groupOrId === 'object'
          ? groupOrId
          : this.groupList.find(item => String(item.varGroupId) === String(nextId))
        this.activeGroupName = group ? group.groupName || '' : ''
        this.queryParams.varGroupId = nextId
      }
      this.queryParams.pageNum = 1
      this.getList()
    },
    handleAddGroup() {
      if (!this.canEditGroup) {
        this.$message.warning(this.$t('common.message.noPermissionTip'))
        return
      }
      if (!this.varTplId || this.sortEditing) {
        return
      }
      const nextIndex = this.groupList.length + 1
      const name = (this.$i18n.locale === 'en' ? 'Group ' : '分组') + nextIndex
      addVarTplGroup({
        varTplId: Number(this.varTplId),
        groupName: name,
        sort: this.groupList.length
      }).then(res => {
        this.$modal.msgSuccess(this.$t('varTemplate.config.addGroupSuccess'))
        const created = res && res.data
        const newId = created && typeof created === 'object' ? created.varGroupId : created
        return this.loadGroups(newId).then(() => {
          this.queryParams.pageNum = 1
          this.getList()
        })
      })
    },
    handleDeleteGroup(group) {
      if (!this.canEditGroup) {
        this.$message.warning(this.$t('common.message.noPermissionTip'))
        return
      }
      if (!group || this.sortEditing) {
        return
      }
      if (this.groupList.length <= 1) {
        this.$modal.msgWarning(this.$t('varTemplate.config.keepOneGroup'))
        return
      }
      this.$modal.confirm(this.$t('varTemplate.config.deleteGroupConfirm')).then(() => {
        return delVarTplGroup(group.varGroupId)
      }).then(() => {
        this.$modal.msgSuccess(this.$t('varTemplate.config.deleteGroupSuccess'))
        const preferId = this.activeGroupId === group.varGroupId ? null : this.activeGroupId
        return this.loadGroups(preferId).then(() => {
          this.queryParams.pageNum = 1
          this.getList()
        })
      }).catch(() => {})
    },
    handleGroupNameSave() {
      if (!this.canEditGroup) {
        return
      }
      if (!this.activeGroupId || this.groupNameSaving || this.sortEditing) {
        return
      }
      const name = (this.activeGroupName || '').trim()
      if (!name) {
        this.$modal.msgWarning(this.$t('varTemplate.config.groupNameRequired'))
        const current = this.groupList.find(item => item.varGroupId === this.activeGroupId)
        this.activeGroupName = current ? current.groupName : ''
        return
      }
      const current = this.groupList.find(item => item.varGroupId === this.activeGroupId)
      if (current && current.groupName === name) {
        return
      }
      this.groupNameSaving = true
      updateVarTplGroup({
        varGroupId: this.activeGroupId,
        groupName: name
      }).then(() => {
        this.$modal.msgSuccess(this.$t('varTemplate.config.updateGroupSuccess'))
        if (current) {
          current.groupName = name
        }
        this.activeGroupName = name
      }).catch(() => {
        this.activeGroupName = current ? current.groupName : ''
      }).finally(() => {
        this.groupNameSaving = false
      })
    },
    handleDeptFieldClick() {
      if (this.isDeviceBound) {
        this.$modal.msgWarning(this.$t('varTemplate.config.deptChangeWarning'))
      }
    },
    handleFinish() {
      this.$refs.templateForm.validate(valid => {
        if (!valid) {
          return
        }
        const payload = Object.assign({}, this.templateForm)
        if (this.isDeviceBound) {
          payload.deptId = this.originalDeptId
        }
        this.templateSaving = true
        updateVarTemplate(payload).then(() => {
          this.$modal.msgSuccess(this.$t('varTemplate.config.saveSuccess'))
          this.handleBack()
        }).finally(() => {
          this.templateSaving = false
        })
      })
    },
    normalizeItemList(rows) {
      return this.sortItemList((rows || []).map(item => ({
        ...item,
        sort: item.sort != null ? Number(item.sort) : 0
      })))
    },
    sortItemList(list) {
      return [...list].sort((a, b) => {
        const sa = Number(a.sort) || 0
        const sb = Number(b.sort) || 0
        if (sa !== sb) {
          return sa - sb
        }
        const ta = a.createTime ? new Date(a.createTime).getTime() : 0
        const tb = b.createTime ? new Date(b.createTime).getTime() : 0
        return tb - ta
      })
    },
    loadAllVariableOptions() {
      listVarTplItem({ pageNum: 1, pageSize: 9999, varTplId: Number(this.varTplId) }).then(response => {
        this.allVariableOptions = response.rows || []
      })
    },
    getList() {
      this.loading = true
      listVarTplItem(this.queryParams).then(response => {
        this.itemList = this.normalizeItemList(response.rows)
        this.total = response.total
        if (this.sortEditing) {
          this.recordOriginalSorts(this.itemList)
        }
        this.loading = false
        this.$nextTick(() => {
          if (this.$refs.itemTable) this.$refs.itemTable.doLayout()
        })
      }).catch(() => {
        this.loading = false
      })
    },
    indexMethod(index) {
      return (this.queryParams.pageNum - 1) * this.queryParams.pageSize + index + 1
    },
    varTypeLabel(value) {
      const item = this.varTypeOptions.find(option => option.value === value)
      return item ? item.label : value
    },
    /**
     * 列表里显示的变量备注。
     *
     * 注意：库里 remark 字段存的不是纯文本，而是被包了一层的 JSON：
     *   {"_v":1,"userRemark":"真正的备注"}
     * （见 buildRemarkPayload / parseUserRemark 这对函数）
     * 所以必须解析后再返回 —— 直接显示 row.remark 会把 JSON 原文暴露给用户。
     * 兼容老数据：早期存的是纯文本，parseUserRemark 内部会自动回退。
     */
    remarkLabel(row) {
      if (!row) return ''
      return parseUserRemark(row.remark) || ''
    },

    dataFormatLabel(row) {
      if (row.varType === 'CALC') return this.$t('device.templatePicker.number')
      if (row.varType === 'INPUT') return row.inputDataType === 'TEXT' ? this.$t('device.templatePicker.text') : this.$t('device.templatePicker.number')
      const dataType = row.dataType || (row.dataFormat === 'STRING' ? 'TEXT' : row.dataFormat === 'BOOL' ? 'SWITCH' : 'NUMBER')
      const map = {
        NUMBER: this.$t('varTemplate.config.numberType'),
        TEXT: this.$t('varTemplate.config.textType'),
        SWITCH: this.$t('varTemplate.config.switchType'),
        ENUM: this.$t('varTemplate.config.enumType')
      }
      return map[dataType] || dataType
    },
    rwModeLabel(value) {
      if (value === 'RW') return this.$t('device.templatePicker.writable')
      if (value === 'WO') return this.$t('device.templatePicker.writeOnly')
      return this.$t('device.templatePicker.readonly')
    },
    storageLabel(row) {
      if (row.varType === 'CALC') return row.calcStorageMode === 'ALL' || row.storageAll === '1' ? this.$t('device.templatePicker.storeAll') : this.$t('device.templatePicker.storeChange')
      if (row.varType === 'INPUT') return this.$t('device.templatePicker.storeAll')
      const mode = row.storageMode || (row.storageAll === '1' ? 'ALL' : row.storageTimed === '1' ? 'INTERVAL' : 'CHANGE')
      const map = {
        ALL: this.$t('device.templatePicker.storeAll'),
        CHANGE: this.$t('device.templatePicker.storeChange'),
        INTERVAL: this.$t('device.templatePicker.storeInterval')
      }
      return map[mode] || '-'
    },
    applyVarTypeDefaults(type) {
      if (type === 'DIRECT') {
        Object.assign(this.form, {
          dataType: 'NUMBER',
          dataFormat: 'DOUBLE',
          numberFormat: 'INTEGER',
          storageMode: 'CHANGE',
          storageIntervalSeconds: 60,
          rwMode: 'RO'
        })
      } else if (type === 'CALC') {
        Object.assign(this.form, {
          dataFormat: 'DOUBLE',
          numberFormat: 'INTEGER',
          calcStorageMode: 'CHANGE',
          calcExpression: ''
        })
      } else {
        Object.assign(this.form, {
          inputDataType: 'NUMBER',
          dataFormat: 'DOUBLE',
          defaultValue: null,
          rwMode: 'RO'
        })
      }
      this.selectedCalcVarId = null
    },
    handleVarTypeChange(type) {
      this.applyVarTypeDefaults(type)
      this.$nextTick(() => this.$refs.form && this.$refs.form.clearValidate())
    },
    handleDataTypeChange(type) {
      if (type === 'SWITCH') {
        this.form.switchValueMode = 'BOOLEAN'
        this.applySwitchDefaults()
      } else if (type === 'ENUM') {
        this.form.rwMode = 'RO'
        if (!this.form.enumOptions.length) {
          this.form.enumOptions = [{ value: '', label: '' }]
        }
      }
      this.$nextTick(() => this.$refs.form && this.$refs.form.clearValidate())
    },
    handleInputDataTypeChange(type) {
      this.form.dataFormat = type === 'TEXT' ? 'STRING' : 'DOUBLE'
      this.form.defaultValue = null
    },
    addEnumOption() {
      this.form.enumOptions.push({ value: '', label: '' })
    },
    removeEnumOption(index) {
      this.form.enumOptions.splice(index, 1)
      if (!this.form.enumOptions.length) this.form.enumOptions.push({ value: '', label: '' })
      this.$nextTick(() => this.$refs.form && this.$refs.form.validateField('enumOptions'))
    },
    insertCalcVariable() {
      if (!this.selectedCalcVarId) return
      const token = 'V' + this.selectedCalcVarId
      const expression = (this.form.calcExpression || '').trim()
      this.form.calcExpression = expression ? expression + ' ' + token : token
      this.selectedCalcVarId = null
      this.$nextTick(() => this.$refs.form && this.$refs.form.validateField('calcExpression'))
    },
    hydrateForm(data) {
      const form = Object.assign(defaultForm(), data)
      form.userRemark = parseUserRemark(data.remark)
      form.dataType = data.dataType || (data.dataFormat === 'STRING' ? 'TEXT' : data.dataFormat === 'BOOL' ? 'SWITCH' : 'NUMBER')
      // 记住打开编辑时的数据类型：只有类型被改过，才允许覆盖原始 dataFormat（如 UINT16/FLOAT）
      form.dataTypeOriginal = form.dataType
      form.storageMode = data.storageMode || (data.storageAll === '1' ? 'ALL' : data.storageTimed === '1' ? 'INTERVAL' : 'CHANGE')
      form.storageIntervalSeconds = data.storageIntervalSeconds || (data.storageInterval ? Number(data.storageInterval) * 60 : 60)
      form.calcStorageMode = data.calcStorageMode || (data.storageAll === '1' ? 'ALL' : 'CHANGE')
      form.inputDataType = data.inputDataType || (data.dataFormat === 'STRING' || data.dataFormat === 'TEXT' ? 'TEXT' : 'NUMBER')
      form.defaultValue = data.defaultValue != null ? data.defaultValue : data.pointAddress
      if (form.inputDataType === 'NUMBER' && form.defaultValue !== null && form.defaultValue !== '') {
        const numeric = Number(form.defaultValue)
        form.defaultValue = Number.isNaN(numeric) ? null : numeric
      }
      try {
        const options = typeof data.enumOptions === 'string' ? JSON.parse(data.enumOptions) : data.enumOptions
        form.enumOptions = Array.isArray(options) && options.length ? options : [{ value: '', label: '' }]
      } catch (e) {
        form.enumOptions = [{ value: '', label: '' }]
      }
      if (!form.numberFormat) form.numberFormat = 'INTEGER'
      if (form.varType === 'DIRECT' && form.rwMode !== 'RW' && form.rwMode !== 'WO') form.rwMode = 'RO'
      if (form.varType !== 'DIRECT' && form.rwMode === 'WO') form.rwMode = 'RO'
      if (form.dataType === 'ENUM') form.rwMode = 'RO'
      if (form.dataType === 'SWITCH') {
        if (!form.switchOnLabel) form.switchOnLabel = this.$t('device.variable.switchOn')
        if (!form.switchOffLabel) form.switchOffLabel = this.$t('device.variable.switchOff')
      }
      return form
    },
    buildPayload() {
      const payload = {
        varItemId: this.form.varItemId,
        varTplId: Number(this.varTplId),
        varGroupId: this.form.varGroupId,
        varName: this.form.varName,
        dataIdentifier: this.form.dataIdentifier,
        varUnit: this.form.varUnit,
        varType: this.form.varType,
        numberFormat: this.form.numberFormat,
        thousandsSep: '0',
        sort: this.form.sort,
        disable: this.form.disable,
        remark: buildRemark(this.form)
      }
      if (this.form.varType === 'DIRECT') {
        // 编辑已有变量时保留模板里原始 dataFormat（UINT16/FLOAT 等），规则见 utils/iotVarValue
        const dataFormat = resolveDataFormat(this.form.dataType, this.form.dataTypeOriginal, this.form.dataFormat)
        Object.assign(payload, {
          dataType: this.form.dataType,
          dataFormat,
          switchValueMode: this.form.dataType === 'SWITCH' ? this.form.switchValueMode : null,
          switchOnLabel: this.form.dataType === 'SWITCH' ? this.form.switchOnLabel : null,
          switchOffLabel: this.form.dataType === 'SWITCH' ? this.form.switchOffLabel : null,
          enumOptions: this.form.dataType === 'ENUM' ? JSON.stringify(this.form.enumOptions) : null,
          storageMode: this.form.storageMode,
          storageIntervalSeconds: this.form.storageMode === 'INTERVAL' ? this.form.storageIntervalSeconds : null,
          storageAll: this.form.storageMode === 'ALL' ? '1' : '0',
          storageChange: this.form.storageMode === 'CHANGE' ? '1' : '0',
          storageTimed: this.form.storageMode === 'INTERVAL' ? '1' : '0',
          rwMode: this.form.dataType === 'ENUM' ? 'RO' : this.form.rwMode
        })
      } else if (this.form.varType === 'CALC') {
        Object.assign(payload, {
          dataFormat: 'DOUBLE',
          calcExpression: this.form.calcExpression.trim().toUpperCase(),
          calcStorageMode: this.form.calcStorageMode,
          storageAll: this.form.calcStorageMode === 'ALL' ? '1' : '0',
          storageChange: this.form.calcStorageMode === 'CHANGE' ? '1' : '0',
          storageTimed: '0',
          rwMode: 'RO'
        })
      } else {
        Object.assign(payload, {
          dataFormat: this.form.inputDataType === 'TEXT' ? 'STRING' : 'DOUBLE',
          inputDataType: this.form.inputDataType,
          defaultValue: this.form.defaultValue == null ? null : String(this.form.defaultValue),
          storageAll: '1',
          storageChange: '0',
          storageTimed: '0',
          rwMode: 'RO'
        })
      }
      return payload
    },
    handleSelectionChange(rows) {
      this.selectedRows = rows
    },
    reset() {
      // ★ 用"整体替换成一份全新的默认表单"来清零，不要再调 resetForm('form')。
      //
      // 为什么必须去掉 resetForm：
      //   RuoYi 的 resetForm('form') 内部是 el-form.resetFields()，
      //   它的语义是"把每个字段恢复成该 el-form-item 首次渲染时捕获的初始值"，
      //   而不是"清空"。
      //
      //   原来的顺序是：
      //     ① 同步：this.form = defaultForm()      ← 换成全新空表单 ✓
      //     ② 下一帧($nextTick)：resetForm('form') ← 又用"首次渲染的旧快照"覆盖回来 ✗
      //   于是第二次点「添加变量」时，弹窗里回显的是上一次填过的内容。
      //
      //   现在只保留 clearValidate()（只清红字校验提示，不碰数据），
      //   数据一律由 defaultForm() 负责，干净且可预测。
      this.form = defaultForm()
      this.form.varTplId = Number(this.varTplId)
      this.applySwitchDefaults()
      this.showAdvanced = false
      this.selectedCalcVarId = null
      this.$nextTick(() => {
        if (this.$refs.form) {
          this.$refs.form.clearValidate()
        }
      })
    },
    beginFormSession() {
      this.formSessionId += 1
      return this.formSessionId
    },
    handleQuery() {
      if (this.sortEditing) {
        this.exitSortMode(false)
      }
      this.queryParams.pageNum = 1
      this.getList()
    },
    recordOriginalSorts(list) {
      const sorts = {}
      list.forEach(item => {
        sorts[item.varItemId] = item.sort
      })
      this.originalSorts = sorts
    },
    restoreSortQueryParams() {
      if (!this.sortBackupParams) {
        return
      }
      Object.assign(this.queryParams, this.sortBackupParams)
      this.sortBackupParams = null
    },
    exitSortMode(reload = true) {
      this.sortEditing = false
      this.restoreSortQueryParams()
      if (reload) {
        this.getList()
      }
    },
    prepareSortEditableList(rows) {
      const list = (rows || []).map(item => ({
        ...item,
        sort: item.sort != null ? Number(item.sort) : 0
      }))
      // 【修】进入排序模式时，一律按当前 sort 排好序、再重新编号 1..N。
      //
      // 原来只在"所有记录的 sort 都是 0/空"时才补号，
      // 只要有一条非 0（或存在重复值），就整批不补号 ——
      // 于是序号里既有 0 又有重复，后面的"按序号排序"自然就是乱的。
      // 重新编号成 1..N 之后，起始状态一定干净：无 0、无重复、连续。
      const sorted = this.sortItemList(list)
      sorted.forEach((item, index) => {
        item.sort = index + 1
      })
      return sorted
    },
    handleSortValueChange() {
      // 【修】这里【绝对不能再重排列表】。
      //
      // 原来每改一次数字就调 sortItemList 重排，于是：
      //   你点排序框右边的 ▲（5 → 6）→ 立刻重排 → 这一行跳到别处 →
      //   鼠标还停在原来的位置，但那个位置已经换成另一行了 →
      //   你再点一次 ▲，改的是别的行 —— 表现就是"排序错乱"。
      //
      // 正确做法：编辑期间列表顺序【保持不变】，让用户能连续点同一行的
      // ▲/▼；真正的排序只在点"保存排序"时做一次。
      if (!this.sortEditing) {
        return
      }
      // 这里只做一件事：把当前行标记为"已改动"，供保存时判断是否有变化。
      // 不需要额外逻辑 —— handleSortAction 会拿 itemList 和 originalSorts 对比。
    },
    handleSortAction() {
      if (!this.sortEditing) {
        this.sortBackupParams = {
          pageNum: this.queryParams.pageNum,
          pageSize: this.queryParams.pageSize,
          varName: this.queryParams.varName,
          dataIdentifier: this.queryParams.dataIdentifier,
          varType: this.queryParams.varType,
          varGroupId: this.queryParams.varGroupId
        }
        this.queryParams.pageNum = 1
        this.queryParams.pageSize = 9999
        this.queryParams.varName = null
        this.queryParams.dataIdentifier = null
        this.queryParams.varType = null
        this.loading = true
        listVarTplItem(this.queryParams).then(response => {
          this.itemList = this.prepareSortEditableList(response.rows)
          this.total = response.total
          this.sortEditing = true
          this.recordOriginalSorts(this.itemList)
          this.loading = false
          this.$nextTick(() => {
            if (this.$refs.itemTable) this.$refs.itemTable.doLayout()
          })
        }).catch(() => {
          this.loading = false
          this.restoreSortQueryParams()
        })
        return
      }
      // 【修】保存时按当前 sort 值重新排一次，再统一回写成连续的 1..N。
      //
      // 为什么要在保存时统一编号：
      //   用户在编辑过程中可能把两行改成同一个序号，或者留出空号。
      //   直接把这样的序号发给后端，落库后依然是重复/断号，
      //   下次打开列表顺序仍然不可预期。
      //   这里在提交前归一化一次，保证落库的永远是 1..N。
      const finalList = this.sortItemList(this.itemList)
      finalList.forEach((item, index) => {
        item.sort = index + 1
      })

      const varItemIds = finalList.map(item => item.varItemId)
      const sorts = finalList.map(item => item.sort)

      // 用归一化后的结果和原始值比对，判断"到底有没有真正变化"
      let changed = false
      finalList.forEach(item => {
        if (String(this.originalSorts[item.varItemId]) !== String(item.sort)) {
          changed = true
        }
      })
      if (!changed) {
        this.$modal.msgWarning(this.$t('varTemplate.message.sortUnchanged'))
        this.exitSortMode()
        return
      }
      updateVarTplItemSort({
        varItemIds: varItemIds.join(','),
        sorts: sorts.join(',')
      }).then(() => {
        this.$modal.msgSuccess(this.$t('varTemplate.message.sortSuccess'))
        this.exitSortMode()
      })
    },
    handleAdd() {
      const sessionId = this.beginFormSession()
      this.reset()
      if (this.groupEnabled && this.activeGroupId) {
        this.form.varGroupId = this.activeGroupId
      }
      this.title = this.$t('varTemplate.config.addVariableTitle')
      this.$nextTick(() => {
        if (sessionId !== this.formSessionId) {
          return
        }
        this.open = true
        this.$nextTick(() => {
          if (this.$refs.form) {
            this.$refs.form.clearValidate()
          }
        })
      })
    },
    handleUpdate(row) {
      const sessionId = this.beginFormSession()
      this.reset()
      getVarTplItem(row.varItemId).then(response => {
        if (sessionId !== this.formSessionId) {
          return
        }
        this.form = this.hydrateForm(response.data || {})
        this.form.varTplId = Number(this.varTplId)
        this.title = this.$t('varTemplate.config.editVariableTitle')
        this.open = true
        this.$nextTick(() => {
          if (this.$refs.form) {
            this.$refs.form.clearValidate()
          }
        })
      }).catch(() => {})
    },
    submitForm() {
      this.$refs.form.validate(valid => {
        if (!valid) return
        const payload = this.buildPayload()
        const request = payload.varItemId != null ? updateVarTplItem(payload) : addVarTplItem(payload)
        request.then(() => {
          this.$modal.msgSuccess(payload.varItemId != null ? this.$t('varTemplate.config.editVarSuccess') : this.$t('varTemplate.config.addVarSuccess'))
          this.open = false
          this.getList()
          this.loadAllVariableOptions()
        })
      })
    },
    handleDelete(row) {
      this.$modal.confirm(this.$t('common.message.confirmExecute')).then(() => delVarTplItem(row.varItemId)).then(() => {
        this.getList()
        this.loadAllVariableOptions()
        this.$modal.msgSuccess(this.$t('varTemplate.message.deleteSuccess'))
      }).catch(() => {})
    },
    handleBatchDelete() {
      const ids = this.selectedRows.map(row => row.varItemId)
      if (!ids.length) return
      this.$modal.confirm(this.$t('common.message.confirmExecute')).then(() => delVarTplItem(ids.join(','))).then(() => {
        this.getList()
        this.loadAllVariableOptions()
        this.$modal.msgSuccess(this.$t('varTemplate.message.deleteSuccess'))
      }).catch(() => {})
    },
    handleMoveToGroup(targetGroupId) {
      if (!this.canEditGroup) {
        this.$message.warning(this.$t('common.message.noPermissionTip'))
        return
      }
      if (!this.groupEnabled || this.sortEditing) return
      const ids = this.selectedRows.map(row => row.varItemId)
      if (!ids.length) {
        this.$modal.msgWarning(this.$t('varTemplate.config.moveToGroupTip'))
        return
      }
      if (String(targetGroupId) === String(this.activeGroupId)) {
        this.$modal.msgWarning(this.$t('varTemplate.config.moveToGroupSame'))
        return
      }
      const target = this.groupList.find(item => String(item.varGroupId) === String(targetGroupId))
      if (!target) return
      const message = this.$t('varTemplate.config.moveToGroupConfirm', {
        count: ids.length,
        name: target.groupName
      })
      this.$modal.confirm(message).then(() => {
        return moveVarTplItemGroup({
          varItemIds: ids,
          varGroupId: targetGroupId
        })
      }).then(() => {
        this.$modal.msgSuccess(this.$t('varTemplate.config.moveToGroupSuccess'))
        this.selectedRows = []
        if (this.$refs.itemTable) {
          this.$refs.itemTable.clearSelection()
        }
        this.getList()
        this.loadAllVariableOptions()
      }).catch(() => {})
    },
    handleImport() { this.$modal.msgWarning(this.$t('varTemplate.config.importDeveloping')) },
    handleExport() { this.$modal.msgWarning(this.$t('varTemplate.config.exportDeveloping')) },
    handleAiGenerate() { this.$modal.msgWarning(this.$t('varTemplate.config.aiDeveloping')) },
    handleAlarmAdd() { this.$modal.msgWarning(this.$t('varTemplate.config.alarmDeveloping')) },
    handleAlarmView() { this.$modal.msgWarning(this.$t('varTemplate.config.alarmDeveloping')) },
    handleBack() { this.$tab.closeOpenPage({ path: '/device/ViewVariableTemplate' }) },
    handleDialogClosed() {
      this.beginFormSession()
      this.reset()
    },
    cancel() {
      this.open = false
    }
  }
}
</script>

<style scoped>
.page-header {
  display: flex;
  align-items: center;
  margin-bottom: 16px;
}
.back-btn {
  padding: 0;
  font-size: 14px;
  color: #606266;
}
.back-btn:hover {
  color: var(--color-primary, #409eff);
}
.header-divider {
  width: 1px;
  height: 16px;
  margin: 0 14px;
  background: #dcdfe6;
}
.page-title {
  margin: 0;
  font-size: 16px;
  font-weight: 600;
  color: #303133;
}
.page-subtitle {
  margin-left: 12px;
  font-size: 12px;
  color: #909399;
}
.template-info-section {
  border: 1px solid #ebeef5;
  border-radius: 6px;
  padding: 20px 24px 4px;
  margin-bottom: 15px;
  background: #fff;
}
.template-info-tip {
  margin-bottom: 16px;
  max-width: 520px;
}
.template-info-form ::v-deep .template-field {
  width: 100%;
  max-width: 420px;
}
.dept-field-wrap--locked {
  max-width: 420px;
  cursor: not-allowed;
}
.dept-field-wrap--locked :deep(.el-cascader) {
  pointer-events: none;
}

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

.toolbar-section {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 12px 16px;
  margin-bottom: 16px;
  flex-wrap: wrap;
}
.toolbar-left,
.toolbar-right {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 8px;
  min-width: 0;
}
.toolbar-left {
  flex: 1 1 auto;
}
.toolbar-right {
  flex: 0 1 auto;
  justify-content: flex-end;
}
.toolbar-left ::v-deep .el-button,
.toolbar-left ::v-deep .el-dropdown {
  margin-left: 0;
}
.toolbar-left ::v-deep .el-button + .el-button {
  margin-left: 0;
}

.toolbar-field {
  width: 160px;
  max-width: 100%;
}

.toolbar-field--identifier {
  width: 140px;
  max-width: 100%;
}
.ai-btn {
  background: linear-gradient(135deg, #7c5cff 0%, #a855f7 100%);
  border: none;
  color: #fff;
}
.ai-btn:hover,
.ai-btn:focus {
  background: linear-gradient(135deg, #6b4fe0 0%, #9645e0 100%);
  color: #fff;
}
.var-item-dialog ::v-deep .el-dialog {
  border-radius: 8px;
}
.var-item-dialog ::v-deep .el-dialog__body {
  padding: 10px 24px 0;
}
.var-item-form ::v-deep .el-form-item__label {
  color: #606266;
}
.field-help {
  margin-left: 4px;
  color: #c0c4cc;
  cursor: pointer;
}
.inline-unit {
  margin-right: 12px;
  color: #909399;
}
.advanced-toggle {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  margin: 0 0 12px 120px;
  color: var(--color-primary, #409eff);
  cursor: pointer;
  font-size: 13px;
}
.advanced-panel {
  padding-left: 0;
}
.danger-text {
  color: #f56c6c;
}
.storage-interval {
  width: 120px;
  margin-left: 18px;
}
.calc-tip {
  margin-bottom: 18px;
}
.enum-editor {
  width: 100%;
  padding: 12px;
  border: 1px solid #ebeef5;
  border-radius: 6px;
  background: #fafbfc;
}
.enum-editor__header,
.enum-editor__row {
  display: grid;
  grid-template-columns: minmax(140px, 1fr) minmax(160px, 1fr) 64px;
  align-items: center;
  gap: 10px;
}
.enum-editor__header {
  padding: 0 0 8px;
  color: #606266;
  font-size: 13px;
  font-weight: 600;
}
.enum-editor__row {
  margin-bottom: 10px;
}
.formula-box {
  padding: 14px;
  border: 1px solid #ebeef5;
  border-radius: 6px;
  background: #fafbfc;
}
.formula-insert {
  display: flex;
  gap: 8px;
  margin-top: 12px;
}
.formula-insert .el-select {
  flex: 1;
}
.formula-reference-list {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin-top: 12px;
}
.formula-reference {
  display: inline-flex;
  align-items: center;
  gap: 5px;
  padding: 4px 8px;
  border: 1px solid #e4e7ed;
  border-radius: 4px;
  background: #fff;
  color: #606266;
  font-size: 12px;
}
.formula-reference b {
  color: var(--color-primary, #409eff);
}

.group-section {
  margin-bottom: 12px;
  padding: 10px 14px;
  background: #fff;
  border: 1px solid #e8eef5;
  border-radius: 8px;
}
.group-section:not(.is-enabled) {
  padding: 8px 14px;
  background: transparent;
  border: none;
  border-radius: 0;
}
.group-section__header {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 12px 16px;
  min-height: 28px;
}
.group-section:not(.is-enabled) .group-section__header {
  justify-content: flex-start;
}
.group-section.is-enabled .group-section__header {
  justify-content: space-between;
}
.group-section.is-enabled.has-group-form .group-section__header {
  margin-bottom: 12px;
}
.group-section__tabs {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 8px;
  flex: 1;
  min-width: 0;
}
.group-section.is-enabled .group-mode-switch {
  margin-left: auto;
}
.group-tab {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  max-width: 180px;
  height: 28px;
  padding: 0 10px;
  border: 1px solid #dcdfe6;
  border-radius: 4px;
  background: #fff;
  color: #303133;
  font-size: 13px;
  cursor: pointer;
  user-select: none;
  transition: all .15s ease;
}
.group-tab:hover {
  border-color: var(--color-primary, #409eff);
  color: var(--color-primary, #409eff);
}
.group-tab.is-active {
  border-color: var(--color-primary, #409eff);
  background: var(--color-primary, #409eff);
  color: #fff;
}
.group-tab__name {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.group-tab__close {
  font-size: 12px;
  opacity: .85;
}
.group-tab__close:hover {
  opacity: 1;
}
.group-section__add {
  padding: 0 4px;
  font-size: 13px;
}
.group-section__form {
  margin: 0;
}
.group-section__form ::v-deep .el-form-item {
  margin-bottom: 0;
}
.group-section__form ::v-deep .el-form-item__content {
  line-height: normal;
}
.group-name-row {
  display: flex;
  align-items: center;
  gap: 8px;
  width: 100%;
  max-width: 320px;
}
.group-name-field {
  width: 200px;
  flex: 1 1 auto;
  min-width: 0;
}
.group-name-row ::v-deep .el-button {
  flex-shrink: 0;
}
.move-group-dropdown {
  display: inline-flex;
}
.group-mode-switch {
  display: inline-flex;
  align-items: center;
  flex-shrink: 0;
  gap: 6px;
  height: 28px;
}
.group-mode-switch__help {
  color: #c0c4cc;
  cursor: pointer;
}
.group-mode-switch__label {
  font-size: 13px;
  color: #606266;
  white-space: nowrap;
}
@media (max-width: 992px) {
  .toolbar-section {
    flex-direction: column;
    align-items: stretch;
  }
  .toolbar-left,
  .toolbar-right {
    width: 100%;
    justify-content: flex-start;
  }
}
@media (max-width: 768px) {
  .group-section {
    padding: 10px 12px;
  }
  .group-section.is-enabled .group-section__header {
    flex-direction: column;
    align-items: stretch;
    gap: 10px;
  }
  .group-section.is-enabled .group-mode-switch {
    margin-left: 0;
    justify-content: flex-start;
    order: -1;
  }
  .group-section__tabs {
    width: 100%;
  }
  .group-section.is-enabled.has-group-form .group-section__header {
    margin-bottom: 10px;
  }
  .group-section__form ::v-deep .el-form-item {
    display: flex;
    flex-direction: column;
    align-items: stretch;
  }
  .group-section__form ::v-deep .el-form-item__label {
    text-align: left;
    float: none;
    display: block;
    padding: 0 0 6px;
    line-height: 1.4;
    width: auto !important;
  }
  .group-section__form ::v-deep .el-form-item__content {
    margin-left: 0 !important;
    width: 100%;
  }
  .group-name-row {
    max-width: none;
  }
  .group-name-field {
    width: auto;
    flex: 1 1 auto;
  }
  .toolbar-section {
    gap: 10px;
  }
  .toolbar-left,
  .toolbar-right {
    gap: 8px;
  }
  .toolbar-left ::v-deep .el-button,
  .toolbar-right ::v-deep .el-button {
    margin: 0;
  }
  .toolbar-right ::v-deep .el-select,
  .toolbar-field,
  .toolbar-field--identifier {
    width: 100%;
    max-width: none;
  }
  .toolbar-right ::v-deep .el-select {
    flex: 1 1 100%;
  }
  .toolbar-right ::v-deep .el-button {
    width: 100%;
  }
}

.form-item-tip {
  margin-top: 6px;
  color: #909399;
  font-size: 12px;
  line-height: 1.4;
}
</style>
