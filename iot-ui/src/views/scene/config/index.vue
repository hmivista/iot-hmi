<template>
  <div class="scene-config-page">
    <div class="scene-config-container">
      <el-form ref="form" :model="form" :rules="rules" label-width="100px" class="scene-form">
      <!-- 规则名称 -->
      <el-form-item label="规则名称" prop="name">
        <el-input v-model="form.name" placeholder="请输入规则名称" size="small" class="field-w-400" />
      </el-form-item>

      <!-- 所属组织 -->
      <el-form-item label="所属组织" prop="deptId">
        <el-select v-model="form.deptId" placeholder="请选择" size="small" class="field-w-400">
          <el-option label="根组织" :value="1" />
        </el-select>
      </el-form-item>

      <!-- 选择设备 -->
      <el-form-item label="选择设备" prop="deviceNo">
        <el-select v-model="form.deviceNo" placeholder="请选择" size="small" class="field-w-400">
          <el-option label="热力供暖-联网设备" value="device001" />
        </el-select>
      </el-form-item>

      <!-- 条件 -->
      <el-form-item label="条件" prop="combinationType">
        <el-radio-group v-model="form.combinationType" size="small">
          <el-radio :label="0">
            满足所有条件执行
          </el-radio>
          <el-radio :label="1">
            满足其中一个条件执行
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
              <el-select v-model="condition.triggerType" placeholder="请选择触发方式" size="small" class="field-w-140">
                <el-option label="变量值触发" value="variable" />
                <el-option label="变量值对比触发" value="variableCompare" />
              </el-select>
              <!-- 变量值触发 -->
              <template v-if="condition.triggerType === 'variable'">
                <el-select v-model="condition.project" placeholder="请选择组织" size="small" class="field-w-140">
                  <el-option label="智慧校园" value="smartcampus" />
                </el-select>
                <el-select v-model="condition.variable" placeholder="请选择变量" size="small" class="field-w-160">
                  <el-option label="低区回水温度" value="lowReturnTemp" />
                </el-select>
                <el-select v-model="condition.operator" placeholder="请选择" size="small" class="field-w-100">
                  <el-option label="等于" value="=" />
                  <el-option label="大于" value=">" />
                  <el-option label="小于" value="<" />
                </el-select>
                <el-input-number v-model="condition.value" :min="0" size="small" class="field-w-120" />
              </template>
              <!-- 变量值对比触发 -->
              <template v-else-if="condition.triggerType === 'variableCompare'">
                <el-select v-model="condition.project" placeholder="请选择组织" size="small" class="field-w-140">
                  <el-option label="智慧校园" value="smartcampus" />
                </el-select>
                <el-select v-model="condition.variable" placeholder="请选择变量" size="small" class="field-w-160">
                  <el-option label="一次温差" value="oneTempDiff" />
                </el-select>
                <el-select v-model="condition.operator" placeholder="请选择" size="small" class="field-w-100">
                  <el-option label="大于" value=">" />
                  <el-option label="小于" value="<" />
                  <el-option label="等于" value="=" />
                </el-select>
                <el-select v-model="condition.compareProject" placeholder="请选择对比组织" size="small" class="field-w-140">
                  <el-option label="智慧校园" value="smartcampus" />
                </el-select>
                <el-select v-model="condition.compareVariable" placeholder="请选择对比变量" size="small" class="field-w-160">
                  <el-option label="一次回水温度" value="oneReturnTemp" />
                </el-select>
              </template>
              <div class="form-item-actions">
                <el-button type="text" size="small" class="danger" @click="removeCondition(index)">删除</el-button>
              </div>
            </div>
          </div>
        </div>
        <el-button type="text" icon="el-icon-circle-plus" size="small" class="list-add-button" @click="addCondition">添加条件</el-button>
      </el-form-item>

      <!-- 报警 -->
      <el-form-item label="报警">
        <div class="section-header">
          <el-alert class="section-alert" type="info" show-icon :closable="false" title="报警开关"></el-alert>
          <el-switch v-model="form.alarmStatus" :active-value="1" :inactive-value="0" size="small" class="section-switch" />
        </div>
        <div v-if="form.alarmStatus === 1" class="section-content">
          <div>
            <el-radio-group v-model="form.alarmLevel" size="small">
              <el-radio :label="0">
                普通报警
              </el-radio>
              <el-radio :label="1">
                重要报警
              </el-radio>
              <el-radio :label="2">
                严重报警
              </el-radio>
            </el-radio-group>
          </div>

          <el-alert class="section-alert section-alert-offset" type="info" show-icon :closable="false" title="自定义有效时间"></el-alert>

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
              <el-radio :label="0">全天</el-radio>
              <el-radio :label="1">指定时间</el-radio>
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
                  placeholder="开始时间"
                  size="small"
                  class="field-w-150"
                />
                <span class="range-separator">至</span>
                <el-time-picker
                  v-model="range.endTime"
                  value-format="HH:mm"
                  format="HH:mm"
                  placeholder="结束时间"
                  size="small"
                  class="field-w-150"
                />
                <el-button type="text" class="danger" size="small" @click="removeTimeRange(index)">删除</el-button>
              </div>
            </div>
          </div>
          <el-button v-if="form.timeMode === 1" type="text" icon="el-icon-circle-plus" size="small" @click="addTimeRange">添加时间</el-button>
        </div>
      </el-form-item>

      <!-- 执行动作 -->
      <el-form-item label="执行动作">
        <div class="section-header">
          <el-alert class="section-alert" type="info" show-icon :closable="false" title="满足条件后执行以下动作"></el-alert>
          <el-switch v-model="form.triggerActionStatus" :active-value="1" :inactive-value="0" size="small" class="section-switch" />
        </div>
        <div v-if="form.triggerActionStatus === 1" class="form-item-list section-content">
          <div v-for="(action, index) in form.triggerActionsList" :key="index" class="form-item">
            <div class="form-item-row">
              <div class="form-item-index">
                <span>{{ index + 1 }}</span>
              </div>
              <el-select v-model="action.type" placeholder="请选择" size="small" class="field-w-140">
                <el-option label="采集" value="collect" />
                <el-option label="下发数值" value="send" />
                <el-option label="下发变量值" value="sendVar" />
              </el-select>
              <!-- 采集/下发数值都需要选择项目、变量 -->
              <template v-if="action.type === 'collect' || action.type === 'send'">
                <el-select v-model="action.project" placeholder="请选择组织" size="small" class="field-w-140">
                  <el-option label="智慧校园" value="smartcampus" />
                </el-select>
                <el-select v-model="action.variable" placeholder="请选择变量" size="small" class="field-w-160">
                  <el-option label="请选择变量" value="" />
                  <el-option label="一次温差" value="oneTempDiff" />
                  <el-option label="低区回水温度" value="lowReturnTemp" />
                  <el-option label="高区回水温度" value="highReturnTemp" />
                  <el-option label="低区供水温度" value="lowSupplyTemp" />
                </el-select>
              </template>
              <!-- 下发数值需要填值 -->
              <template v-if="action.type === 'send'">
                <el-input-number v-model="action.value" :min="0" size="small" class="field-w-160" />
              </template>
              <!-- 下发变量值需要源项目、源变量、目标项目、目标变量 -->
              <template v-if="action.type === 'sendVar'">
                <div class="action-transfer-group">
                  <div class="action-transfer-row">
                    <span class="action-transfer-label">将</span>
                    <el-select v-model="action.sourceProject" placeholder="请选择组织" size="small" class="field-w-140">
                      <el-option label="智慧校园" value="smartcampus" />
                    </el-select>
                    <el-select v-model="action.sourceVariable" placeholder="请选择变量" size="small" class="field-w-160">
                      <el-option label="请选择变量" value="" />
                      <el-option label="一次温差" value="oneTempDiff" />
                      <el-option label="低区回水温度" value="lowReturnTemp" />
                      <el-option label="高区回水温度" value="highReturnTemp" />
                      <el-option label="低区供水温度" value="lowSupplyTemp" />
                    </el-select>
                    <el-select v-model="action.valueMethod" placeholder="请选择处理方式" size="small" class="field-w-160">
                      <el-option label="原值" value="original" />
                      <el-option label="取反" value="invert" />
                      <el-option label="加倍" value="double" />
                    </el-select>
                  </div>
                  <div class="action-transfer-row">
                    <span class="action-transfer-label">下发给</span>
                    <el-select v-model="action.targetProject" placeholder="请选择组织" size="small" class="field-w-140">
                      <el-option label="智慧校园" value="smartcampus" />
                    </el-select>
                    <el-select v-model="action.targetVariable" placeholder="请选择变量" size="small" class="field-w-160">
                      <el-option label="请选择变量" value="" />
                      <el-option label="一次温差" value="oneTempDiff" />
                      <el-option label="低区回水温度" value="lowReturnTemp" />
                      <el-option label="高区回水温度" value="highReturnTemp" />
                      <el-option label="低区供水温度" value="lowSupplyTemp" />
                    </el-select>
                  </div>
                </div>
              </template>
              <el-button type="text" size="small" class="danger" @click="removeTriggerAction(index)">删除</el-button>
            </div>
          </div>
        </div>
        <div v-if="form.triggerActionStatus === 1">
          <el-button type="text" icon="el-icon-circle-plus" size="small" class="list-add-button" @click="addTriggerAction">添加动作</el-button>
        </div>
      </el-form-item>

      <!-- 报警恢复后 -->
      <el-form-item label="报警恢复后">
        <div class="section-header">
          <el-alert class="section-alert" type="info" show-icon :closable="false" title="执行以下动作"></el-alert>
          <el-switch v-model="form.recoveryActionStatus" :active-value="1" :inactive-value="0" size="small" class="section-switch" />
        </div>
        <div v-if="form.recoveryActionStatus === 1" class="form-item-list section-content">
          <div v-for="(action, index) in form.recoveryActionsList" :key="index" class="form-item">
            <div class="form-item-row">
              <div class="form-item-index">
                <span>{{ index + 1 }}</span>
              </div>
              <el-select v-model="action.type" placeholder="请选择" size="small" class="field-w-140">
                <el-option label="采集" value="collect" />
                <el-option label="下发数值" value="send" />
                <el-option label="下发变量值" value="sendVar" />
              </el-select>
              <!-- 采集/下发数值都需要选择项目、变量 -->
              <template v-if="action.type === 'collect' || action.type === 'send'">
                <el-select v-model="action.project" placeholder="请选择组织" size="small" class="field-w-140">
                  <el-option label="智慧校园" value="smartcampus" />
                </el-select>
                <el-select v-model="action.variable" placeholder="请选择变量" size="small" class="field-w-160">
                  <el-option label="请选择变量" value="" />
                  <el-option label="一次温差" value="oneTempDiff" />
                  <el-option label="低区回水温度" value="lowReturnTemp" />
                  <el-option label="高区回水温度" value="highReturnTemp" />
                  <el-option label="低区供水温度" value="lowSupplyTemp" />
                </el-select>
              </template>
              <!-- 下发数值需要填值 -->
              <template v-if="action.type === 'send'">
                <el-input-number v-model="action.value" :min="0" size="small" class="field-w-160" />
              </template>
              <!-- 下发变量值需要源项目、源变量、目标项目、目标变量 -->
              <template v-if="action.type === 'sendVar'">
                <div class="action-transfer-group">
                  <div class="action-transfer-row">
                    <span class="action-transfer-label">将</span>
                    <el-select v-model="action.sourceProject" placeholder="请选择组织" size="small" class="field-w-140">
                      <el-option label="智慧校园" value="smartcampus" />
                    </el-select>
                    <el-select v-model="action.sourceVariable" placeholder="请选择变量" size="small" class="field-w-160">
                      <el-option label="请选择变量" value="" />
                      <el-option label="一次温差" value="oneTempDiff" />
                      <el-option label="低区回水温度" value="lowReturnTemp" />
                      <el-option label="高区回水温度" value="highReturnTemp" />
                      <el-option label="低区供水温度" value="lowSupplyTemp" />
                    </el-select>
                    <el-select v-model="action.valueMethod" placeholder="请选择处理方式" size="small" class="field-w-160">
                      <el-option label="原值" value="original" />
                      <el-option label="取反" value="invert" />
                      <el-option label="加倍" value="double" />
                    </el-select>
                  </div>
                  <div class="action-transfer-row">
                    <span class="action-transfer-label">下发给</span>
                    <el-select v-model="action.targetProject" placeholder="请选择组织" size="small" class="field-w-140">
                      <el-option label="智慧校园" value="smartcampus" />
                    </el-select>
                    <el-select v-model="action.targetVariable" placeholder="请选择变量" size="small" class="field-w-160">
                      <el-option label="请选择变量" value="" />
                      <el-option label="一次温差" value="oneTempDiff" />
                      <el-option label="低区回水温度" value="lowReturnTemp" />
                      <el-option label="高区回水温度" value="highReturnTemp" />
                      <el-option label="低区供水温度" value="lowSupplyTemp" />
                    </el-select>
                  </div>
                </div>
              </template>
              <el-button type="text" size="small" class="danger" @click="removeRecoveryAction(index)">删除</el-button>
            </div>
          </div>
        </div>
        <div v-if="form.recoveryActionStatus === 1">
          <el-button type="text" icon="el-icon-circle-plus" size="small" class="list-add-button" @click="addRecoveryAction">添加动作</el-button>
        </div>
      </el-form-item>

      <!-- 报警推送内容 -->
      <el-form-item label="报警推送内容" prop="alarmPushContent">
        <el-input
          v-model="form.alarmPushContent"
          type="textarea"
          :rows="3"
          placeholder="请输入报警推送内容"
          size="small"
          class="field-w-full"
        />
      </el-form-item>

      <!-- 恢复推送内容 -->
      <el-form-item label="恢复推送内容" prop="recoveryPushContent">
        <el-input
          v-model="form.recoveryPushContent"
          type="textarea"
          :rows="3"
          placeholder="请输入恢复推送内容"
          size="small"
          class="field-w-full"
        />
      </el-form-item>

      </el-form>
    </div>
    <!-- 底部按钮 -->
    <form-footer>
      <el-button type="primary" size="small" @click="submitForm">保存</el-button>
    </form-footer>
  </div>
</template>

<script>
import { getAlarmRule, addAlarmRule, updateAlarmRule } from "@/api/alarm/rule"

export default {
  name: "AlarmRuleConfig",
  data() {
    return {
      form: {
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
            sourceProject: '',
            sourceVariable: '',
            valueMethod: '',
            targetProject: '',
            targetVariable: ''
          }
        ],
        recoveryActionsList: [
          {
            type: 'send',
            project: '',
            variable: '',
            value: '',
            sourceProject: '',
            sourceVariable: '',
            valueMethod: '',
            targetProject: '',
            targetVariable: ''
          }
        ]
      },
      weekOptions: [
        { label: '周一', value: 1 },
        { label: '周二', value: 2 },
        { label: '周三', value: 3 },
        { label: '周四', value: 4 },
        { label: '周五', value: 5 },
        { label: '周六', value: 6 },
        { label: '周日', value: 7 }
      ],
      rules: {
        name: [
          { required: true, message: "规则名称不能为空", trigger: "blur" }
        ],
        deptId: [
          { required: true, message: "请选择所属组织", trigger: "change" }
        ],
        deviceNo: [
          { required: true, message: "请选择设备", trigger: "change" }
        ]
      }
    }
  },
  created() {
    if (this.$route.query.id) {
      this.getInfo(this.$route.query.id)
    }
  },
  methods: {
    getInfo(id) {
      getAlarmRule(id).then(response => {
        const data = response.data || {}
        this.form = {
          ...this.form,
          ...data,
          conditions: data.conditions || this.parseJsonArray(data.alarmRuleConditions, this.form.conditions),
          triggerActionsList: data.triggerActionsList || this.parseJsonArray(data.triggerActions, this.form.triggerActionsList),
          recoveryActionsList: data.recoveryActionsList || this.parseJsonArray(data.recoveryActions, this.form.recoveryActionsList),
          effectiveWeekdays: data.effectiveWeekdays || [1, 2, 3, 4, 5, 6, 7],
          timeMode: data.timeMode != null ? data.timeMode : 0,
          timeRanges: data.timeRanges || [{ startTime: '00:00', endTime: '23:59' }]
        }
      })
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
        sourceProject: '',
        sourceVariable: '',
        valueMethod: '',
        targetProject: '',
        targetVariable: ''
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
        sourceProject: '',
        sourceVariable: '',
        valueMethod: '',
        targetProject: '',
        targetVariable: ''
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
        if (valid) {
          this.form.alarmRuleConditions = JSON.stringify(this.form.conditions)
          this.form.triggerActions = JSON.stringify(this.form.triggerActionsList)
          this.form.recoveryActions = JSON.stringify(this.form.recoveryActionsList)
          
          if (this.form.id != undefined) {
            updateAlarmRule(this.form).then(response => {
              this.$modal.msgSuccess("修改成功")
              this.goBack()
            })
          } else {
            addAlarmRule(this.form).then(response => {
              this.$modal.msgSuccess("新增成功")
              this.goBack()
            })
          }
        }
      })
    },
    goBack() {
      this.$router.push({ path: "/scene" })
    }
  }
}
</script>

<style lang="scss" scoped>
.scene-config-page {
  display: flex;
  flex-direction: column;
}

.scene-config-container {
  flex: 1;
  padding: 20px;
  max-width: 1200px;
  box-sizing: border-box;
}

.scene-form {
  ::v-deep .el-form-item {
    margin-bottom: 22px;
  }
}

// 通用的条件/动作列表样式
.form-item-list {
  width: 100%;
  background: #f5f7fa;
  padding: 12px 16px;
  border-radius: 4px;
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
}

.section-alert {
  width: 300px;
  height: 36px;
  ::v-deep .el-alert {
    height: 36px;
    padding: 8px 16px;
  }
  ::v-deep .el-alert__icon {
    font-size: 14px;
    line-height: 16px;
  }
  ::v-deep .el-alert__title {
    font-size: 12px;
    line-height: 16px;
  }
}

.section-alert-offset {
  margin-top: 10px;
}

.list-add-button {
  margin: 10px 0;
}

.field-w-400 {
  width: 400px;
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
}

.weekday-selection {
  margin-top: 15px;
  display: flex;
  align-items: center;

  .weekday-list {
    display: flex;
    gap: 12px;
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
        top: 0;
        right: 0;
        width: 14px;
        height: 14px;
        background-color: var(--color-primary);
        color: #fff;
        font-size: 10px;
        display: flex;
        align-items: center;
        justify-content: center;
        border-bottom-left-radius: 4px;
        border-top-right-radius: 3px;
      }
    }
  }
}

.range-separator {
  color: #909399;
}




@supports (height: 100dvh) {
  .scene-config-page {
    min-height: calc(100dvh - 50px);
  }
}
</style>
