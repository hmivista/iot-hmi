<template>
  <div class="alarm-config-page">
    <div class="alarm-config-container">
      <div class="detail-header">
        <div class="detail-header__left">
          <back-button embedded />
          <span class="detail-header__divider" />
          <div class="detail-header__text">
            <h2 class="detail-header__title">{{ pageTitle }}</h2>
          </div>
        </div>
      </div>

      <el-card v-loading="loading" shadow="never" class="details-card">
      <el-form ref="form" :model="form" :rules="rules" label-width="auto" class="alarm-form">
      <!-- 规则名称 -->
      <el-form-item :label="$t('alarm.config.labelRuleName')" prop="name">
        <el-input v-model="form.name" :placeholder="$t('alarm.config.placeholderRuleName')" size="small" class="field-w-400" />
      </el-form-item>

      <!-- 所属组织 -->
      <el-form-item :label="$t('alarm.config.labelDept')" prop="deptId">
        <el-cascader
          v-model="form.deptId"
          :options="deptOptions"
          :props="deptCascaderProps"
          :placeholder="$t('alarm.config.placeholderDept')"
          clearable
          filterable
          size="small"
          class="field-w-400"
          @change="handleDeptChange"
        />
      </el-form-item>

      <!-- 选择设备 -->
      <el-form-item :label="$t('alarm.config.labelDevice')" prop="deviceNo">
        <el-select
          v-model="form.deviceNo"
          :placeholder="$t('alarm.config.placeholderDevice')"
          clearable
          filterable
          size="small"
          class="field-w-400"
          :loading="deviceLoading"
          @change="handleDeviceChange"
        >
          <el-option
            v-for="item in deviceOptions"
            :key="item.deviceId"
            :label="formatDeviceLabel(item)"
            :value="item.deviceNo"
          />
        </el-select>
      </el-form-item>

      <!-- 条件 -->
      <el-form-item :label="$t('alarm.config.labelCondition')" prop="combinationType">
        <el-radio-group v-model="form.combinationType" size="small">
          <el-radio :label="0">
            {{ $t('alarm.config.matchAll') }}
          </el-radio>
          <el-radio :label="1">
            {{ $t('alarm.config.matchAny') }}
          </el-radio>
        </el-radio-group>
      </el-form-item>

      <!-- 条件列表 -->
      <el-form-item label="">
        <div class="form-item-list">
          <div v-for="(condition, index) in form.conditions" :key="index" class="form-item">
            <div class="form-item-row">
              <div class="form-item-index">
                <span>{{ index + 1 }}</span>
              </div>
              <el-select v-model="condition.triggerType" :placeholder="$t('alarm.config.placeholderTriggerType')" size="small" class="field-w-150">
                <el-option :label="$t('alarm.config.triggerVariable')" value="variable" />
                <el-option :label="$t('alarm.config.triggerVariableCompare')" value="variableCompare" />
              </el-select>
              <!-- 变量值触发：变量来自已选设备的变量模板 -->
              <template v-if="condition.triggerType === 'variable'">
                <grouped-variable-select
                  v-model="condition.variable"
                  :multiple="false"
                  :options="variableOptions"
                  :groups="variableGroupList"
                  :group-enabled="variableGroupEnabled"
                  :placeholder="form.deviceNo ? $t('alarm.config.placeholderVariable') : $t('alarm.config.placeholderSelectDeviceFirst')"
                  :search-placeholder="$t('history.varSelectSearch')"
                  :empty-text="$t('history.varSelectEmpty')"
                  :all-group-label="$t('history.varSelectAll')"
                  :option-label="formatVariableLabel"
                  :loading="variableLoading"
                  :disabled="!form.deviceNo"
                  :auto-width="true"
                  size="small"
                  class="field-auto-var"
                />
                <el-select v-model="condition.operator" :placeholder="$t('alarm.config.placeholderSelect')" size="small" class="field-w-100">
                  <el-option :label="$t('alarm.config.opEq')" value="=" />
                  <el-option :label="$t('alarm.config.opGt')" value=">" />
                  <el-option :label="$t('alarm.config.opLt')" value="<" />
                  <el-option :label="$t('alarm.config.opGte')" value=">=" />
                  <el-option :label="$t('alarm.config.opLte')" value="<=" />
                  <el-option :label="$t('alarm.config.opNeq')" value="!=" />
                </el-select>
                <el-input-number v-model="condition.value" size="small" class="field-w-120" />
              </template>
              <!-- 变量值对比触发：对比同一设备下的两个变量 -->
              <template v-else-if="condition.triggerType === 'variableCompare'">
                <grouped-variable-select
                  v-model="condition.variable"
                  :multiple="false"
                  :options="variableOptions"
                  :groups="variableGroupList"
                  :group-enabled="variableGroupEnabled"
                  :placeholder="form.deviceNo ? $t('alarm.config.placeholderVariable') : $t('alarm.config.placeholderSelectDeviceFirst')"
                  :search-placeholder="$t('history.varSelectSearch')"
                  :empty-text="$t('history.varSelectEmpty')"
                  :all-group-label="$t('history.varSelectAll')"
                  :option-label="formatVariableLabel"
                  :loading="variableLoading"
                  :disabled="!form.deviceNo"
                  :auto-width="true"
                  size="small"
                  class="field-auto-var"
                />
                <el-select v-model="condition.operator" :placeholder="$t('alarm.config.placeholderSelect')" size="small" class="field-w-100">
                  <el-option :label="$t('alarm.config.opGt')" value=">" />
                  <el-option :label="$t('alarm.config.opLt')" value="<" />
                  <el-option :label="$t('alarm.config.opEq')" value="=" />
                  <el-option :label="$t('alarm.config.opGte')" value=">=" />
                  <el-option :label="$t('alarm.config.opLte')" value="<=" />
                  <el-option :label="$t('alarm.config.opNeq')" value="!=" />
                </el-select>
                <grouped-variable-select
                  v-model="condition.compareVariable"
                  :multiple="false"
                  :options="variableOptions"
                  :groups="variableGroupList"
                  :group-enabled="variableGroupEnabled"
                  :placeholder="form.deviceNo ? $t('alarm.config.placeholderCompareVariable') : $t('alarm.config.placeholderSelectDeviceFirst')"
                  :search-placeholder="$t('history.varSelectSearch')"
                  :empty-text="$t('history.varSelectEmpty')"
                  :all-group-label="$t('history.varSelectAll')"
                  :option-label="formatVariableLabel"
                  :loading="variableLoading"
                  :disabled="!form.deviceNo"
                  :auto-width="true"
                  size="small"
                  class="field-auto-var"
                />
              </template>
              <div class="form-item-actions">
                <el-button type="text" size="small" class="danger" @click="removeCondition(index)">{{ $t('common.action.delete') }}</el-button>
              </div>
            </div>
          </div>
        </div>
        <el-button type="text" icon="el-icon-circle-plus" size="small" class="list-add-button" @click="addCondition">{{ $t('alarm.config.addCondition') }}</el-button>
      </el-form-item>

      <!-- 报警 -->
      <el-form-item :label="$t('alarm.config.labelAlarm')">
        <div class="section-header">
          <el-alert class="section-alert" type="info" show-icon :closable="false" :title="$t('alarm.config.alertAlarmSwitch')"></el-alert>
          <el-switch v-model="form.alarmStatus" :active-value="1" :inactive-value="0" size="small" class="section-switch" />
        </div>
        <div v-if="form.alarmStatus === 1" class="section-content">
          <div>
            <el-radio-group v-model="form.alarmLevel" size="small">
              <el-radio :label="0">
                {{ $t('alarm.config.levelNormal') }}
              </el-radio>
              <el-radio :label="1">
                {{ $t('alarm.config.levelImportant') }}
              </el-radio>
              <el-radio :label="2">
                {{ $t('alarm.config.levelCritical') }}
              </el-radio>
            </el-radio-group>
          </div>

          <el-alert class="section-alert section-alert-offset" type="info" show-icon :closable="false" :title="$t('alarm.config.alertCustomTime')"></el-alert>

          <div class="weekday-selection">
            <div class="weekday-list">
              <div
                v-for="day in weekOptions"
                :key="day.value"
                class="weekday-item"
                :class="{ active: form.effectiveWeekdays.includes(day.value) }"
                @click="toggleWeekday(day.value)"
              >
                {{ day.label }}
                <i v-if="form.effectiveWeekdays.includes(day.value)" class="el-icon-check active-icon"></i>
              </div>
            </div>
          </div>

          <div>
            <el-radio-group v-model="form.timeMode" size="small">
              <el-radio :label="0">{{ $t('alarm.config.timeAllDay') }}</el-radio>
              <el-radio :label="1">{{ $t('alarm.config.timeCustom') }}</el-radio>
            </el-radio-group>
          </div>
          <div v-if="form.timeMode === 1" class="form-item-list">
            <div v-for="(range, index) in form.timeRanges" :key="index" class="form-item">
              <div class="form-item-row">
                <div class="form-item-index">
                  <span>{{ index + 1 }}</span>
                </div>
                <el-time-picker
                  v-model="range.startTime"
                  value-format="HH:mm"
                  format="HH:mm"
                  :placeholder="$t('alarm.config.startTime')"
                  size="small"
                  class="field-w-150"
                />
                <span class="range-separator">{{ $t('alarm.config.rangeSeparator') }}</span>
                <el-time-picker
                  v-model="range.endTime"
                  value-format="HH:mm"
                  format="HH:mm"
                  :placeholder="$t('alarm.config.endTime')"
                  size="small"
                  class="field-w-150"
                />
                <el-button type="text" class="danger" size="small" @click="removeTimeRange(index)">{{ $t('common.action.delete') }}</el-button>
              </div>
            </div>
          </div>
          <el-button v-if="form.timeMode === 1" type="text" icon="el-icon-circle-plus" size="small" @click="addTimeRange">{{ $t('alarm.config.addTime') }}</el-button>
        </div>
      </el-form-item>

      <!-- 执行动作 -->
      <el-form-item :label="$t('alarm.config.labelTriggerAction')">
        <div class="section-header">
          <el-alert class="section-alert" type="info" show-icon :closable="false" :title="$t('alarm.config.alertTriggerAction')"></el-alert>
          <el-switch v-model="form.triggerActionStatus" :active-value="1" :inactive-value="0" size="small" class="section-switch" />
        </div>
        <div v-if="form.triggerActionStatus === 1" class="form-item-list section-content">
          <div v-for="(action, index) in form.triggerActionsList" :key="index" class="form-item">
            <div class="form-item-row" :class="{ 'has-value-error': !!action.valueError }">
              <div class="form-item-index">
                <span>{{ index + 1 }}</span>
              </div>
              <el-select
                v-model="action.type"
                :placeholder="$t('alarm.config.placeholderSelect')"
                size="small"
                class="field-w-140"
                @change="handleActionTypeChange(action)"
              >
                <el-option :label="$t('alarm.config.actionCollect')" value="collect" />
                <el-option :label="$t('alarm.config.actionSend')" value="send" />
              </el-select>
              <el-select
                v-if="action.type === 'collect' || action.type === 'send'"
                v-model="action.variable"
                :placeholder="action.type === 'send' ? $t('alarm.config.placeholderSendableVariable') : $t('alarm.config.placeholderVariable')"
                filterable
                clearable
                size="small"
                class="field-w-200"
                :loading="variableLoading"
                :disabled="!form.deviceNo"
                @change="handleActionVariableChange(action)"
              >
                <el-option
                  v-for="item in actionVariableOptions(action)"
                  :key="'trigger-' + index + '-' + item.dataIdentifier"
                  :label="formatActionVariableLabel(action, item)"
                  :value="item.dataIdentifier"
                  :disabled="isActionVariableDisabled(action, item)"
                />
              </el-select>
                            <template v-if="action.type === 'send' && action.variable">
                <div class="action-value-field">
                  <el-input
                    v-if="actionValueDataType(action) === 'NUMBER'"
                    v-model="action.value"
                    :placeholder="$t('alarm.config.placeholderNumber')"
                    clearable
                    size="small"
                    class="field-w-160"
                    :class="{ 'is-error-input': !!action.valueError }"
                    @input="handleActionNumberInput(action)"
                    @blur="validateActionNumber(action)"
                  />
                  <el-input
                    v-else-if="actionValueDataType(action) === 'TEXT'"
                    v-model="action.value"
                    :placeholder="$t('alarm.config.placeholderText')"
                    clearable
                    size="small"
                    class="field-w-200"
                    maxlength="500"
                    show-word-limit
                    @input="clearActionValueError(action)"
                  />
                  <el-select
                    v-else-if="actionValueDataType(action) === 'SWITCH'"
                    v-model="action.value"
                    :placeholder="$t('alarm.config.placeholderSwitch')"
                    clearable
                    size="small"
                    class="field-w-160"
                    @change="clearActionValueError(action)"
                  >
                    <el-option
                      v-for="option in actionSwitchOptions(action)"
                      :key="'trigger-sw-' + index + '-' + option.value"
                      :label="option.label + ' (' + option.value + ')'"
                      :value="option.value"
                    />
                  </el-select>
                  <el-select
                    v-else-if="actionValueDataType(action) === 'ENUM'"
                    v-model="action.value"
                    :placeholder="$t('alarm.config.placeholderEnum')"
                    filterable
                    clearable
                    size="small"
                    class="field-w-200"
                    @change="clearActionValueError(action)"
                  >
                    <el-option
                      v-for="option in actionEnumOptions(action)"
                      :key="'trigger-en-' + index + '-' + option.value"
                      :label="formatEnumOptionLabel(option)"
                      :value="option.value"
                    />
                  </el-select>
                  <el-input
                    v-else
                    v-model="action.value"
                    :placeholder="$t('alarm.config.placeholderSendValue')"
                    clearable
                    size="small"
                    class="field-w-160"
                    @input="clearActionValueError(action)"
                  />
                  <div v-if="action.valueError" class="action-value-error">{{ action.valueError }}</div>
                </div>
              </template>
              <el-button type="text" size="small" class="danger" @click="removeTriggerAction(index)">{{ $t('common.action.delete') }}</el-button>
            </div>
          </div>
        </div>
        <div v-if="form.triggerActionStatus === 1">
          <el-button type="text" icon="el-icon-circle-plus" size="small" class="list-add-button" @click="addTriggerAction">{{ $t('alarm.config.addAction') }}</el-button>
        </div>
      </el-form-item>

      <!-- 报警恢复后 -->
      <el-form-item :label="$t('alarm.config.labelRecovery')">
        <div class="section-header">
          <el-alert class="section-alert" type="info" show-icon :closable="false" :title="$t('alarm.config.alertRecoveryAction')"></el-alert>
          <el-switch v-model="form.recoveryActionStatus" :active-value="1" :inactive-value="0" size="small" class="section-switch" />
        </div>
        <div v-if="form.recoveryActionStatus === 1" class="form-item-list section-content">
          <div v-for="(action, index) in form.recoveryActionsList" :key="index" class="form-item">
            <div class="form-item-row" :class="{ 'has-value-error': !!action.valueError }">
              <div class="form-item-index">
                <span>{{ index + 1 }}</span>
              </div>
              <el-select
                v-model="action.type"
                :placeholder="$t('alarm.config.placeholderSelect')"
                size="small"
                class="field-w-140"
                @change="handleActionTypeChange(action)"
              >
                <el-option :label="$t('alarm.config.actionCollect')" value="collect" />
                <el-option :label="$t('alarm.config.actionSend')" value="send" />
              </el-select>
              <el-select
                v-if="action.type === 'collect' || action.type === 'send'"
                v-model="action.variable"
                :placeholder="action.type === 'send' ? $t('alarm.config.placeholderSendableVariable') : $t('alarm.config.placeholderVariable')"
                filterable
                clearable
                size="small"
                class="field-w-200"
                :loading="variableLoading"
                :disabled="!form.deviceNo"
                @change="handleActionVariableChange(action)"
              >
                <el-option
                  v-for="item in actionVariableOptions(action)"
                  :key="'recovery-' + index + '-' + item.dataIdentifier"
                  :label="formatActionVariableLabel(action, item)"
                  :value="item.dataIdentifier"
                  :disabled="isActionVariableDisabled(action, item)"
                />
              </el-select>
                            <template v-if="action.type === 'send' && action.variable">
                <div class="action-value-field">
                  <el-input
                    v-if="actionValueDataType(action) === 'NUMBER'"
                    v-model="action.value"
                    :placeholder="$t('alarm.config.placeholderNumber')"
                    clearable
                    size="small"
                    class="field-w-160"
                    :class="{ 'is-error-input': !!action.valueError }"
                    @input="handleActionNumberInput(action)"
                    @blur="validateActionNumber(action)"
                  />
                  <el-input
                    v-else-if="actionValueDataType(action) === 'TEXT'"
                    v-model="action.value"
                    :placeholder="$t('alarm.config.placeholderText')"
                    clearable
                    size="small"
                    class="field-w-200"
                    maxlength="500"
                    show-word-limit
                    @input="clearActionValueError(action)"
                  />
                  <el-select
                    v-else-if="actionValueDataType(action) === 'SWITCH'"
                    v-model="action.value"
                    :placeholder="$t('alarm.config.placeholderSwitch')"
                    clearable
                    size="small"
                    class="field-w-160"
                    @change="clearActionValueError(action)"
                  >
                    <el-option
                      v-for="option in actionSwitchOptions(action)"
                      :key="'recovery-sw-' + index + '-' + option.value"
                      :label="option.label + ' (' + option.value + ')'"
                      :value="option.value"
                    />
                  </el-select>
                  <el-select
                    v-else-if="actionValueDataType(action) === 'ENUM'"
                    v-model="action.value"
                    :placeholder="$t('alarm.config.placeholderEnum')"
                    filterable
                    clearable
                    size="small"
                    class="field-w-200"
                    @change="clearActionValueError(action)"
                  >
                    <el-option
                      v-for="option in actionEnumOptions(action)"
                      :key="'recovery-en-' + index + '-' + option.value"
                      :label="formatEnumOptionLabel(option)"
                      :value="option.value"
                    />
                  </el-select>
                  <el-input
                    v-else
                    v-model="action.value"
                    :placeholder="$t('alarm.config.placeholderSendValue')"
                    clearable
                    size="small"
                    class="field-w-160"
                    @input="clearActionValueError(action)"
                  />
                  <div v-if="action.valueError" class="action-value-error">{{ action.valueError }}</div>
                </div>
              </template>
              <el-button type="text" size="small" class="danger" @click="removeRecoveryAction(index)">{{ $t('common.action.delete') }}</el-button>
            </div>
          </div>
        </div>
        <div v-if="form.recoveryActionStatus === 1">
          <el-button type="text" icon="el-icon-circle-plus" size="small" class="list-add-button" @click="addRecoveryAction">{{ $t('alarm.config.addAction') }}</el-button>
        </div>
      </el-form-item>

      <!-- 报警推送内容 -->
      <el-form-item :label="$t('alarm.config.labelAlarmPush')" prop="alarmPushContent">
        <el-input
          v-model="form.alarmPushContent"
          type="textarea"
          :rows="3"
          :placeholder="$t('alarm.config.placeholderAlarmPush')"
          size="small"
          class="field-w-full"
        />
      </el-form-item>

      <!-- 恢复推送内容 -->
      <el-form-item :label="$t('alarm.config.labelRecoveryPush')" prop="recoveryPushContent">
        <el-input
          v-model="form.recoveryPushContent"
          type="textarea"
          :rows="3"
          :placeholder="$t('alarm.config.placeholderRecoveryPush')"
          size="small"
          class="field-w-full"
        />
      </el-form-item>

      </el-form>
      </el-card>
    </div>
    <!-- 底部按钮 -->
    <form-footer>
      <el-button type="primary" size="small" :loading="submitLoading" @click="submitForm">{{ $t('common.action.save') }}</el-button>
    </form-footer>
  </div>
</template>

<script>
import { getAlarmRule, addAlarmRule, updateAlarmRule } from "@/api/alarm/rule"
import { listDevice } from '@/api/iot/device'
import { listVarTplItem } from '@/api/iot/varTplItem'
import { listVarTplGroup } from '@/api/iot/varTplGroup'
import GroupedVariableSelect from '@/components/GroupedVariableSelect'
import { deptTreeSelect } from '@/api/system/user'
import {
  resolveVarDataType,
  isCollectableVariable,
  isSendableVariable,
  isSendOptionDisabled,
  sendOptionDisabledReason,
  isInputVariable,
  buildSwitchOptions,
  parseEnumOptions,
  formatEnumOptionLabel as formatEnumOptionLabelUtil,
  validateWriteValue
} from '@/utils/iotVarValue'

import BackButton from '@/components/BackButton'

function buildDefaultForm() {
  return {
    id: undefined,
    name: undefined,
    deptId: undefined,
    deptName: undefined,
    type: 0,
    deviceNo: undefined,
    combinationType: 0,
    alarmRuleConditions: undefined,
    alarmStatus: 1,
    alarmLevel: 0,
    triggerActionStatus: 0,
    triggerActions: undefined,
    recoveryActionStatus: 0,
    recoveryActions: undefined,
    ruleStatus: 1,
    alarmPushContent: undefined,
    recoveryPushContent: undefined,
    effectiveWeekdays: [1, 2, 3, 4, 5, 6, 7],
    timeMode: 0,
    timeRanges: [
      { startTime: '00:00', endTime: '23:59' }
    ],
    remark: undefined,
    conditions: [
      {
        triggerType: '',
        project: '',
        variable: '',
        operator: '',
        value: '',
        compareProject: '',
        compareVariable: ''
      }
    ],
    triggerActionsList: [
      {
        type: 'collect',
        project: '',
        variable: '',
        value: '',
        valueError: ''
      }
    ],
    recoveryActionsList: [
      {
        type: 'send',
        project: '',
        variable: '',
        value: '',
        valueError: ''
      }
    ]
  }
}

export default {
  name: 'AlarmRuleConfig',
  components: { BackButton, GroupedVariableSelect },
  computed: {
    pageTitle() {
      return this.form.id ? this.$t('alarm.config.editTitle') : this.$t('alarm.config.addTitle')
    },
    weekOptions() {
      return [
        { label: this.$t('alarm.config.weekdayMon'), value: 1 },
        { label: this.$t('alarm.config.weekdayTue'), value: 2 },
        { label: this.$t('alarm.config.weekdayWed'), value: 3 },
        { label: this.$t('alarm.config.weekdayThu'), value: 4 },
        { label: this.$t('alarm.config.weekdayFri'), value: 5 },
        { label: this.$t('alarm.config.weekdaySat'), value: 6 },
        { label: this.$t('alarm.config.weekdaySun'), value: 7 }
      ]
    },
    rules() {
      return {
        name: [
          { required: true, message: this.$t('alarm.message.nameRequired'), trigger: 'blur' }
        ],
        deptId: [
          { required: true, message: this.$t('alarm.message.deptRequired'), trigger: 'change' }
        ],
        deviceNo: [
          { required: true, message: this.$t('alarm.message.deviceRequired'), trigger: 'change' }
        ]
      }
    }
  },
  data() {
    return {
      loading: false,
      submitLoading: false,
      deviceLoading: false,
      variableLoading: false,
      deptOptions: [],
      deviceOptions: [],
      variableOptions: [],
      variableGroupList: [],
      variableGroupEnabled: false,
      deptCascaderProps: {
        value: 'id',
        label: 'label',
        children: 'children',
        emitPath: false,
        checkStrictly: true
      },
      form: buildDefaultForm()
    }
  },
  created() {
    this.getDeptOptions()
    this.initByRoute()
  },
  watch: {
    '$route.query.id'() {
      // 同一配置路由被复用时（新增/修改切换），query 变化需重新初始化
      this.initByRoute()
    }
  },
  methods: {
    initByRoute() {
      const id = this.$route.query.id
      if (id != null && id !== '') {
        this.getInfo(String(id))
      } else {
        this.resetForm()
      }
    },
    resetForm() {
      this.form = buildDefaultForm()
      this.deviceOptions = []
      this.variableOptions = []
      this.variableGroupList = []
      this.variableGroupEnabled = false
      this.$nextTick(() => {
        if (this.$refs.form) {
          this.$refs.form.clearValidate()
        }
      })
    },
    getInfo(id) {
      this.loading = true
      getAlarmRule(id).then(response => {
        const data = response.data
        if (!data || data.id == null) {
          this.$modal.msgError(this.$t('common.message.notFound'))
          this.resetForm()
          return
        }
        const keepDeviceNo = data.deviceNo
        this.form = {
          ...this.form,
          ...data,
          id: data.id,
          conditions: data.conditions || this.parseJsonArray(data.alarmRuleConditions, this.form.conditions),
          triggerActionsList: this.normalizeActionList(
            data.triggerActionsList || this.parseJsonArray(data.triggerActions, this.form.triggerActionsList),
            'collect'
          ),
          recoveryActionsList: this.normalizeActionList(
            data.recoveryActionsList || this.parseJsonArray(data.recoveryActions, this.form.recoveryActionsList),
            'send'
          ),
          effectiveWeekdays: this.parseJsonArray(data.effectiveWeekdays, [1, 2, 3, 4, 5, 6, 7]),
          timeMode: data.timeMode != null ? data.timeMode : 0,
          timeRanges: this.parseJsonArray(data.timeRanges, [{ startTime: '00:00', endTime: '23:59' }])
        }
        if (this.form.deptId) {
          return this.loadDeviceOptions(this.form.deptId, keepDeviceNo)
        }
        if (keepDeviceNo) {
          return this.loadVariableOptions(keepDeviceNo, true)
        }
      }).catch(() => {
        this.$modal.msgError(this.$t('common.prop.fail'))
        this.resetForm()
      }).finally(() => {
        this.loading = false
      })
    },
    getDeptOptions() {
      deptTreeSelect().then(response => {
        const deptTree = JSON.parse(JSON.stringify(response.data || []))
        this.deptOptions = this.filterDisabledDept(deptTree)
      })
    },
    loadDeviceOptions(deptId, keepDeviceNo) {
      if (!deptId) {
        this.deviceOptions = []
        if (!keepDeviceNo) {
          this.form.deviceNo = undefined
        }
        return Promise.resolve([])
      }
      this.deviceLoading = true
      return listDevice({ pageNum: 1, pageSize: 999, deptId }).then(response => {
        this.deviceOptions = response.rows || []
        if (keepDeviceNo) {
          if (!this.deviceOptions.some(item => item.deviceNo === keepDeviceNo)) {
            this.form.deviceNo = keepDeviceNo
          }
        } else if (!this.deviceOptions.some(item => item.deviceNo === this.form.deviceNo)) {
          this.form.deviceNo = undefined
          this.variableOptions = []
          this.variableGroupList = []
          this.variableGroupEnabled = false
        }
        if (this.form.deviceNo) {
          return this.loadVariableOptions(this.form.deviceNo, Boolean(keepDeviceNo)).then(() => this.deviceOptions)
        }
        return this.deviceOptions
      }).finally(() => {
        this.deviceLoading = false
      })
    },
    handleDeptChange(deptId) {
      this.form.deptName = this.findDeptLabel(this.deptOptions, deptId)
      this.form.deviceNo = undefined
      this.variableOptions = []
      this.variableGroupList = []
      this.variableGroupEnabled = false
      this.clearVariableSelections()
      this.loadDeviceOptions(deptId)
    },
    handleDeviceChange(deviceNo) {
      this.clearVariableSelections()
      this.loadVariableOptions(deviceNo)
    },
    loadVariableOptions(deviceNo, keepSelection = false) {
      if (!deviceNo) {
        this.variableOptions = []
        this.variableGroupList = []
        this.variableGroupEnabled = false
        return Promise.resolve([])
      }
      const device = (this.deviceOptions || []).find(item => item.deviceNo === deviceNo)
      const varTplId = device && device.varTplId
      if (!varTplId) {
        this.variableOptions = []
        this.variableGroupList = []
        this.variableGroupEnabled = false
        if (!keepSelection) {
          this.clearVariableSelections()
        }
        return Promise.resolve([])
      }
      const enabled = device && (device.groupEnabled === '1' || device.groupEnabled === 1 || device.groupEnabled === true)
      this.variableGroupEnabled = !!enabled
      this.variableLoading = true
      const tasks = [
        listVarTplItem({ varTplId, pageNum: 1, pageSize: 9999 }).then(response => {
          this.variableOptions = response.rows || []
        })
      ]
      if (this.variableGroupEnabled) {
        tasks.push(
          listVarTplGroup({ varTplId: Number(varTplId) }).then(response => {
            this.variableGroupList = response.rows || response.data || []
          }).catch(() => {
            this.variableGroupList = []
          })
        )
      } else {
        this.variableGroupList = []
      }
      return Promise.all(tasks).then(() => {
        this.clearInvalidVariableSelections()
        return this.variableOptions
      }).finally(() => {
        this.variableLoading = false
      })
    },
    clearVariableSelections() {
      ;(this.form.conditions || []).forEach(item => {
        item.variable = ''
        item.compareVariable = ''
        item.project = ''
        item.compareProject = ''
      })
      ;(this.form.triggerActionsList || []).forEach(item => {
        item.variable = ''
        item.sourceVariable = ''
        item.targetVariable = ''
        item.project = ''
        item.sourceProject = ''
        item.targetProject = ''
      })
      ;(this.form.recoveryActionsList || []).forEach(item => {
        item.variable = ''
        item.sourceVariable = ''
        item.targetVariable = ''
        item.project = ''
        item.sourceProject = ''
        item.targetProject = ''
      })
    },
    clearInvalidVariableSelections() {
      const ids = new Set((this.variableOptions || []).map(item => item.dataIdentifier))
      const clearIfInvalid = (obj, key) => {
        if (obj[key] && !ids.has(obj[key])) {
          obj[key] = ''
        }
      }
      ;(this.form.conditions || []).forEach(item => {
        clearIfInvalid(item, 'variable')
        clearIfInvalid(item, 'compareVariable')
      })
      ;(this.form.triggerActionsList || []).forEach(item => {
        clearIfInvalid(item, 'variable')
        clearIfInvalid(item, 'sourceVariable')
        clearIfInvalid(item, 'targetVariable')
      })
      ;(this.form.recoveryActionsList || []).forEach(item => {
        clearIfInvalid(item, 'variable')
        clearIfInvalid(item, 'sourceVariable')
        clearIfInvalid(item, 'targetVariable')
      })
    },
    formatVariableLabel(item) {
      if (!item) {
        return ''
      }
      if (item.varName && item.dataIdentifier) {
        return item.varName + ' (' + item.dataIdentifier + ')'
      }
      return item.varName || item.dataIdentifier || ''
    },
    syncConditionDeptFields() {
      const deptId = this.form.deptId
      const deptName = this.form.deptName || this.findDeptLabel(this.deptOptions, deptId)
      ;(this.form.conditions || []).forEach(item => {
        item.project = deptId
        item.projectName = deptName
        if (item.triggerType === 'variableCompare') {
          item.compareProject = deptId
          item.compareProjectName = deptName
        }
      })
      ;(this.form.triggerActionsList || []).forEach(item => {
        item.project = deptId
        item.sourceProject = deptId
        item.targetProject = deptId
      })
      ;(this.form.recoveryActionsList || []).forEach(item => {
        item.project = deptId
        item.sourceProject = deptId
        item.targetProject = deptId
      })
    },
    normalizeActionList(list, fallbackType) {
      const rows = Array.isArray(list) && list.length ? list : [{ type: fallbackType, variable: '', value: '' }]
      return rows.map(item => {
        const row = item || {}
        let type = row.type || fallbackType
        if (type === 'sendVar') {
          type = 'send'
        }
        if (type !== 'collect' && type !== 'send') {
          type = fallbackType
        }
        return {
          type,
          project: row.project || '',
          variable: row.variable || '',
          value: type === 'collect' ? '' : (row.value == null ? '' : row.value),
          valueError: ''
        }
      })
    },
    findVariableByIdentifier(dataIdentifier) {
      if (!dataIdentifier) {
        return null
      }
      return (this.variableOptions || []).find(item => item.dataIdentifier === dataIdentifier) || null
    },
    actionVariableOptions(action) {
      const list = this.variableOptions || []
      if (!action || action.type === 'collect') {
        return list.filter(isCollectableVariable)
      }
      if (action.type === 'send') {
        // 下发：展示全部变量；只读直采/运算禁用；可写直采与录入可选
        return list
      }
      return list
    },
    isActionVariableDisabled(action, item) {
      if (!action || action.type !== 'send') {
        return false
      }
      return isSendOptionDisabled(item)
    },
    formatActionVariableLabel(action, item) {
      const base = this.formatVariableLabel(item)
      if (!action || action.type !== 'send') {
        return base
      }
      const reasonKey = sendOptionDisabledReason(item)
      if (reasonKey) {
        return base + this.$t('alarm.config.reasonWrap', { reason: this.$t(reasonKey) })
      }
      if (isInputVariable(item)) {
        return base + this.$t('alarm.config.inputSuffix')
      }
      return base
    },
    actionValueDataType(action) {
      // 仅下发动作需要按类型渲染值输入；采集动作不展示值框
      if (!action || action.type !== 'send' || !action.variable) {
        return ''
      }
      return resolveVarDataType(this.findVariableByIdentifier(action.variable))
    },
    actionSwitchOptions(action) {
      return buildSwitchOptions(this.findVariableByIdentifier(action && action.variable))
    },
    actionEnumOptions(action) {
      return parseEnumOptions(this.findVariableByIdentifier(action && action.variable))
    },
    formatEnumOptionLabel(option) {
      return formatEnumOptionLabelUtil(option)
    },
    handleActionTypeChange(action) {
      if (!action) {
        return
      }
      action.variable = ''
      action.value = ''
      action.valueError = ''
      // 采集动作不需要下发值，确保残留值被清掉
      if (action.type === 'collect') {
        action.value = ''
        action.valueError = ''
      }
    },
    handleActionVariableChange(action) {
      if (!action) {
        return
      }
      action.value = ''
      action.valueError = ''
    },
    clearActionValueError(action) {
      if (action) {
        action.valueError = ''
      }
    },
    handleActionNumberInput(action) {
      if (!action) {
        return
      }
      // 输入过程中：非空且已明显非法时即时提示
      const text = action.value == null ? '' : String(action.value).trim()
      if (!text) {
        action.valueError = ''
        return
      }
      if (!/^[+-]?(\d+(\.\d*)?|\.\d*)?([eE][+-]?\d*)?$/.test(text)) {
        action.valueError = this.$t('alarm.message.invalidNumberInput')
        return
      }
      action.valueError = ''
    },
    validateActionNumber(action) {
      if (!action) {
        return true
      }
      if (action.type !== 'send') {
        action.value = ''
        action.valueError = ''
        return true
      }
      const variable = this.findVariableByIdentifier(action.variable)
      if (!variable || this.actionValueDataType(action) !== 'NUMBER') {
        action.valueError = ''
        return true
      }
      const text = action.value == null ? '' : String(action.value).trim()
      if (!text) {
        action.value = ''
        action.valueError = this.$t('alarm.message.inputNumberRequired')
        return false
      }
      const result = validateWriteValue(variable, text)
      if (!result.valid) {
        action.valueError = result.message || this.$t('alarm.message.sendValueInvalid')
        return false
      }
      action.value = result.value
      action.valueError = ''
      return true
    },
    itemPrefix(nameKey, index) {
      return this.$t('alarm.message.itemPrefix', {
        name: this.$t('alarm.message.' + nameKey),
        index: index + 1
      })
    },
    validateConditions() {
      const rows = this.form.conditions || []
      if (!rows.length) {
        return this.$t('alarm.message.conditionRequired')
      }
      for (let i = 0; i < rows.length; i++) {
        const condition = rows[i] || {}
        const prefix = this.itemPrefix('conditionName', i)
        if (condition.triggerType !== 'variable' && condition.triggerType !== 'variableCompare') {
          return this.$t('alarm.message.fieldSelectTriggerType', { prefix })
        }
        if (!condition.variable) {
          return this.$t('alarm.message.fieldSelectVariable', { prefix })
        }
        if (!condition.operator) {
          return this.$t('alarm.message.fieldSelectOperator', { prefix })
        }
        if (condition.triggerType === 'variable'
          && (condition.value === '' || condition.value === null || condition.value === undefined)) {
          return this.$t('alarm.message.fieldInputCompareValue', { prefix })
        }
        if (condition.triggerType === 'variableCompare' && !condition.compareVariable) {
          return this.$t('alarm.message.fieldSelectCompareVariable', { prefix })
        }
        if (condition.triggerType === 'variableCompare'
          && condition.variable === condition.compareVariable) {
          return this.$t('alarm.message.fieldCompareVariableSame', { prefix })
        }
      }
      if (this.form.alarmStatus === 1 && !(this.form.effectiveWeekdays || []).length) {
        return this.$t('alarm.message.weekdayRequired')
      }
      if (this.form.alarmStatus === 1 && this.form.timeMode === 1) {
        const ranges = this.form.timeRanges || []
        if (!ranges.length) {
          return this.$t('alarm.message.timeRangeRequired')
        }
        const invalid = ranges.some(item => !item || !item.startTime || !item.endTime)
        if (invalid) {
          return this.$t('alarm.message.timeRangeEmpty')
        }
      }
      return ''
    },
    canonicalCondition(condition) {
      const result = {
        triggerType: condition.triggerType,
        variable: condition.variable,
        operator: condition.operator
      }
      if (condition.triggerType === 'variable') {
        result.value = condition.value
      } else {
        result.compareVariable = condition.compareVariable
      }
      return result
    },
    canonicalAction(action) {
      const result = {
        type: action.type,
        variable: action.variable
      }
      if (action.type === 'send') {
        result.value = action.value
      }
      return result
    },
    buildSubmitPayload() {
      const conditions = (this.form.conditions || []).map(this.canonicalCondition)
      const triggerActions = (this.form.triggerActionsList || []).map(this.canonicalAction)
      const recoveryActions = (this.form.recoveryActionsList || []).map(this.canonicalAction)
      return {
        id: this.form.id,
        name: this.form.name,
        deptId: this.form.deptId,
        deptName: this.form.deptName,
        type: this.form.type,
        deviceNo: this.form.deviceNo,
        combinationType: this.form.combinationType,
        alarmRuleConditions: JSON.stringify(conditions),
        alarmStatus: this.form.alarmStatus,
        alarmLevel: this.form.alarmLevel,
        triggerActionStatus: this.form.triggerActionStatus,
        triggerActions: JSON.stringify(triggerActions),
        recoveryActionStatus: this.form.recoveryActionStatus,
        recoveryActions: JSON.stringify(recoveryActions),
        ruleStatus: this.form.ruleStatus,
        alarmPushContent: this.form.alarmPushContent,
        recoveryPushContent: this.form.recoveryPushContent,
        effectiveWeekdays: (this.form.effectiveWeekdays || []).slice(),
        timeMode: this.form.timeMode,
        timeRanges: (this.form.timeRanges || []).map(item => ({
          startTime: item.startTime,
          endTime: item.endTime
        }))
      }
    },
    validateActionList(list, labelKey) {
      const rows = list || []
      for (let i = 0; i < rows.length; i++) {
        const action = rows[i]
        const prefix = this.itemPrefix(labelKey, i)
        if (!action || !action.type) {
          return this.$t('alarm.message.fieldSelectActionType', { prefix })
        }
        if (!action.variable) {
          return this.$t('alarm.message.fieldSelectVariable', { prefix })
        }
        const variable = this.findVariableByIdentifier(action.variable)
        if (!variable) {
          return this.$t('alarm.message.fieldVariableNotFound', { prefix })
        }
        if (action.type === 'collect' && !isCollectableVariable(variable)) {
          return this.$t('alarm.message.fieldCollectOnlyDirect', { prefix })
        }
        if (action.type === 'collect') {
          action.value = ''
          action.valueError = ''
        }
        if (action.type === 'send') {
          if (!isSendableVariable(variable) || isSendOptionDisabled(variable)) {
            const reasonKey = sendOptionDisabledReason(variable)
            action.valueError = reasonKey ? this.$t(reasonKey) : this.$t('alarm.message.variableNotSendable')
            return this.$t('alarm.message.fieldDetail', { prefix, detail: action.valueError })
          }
          if (this.actionValueDataType(action) === 'NUMBER' && !this.validateActionNumber(action)) {
            return this.$t('alarm.message.fieldDetail', {
              prefix,
              detail: action.valueError || this.$t('alarm.message.inputNumberRequired')
            })
          }
          const result = validateWriteValue(variable, action.value)
          if (!result.valid) {
            action.valueError = result.message
            return this.$t('alarm.message.fieldDetail', { prefix, detail: result.message })
          }
          action.value = result.value
          action.valueError = ''
        }
      }
      return ''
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
    formatDeviceLabel(device) {
      if (!device) {
        return ''
      }
      if (device.deviceName && device.deviceNo) {
        return `${device.deviceName} (${device.deviceNo})`
      }
      return device.deviceName || device.deviceNo || ''
    },
    parseJsonArray(value, fallback) {
      if (!value) {
        return fallback
      }
      if (Array.isArray(value)) {
        return value
      }
      try {
        const parsed = JSON.parse(value)
        return Array.isArray(parsed) ? parsed : fallback
      } catch (e) {
        return fallback
      }
    },
    addCondition() {
      this.form.conditions.push({
        triggerType: '',
        project: '',
        variable: '',
        operator: '',
        value: '',
        compareProject: '',
        compareVariable: ''
      })
    },
    removeCondition(index) {
      if (this.form.conditions.length > 1) {
        this.form.conditions.splice(index, 1)
      }
    },
    addTriggerAction() {
      this.form.triggerActionsList.push({
        type: 'collect',
        project: '',
        variable: '',
        value: '',
        valueError: ''
      })
    },
    removeTriggerAction(index) {
      if (this.form.triggerActionsList.length > 1) {
        this.form.triggerActionsList.splice(index, 1)
      }
    },
    addRecoveryAction() {
      this.form.recoveryActionsList.push({
        type: 'send',
        project: '',
        variable: '',
        value: '',
        valueError: ''
      })
    },
    removeRecoveryAction(index) {
      if (this.form.recoveryActionsList.length > 1) {
        this.form.recoveryActionsList.splice(index, 1)
      }
    },
    toggleWeekday(day) {
      const index = this.form.effectiveWeekdays.indexOf(day)
      if (index > -1) {
        this.form.effectiveWeekdays.splice(index, 1)
      } else {
        this.form.effectiveWeekdays.push(day)
      }
    },
    addTimeRange() {
      this.form.timeRanges.push({
        startTime: '00:00',
        endTime: '23:59'
      })
    },
    removeTimeRange(index) {
      this.form.timeRanges.splice(index, 1)
    },
    submitForm() {
      this.$refs["form"].validate(valid => {
        if (!valid) {
          return
        }
        const conditionError = this.validateConditions()
        if (conditionError) {
          this.$modal.msgError(conditionError)
          return
        }
        if (this.form.triggerActionStatus === 1) {
          const triggerError = this.validateActionList(this.form.triggerActionsList, 'triggerActionName')
          if (triggerError) {
            this.$modal.msgError(triggerError)
            return
          }
        }
        if (this.form.recoveryActionStatus === 1) {
          const recoveryError = this.validateActionList(this.form.recoveryActionsList, 'recoveryActionName')
          if (recoveryError) {
            this.$modal.msgError(recoveryError)
            return
          }
        }
        this.form.deptName = this.findDeptLabel(this.deptOptions, this.form.deptId) || this.form.deptName
        const payload = this.buildSubmitPayload()

        this.submitLoading = true
        const request = this.form.id != undefined
          ? updateAlarmRule(payload)
          : addAlarmRule(payload)

        request.then(() => {
          this.$modal.msgSuccess(this.$t('common.prop.success'))
          this.goBack()
        }).catch(() => {
          this.$modal.msgError(this.$t('common.prop.fail'))
        }).finally(() => {
          this.submitLoading = false
        })
      })
    },
    goBack() {
      this.$tab.closeOpenPage({ path: '/alarm/ViewAlarmRules' })
    }
  }
}
</script>

<style lang="scss" scoped>
.alarm-config-page {
  position: relative;
  width: 100%;
  color: #303133;
}

.alarm-config-container {
  width: 100%;
  padding: 20px;
  box-sizing: border-box;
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
  flex: 1 1 auto;
  display: flex;
  flex-direction: column;
  min-height: 0;
  border: none;
  box-shadow: 0 4px 20px rgba(0, 0, 0, 0.05);

  ::v-deep .el-card__body {
    flex: 1 1 auto;
    padding: 20px;
    box-sizing: border-box;
  }
}

.alarm-form {
  width: 100%;

  ::v-deep .el-form-item {
    margin-bottom: 20px;
  }

  // label-width="auto"：由 Element 取全表最宽 label 作为统一列宽，
  // 中英文切换后中文短、英文长都能一列对齐，不再有固定 100px 截断的问题。
  // 下面两条只负责"不许换行、不许被挤压"，不参与宽度计算。
  ::v-deep .el-form-item__label-wrap {
    flex-shrink: 0;
  }

  ::v-deep .el-form-item__label {
    font-size: 13px;
    color: #606266;
    line-height: 32px;
    white-space: nowrap;
  }

  ::v-deep .el-form-item__content {
    min-width: 0;
  }

  ::v-deep .el-input__inner,
  ::v-deep .el-textarea__inner,
  ::v-deep .el-select .el-input__inner {
    font-size: 14px;
  }
}

.form-item-list {
  width: 100%;
  background: #f5f7fa;
  padding: 12px 16px;
  border-radius: 6px;
  border: 1px solid #ebeef5;
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.form-item-row {
  display: flex;
  align-items: center;
  gap: 12px;
  flex-wrap: nowrap;
}

.form-item-row.has-value-error {
  margin-bottom: 16px;
}

.form-item-index {
  width: 24px;
  height: 24px;
  border-radius: 50%;
  background: #fff;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 12px;
  flex-shrink: 0;
  border: 1px solid #e4e7ed;
  color: #606266;
}

.form-item-actions {
  display: flex;
  flex-shrink: 0;
}

.section-header {
  display: flex;
  align-items: center;
}

.section-content {
  margin-top: 10px;
}

.section-switch {
  margin-left: 16px;
  flex-shrink: 0;
}

// 提示条：不再写死 300x36。
// 原来英文文案（"Run the following actions when conditions are met"）
// 在 300px 里要占两行，而 el-alert 自带 overflow:hidden + 固定 36px 高，
// 结果上下各被切掉半行。现在宽度跟随内容、单行优先，放不下才换行，
// 高度随之自适应（min-height 保持 36 的视觉基准）。
.section-alert {
  // max-content：纵向排列（.section-content 里）时不会撑满整行，
  // 横向排列（.section-header 里）时按内容取宽，两者都贴合文字
  width: max-content;
  max-width: 100%;
  min-width: 0;
  flex: 0 1 auto;
  min-height: 36px;

  ::v-deep .el-alert {
    height: auto;
    min-height: 36px;
    padding: 7px 16px;
  }

  ::v-deep .el-alert__icon {
    font-size: 14px;
    line-height: 18px;
    flex-shrink: 0;
  }

  ::v-deep .el-alert__content {
    flex: 1 1 auto;
    min-width: 0;
    padding: 0 8px;
  }

  ::v-deep .el-alert__title {
    display: block;
    font-size: 12px;
    line-height: 18px;
    word-break: break-word;
  }
}

.section-alert-offset {
  margin-top: 10px;
}

.list-add-button {
  margin: 10px 0 0;
}

.field-w-400 {
  width: 400px;
  max-width: 100%;
}

.field-w-200 {
  width: 200px;
  max-width: 100%;
}

.field-auto-var {
  width: auto;
  max-width: 100%;
  flex: 0 1 auto;
}

.field-w-160 {
  width: 160px;
}

.field-w-150 {
  width: 150px;
}

.field-w-140 {
  width: 140px;
}

.field-w-120 {
  width: 120px;
}

.field-w-100 {
  width: 100px;
}

.field-w-full {
  width: 100%;
}

.action-transfer-group {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.action-transfer-row {
  display: flex;
  align-items: center;
  gap: 12px;
}

.action-transfer-label {
  width: 60px;
  text-align: right;
  color: #606266;
  font-size: 13px;
}

.weekday-selection {
  margin-top: 15px;
  display: flex;
  align-items: center;

  .weekday-list {
    display: flex;
    gap: 12px;
    flex-wrap: wrap;
  }

  .weekday-item {
    position: relative;
    width: 56px;
    height: 32px;
    border: 1px solid #dcdfe6;
    border-radius: 4px;
    display: flex;
    align-items: center;
    justify-content: center;
    cursor: pointer;
    font-size: 13px;
    color: #606266;
    transition: all 0.3s;

    &:hover {
      border-color: var(--color-primary);
      color: var(--color-primary);
    }

    &.active {
      border-color: var(--color-primary);
      color: var(--color-primary);
      background-color: var(--color-primary-light-9);

      .active-icon {
        position: absolute;
        right: 2px;
        top: 2px;
        font-size: 10px;
        color: var(--color-primary);
      }
    }
  }
}

.range-separator {
  color: #909399;
}

.danger {
  color: #f56c6c;
}

.action-value-field {
  position: relative;
  display: flex;
  flex-direction: column;
  align-items: stretch;
  min-width: 160px;
  align-self: center;
}

.action-value-error {
  position: absolute;
  left: 0;
  top: calc(100% + 2px);
  color: #f56c6c;
  font-size: 12px;
  line-height: 1.2;
  white-space: nowrap;
  pointer-events: none;
}

.action-value-field ::v-deep .is-error-input .el-input__inner {
  border-color: #f56c6c;
}


@media screen and (max-width: 768px) {
  .alarm-config-container {
    padding: 16px;
  }

  .detail-header {
    margin-bottom: 16px;
  }

  .detail-header__title {
    font-size: 16px;
  }

  .field-w-400,
  .field-w-200,
  .field-w-160,
  .field-w-150,
  .field-w-140,
  .field-w-120,
  .field-w-100 {
    width: 100%;
  }

  .form-item-row {
    flex-wrap: wrap;
  }

  .section-alert {
    width: 100%;
  }

}
</style>


